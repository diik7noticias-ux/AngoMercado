-- ═════════════════════════════════════════════════════════════════════════════
-- TRILHO H — CORREÇÃO DEFINITIVA DE CHAT (ENVIO, RECEÇÃO, AUTH & TEMPO REAL)
-- Execute este script completo no SQL Editor do Supabase.
-- 100% seguro e idempotente (pode re-executar sem perder dados).
--
-- O que este script resolve:
--   1. Corrige o conflito entre Trilho D e Trilho E em internal_is_conversation_member
--      (aceita peer_id, initiator_id, segmento exato de ID ou últimos 9 dígitos do telemóvel)
--   2. Atualiza TODAS as RPCs de chat para aceitar p_device_secret OU p_pin_hash
--      (via internal_verify_device_or_pin — evita bloqueios falsos de PIN e 401/403 pós-Trilho F)
--   3. Move o rate-limit de envio (30 msg/min) para dentro de send_message
--      (reduz 1 chamada HTTPS por mensagem em redes móveis lentas)
--   4. Faz auto-criação e auto-resolução de peer_id em upsert_conversation e send_message
--   5. Enriquece conversas devolvidas por get_my_conversations com nome/avatar real
--   6. Torna o trigger broadcast_new_message à prova de falhas (EXCEPTION guard) e
--      resolve o destinatário mesmo quando peer_id estiver vazio
--   7. Faz backfill de peer_id/initiator_id em conversas antigas
-- ═════════════════════════════════════════════════════════════════════════════

-- ─── 1. Garantir colunas e índices ───────────────────────────────────────────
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

-- ─── 2. Backfill de peer_id em conversas antigas (telefone ou mensagens) ─────
UPDATE public.conversations c
SET peer_id = s.device_id
FROM (
    SELECT DISTINCT ON (right(regexp_replace(coalesce(contact, ''), '[^0-9]', '', 'g'), 9))
           device_id,
           right(regexp_replace(coalesce(contact, ''), '[^0-9]', '', 'g'), 9) AS phone9
      FROM public.sellers
     WHERE length(regexp_replace(coalesce(contact, ''), '[^0-9]', '', 'g')) >= 9
     ORDER BY right(regexp_replace(coalesce(contact, ''), '[^0-9]', '', 'g'), 9), updated_at DESC
) s
WHERE trim(coalesce(c.peer_id, '')) = ''
  AND length(regexp_replace(coalesce(c.peer_phone, ''), '[^0-9]', '', 'g')) >= 9
  AND right(regexp_replace(coalesce(c.peer_phone, ''), '[^0-9]', '', 'g'), 9) = s.phone9
  AND s.device_id <> trim(coalesce(c.initiator_id, ''));

UPDATE public.conversations c
SET peer_id = m.sender_id
FROM (
    SELECT DISTINCT ON (conversation_id)
           conversation_id, sender_id
      FROM public.messages
     WHERE trim(coalesce(sender_id, '')) <> ''
     ORDER BY conversation_id, created_at DESC
) m
WHERE c.id = m.conversation_id
  AND trim(coalesce(c.peer_id, '')) = ''
  AND trim(coalesce(c.initiator_id, '')) <> ''
  AND m.sender_id <> trim(c.initiator_id);

-- ─── 3. internal_is_conversation_member unificada (segura + sem falso bloqueio)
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
    v_conv_lower TEXT := lower(trim(coalesce(p_conv_id, '')));
    v_phone9 TEXT := '';
BEGIN
    IF v_clean_dev = '' THEN
        RETURN false;
    END IF;

    -- 1. Correspondência exata por peer_id ou initiator_id
    IF trim(coalesce(p_peer_id, '')) = v_clean_dev OR trim(coalesce(p_initiator_id, '')) = v_clean_dev THEN
        RETURN true;
    END IF;

    -- 2. Correspondência exata de segmento no formato chat_v2_id_<k1>__id_<k2>
    IF length(v_safe_key) >= 6 AND (
        v_conv_lower = 'chat_v2_id_' || v_safe_key
        OR v_conv_lower LIKE 'chat_v2_id_' || v_safe_key || '__%'
        OR v_conv_lower LIKE '%__id_' || v_safe_key
        OR v_conv_lower LIKE '%__id_' || v_safe_key || '__%'
    ) THEN
        RETURN true;
    END IF;

    -- 3. Correspondência por últimos 9 dígitos do telemóvel registado na conta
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

    -- 4. Se o utilizador já enviou mensagem nesta conversa, é membro legítimo
    IF EXISTS (
        SELECT 1 FROM public.messages m
         WHERE m.conversation_id = p_conv_id
           AND m.sender_id = v_clean_dev
    ) THEN
        RETURN true;
    END IF;

    RETURN false;
END;
$$;

REVOKE EXECUTE ON FUNCTION public.internal_is_conversation_member(TEXT, TEXT, TEXT, TEXT) FROM PUBLIC, anon, authenticated;

-- ─── 4. Remover assinaturas antigas para evitar ambiguidade no PostgREST ─────
DROP FUNCTION IF EXISTS public.get_my_conversations(TEXT, TEXT);
DROP FUNCTION IF EXISTS public.get_messages(TEXT, TEXT, TEXT);
DROP FUNCTION IF EXISTS public.upsert_conversation(TEXT, TEXT, TEXT, TEXT, TEXT, TEXT, TEXT, TEXT, TEXT, TEXT, TEXT, TEXT, TEXT, TEXT, TEXT, TEXT, TEXT, BIGINT, TEXT);
DROP FUNCTION IF EXISTS public.send_message(TEXT, TEXT, TEXT, TEXT, TEXT, TEXT, TEXT, TEXT);
DROP FUNCTION IF EXISTS public.delete_message(TEXT, TEXT, TEXT);
DROP FUNCTION IF EXISTS public.delete_conversation(TEXT, TEXT, TEXT);
DROP FUNCTION IF EXISTS public.update_messages_delivery_status(TEXT, TEXT, TEXT, TEXT, BIGINT, TEXT);

-- ─── 5. RPCs de Chat com device_secret + pin_hash ────────────────────────────
CREATE OR REPLACE FUNCTION public.get_my_conversations(
    p_device_id TEXT,
    p_pin_hash TEXT DEFAULT '',
    p_device_secret TEXT DEFAULT ''
) RETURNS jsonb
LANGUAGE plpgsql
SECURITY DEFINER
SET search_path = public
AS $$
DECLARE
    v_dev TEXT := trim(coalesce(p_device_id, ''));
    v_verify jsonb;
    v_convs jsonb;
BEGIN
    v_verify := public.internal_verify_device_or_pin(v_dev, p_pin_hash, p_device_secret);
    IF NOT coalesce((v_verify->>'ok')::boolean, false) THEN
        RETURN v_verify;
    END IF;

    SELECT coalesce(jsonb_agg(c), '[]'::jsonb) INTO v_convs FROM (
        SELECT
            cv.id,
            cv.context_type,
            cv.context_title,
            CASE WHEN trim(coalesce(cv.peer_id, '')) <> '' THEN cv.peer_id ELSE coalesce(sp.device_id, '') END AS peer_id,
            CASE WHEN trim(coalesce(cv.peer_name, '')) <> '' AND cv.peer_name <> 'Contacto Konexão' THEN cv.peer_name ELSE coalesce(sp.name, cv.peer_name) END AS peer_name,
            cv.peer_phone,
            CASE WHEN trim(coalesce(cv.peer_avatar, '')) <> '' THEN cv.peer_avatar ELSE coalesce(sp.avatar_path, '') END AS peer_avatar,
            cv.peer_account_type,
            cv.peer_badge,
            cv.initiator_id,
            CASE WHEN trim(coalesce(cv.initiator_name, '')) <> '' THEN cv.initiator_name ELSE coalesce(si.name, '') END AS initiator_name,
            cv.initiator_phone,
            cv.initiator_account_type,
            cv.initiator_badge,
            cv.last_message_text,
            cv.last_message_at,
            cv.last_sender_id
        FROM public.conversations cv
        LEFT JOIN public.sellers sp ON sp.device_id = cv.peer_id
        LEFT JOIN public.sellers si ON si.device_id = cv.initiator_id
        WHERE public.internal_is_conversation_member(cv.id, cv.peer_id, cv.initiator_id, v_dev)
        ORDER BY cv.last_message_at DESC
        LIMIT 120
    ) c;

    RETURN jsonb_build_object('ok', true, 'conversations', v_convs);
END;
$$;

CREATE OR REPLACE FUNCTION public.get_messages(
    p_device_id TEXT,
    p_pin_hash TEXT DEFAULT '',
    p_conversation_id TEXT DEFAULT '',
    p_device_secret TEXT DEFAULT ''
) RETURNS jsonb
LANGUAGE plpgsql
SECURITY DEFINER
SET search_path = public
AS $$
DECLARE
    v_dev TEXT := trim(coalesce(p_device_id, ''));
    v_verify jsonb;
    v_msgs jsonb;
BEGIN
    v_verify := public.internal_verify_device_or_pin(v_dev, p_pin_hash, p_device_secret);
    IF NOT coalesce((v_verify->>'ok')::boolean, false) THEN
        RETURN v_verify;
    END IF;

    IF NOT EXISTS (
        SELECT 1 FROM public.conversations
         WHERE id = p_conversation_id
           AND public.internal_is_conversation_member(id, peer_id, initiator_id, v_dev)
    ) THEN
        RETURN jsonb_build_object('ok', false, 'error', 'Conversa não encontrada.');
    END IF;

    SELECT coalesce(jsonb_agg(m), '[]'::jsonb) INTO v_msgs FROM (
        SELECT * FROM public.messages
         WHERE conversation_id = p_conversation_id
         ORDER BY created_at ASC
         LIMIT 250
    ) m;

    RETURN jsonb_build_object('ok', true, 'messages', v_msgs);
END;
$$;

CREATE OR REPLACE FUNCTION public.upsert_conversation(
    p_device_id TEXT,
    p_pin_hash TEXT DEFAULT '',
    p_id TEXT DEFAULT '',
    p_context_type TEXT DEFAULT 'PERSONAL',
    p_context_title TEXT DEFAULT '',
    p_peer_id TEXT DEFAULT '',
    p_peer_name TEXT DEFAULT '',
    p_peer_phone TEXT DEFAULT '',
    p_peer_avatar TEXT DEFAULT '',
    p_peer_account_type TEXT DEFAULT 'PERSON',
    p_peer_badge TEXT DEFAULT '',
    p_initiator_id TEXT DEFAULT '',
    p_initiator_name TEXT DEFAULT '',
    p_initiator_phone TEXT DEFAULT '',
    p_initiator_account_type TEXT DEFAULT 'PERSON',
    p_initiator_badge TEXT DEFAULT '',
    p_last_message_text TEXT DEFAULT '',
    p_last_message_at BIGINT DEFAULT 0,
    p_last_sender_id TEXT DEFAULT '',
    p_device_secret TEXT DEFAULT ''
) RETURNS jsonb
LANGUAGE plpgsql
SECURITY DEFINER
SET search_path = public
AS $$
DECLARE
    v_verify jsonb;
    v_now_ms BIGINT := (extract(epoch from now()) * 1000)::bigint;
    v_dev TEXT := trim(coalesce(p_device_id, ''));
    v_peer_id TEXT := trim(coalesce(p_peer_id, ''));
    v_init_id TEXT := coalesce(nullif(trim(coalesce(p_initiator_id, '')), ''), v_dev);
    v_peer_phone9 TEXT := right(regexp_replace(coalesce(p_peer_phone, ''), '[^0-9]', '', 'g'), 9);
BEGIN
    v_verify := public.internal_verify_device_or_pin(v_dev, p_pin_hash, p_device_secret);
    IF NOT coalesce((v_verify->>'ok')::boolean, false) THEN
        RETURN v_verify;
    END IF;

    IF trim(coalesce(p_id, '')) = '' THEN
        RETURN jsonb_build_object('ok', false, 'error', 'Identificador da conversa em falta.');
    END IF;

    -- Auto-resolver peer_id por telefone caso venha vazio
    IF v_peer_id = '' AND length(v_peer_phone9) = 9 THEN
        SELECT s.device_id INTO v_peer_id
          FROM public.sellers s
         WHERE right(regexp_replace(coalesce(s.contact, ''), '[^0-9]', '', 'g'), 9) = v_peer_phone9
           AND s.device_id <> v_dev
         ORDER BY s.updated_at DESC
         LIMIT 1;
        v_peer_id := coalesce(v_peer_id, '');
    END IF;

    -- Auto-resolver peer_id por nome exato caso ainda esteja vazio e não seja placeholder
    IF v_peer_id = '' AND length(trim(coalesce(p_peer_name, ''))) >= 3 AND trim(p_peer_name) <> 'Contacto Konexão' THEN
        SELECT s.device_id INTO v_peer_id
          FROM public.sellers s
         WHERE lower(trim(s.name)) = lower(trim(p_peer_name))
           AND s.device_id <> v_dev
         ORDER BY s.updated_at DESC
         LIMIT 1;
        v_peer_id := coalesce(v_peer_id, '');
    END IF;

    IF NOT public.internal_is_conversation_member(p_id, v_peer_id, v_init_id, v_dev) THEN
        RETURN jsonb_build_object('ok', false, 'error', 'Sem permissão para criar ou alterar esta conversa.');
    END IF;

    INSERT INTO public.conversations (
        id, context_type, context_title, peer_id, peer_name, peer_phone, peer_avatar,
        peer_account_type, peer_badge, initiator_id, initiator_name, initiator_phone,
        initiator_account_type, initiator_badge, last_message_text, last_message_at, last_sender_id
    )
    VALUES (
        p_id, coalesce(nullif(p_context_type, ''), 'PERSONAL'), coalesce(p_context_title, ''),
        v_peer_id, coalesce(p_peer_name, ''), coalesce(p_peer_phone, ''), coalesce(p_peer_avatar, ''),
        coalesce(nullif(p_peer_account_type, ''), 'PERSON'), coalesce(p_peer_badge, ''),
        v_init_id, coalesce(p_initiator_name, ''), coalesce(p_initiator_phone, ''),
        coalesce(nullif(p_initiator_account_type, ''), 'PERSON'), coalesce(p_initiator_badge, ''),
        coalesce(p_last_message_text, ''),
        CASE WHEN coalesce(p_last_message_at, 0) > 0 THEN p_last_message_at ELSE v_now_ms END,
        coalesce(p_last_sender_id, '')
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
        last_sender_id = CASE WHEN EXCLUDED.last_sender_id <> '' THEN EXCLUDED.last_sender_id ELSE public.conversations.last_sender_id END;

    RETURN jsonb_build_object('ok', true, 'peer_id', v_peer_id);
END;
$$;

CREATE OR REPLACE FUNCTION public.send_message(
    p_device_id TEXT,
    p_pin_hash TEXT DEFAULT '',
    p_conversation_id TEXT DEFAULT '',
    p_message_id TEXT DEFAULT '',
    p_sender_name TEXT DEFAULT '',
    p_text TEXT DEFAULT '',
    p_reply_to_text TEXT DEFAULT '',
    p_reply_to_sender TEXT DEFAULT '',
    p_device_secret TEXT DEFAULT ''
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
    v_verify := public.internal_verify_device_or_pin(v_dev, p_pin_hash, p_device_secret);
    IF NOT coalesce((v_verify->>'ok')::boolean, false) THEN
        RETURN v_verify;
    END IF;

    -- Rate limit integrado no servidor (elimina 1 chamada HTTPS extra por mensagem!)
    IF NOT public.internal_enforce_rate_limit('send_message:' || v_dev, 30, 60) THEN
        RETURN jsonb_build_object('ok', false, 'error', 'Muitas mensagens em pouco tempo. Aguarde alguns segundos.');
    END IF;

    IF v_conv_id = '' OR trim(coalesce(p_message_id, '')) = '' THEN
        RETURN jsonb_build_object('ok', false, 'error', 'Identificador de conversa ou mensagem em falta.');
    END IF;

    IF NOT EXISTS (SELECT 1 FROM public.conversations WHERE id = v_conv_id) THEN
        IF public.internal_is_conversation_member(v_conv_id, '', v_dev, v_dev) THEN
            INSERT INTO public.conversations (
                id, context_type, peer_name, initiator_id, initiator_name,
                last_message_text, last_message_at, last_sender_id
            )
            VALUES (
                v_conv_id, 'PERSONAL', 'Contacto Konexão', v_dev, coalesce(p_sender_name, ''),
                left(coalesce(p_text, ''), 200), v_now_ms, v_dev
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
        p_message_id, v_conv_id, v_dev, coalesce(nullif(p_sender_name, ''), 'Eu'), coalesce(p_text, ''),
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
    p_pin_hash TEXT DEFAULT '',
    p_message_id TEXT DEFAULT '',
    p_device_secret TEXT DEFAULT ''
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
    v_verify := public.internal_verify_device_or_pin(v_dev, p_pin_hash, p_device_secret);
    IF NOT coalesce((v_verify->>'ok')::boolean, false) THEN
        RETURN v_verify;
    END IF;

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
    p_pin_hash TEXT DEFAULT '',
    p_conversation_id TEXT DEFAULT '',
    p_device_secret TEXT DEFAULT ''
) RETURNS jsonb
LANGUAGE plpgsql
SECURITY DEFINER
SET search_path = public
AS $$
DECLARE
    v_verify jsonb;
    v_dev TEXT := trim(coalesce(p_device_id, ''));
BEGIN
    v_verify := public.internal_verify_device_or_pin(v_dev, p_pin_hash, p_device_secret);
    IF NOT coalesce((v_verify->>'ok')::boolean, false) THEN
        RETURN v_verify;
    END IF;

    IF NOT EXISTS (
        SELECT 1 FROM public.conversations
         WHERE id = p_conversation_id
           AND public.internal_is_conversation_member(id, peer_id, initiator_id, v_dev)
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
    p_pin_hash TEXT DEFAULT '',
    p_conversation_id TEXT DEFAULT '',
    p_sender_id TEXT DEFAULT '',
    p_up_to_created_at BIGINT DEFAULT 0,
    p_new_status TEXT DEFAULT 'READ',
    p_device_secret TEXT DEFAULT ''
) RETURNS jsonb
LANGUAGE plpgsql
SECURITY DEFINER
SET search_path = public
AS $$
DECLARE
    v_verify jsonb;
    v_dev TEXT := trim(coalesce(p_device_id, ''));
    v_status TEXT := upper(trim(coalesce(p_new_status, '')));
BEGIN
    v_verify := public.internal_verify_device_or_pin(v_dev, p_pin_hash, p_device_secret);
    IF NOT coalesce((v_verify->>'ok')::boolean, false) THEN
        RETURN v_verify;
    END IF;

    IF v_status NOT IN ('SENT', 'DELIVERED', 'READ') THEN
        RETURN jsonb_build_object('ok', false, 'error', 'Estado inválido.');
    END IF;

    IF NOT EXISTS (
        SELECT 1 FROM public.conversations
         WHERE id = p_conversation_id
           AND public.internal_is_conversation_member(id, peer_id, initiator_id, v_dev)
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

GRANT EXECUTE ON FUNCTION public.get_my_conversations(TEXT, TEXT, TEXT) TO anon, authenticated;
GRANT EXECUTE ON FUNCTION public.get_messages(TEXT, TEXT, TEXT, TEXT) TO anon, authenticated;
GRANT EXECUTE ON FUNCTION public.upsert_conversation(TEXT, TEXT, TEXT, TEXT, TEXT, TEXT, TEXT, TEXT, TEXT, TEXT, TEXT, TEXT, TEXT, TEXT, TEXT, TEXT, TEXT, BIGINT, TEXT, TEXT) TO anon, authenticated;
GRANT EXECUTE ON FUNCTION public.send_message(TEXT, TEXT, TEXT, TEXT, TEXT, TEXT, TEXT, TEXT, TEXT) TO anon, authenticated;
GRANT EXECUTE ON FUNCTION public.delete_message(TEXT, TEXT, TEXT, TEXT) TO anon, authenticated;
GRANT EXECUTE ON FUNCTION public.delete_conversation(TEXT, TEXT, TEXT, TEXT) TO anon, authenticated;
GRANT EXECUTE ON FUNCTION public.update_messages_delivery_status(TEXT, TEXT, TEXT, TEXT, BIGINT, TEXT, TEXT) TO anon, authenticated;

-- ─── 6. Broadcast Realtime resiliente (nunca falha o envio da mensagem) ─────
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

    BEGIN
        PERFORM realtime.broadcast_changes(
            'conversation:' || v_conv_id,
            TG_OP, TG_OP, TG_TABLE_NAME, TG_TABLE_SCHEMA, NEW, OLD
        );

        SELECT coalesce(peer_id, ''), coalesce(peer_phone, ''), coalesce(initiator_id, '')
          INTO v_peer_id, v_peer_phone, v_initiator_id
          FROM public.conversations
         WHERE id = v_conv_id
         LIMIT 1;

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

        IF trim(v_peer_id) = '' THEN
            SELECT sender_id INTO v_peer_id
              FROM public.messages
             WHERE conversation_id = v_conv_id
               AND sender_id <> v_sender_id
               AND trim(coalesce(sender_id, '')) <> ''
             ORDER BY created_at DESC
             LIMIT 1;
            v_peer_id := coalesce(v_peer_id, '');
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
    EXCEPTION WHEN OTHERS THEN
        NULL;
    END;

    RETURN NEW;
END;
$$;

REVOKE EXECUTE ON FUNCTION public.broadcast_new_message() FROM PUBLIC, anon, authenticated;

DROP TRIGGER IF EXISTS trg_broadcast_new_message ON public.messages;
CREATE TRIGGER trg_broadcast_new_message
    AFTER INSERT OR UPDATE ON public.messages
    FOR EACH ROW
    EXECUTE FUNCTION public.broadcast_new_message();

NOTIFY pgrst, 'reload schema';
NOTIFY pgrst, 'reload config';
