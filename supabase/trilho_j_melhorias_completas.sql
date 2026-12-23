-- ═════════════════════════════════════════════════════════════════════════════
-- TRILHO J — MELHORIAS COMPLETAS (EDIÇÃO DE POSTS, CHECK DE RECUPERAÇÃO & LOGS)
-- Execute este script completo no SQL Editor do Supabase.
-- 100% seguro e idempotente (pode re-executar sem perder dados).
--
-- O que este script adiciona:
--   1. update_my_feed_post_rpc:
--      - Permite ao autor editar título/descrição e renovar validade (máx. +72h)
--      - Autentica via device_secret ou pin_hash (sem reabrir UPDATE anónimo!)
--   2. check_recovery_code_rpc:
--      - Valida telefone + Código Master logo no Passo 1 da recuperação
--      - Só devolve {ok: true/false}; nunca devolve dados da conta nem tokens
--      - Protegido por rate-limit + lockout de 15 minutos após 5 falhas
--   3. app_error_logs + log_client_error_rpc:
--      - Registo leve de falhas críticas do app (upload HTTP 500, timeout, RPC)
--      - Sem leitura/edição/eliminação anónima; rate-limit de 20 registos / 5 min
-- ═════════════════════════════════════════════════════════════════════════════

-- ─── 1. Edição e renovação autenticada de publicações (feed_posts) ───────────
CREATE OR REPLACE FUNCTION public.update_my_feed_post_rpc(
    p_device_id text,
    p_pin_hash text DEFAULT '',
    p_device_secret text DEFAULT '',
    p_post_id text DEFAULT '',
    p_title text DEFAULT NULL,
    p_description text DEFAULT NULL,
    p_expires_at bigint DEFAULT NULL
)
RETURNS jsonb
LANGUAGE plpgsql
SECURITY DEFINER
SET search_path = public
AS $$
DECLARE
    v_dev text := trim(coalesce(p_device_id, ''));
    v_post_id text := trim(coalesce(p_post_id, ''));
    v_verify jsonb;
    v_owner text;
    v_now bigint := (extract(epoch from now()) * 1000)::bigint;
    v_max_exp bigint := v_now + (72::bigint * 60 * 60 * 1000);
    v_safe_exp bigint;
BEGIN
    v_verify := public.internal_verify_device_or_pin(v_dev, p_pin_hash, p_device_secret);
    IF NOT coalesce((v_verify->>'ok')::boolean, false) THEN
        RETURN v_verify;
    END IF;

    IF v_post_id = '' THEN
        RETURN jsonb_build_object('ok', false, 'error', 'Identificador da publicação em falta.');
    END IF;

    SELECT author_id INTO v_owner
      FROM public.feed_posts
     WHERE id = v_post_id
     LIMIT 1;

    IF NOT FOUND THEN
        RETURN jsonb_build_object('ok', false, 'error', 'Publicação não encontrada.');
    END IF;

    IF coalesce(v_owner, '') <> v_dev THEN
        RETURN jsonb_build_object('ok', false, 'error', 'Só pode editar as suas próprias publicações.');
    END IF;

    IF p_expires_at IS NOT NULL THEN
        v_safe_exp := LEAST(GREATEST(p_expires_at, v_now), v_max_exp);
    END IF;

    PERFORM set_config('app.trusted_rpc', 'true', true);

    UPDATE public.feed_posts
       SET title = CASE WHEN p_title IS NOT NULL AND trim(p_title) <> '' THEN left(trim(p_title), 160) ELSE title END,
           description = CASE WHEN p_description IS NOT NULL THEN left(p_description, 4000) ELSE description END,
           expires_at = CASE WHEN v_safe_exp IS NOT NULL THEN v_safe_exp ELSE expires_at END
     WHERE id = v_post_id;

    RETURN jsonb_build_object('ok', true);
END;
$$;

GRANT EXECUTE ON FUNCTION public.update_my_feed_post_rpc(text, text, text, text, text, text, bigint) TO anon, authenticated;

-- ─── 2. Validação prévia do Código Master (Passo 1 da recuperação) ───────────
CREATE OR REPLACE FUNCTION public.check_recovery_code_rpc(
    p_contact text,
    p_access_code text
)
RETURNS jsonb
LANGUAGE plpgsql
SECURITY DEFINER
SET search_path = public
AS $$
DECLARE
    v_digits text := regexp_replace(coalesce(p_contact, ''), '[^0-9]', '', 'g');
    v_code text := upper(trim(coalesce(p_access_code, '')));
    v_seller public.sellers%rowtype;
    v_secret public.seller_secrets%rowtype;
    v_now bigint := (extract(epoch from now()) * 1000)::bigint;
    v_attempts integer := 0;
BEGIN
    IF length(v_digits) < 9 OR v_code = '' THEN
        RETURN jsonb_build_object('ok', false, 'error', 'Número anterior ou código de acesso incorretos.');
    END IF;

    IF NOT public.internal_enforce_rate_limit('check_recovery:' || right(v_digits, 9), 10, 300) THEN
        RETURN jsonb_build_object('ok', false, 'locked', true, 'error', 'Muitas tentativas. Aguarde alguns minutos.');
    END IF;

    SELECT * INTO v_seller
      FROM public.sellers
     WHERE right(regexp_replace(contact, '[^0-9]', '', 'g'), 9) = right(v_digits, 9)
     ORDER BY updated_at DESC
     LIMIT 1;

    IF NOT FOUND THEN
        RETURN jsonb_build_object('ok', false, 'error', 'Número anterior ou código de acesso incorretos.');
    END IF;

    INSERT INTO public.seller_secrets(device_id, pin_salt, pin_hash, failed_attempts, locked_until, updated_at)
    VALUES (v_seller.device_id, encode(gen_random_bytes(24), 'hex'), '', 0, 0, v_now)
    ON CONFLICT (device_id) DO NOTHING;

    SELECT * INTO v_secret FROM public.seller_secrets WHERE device_id = v_seller.device_id FOR UPDATE;
    IF v_secret.locked_until > v_now THEN
        RETURN jsonb_build_object('ok', false, 'locked', true, 'error', 'Muitas tentativas incorretas. Aguarde 15 minutos.');
    END IF;

    IF coalesce(v_seller.access_code, '') = '' OR upper(v_seller.access_code) <> v_code THEN
        v_attempts := coalesce(v_secret.failed_attempts, 0) + 1;
        UPDATE public.seller_secrets
           SET failed_attempts = v_attempts,
               locked_until = CASE WHEN v_attempts >= 5 THEN v_now + 900000 ELSE 0 END,
               updated_at = v_now
         WHERE device_id = v_seller.device_id;
        RETURN jsonb_build_object('ok', false, 'error', 'Número anterior ou código de acesso incorretos.');
    END IF;

    -- Não devolve dados da conta nem emite tokens; apenas confirma que pode avançar
    RETURN jsonb_build_object('ok', true);
END;
$$;

GRANT EXECUTE ON FUNCTION public.check_recovery_code_rpc(text, text) TO anon, authenticated;

-- ─── 3. Registo leve de erros críticos do cliente (monitorização) ────────────
CREATE TABLE IF NOT EXISTS public.app_error_logs (
    id bigserial PRIMARY KEY,
    device_id text NOT NULL DEFAULT '',
    area text NOT NULL DEFAULT '',
    error_code text NOT NULL DEFAULT '',
    message text NOT NULL DEFAULT '',
    app_version text NOT NULL DEFAULT '',
    created_at bigint NOT NULL DEFAULT ((extract(epoch from now()) * 1000)::bigint)
);

CREATE INDEX IF NOT EXISTS idx_app_error_logs_created_at ON public.app_error_logs(created_at DESC);

ALTER TABLE public.app_error_logs ENABLE ROW LEVEL SECURITY;
REVOKE ALL ON TABLE public.app_error_logs FROM public, anon, authenticated;

CREATE OR REPLACE FUNCTION public.log_client_error_rpc(
    p_device_id text DEFAULT '',
    p_area text DEFAULT '',
    p_error_code text DEFAULT '',
    p_message text DEFAULT '',
    p_app_version text DEFAULT ''
)
RETURNS jsonb
LANGUAGE plpgsql
SECURITY DEFINER
SET search_path = public
AS $$
DECLARE
    v_dev text := left(regexp_replace(coalesce(p_device_id, ''), '[^A-Za-z0-9_.-]', '', 'g'), 80);
    v_area text := left(trim(coalesce(p_area, 'general')), 48);
    v_code text := left(trim(coalesce(p_error_code, '')), 40);
    v_msg text := left(regexp_replace(coalesce(p_message, ''), '[\r\n\t]+', ' ', 'g'), 300);
    v_ver text := left(trim(coalesce(p_app_version, '')), 32);
    v_bucket text := CASE WHEN v_dev <> '' THEN v_dev ELSE 'anon' END;
BEGIN
    IF NOT public.internal_enforce_rate_limit('err_log:' || v_bucket, 20, 300) THEN
        RETURN jsonb_build_object('ok', false);
    END IF;

    INSERT INTO public.app_error_logs(device_id, area, error_code, message, app_version)
    VALUES (v_dev, v_area, v_code, v_msg, v_ver);

    -- Limpeza automática leve: manter apenas últimos 30 dias
    DELETE FROM public.app_error_logs
     WHERE created_at < ((extract(epoch from now()) * 1000)::bigint - (30::bigint * 24 * 60 * 60 * 1000));

    RETURN jsonb_build_object('ok', true);
END;
$$;

GRANT EXECUTE ON FUNCTION public.log_client_error_rpc(text, text, text, text, text) TO anon, authenticated;

NOTIFY pgrst, 'reload schema';
NOTIFY pgrst, 'reload config';
