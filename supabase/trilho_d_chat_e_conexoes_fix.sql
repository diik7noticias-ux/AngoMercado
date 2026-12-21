-- ═════════════════════════════════════════════════════════════════════════════
-- TRILHO D — CORREÇÃO DEFINITIVA DE CHAT (MENSAGENS) E CONEXÕES MÚTUAS
-- Execute este script completo no SQL Editor do Supabase.
-- Seguro para re-execução (idempotente).
--
-- Corrige:
--   1. Cria/repara `internal_verify_pin` (que faltava nos scripts anteriores)
--      com suporte a `seller_secrets` (salt+sha256) e legado `sellers.pin_hash`
--   2. Atualiza `internal_is_conversation_member` para reconhecer conversas
--      iniciadas pelo Mercado via telefone (`ph_<9 dígitos>` ou `peer_phone`)
--   3. Cria `resolve_chat_peer` para identificar destinatários com RLS ativo
--   4. Torna `upsert_conversation` e `send_message` resilientes (auto-cria
--      conversa `chat_v2_*` se necessário e elimina falha de "Conversa não encontrada")
--   5. Adiciona RPC `delete_message` em falta e reforça `get_my_conversations` / `get_messages`
--   6. Limpa conexões duplicadas mútuas (`creq__A__B` + `creq__B__A`) e cria
--      RPC atómica `request_or_accept_connection_rpc`
--   7. Garante Broadcast Realtime em `messages`, `app_notifications` e `user_connections`
-- ═════════════════════════════════════════════════════════════════════════════

-- ─── 1. Garantir colunas e índices essenciais ────────────────────────────────
ALTER TABLE public.conversations ADD COLUMN IF NOT EXISTS context_type TEXT NOT NULL DEFAULT 'PERSONAL';
ALTER TABLE public.conversations ADD COLUMN IF NOT EXISTS context_title TEXT NOT NULL DEFAULT '';
ALTER TABLE public.conversations ADD COLUMN IF NOT EXISTS peer_id TEXT NOT NULL DEFAULT '';
ALTER TABLE public.conversations ADD COLUMN IF NOT EXISTS peer_name TEXT NOT NULL DEFAULT 'Contacto Konexão';
ALTER TABLE public.conversations ADD COLUMN IF NOT EXISTS peer_phone TEXT NOT NULL DEFAULT '';
ALTER TABLE public.conversations ADD COLUMN IF NOT EXISTS peer_avatar TEXT NOT NULL DEFAULT '';
ALTER TABLE public.conversations ADD COLUMN IF NOT EXISTS peer_account_type TEXT NOT NULL DEFAULT 'PERSON';
ALTER TABLE public.conversations ADD COLUMN IF NOT EXISTS peer_badge TEXT NOT NULL DEFAULT '';
ALTER TABLE public.conversations ADD COLUMN IF NOT EXISTS initiator_id TEXT NOT NULL DEFAULT '';
ALTER TABLE public.conversations ADD COLUMN IF NOT EXISTS initiator_name TEXT NOT NULL DEFAULT '';
ALTER TABLE public.conversations ADD COLUMN IF NOT EXISTS initiator_phone TEXT NOT NULL DEFAULT '';
ALTER TABLE public.conversations ADD COLUMN IF NOT EXISTS initiator_account_type TEXT NOT NULL DEFAULT 'PERSON';
ALTER TABLE public.conversations ADD COLUMN IF NOT EXISTS initiator_badge TEXT NOT NULL DEFAULT '';
ALTER TABLE public.conversations ADD COLUMN IF NOT EXISTS last_message_text TEXT NOT NULL DEFAULT '';
ALTER TABLE public.conversations ADD COLUMN IF NOT EXISTS last_message_at BIGINT NOT NULL DEFAULT 0;
ALTER TABLE public.conversations ADD COLUMN IF NOT EXISTS last_sender_id TEXT NOT NULL DEFAULT '';

ALTER TABLE public.messages ADD COLUMN IF NOT EXISTS reply_to_text TEXT NOT NULL DEFAULT '';
ALTER TABLE public.messages ADD COLUMN IF NOT EXISTS reply_to_sender TEXT NOT NULL DEFAULT '';
ALTER TABLE public.messages ADD COLUMN IF NOT EXISTS is_edited BOOLEAN NOT NULL DEFAULT false;
ALTER TABLE public.messages ADD COLUMN IF NOT EXISTS delivery_status TEXT NOT NULL DEFAULT 'SENT';

CREATE INDEX IF NOT EXISTS idx_conversations_last_msg ON public.conversations(last_message_at DESC);
CREATE INDEX IF NOT EXISTS idx_conversations_peer_id ON public.conversations(peer_id);
CREATE INDEX IF NOT EXISTS idx_conversations_initiator_id ON public.conversations(initiator_id);
CREATE INDEX IF NOT EXISTS idx_messages_conv ON public.messages(conversation_id, created_at ASC);

-- ─── 2. Helper interno de verificação de PIN (nunca exposto a anon) ──────────
CREATE OR REPLACE FUNCTION public.internal_verify_pin(
  p_device_id TEXT,
  p_pin_hash TEXT
) RETURNS jsonb
LANGUAGE plpgsql
SECURITY DEFINER
SET search_path = public
AS $$
DECLARE
  v_dev TEXT := trim(coalesce(p_device_id, ''));
  v_pin TEXT := lower(trim(coalesce(p_pin_hash, '')));
  v_seller public.sellers%rowtype;
  v_secret public.seller_secrets%rowtype;
  v_computed TEXT;
  v_now BIGINT := (extract(epoch from now()) * 1000)::bigint;
BEGIN
  IF v_dev = '' THEN
    RETURN jsonb_build_object('ok', false, 'error', 'Identificador da conta em falta.');
  END IF;

  SELECT * INTO v_seller FROM public.sellers WHERE device_id = v_dev;
  IF NOT FOUND THEN
    RETURN jsonb_build_object('ok', false, 'error', 'Conta não encontrada no servidor.');
  END IF;

  IF length(v_pin) <> 64 THEN
    RETURN jsonb_build_object('ok', false, 'error', 'PIN de segurança inválido.');
  END IF;

  SELECT * INTO v_secret FROM public.seller_secrets WHERE device_id = v_dev;
  IF FOUND THEN
    IF coalesce(v_secret.locked_until, 0) > v_now THEN
      RETURN jsonb_build_object('ok', false, 'error', 'Conta temporariamente bloqueada por tentativas incorretas.');
    END IF;
    v_computed := encode(sha256(convert_to(v_secret.pin_salt || ':' || v_pin, 'UTF8')), 'hex');
    IF v_computed = v_secret.pin_hash THEN
      RETURN jsonb_build_object('ok', true);
    END IF;
    -- Fallback de transição caso sellers.pin_hash tenha sido atualizado mais recentemente
    IF coalesce(v_seller.pin_hash, '') <> '' AND lower(v_seller.pin_hash) = v_pin THEN
      RETURN jsonb_build_object('ok', true);
    END IF;
    RETURN jsonb_build_object('ok', false, 'error', 'PIN de segurança incorreto.');
  END IF;

  -- Conta antiga sem registo em seller_secrets: valida contra sellers.pin_hash
  IF coalesce(v_seller.pin_hash, '') <> '' AND lower(v_seller.pin_hash) = v_pin THEN
    RETURN jsonb_build_object('ok', true);
  END IF;

  RETURN jsonb_build_object('ok', false, 'error', 'PIN de segurança não configurado para esta conta.');
END;
$$;

REVOKE EXECUTE ON FUNCTION public.internal_verify_pin(TEXT, TEXT) FROM PUBLIC, anon, authenticated;

-- ─── 3. Helper de pertença à conversa (ID, peer_id, initiator_id OU telefone) ─
CREATE OR REPLACE FUNCTION public.internal_is_conversation_member(
  p_conv_id TEXT,
  p_peer_id TEXT,
  p_initiator_id TEXT,
  p_device_id TEXT
) RETURNS boolean
LANGUAGE plpgsql
STABLE
SECURITY DEFINER
SET search_path = public
AS $$
DECLARE
  v_clean_dev TEXT := trim(coalesce(p_device_id, ''));
  v_safe_key TEXT := left(regexp_replace(lower(v_clean_dev), '[^a-z0-9_]', '', 'g'), 24);
  v_conv_lower TEXT := lower(coalesce(p_conv_id, ''));
  v_phone9 TEXT := '';
BEGIN
  IF v_clean_dev = '' THEN
    RETURN false;
  END IF;

  IF coalesce(p_peer_id, '') = v_clean_dev OR coalesce(p_initiator_id, '') = v_clean_dev THEN
    RETURN true;
  END IF;

  IF length(v_safe_key) >= 6 AND v_conv_lower LIKE '%' || v_safe_key || '%' THEN
    RETURN true;
  END IF;

  -- Resolver também por últimos 9 dígitos do telemóvel (ex: chat iniciado pelo Mercado: ph_925021254)
  SELECT right(regexp_replace(coalesce(s.contact, ''), '[^0-9]', '', 'g'), 9)
    INTO v_phone9
    FROM public.sellers s
   WHERE s.device_id = v_clean_dev
   LIMIT 1;

  IF length(coalesce(v_phone9, '')) = 9 THEN
    IF v_conv_lower LIKE '%ph_' || v_phone9 || '%' THEN
      RETURN true;
    END IF;
    IF EXISTS (
      SELECT 1 FROM public.conversations c
       WHERE c.id = p_conv_id
         AND (
           right(regexp_replace(coalesce(c.peer_phone, ''), '[^0-9]', '', 'g'), 9) = v_phone9
           OR right(regexp_replace(coalesce(c.initiator_phone, ''), '[^0-9]', '', 'g'), 9) = v_phone9
         )
    ) THEN
      RETURN true;
    END IF;
  END IF;

  RETURN false;
END;
$$;

REVOKE EXECUTE ON FUNCTION public.internal_is_conversation_member(TEXT, TEXT, TEXT, TEXT) FROM PUBLIC, anon, authenticated;

-- ─── 4. RPC pública segura para resolver destinatário em Chat / Conexões ────
CREATE OR REPLACE FUNCTION public.resolve_chat_peer(
  p_device_id TEXT DEFAULT '',
  p_phone TEXT DEFAULT '',
  p_name TEXT DEFAULT ''
) RETURNS jsonb
LANGUAGE plpgsql
SECURITY DEFINER
SET search_path = public
AS $$
DECLARE
  v_dev TEXT := trim(coalesce(p_device_id, ''));
  v_phone9 TEXT := right(regexp_replace(coalesce(p_phone, ''), '[^0-9]', '', 'g'), 9);
  v_name TEXT := trim(coalesce(p_name, ''));
  v_seller public.sellers%rowtype;
  v_expose_contact BOOLEAN := false;
BEGIN
  IF v_dev <> '' THEN
    SELECT * INTO v_seller
      FROM public.sellers
     WHERE device_id = v_dev
     LIMIT 1;
  END IF;

  IF NOT FOUND AND length(v_phone9) = 9 THEN
    SELECT * INTO v_seller
      FROM public.sellers
     WHERE right(regexp_replace(coalesce(contact, ''), '[^0-9]', '', 'g'), 9) = v_phone9
     ORDER BY updated_at DESC
     LIMIT 1;
  END IF;

  IF NOT FOUND AND length(v_name) >= 3 THEN
    SELECT * INTO v_seller
      FROM public.sellers
     WHERE lower(trim(name)) = lower(v_name)
     ORDER BY updated_at DESC
     LIMIT 1;
  END IF;

  IF NOT FOUND THEN
    RETURN jsonb_build_object('ok', false);
  END IF;

  -- Mantém privacidade: só devolve o número se for loja/empresa ou se quem pesquisou já forneceu o mesmo número
  v_expose_contact :=
    upper(coalesce(v_seller.account_type, 'PERSON')) IN ('STORE', 'COMPANY')
    OR upper(coalesce(v_seller.seller_tier, 'BASIC')) IN ('STORE', 'COMPANY')
    OR (
      length(v_phone9) = 9
      AND right(regexp_replace(coalesce(v_seller.contact, ''), '[^0-9]', '', 'g'), 9) = v_phone9
    );

  RETURN jsonb_build_object(
    'ok', true,
    'seller', jsonb_build_object(
      'device_id', v_seller.device_id,
      'account_number', coalesce(v_seller.account_number, ''),
      'seller_tier', coalesce(v_seller.seller_tier, 'BASIC'),
      'account_type', coalesce(v_seller.account_type, 'PERSON'),
      'name', coalesce(v_seller.name, ''),
      'bio', coalesce(v_seller.bio, ''),
      'contact', CASE WHEN v_expose_contact THEN coalesce(v_seller.contact, '') ELSE '' END,
      'origin_province', coalesce(v_seller.origin_province, 'Luanda'),
      'origin_municipality', coalesce(v_seller.origin_municipality, 'Luanda'),
      'target_province', coalesce(v_seller.target_province, 'Luanda'),
      'target_municipality', coalesce(v_seller.target_municipality, 'Luanda'),
      'avatar_path', coalesce(v_seller.avatar_path, ''),
      'bi_status', coalesce(v_seller.bi_status, 'NONE'),
      'connections_count', coalesce(v_seller.connections_count, 0),
      'updated_at', coalesce(v_seller.updated_at, 0)
    )
  );
END;
$$;

GRANT EXECUTE ON FUNCTION public.resolve_chat_peer(TEXT, TEXT, TEXT) TO anon, authenticated;

-- ─── 5. RPCs de Chat corrigidas e resilientes ────────────────────────────────
CREATE OR REPLACE FUNCTION public.get_my_conversations(
  p_device_id TEXT,
  p_pin_hash TEXT
) RETURNS jsonb
LANGUAGE plpgsql
SECURITY DEFINER
SET search_path = public
AS $$
DECLARE
  v_verify jsonb;
  v_convs jsonb;
BEGIN
  v_verify := public.internal_verify_pin(p_device_id, p_pin_hash);
  IF NOT (v_verify->>'ok')::boolean THEN RETURN v_verify; END IF;

  SELECT jsonb_agg(c) INTO v_convs FROM (
    SELECT * FROM public.conversations
     WHERE public.internal_is_conversation_member(id, peer_id, initiator_id, p_device_id)
     ORDER BY last_message_at DESC
     LIMIT 120
  ) c;

  RETURN jsonb_build_object('ok', true, 'conversations', COALESCE(v_convs, '[]'::jsonb));
END;
$$;

CREATE OR REPLACE FUNCTION public.get_messages(
  p_device_id TEXT,
  p_pin_hash TEXT,
  p_conversation_id TEXT
) RETURNS jsonb
LANGUAGE plpgsql
SECURITY DEFINER
SET search_path = public
AS $$
DECLARE
  v_verify jsonb;
  v_msgs jsonb;
BEGIN
  v_verify := public.internal_verify_pin(p_device_id, p_pin_hash);
  IF NOT (v_verify->>'ok')::boolean THEN RETURN v_verify; END IF;

  IF NOT EXISTS (
    SELECT 1 FROM public.conversations
     WHERE id = p_conversation_id
       AND public.internal_is_conversation_member(id, peer_id, initiator_id, p_device_id)
  ) THEN
    RETURN jsonb_build_object('ok', false, 'error', 'Conversa não encontrada.');
  END IF;

  SELECT jsonb_agg(m) INTO v_msgs FROM (
    SELECT * FROM public.messages
     WHERE conversation_id = p_conversation_id
     ORDER BY created_at ASC
     LIMIT 250
  ) m;

  RETURN jsonb_build_object('ok', true, 'messages', COALESCE(v_msgs, '[]'::jsonb));
END;
$$;

CREATE OR REPLACE FUNCTION public.upsert_conversation(
  p_device_id TEXT, p_pin_hash TEXT, p_id TEXT,
  p_context_type TEXT DEFAULT 'PERSONAL', p_context_title TEXT DEFAULT '',
  p_peer_id TEXT DEFAULT '', p_peer_name TEXT DEFAULT '',
  p_peer_phone TEXT DEFAULT '', p_peer_avatar TEXT DEFAULT '',
  p_peer_account_type TEXT DEFAULT 'PERSON', p_peer_badge TEXT DEFAULT '',
  p_initiator_id TEXT DEFAULT '', p_initiator_name TEXT DEFAULT '',
  p_initiator_phone TEXT DEFAULT '', p_initiator_account_type TEXT DEFAULT 'PERSON',
  p_initiator_badge TEXT DEFAULT '', p_last_message_text TEXT DEFAULT '',
  p_last_message_at BIGINT DEFAULT 0, p_last_sender_id TEXT DEFAULT ''
) RETURNS jsonb
LANGUAGE plpgsql
SECURITY DEFINER
SET search_path = public
AS $$
DECLARE
  v_verify jsonb;
  v_now_ms BIGINT := (extract(epoch from now()) * 1000)::bigint;
  v_peer_id TEXT := trim(coalesce(p_peer_id, ''));
  v_init_id TEXT := COALESCE(NULLIF(trim(coalesce(p_initiator_id, '')), ''), trim(coalesce(p_device_id, '')));
  v_peer_phone9 TEXT := right(regexp_replace(coalesce(p_peer_phone, ''), '[^0-9]', '', 'g'), 9);
BEGIN
  v_verify := public.internal_verify_pin(p_device_id, p_pin_hash);
  IF NOT (v_verify->>'ok')::boolean THEN RETURN v_verify; END IF;

  -- Se o peer_id veio vazio (ex: conversa aberta pelo Mercado via telefone), resolve no servidor
  IF v_peer_id = '' AND length(v_peer_phone9) = 9 THEN
    SELECT s.device_id INTO v_peer_id
      FROM public.sellers s
     WHERE right(regexp_replace(coalesce(s.contact, ''), '[^0-9]', '', 'g'), 9) = v_peer_phone9
       AND s.device_id <> trim(coalesce(p_device_id, ''))
     ORDER BY s.updated_at DESC
     LIMIT 1;
    v_peer_id := coalesce(v_peer_id, '');
  END IF;

  IF NOT public.internal_is_conversation_member(p_id, v_peer_id, v_init_id, p_device_id) THEN
    RETURN jsonb_build_object('ok', false, 'error', 'Sem permissão para criar ou alterar esta conversa.');
  END IF;

  INSERT INTO public.conversations (
    id, context_type, context_title, peer_id, peer_name, peer_phone, peer_avatar,
    peer_account_type, peer_badge, initiator_id, initiator_name, initiator_phone,
    initiator_account_type, initiator_badge, last_message_text, last_message_at, last_sender_id
  )
  VALUES (
    p_id, COALESCE(NULLIF(p_context_type, ''), 'PERSONAL'), COALESCE(p_context_title, ''),
    v_peer_id, COALESCE(p_peer_name, ''), COALESCE(p_peer_phone, ''), COALESCE(p_peer_avatar, ''),
    COALESCE(NULLIF(p_peer_account_type, ''), 'PERSON'), COALESCE(p_peer_badge, ''),
    v_init_id, COALESCE(p_initiator_name, ''), COALESCE(p_initiator_phone, ''),
    COALESCE(NULLIF(p_initiator_account_type, ''), 'PERSON'), COALESCE(p_initiator_badge, ''),
    COALESCE(p_last_message_text, ''),
    CASE WHEN COALESCE(p_last_message_at, 0) > 0 THEN p_last_message_at ELSE v_now_ms END,
    COALESCE(p_last_sender_id, '')
  )
  ON CONFLICT (id) DO UPDATE SET
    context_type = EXCLUDED.context_type,
    context_title = CASE WHEN EXCLUDED.context_title <> '' THEN EXCLUDED.context_title ELSE public.conversations.context_title END,
    peer_id = CASE WHEN EXCLUDED.peer_id <> '' THEN EXCLUDED.peer_id ELSE public.conversations.peer_id END,
    peer_name = CASE WHEN EXCLUDED.peer_name <> '' AND EXCLUDED.peer_name <> 'Contacto Konexão' THEN EXCLUDED.peer_name ELSE public.conversations.peer_name END,
    peer_phone = CASE WHEN EXCLUDED.peer_phone <> '' THEN EXCLUDED.peer_phone ELSE public.conversations.peer_phone END,
    peer_avatar = CASE WHEN EXCLUDED.peer_avatar <> '' THEN EXCLUDED.peer_avatar ELSE public.conversations.peer_avatar END,
    peer_account_type = EXCLUDED.peer_account_type,
    peer_badge = CASE WHEN EXCLUDED.peer_badge <> '' THEN EXCLUDED.peer_badge ELSE public.conversations.peer_badge END,
    initiator_id = CASE WHEN EXCLUDED.initiator_id <> '' THEN EXCLUDED.initiator_id ELSE public.conversations.initiator_id END,
    initiator_name = CASE WHEN EXCLUDED.initiator_name <> '' THEN EXCLUDED.initiator_name ELSE public.conversations.initiator_name END,
    initiator_phone = CASE WHEN EXCLUDED.initiator_phone <> '' THEN EXCLUDED.initiator_phone ELSE public.conversations.initiator_phone END,
    initiator_account_type = EXCLUDED.initiator_account_type,
    initiator_badge = CASE WHEN EXCLUDED.initiator_badge <> '' THEN EXCLUDED.initiator_badge ELSE public.conversations.initiator_badge END,
    last_message_text = CASE WHEN EXCLUDED.last_message_text <> '' THEN EXCLUDED.last_message_text ELSE public.conversations.last_message_text END,
    last_message_at = GREATEST(public.conversations.last_message_at, EXCLUDED.last_message_at),
    last_sender_id = CASE WHEN EXCLUDED.last_sender_id <> '' THEN EXCLUDED.last_sender_id ELSE public.conversations.last_sender_id END
  WHERE public.internal_is_conversation_member(
    public.conversations.id, public.conversations.peer_id, public.conversations.initiator_id, p_device_id
  );

  RETURN jsonb_build_object('ok', true, 'peer_id', v_peer_id);
END;
$$;

CREATE OR REPLACE FUNCTION public.send_message(
  p_device_id TEXT,
  p_pin_hash TEXT,
  p_conversation_id TEXT,
  p_message_id TEXT,
  p_sender_name TEXT,
  p_text TEXT,
  p_reply_to_text TEXT DEFAULT '',
  p_reply_to_sender TEXT DEFAULT ''
) RETURNS jsonb
LANGUAGE plpgsql
SECURITY DEFINER
SET search_path = public
AS $$
DECLARE
  v_verify jsonb;
  v_now_ms BIGINT := (extract(epoch from now()) * 1000)::bigint;
  v_dev TEXT := trim(coalesce(p_device_id, ''));
  v_conv_id TEXT := trim(coalesce(p_conversation_id, ''));
  v_existing_sender TEXT;
BEGIN
  v_verify := public.internal_verify_pin(v_dev, p_pin_hash);
  IF NOT (v_verify->>'ok')::boolean THEN RETURN v_verify; END IF;

  IF v_conv_id = '' OR trim(coalesce(p_message_id, '')) = '' THEN
    RETURN jsonb_build_object('ok', false, 'error', 'Identificador de conversa ou mensagem em falta.');
  END IF;

  IF NOT EXISTS (SELECT 1 FROM public.conversations WHERE id = v_conv_id) THEN
    -- Se a conversa ainda não existir no servidor mas o id pertence ao remetente, cria-a automaticamente
    IF public.internal_is_conversation_member(v_conv_id, '', v_dev, v_dev) THEN
      INSERT INTO public.conversations (
        id, context_type, peer_name, initiator_id, initiator_name,
        last_message_text, last_message_at, last_sender_id
      )
      VALUES (
        v_conv_id, 'PERSONAL', 'Contacto Konexão', v_dev, coalesce(p_sender_name, ''),
        coalesce(p_text, ''), v_now_ms, v_dev
      )
      ON CONFLICT (id) DO NOTHING;
    ELSE
      RETURN jsonb_build_object('ok', false, 'error', 'Conversa não encontrada.');
    END IF;
  ELSIF NOT EXISTS (
    SELECT 1 FROM public.conversations
     WHERE id = v_conv_id
       AND public.internal_is_conversation_member(id, peer_id, initiator_id, v_dev)
  ) THEN
    RETURN jsonb_build_object('ok', false, 'error', 'Sem permissão para enviar nesta conversa.');
  END IF;

  SELECT sender_id INTO v_existing_sender
    FROM public.messages
   WHERE id = p_message_id
   LIMIT 1;

  IF FOUND AND coalesce(v_existing_sender, '') <> v_dev THEN
    RETURN jsonb_build_object('ok', false, 'error', 'Sem permissão para editar esta mensagem.');
  END IF;

  INSERT INTO public.messages (
    id, conversation_id, sender_id, sender_name, text,
    reply_to_text, reply_to_sender, is_edited, delivery_status, created_at
  )
  VALUES (
    p_message_id, v_conv_id, v_dev, coalesce(p_sender_name, 'Eu'), coalesce(p_text, ''),
    coalesce(p_reply_to_text, ''), coalesce(p_reply_to_sender, ''), false, 'SENT', v_now_ms
  )
  ON CONFLICT (id) DO UPDATE SET
    text = EXCLUDED.text,
    reply_to_text = EXCLUDED.reply_to_text,
    reply_to_sender = EXCLUDED.reply_to_sender,
    is_edited = true;

  UPDATE public.conversations
     SET last_message_text = left(coalesce(p_text, ''), 200),
         last_message_at = GREATEST(last_message_at, v_now_ms),
         last_sender_id = v_dev
   WHERE id = v_conv_id;

  RETURN jsonb_build_object('ok', true);
END;
$$;

CREATE OR REPLACE FUNCTION public.delete_message(
  p_device_id TEXT,
  p_pin_hash TEXT,
  p_message_id TEXT
) RETURNS jsonb
LANGUAGE plpgsql
SECURITY DEFINER
SET search_path = public
AS $$
DECLARE
  v_verify jsonb;
  v_dev TEXT := trim(coalesce(p_device_id, ''));
  v_sender TEXT;
BEGIN
  v_verify := public.internal_verify_pin(v_dev, p_pin_hash);
  IF NOT (v_verify->>'ok')::boolean THEN RETURN v_verify; END IF;

  SELECT sender_id INTO v_sender FROM public.messages WHERE id = p_message_id LIMIT 1;
  IF NOT FOUND THEN
    RETURN jsonb_build_object('ok', true);
  END IF;

  IF coalesce(v_sender, '') <> v_dev THEN
    RETURN jsonb_build_object('ok', false, 'error', 'Só pode apagar as suas próprias mensagens.');
  END IF;

  DELETE FROM public.messages WHERE id = p_message_id;
  RETURN jsonb_build_object('ok', true);
END;
$$;

CREATE OR REPLACE FUNCTION public.delete_conversation(
  p_device_id TEXT,
  p_pin_hash TEXT,
  p_conversation_id TEXT
) RETURNS jsonb
LANGUAGE plpgsql
SECURITY DEFINER
SET search_path = public
AS $$
DECLARE v_verify jsonb;
BEGIN
  v_verify := public.internal_verify_pin(p_device_id, p_pin_hash);
  IF NOT (v_verify->>'ok')::boolean THEN RETURN v_verify; END IF;

  IF NOT EXISTS (
    SELECT 1 FROM public.conversations
     WHERE id = p_conversation_id
       AND public.internal_is_conversation_member(id, peer_id, initiator_id, p_device_id)
  ) THEN
    RETURN jsonb_build_object('ok', false, 'error', 'Conversa não encontrada.');
  END IF;

  DELETE FROM public.messages WHERE conversation_id = p_conversation_id;
  DELETE FROM public.conversations WHERE id = p_conversation_id;
  RETURN jsonb_build_object('ok', true);
END;
$$;

CREATE OR REPLACE FUNCTION public.update_messages_delivery_status(
  p_device_id TEXT,
  p_pin_hash TEXT,
  p_conversation_id TEXT,
  p_sender_id TEXT,
  p_up_to_created_at BIGINT,
  p_new_status TEXT
) RETURNS jsonb
LANGUAGE plpgsql
SECURITY DEFINER
SET search_path = public
AS $$
DECLARE
  v_verify jsonb;
  v_status TEXT := upper(trim(coalesce(p_new_status, '')));
BEGIN
  v_verify := public.internal_verify_pin(p_device_id, p_pin_hash);
  IF NOT (v_verify->>'ok')::boolean THEN RETURN v_verify; END IF;

  IF v_status NOT IN ('SENT', 'DELIVERED', 'READ') THEN
    RETURN jsonb_build_object('ok', false, 'error', 'Estado inválido.');
  END IF;

  IF NOT EXISTS (
    SELECT 1 FROM public.conversations
     WHERE id = p_conversation_id
       AND public.internal_is_conversation_member(id, peer_id, initiator_id, p_device_id)
  ) THEN
    RETURN jsonb_build_object('ok', false, 'error', 'Conversa não encontrada.');
  END IF;

  UPDATE public.messages
     SET delivery_status = v_status
   WHERE conversation_id = p_conversation_id
     AND sender_id = p_sender_id
     AND created_at <= p_up_to_created_at
     AND (v_status <> 'DELIVERED' OR delivery_status <> 'READ');

  RETURN jsonb_build_object('ok', true);
END;
$$;

GRANT EXECUTE ON FUNCTION public.get_my_conversations(TEXT, TEXT) TO anon, authenticated;
GRANT EXECUTE ON FUNCTION public.get_messages(TEXT, TEXT, TEXT) TO anon, authenticated;
GRANT EXECUTE ON FUNCTION public.send_message(TEXT, TEXT, TEXT, TEXT, TEXT, TEXT, TEXT, TEXT) TO anon, authenticated;
GRANT EXECUTE ON FUNCTION public.upsert_conversation(TEXT, TEXT, TEXT, TEXT, TEXT, TEXT, TEXT, TEXT, TEXT, TEXT, TEXT, TEXT, TEXT, TEXT, TEXT, TEXT, TEXT, BIGINT, TEXT) TO anon, authenticated;
GRANT EXECUTE ON FUNCTION public.delete_message(TEXT, TEXT, TEXT) TO anon, authenticated;
GRANT EXECUTE ON FUNCTION public.delete_conversation(TEXT, TEXT, TEXT) TO anon, authenticated;
GRANT EXECUTE ON FUNCTION public.update_messages_delivery_status(TEXT, TEXT, TEXT, TEXT, BIGINT, TEXT) TO anon, authenticated;

-- ─── 6. Broadcast Realtime (entrega instantânea + fallback por telefone) ────
DO $$
DECLARE
  v_table TEXT;
BEGIN
  FOREACH v_table IN ARRAY ARRAY['messages', 'app_notifications', 'user_connections']
  LOOP
    IF NOT EXISTS (
      SELECT 1 FROM pg_publication_tables
       WHERE pubname = 'supabase_realtime' AND schemaname = 'public' AND tablename = v_table
    ) THEN
      EXECUTE format('ALTER PUBLICATION supabase_realtime ADD TABLE public.%I', v_table);
    END IF;
  END LOOP;
END
$$;

CREATE OR REPLACE FUNCTION public.broadcast_new_message()
RETURNS trigger
LANGUAGE plpgsql
SECURITY DEFINER
SET search_path = public, realtime
AS $$
DECLARE
  v_conv_id TEXT := trim(coalesce(NEW.conversation_id, ''));
  v_sender_id TEXT := trim(coalesce(NEW.sender_id, ''));
  v_peer_id TEXT := '';
  v_peer_phone TEXT := '';
  v_initiator_id TEXT := '';
  v_phone9 TEXT := '';
BEGIN
  IF v_conv_id = '' THEN RETURN NEW; END IF;

  PERFORM realtime.broadcast_changes(
    'conversation:' || v_conv_id,
    TG_OP, TG_OP, TG_TABLE_NAME, TG_TABLE_SCHEMA, NEW, OLD
  );

  SELECT coalesce(peer_id, ''), coalesce(peer_phone, ''), coalesce(initiator_id, '')
    INTO v_peer_id, v_peer_phone, v_initiator_id
    FROM public.conversations
   WHERE id = v_conv_id
   LIMIT 1;

  -- Se peer_id estiver vazio mas peer_phone existir, tenta resolver destinatário
  IF trim(v_peer_id) = '' THEN
    v_phone9 := right(regexp_replace(v_peer_phone, '[^0-9]', '', 'g'), 9);
    IF length(v_phone9) = 9 THEN
      SELECT device_id INTO v_peer_id
        FROM public.sellers
       WHERE right(regexp_replace(coalesce(contact, ''), '[^0-9]', '', 'g'), 9) = v_phone9
         AND device_id <> v_sender_id
       ORDER BY updated_at DESC
       LIMIT 1;
      v_peer_id := coalesce(v_peer_id, '');
    END IF;
  END IF;

  IF trim(v_peer_id) <> '' AND trim(v_peer_id) <> v_sender_id THEN
    PERFORM realtime.broadcast_changes(
      'user_chat:' || trim(v_peer_id),
      TG_OP, TG_OP, TG_TABLE_NAME, TG_TABLE_SCHEMA, NEW, OLD
    );
  END IF;

  IF trim(v_initiator_id) <> ''
     AND trim(v_initiator_id) <> v_sender_id
     AND trim(v_initiator_id) <> trim(v_peer_id) THEN
    PERFORM realtime.broadcast_changes(
      'user_chat:' || trim(v_initiator_id),
      TG_OP, TG_OP, TG_TABLE_NAME, TG_TABLE_SCHEMA, NEW, OLD
    );
  END IF;

  RETURN NEW;
END;
$$;

REVOKE EXECUTE ON FUNCTION public.broadcast_new_message() FROM PUBLIC, anon, authenticated;

DROP TRIGGER IF EXISTS trg_broadcast_new_message ON public.messages;
CREATE TRIGGER trg_broadcast_new_message
  AFTER INSERT OR UPDATE ON public.messages
  FOR EACH ROW
  EXECUTE FUNCTION public.broadcast_new_message();

-- ─── 7. Conexões: impedir duplicados mútuos + RPC atómica ───────────────────
CREATE OR REPLACE FUNCTION public.request_or_accept_connection_rpc(
  p_my_id TEXT,
  p_peer_id TEXT,
  p_my_name TEXT DEFAULT '',
  p_my_phone TEXT DEFAULT '',
  p_my_location TEXT DEFAULT 'Angola',
  p_my_badge TEXT DEFAULT '',
  p_created_at BIGINT DEFAULT 0
) RETURNS jsonb
LANGUAGE plpgsql
SECURITY DEFINER
SET search_path = public
AS $$
DECLARE
  v_my_id TEXT := trim(coalesce(p_my_id, ''));
  v_peer_id TEXT := trim(coalesce(p_peer_id, ''));
  v_now BIGINT := CASE WHEN coalesce(p_created_at, 0) > 0 THEN p_created_at ELSE (extract(epoch from now()) * 1000)::bigint END;
  v_direct_id TEXT;
  v_reverse_id TEXT;
  v_rev public.user_connections%rowtype;
  v_dir public.user_connections%rowtype;
BEGIN
  IF v_my_id = '' OR v_peer_id = '' OR v_my_id = v_peer_id THEN
    RETURN jsonb_build_object('ok', false, 'error', 'Identificadores de conexão inválidos.');
  END IF;

  v_direct_id := 'creq__' || v_my_id || '__' || v_peer_id;
  v_reverse_id := 'creq__' || v_peer_id || '__' || v_my_id;

  -- Se o outro utilizador já nos enviou pedido (creq__peer__me), aceita diretamente sem criar duplicado!
  SELECT * INTO v_rev FROM public.user_connections WHERE id = v_reverse_id FOR UPDATE;
  IF FOUND THEN
    IF v_rev.status = 'BLOCKED' THEN
      RETURN jsonb_build_object('ok', false, 'error', 'Não é possível conectar com este contacto.');
    END IF;
    IF v_rev.status <> 'ACCEPTED' THEN
      UPDATE public.user_connections SET status = 'ACCEPTED' WHERE id = v_reverse_id;
    END IF;
    -- Limpa eventual duplicado direto antigo se existir
    DELETE FROM public.user_connections WHERE id = v_direct_id;
    RETURN jsonb_build_object('ok', true, 'action', 'ACCEPTED', 'id', v_reverse_id, 'status', 'ACCEPTED');
  END IF;

  SELECT * INTO v_dir FROM public.user_connections WHERE id = v_direct_id FOR UPDATE;
  IF FOUND THEN
    RETURN jsonb_build_object('ok', true, 'action', 'ALREADY_EXISTS', 'id', v_direct_id, 'status', v_dir.status);
  END IF;

  INSERT INTO public.user_connections(id, peer_name, peer_phone, peer_location, peer_badge, status, created_at)
  VALUES (
    v_direct_id,
    coalesce(nullif(trim(p_my_name), ''), 'Utilizador Konexão'),
    coalesce(trim(p_my_phone), ''),
    coalesce(nullif(trim(p_my_location), ''), 'Angola'),
    coalesce(trim(p_my_badge), ''),
    'PENDING_INCOMING',
    v_now
  )
  ON CONFLICT (id) DO NOTHING;

  RETURN jsonb_build_object('ok', true, 'action', 'CREATED', 'id', v_direct_id, 'status', 'PENDING_INCOMING');
END;
$$;

GRANT EXECUTE ON FUNCTION public.request_or_accept_connection_rpc(TEXT, TEXT, TEXT, TEXT, TEXT, TEXT, BIGINT) TO anon, authenticated;

-- Limpar pares duplicados mútuos já existentes em user_connections (creq__A__B + creq__B__A)
DO $$
DECLARE
  r RECORD;
  v_rev_id TEXT;
  v_rev_status TEXT;
BEGIN
  FOR r IN
    SELECT id, status,
           split_part(id, '__', 2) AS id_a,
           split_part(id, '__', 3) AS id_b
      FROM public.user_connections
     WHERE id LIKE 'creq__%__%'
       AND split_part(id, '__', 2) < split_part(id, '__', 3)
  LOOP
    v_rev_id := 'creq__' || r.id_b || '__' || r.id_a;
    SELECT status INTO v_rev_status FROM public.user_connections WHERE id = v_rev_id;
    IF FOUND THEN
      IF r.status = 'ACCEPTED' OR v_rev_status = 'ACCEPTED'
         OR (r.status = 'PENDING_INCOMING' AND v_rev_status = 'PENDING_INCOMING') THEN
        UPDATE public.user_connections SET status = 'ACCEPTED' WHERE id = r.id;
      END IF;
      DELETE FROM public.user_connections WHERE id = v_rev_id;
    END IF;
  END LOOP;
END
$$;

NOTIFY pgrst, 'reload schema';
