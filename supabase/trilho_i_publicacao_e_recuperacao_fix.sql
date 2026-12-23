-- ═════════════════════════════════════════════════════════════════════════════
-- TRILHO I — CORREÇÃO DE RECUPERAÇÃO DE CONTA / PIN & SESSÃO SEGURA
-- Execute este script completo no SQL Editor do Supabase.
-- 100% seguro e idempotente (pode re-executar sem perder dados).
--
-- O que este script corrige e protege:
--   1. complete_account_recovery:
--      - Permite manter o MESMO número quando o utilizador só esqueceu o PIN
--      - Bloqueia trocar para um número já registado noutra conta
--      - Atualiza PIN com salt criptográfico e bloqueio após 5 tentativas falhadas
--      - Roda e devolve um novo device_secret (revoga imediatamente o telemóvel perdido)
--      - Nunca devolve access_code, pin_hash ou bi_number_hash na resposta
--   2. verify_seller_access_code:
--      - Roda e devolve um novo device_secret ao entrar com Código Master
--        (permite usar chat, conexões e carteira de imediato no novo telemóvel)
--      - Nunca devolve access_code, pin_hash ou bi_number_hash na resposta
--   3. Mantém products e feed_posts com leitura + inserção (sem UPDATE/DELETE anónimo)
--      — o app passa a usar resolution=ignore-duplicates (INSERT puro).
-- ═════════════════════════════════════════════════════════════════════════════

CREATE OR REPLACE FUNCTION public.verify_seller_access_code(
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
    v_raw_secret text;
    v_dev_salt text;
BEGIN
    IF length(v_digits) < 9 OR v_code = '' THEN
        RETURN jsonb_build_object('ok', false, 'error', 'Código de acesso incorreto ou conta não encontrada.');
    END IF;

    SELECT * INTO v_seller
      FROM public.sellers
     WHERE right(regexp_replace(contact, '[^0-9]', '', 'g'), 9) = right(v_digits, 9)
     ORDER BY updated_at DESC
     LIMIT 1;

    IF NOT FOUND THEN
        RETURN jsonb_build_object('ok', false, 'error', 'Código de acesso incorreto ou conta não encontrada.');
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
        RETURN jsonb_build_object('ok', false, 'error', 'Código de acesso incorreto ou conta não encontrada.');
    END IF;

    v_raw_secret := encode(gen_random_bytes(32), 'hex');
    v_dev_salt := encode(gen_random_bytes(24), 'hex');

    UPDATE public.seller_secrets
       SET device_secret_salt = v_dev_salt,
           device_secret_hash = encode(sha256(convert_to(v_dev_salt || ':' || v_raw_secret, 'UTF8')), 'hex'),
           failed_attempts = 0,
           locked_until = 0,
           updated_at = v_now
     WHERE device_id = v_seller.device_id;

    RETURN jsonb_build_object(
        'ok', true,
        'device_secret', v_raw_secret,
        'seller', to_jsonb(v_seller) - 'access_code' - 'pin_hash' - 'bi_number_hash'
    );
END;
$$;

GRANT EXECUTE ON FUNCTION public.verify_seller_access_code(text, text) TO anon, authenticated;

CREATE OR REPLACE FUNCTION public.complete_account_recovery(
    p_old_contact text,
    p_access_code text,
    p_new_contact text,
    p_new_pin_hash text
)
RETURNS jsonb
LANGUAGE plpgsql
SECURITY DEFINER
SET search_path = public
AS $$
DECLARE
    v_old_digits text := regexp_replace(coalesce(p_old_contact, ''), '[^0-9]', '', 'g');
    v_new_clean text := public.sanitize_clean_text(p_new_contact, 24);
    v_new_digits text := regexp_replace(v_new_clean, '[^0-9]', '', 'g');
    v_code text := upper(trim(coalesce(p_access_code, '')));
    v_pin_hash text := lower(trim(coalesce(p_new_pin_hash, '')));
    v_seller public.sellers%rowtype;
    v_secret public.seller_secrets%rowtype;
    v_now bigint := (extract(epoch from now()) * 1000)::bigint;
    v_salt text;
    v_computed text;
    v_raw_secret text;
    v_dev_salt text;
    v_attempts integer := 0;
BEGIN
    IF length(v_old_digits) < 9 OR length(v_new_digits) < 9 OR v_code = '' OR length(v_pin_hash) <> 64 THEN
        RETURN jsonb_build_object('ok', false, 'error', 'Dados inválidos para recuperação de conta.');
    END IF;

    PERFORM set_config('app.trusted_rpc', 'true', true);

    SELECT * INTO v_seller
      FROM public.sellers
     WHERE right(regexp_replace(contact, '[^0-9]', '', 'g'), 9) = right(v_old_digits, 9)
     ORDER BY updated_at DESC
     LIMIT 1
     FOR UPDATE;

    IF NOT FOUND THEN
        RETURN jsonb_build_object('ok', false, 'error', 'Número anterior ou código de acesso incorretos.');
    END IF;

    INSERT INTO public.seller_secrets(device_id, pin_salt, pin_hash, failed_attempts, locked_until, updated_at)
    VALUES (v_seller.device_id, encode(gen_random_bytes(24), 'hex'), '', 0, 0, v_now)
    ON CONFLICT (device_id) DO NOTHING;

    SELECT * INTO v_secret FROM public.seller_secrets WHERE device_id = v_seller.device_id FOR UPDATE;
    IF v_secret.locked_until > v_now THEN
        RETURN jsonb_build_object('ok', false, 'error', 'Muitas tentativas incorretas. Aguarde 15 minutos.');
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

    -- Se o número mudou, impedir conflito com outra conta existente
    IF right(v_new_digits, 9) <> right(v_old_digits, 9) AND EXISTS (
        SELECT 1 FROM public.sellers
         WHERE device_id <> v_seller.device_id
           AND right(regexp_replace(contact, '[^0-9]', '', 'g'), 9) = right(v_new_digits, 9)
    ) THEN
        RETURN jsonb_build_object('ok', false, 'error', 'O novo número já está associado a outra conta Konexão.');
    END IF;

    v_salt := encode(gen_random_bytes(24), 'hex');
    v_computed := encode(sha256(convert_to(v_salt || ':' || v_pin_hash, 'UTF8')), 'hex');
    v_raw_secret := encode(gen_random_bytes(32), 'hex');
    v_dev_salt := encode(gen_random_bytes(24), 'hex');

    UPDATE public.sellers
       SET contact = v_new_clean,
           updated_at = v_now
     WHERE device_id = v_seller.device_id
     RETURNING * INTO v_seller;

    UPDATE public.seller_secrets
       SET pin_salt = v_salt,
           pin_hash = v_computed,
           device_secret_salt = v_dev_salt,
           device_secret_hash = encode(sha256(convert_to(v_dev_salt || ':' || v_raw_secret, 'UTF8')), 'hex'),
           failed_attempts = 0,
           locked_until = 0,
           updated_at = v_now
     WHERE device_id = v_seller.device_id;

    RETURN jsonb_build_object(
        'ok', true,
        'device_secret', v_raw_secret,
        'seller', to_jsonb(v_seller) - 'access_code' - 'pin_hash' - 'bi_number_hash'
    );
END;
$$;

GRANT EXECUTE ON FUNCTION public.complete_account_recovery(text, text, text, text) TO anon, authenticated;

NOTIFY pgrst, 'reload schema';
NOTIFY pgrst, 'reload config';
