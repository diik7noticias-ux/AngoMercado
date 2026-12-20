-- ═══════════════════════════════════════════════════════════
-- TRILHO B — FASE 1 (COMPLEMENTO & CORREÇÕES)
-- Execute APÓS o script principal do Trilho B — Fase 1.
-- Corrige:
--   1. Revoga acesso público direto ao helper internal_verify_pin
--   2. Corrige match de conversations.id (chat_v2_id_<24 chars>)
--   3. Impede overwrite de mensagens de outro utilizador em send_message
--   4. Adiciona RPCs em falta para escrita/atualização após fecho de RLS
-- ═══════════════════════════════════════════════════════════

-- ─── 1. Helper interno: nunca expor diretamente a anon/authenticated ───
REVOKE EXECUTE ON FUNCTION public.internal_verify_pin(TEXT, TEXT) FROM PUBLIC, anon, authenticated;

-- ─── 2. Helper: verifica se device_id pertence à conversa ───
CREATE OR REPLACE FUNCTION public.internal_is_conversation_member(
  p_conv_id TEXT,
  p_peer_id TEXT,
  p_initiator_id TEXT,
  p_device_id TEXT
) RETURNS boolean
LANGUAGE plpgsql IMMUTABLE
AS $$
DECLARE
  v_clean_dev TEXT := trim(coalesce(p_device_id, ''));
  v_safe_key TEXT := left(regexp_replace(lower(v_clean_dev), '[^a-z0-9_]', '', 'g'), 24);
BEGIN
  IF v_clean_dev = '' THEN
    RETURN false;
  END IF;
  IF coalesce(p_peer_id, '') = v_clean_dev OR coalesce(p_initiator_id, '') = v_clean_dev THEN
    RETURN true;
  END IF;
  IF length(v_safe_key) >= 6 AND lower(coalesce(p_conv_id, '')) LIKE '%' || v_safe_key || '%' THEN
    RETURN true;
  END IF;
  RETURN false;
END;
$$;
REVOKE EXECUTE ON FUNCTION public.internal_is_conversation_member(TEXT, TEXT, TEXT, TEXT) FROM PUBLIC, anon, authenticated;

-- ─── 3. Atualizar RPCs de leitura/escrita de conversas e mensagens ───
CREATE OR REPLACE FUNCTION public.get_my_conversations(
  p_device_id TEXT, p_pin_hash TEXT
) RETURNS jsonb
LANGUAGE plpgsql SECURITY DEFINER SET search_path = public
AS $$
DECLARE
  v_verify jsonb; v_convs jsonb;
BEGIN
  v_verify := public.internal_verify_pin(p_device_id, p_pin_hash);
  IF NOT (v_verify->>'ok')::boolean THEN RETURN v_verify; END IF;

  SELECT jsonb_agg(c) INTO v_convs FROM (
    SELECT * FROM public.conversations
    WHERE public.internal_is_conversation_member(id, peer_id, initiator_id, p_device_id)
    ORDER BY last_message_at DESC LIMIT 100
  ) c;
  RETURN jsonb_build_object('ok', true, 'conversations', COALESCE(v_convs, '[]'::jsonb));
END;
$$;

CREATE OR REPLACE FUNCTION public.get_messages(
  p_device_id TEXT, p_pin_hash TEXT, p_conversation_id TEXT
) RETURNS jsonb
LANGUAGE plpgsql SECURITY DEFINER SET search_path = public
AS $$
DECLARE
  v_verify jsonb; v_msgs jsonb;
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
    ORDER BY created_at ASC LIMIT 200
  ) m;
  RETURN jsonb_build_object('ok', true, 'messages', COALESCE(v_msgs, '[]'::jsonb));
END;
$$;

CREATE OR REPLACE FUNCTION public.send_message(
  p_device_id TEXT, p_pin_hash TEXT, p_conversation_id TEXT,
  p_message_id TEXT, p_sender_name TEXT, p_text TEXT,
  p_reply_to_text TEXT DEFAULT '', p_reply_to_sender TEXT DEFAULT ''
) RETURNS jsonb
LANGUAGE plpgsql SECURITY DEFINER SET search_path = public
AS $$
DECLARE
  v_verify jsonb; v_now_ms BIGINT := (extract(epoch from now()) * 1000)::bigint;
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

  INSERT INTO public.messages (
    id, conversation_id, sender_id, sender_name, text,
    reply_to_text, reply_to_sender, is_edited, delivery_status, created_at
  )
  VALUES (
    p_message_id, p_conversation_id, p_device_id, p_sender_name, p_text,
    p_reply_to_text, p_reply_to_sender, false, 'SENT', v_now_ms
  )
  ON CONFLICT (id) DO UPDATE SET
    text = EXCLUDED.text,
    reply_to_text = EXCLUDED.reply_to_text,
    reply_to_sender = EXCLUDED.reply_to_sender,
    is_edited = true
  WHERE public.messages.sender_id = p_device_id;

  IF NOT FOUND THEN
    RETURN jsonb_build_object('ok', false, 'error', 'Sem permissão para editar esta mensagem.');
  END IF;

  UPDATE public.conversations
  SET last_message_text = p_text,
      last_message_at = v_now_ms,
      last_sender_id = p_device_id
  WHERE id = p_conversation_id;

  RETURN jsonb_build_object('ok', true);
END;
$$;

-- ─── 4. NOVAS RPCs de escrita em falta após fecho de RLS ───

-- 4a. Criar/atualizar conversa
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
LANGUAGE plpgsql SECURITY DEFINER SET search_path = public
AS $$
DECLARE
  v_verify jsonb;
  v_now_ms BIGINT := (extract(epoch from now()) * 1000)::bigint;
BEGIN
  v_verify := public.internal_verify_pin(p_device_id, p_pin_hash);
  IF NOT (v_verify->>'ok')::boolean THEN RETURN v_verify; END IF;

  IF NOT public.internal_is_conversation_member(p_id, p_peer_id, p_initiator_id, p_device_id) THEN
    RETURN jsonb_build_object('ok', false, 'error', 'Sem permissão para criar ou alterar esta conversa.');
  END IF;

  INSERT INTO public.conversations (
    id, context_type, context_title, peer_id, peer_name, peer_phone, peer_avatar,
    peer_account_type, peer_badge, initiator_id, initiator_name, initiator_phone,
    initiator_account_type, initiator_badge, last_message_text, last_message_at, last_sender_id
  )
  VALUES (
    p_id, COALESCE(NULLIF(p_context_type, ''), 'PERSONAL'), COALESCE(p_context_title, ''),
    COALESCE(p_peer_id, ''), COALESCE(p_peer_name, ''), COALESCE(p_peer_phone, ''), COALESCE(p_peer_avatar, ''),
    COALESCE(NULLIF(p_peer_account_type, ''), 'PERSON'), COALESCE(p_peer_badge, ''),
    COALESCE(p_initiator_id, ''), COALESCE(p_initiator_name, ''), COALESCE(p_initiator_phone, ''),
    COALESCE(NULLIF(p_initiator_account_type, ''), 'PERSON'), COALESCE(p_initiator_badge, ''),
    COALESCE(p_last_message_text, ''),
    CASE WHEN COALESCE(p_last_message_at, 0) > 0 THEN p_last_message_at ELSE v_now_ms END,
    COALESCE(p_last_sender_id, '')
  )
  ON CONFLICT (id) DO UPDATE SET
    context_type = EXCLUDED.context_type,
    context_title = CASE WHEN EXCLUDED.context_title <> '' THEN EXCLUDED.context_title ELSE public.conversations.context_title END,
    peer_id = CASE WHEN EXCLUDED.peer_id <> '' THEN EXCLUDED.peer_id ELSE public.conversations.peer_id END,
    peer_name = CASE WHEN EXCLUDED.peer_name <> '' THEN EXCLUDED.peer_name ELSE public.conversations.peer_name END,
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

  RETURN jsonb_build_object('ok', true);
END;
$$;

-- 4b. Apagar conversa (apenas participantes)
CREATE OR REPLACE FUNCTION public.delete_conversation(
  p_device_id TEXT, p_pin_hash TEXT, p_conversation_id TEXT
) RETURNS jsonb
LANGUAGE plpgsql SECURITY DEFINER SET search_path = public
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

-- 4c. Atualizar estado de entrega (DELIVERED / READ)
CREATE OR REPLACE FUNCTION public.update_messages_delivery_status(
  p_device_id TEXT, p_pin_hash TEXT, p_conversation_id TEXT,
  p_sender_id TEXT, p_up_to_created_at BIGINT, p_new_status TEXT
) RETURNS jsonb
LANGUAGE plpgsql SECURITY DEFINER SET search_path = public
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

-- 4d. Registar movimento na carteira do próprio utilizador
CREATE OR REPLACE FUNCTION public.record_my_wallet_transaction(
  p_device_id TEXT, p_pin_hash TEXT, p_tx_id TEXT,
  p_type TEXT, p_amount_kz BIGINT, p_description TEXT, p_created_at BIGINT DEFAULT 0
) RETURNS jsonb
LANGUAGE plpgsql SECURITY DEFINER SET search_path = public
AS $$
DECLARE
  v_verify jsonb;
  v_now_ms BIGINT := (extract(epoch from now()) * 1000)::bigint;
BEGIN
  v_verify := public.internal_verify_pin(p_device_id, p_pin_hash);
  IF NOT (v_verify->>'ok')::boolean THEN RETURN v_verify; END IF;

  INSERT INTO public.wallet_transactions (id, device_id, type, amount_kz, description, created_at)
  VALUES (
    p_tx_id, p_device_id, COALESCE(NULLIF(trim(p_type), ''), 'TOPUP'),
    p_amount_kz, left(COALESCE(p_description, ''), 300),
    CASE WHEN COALESCE(p_created_at, 0) > 0 THEN p_created_at ELSE v_now_ms END
  )
  ON CONFLICT (id) DO NOTHING;

  RETURN jsonb_build_object('ok', true);
END;
$$;

-- 4e. Verificar duplicação de comprovativo por SHA-256 (devolve apenas boolean)
CREATE OR REPLACE FUNCTION public.check_receipt_file_hash_exists(
  p_file_sha256 TEXT
) RETURNS boolean
LANGUAGE plpgsql SECURITY DEFINER SET search_path = public
AS $$
BEGIN
  IF coalesce(trim(p_file_sha256), '') = '' THEN
    RETURN false;
  END IF;
  RETURN EXISTS (
    SELECT 1 FROM public.payment_receipts WHERE file_sha256 = trim(p_file_sha256)
  );
END;
$$;

-- ─── 5. Permissões das novas RPCs ───
GRANT EXECUTE ON FUNCTION public.get_my_conversations(TEXT, TEXT) TO anon, authenticated;
GRANT EXECUTE ON FUNCTION public.get_messages(TEXT, TEXT, TEXT) TO anon, authenticated;
GRANT EXECUTE ON FUNCTION public.send_message(TEXT, TEXT, TEXT, TEXT, TEXT, TEXT, TEXT, TEXT) TO anon, authenticated;
GRANT EXECUTE ON FUNCTION public.upsert_conversation(TEXT, TEXT, TEXT, TEXT, TEXT, TEXT, TEXT, TEXT, TEXT, TEXT, TEXT, TEXT, TEXT, TEXT, TEXT, TEXT, TEXT, BIGINT, TEXT) TO anon, authenticated;
GRANT EXECUTE ON FUNCTION public.delete_conversation(TEXT, TEXT, TEXT) TO anon, authenticated;
GRANT EXECUTE ON FUNCTION public.update_messages_delivery_status(TEXT, TEXT, TEXT, TEXT, BIGINT, TEXT) TO anon, authenticated;
GRANT EXECUTE ON FUNCTION public.record_my_wallet_transaction(TEXT, TEXT, TEXT, TEXT, BIGINT, TEXT, BIGINT) TO anon, authenticated;
GRANT EXECUTE ON FUNCTION public.check_receipt_file_hash_exists(TEXT) TO anon, authenticated;

NOTIFY pgrst, 'reload schema';
