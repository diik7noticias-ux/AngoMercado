-- ============================================================================
-- TRILHO B — SEGURANÇA DE CADASTRO, VERIFICAÇÃO DE DOCUMENTOS E RECUPERAÇÃO
-- Execute no SQL Editor do Supabase.
-- ============================================================================

-- 1. Tornar o bucket de documentos privados (BI, Selfie, NIF, Empresa, Comprovativos)
UPDATE storage.buckets
SET public = false
WHERE id = 'verification-docs';

DROP POLICY IF EXISTS "storage_public_all" ON storage.objects;
DROP POLICY IF EXISTS "product_media_public_all" ON storage.objects;
DROP POLICY IF EXISTS "verification_docs_upload_only" ON storage.objects;

-- Fotos de produtos, avatares e comunidade continuam acessíveis publicamente para leitura
CREATE POLICY "product_media_public_all"
ON storage.objects
FOR ALL
USING (bucket_id = 'product-media')
WITH CHECK (bucket_id = 'product-media');

-- Documentos de verificação: permite APENAS envio (INSERT) para o servidor analisar;
-- leitura/apagamento direto por anon fica bloqueado (Edge Functions usam service_role).
CREATE POLICY "verification_docs_upload_only"
ON storage.objects
FOR INSERT
WITH CHECK (bucket_id = 'verification-docs');

-- 2. Endurecer o trigger guard_sellers_mutations:
--    - Bloqueia auto-promoção para VERIFIED ou COMPANY via REST direto
--    - Bloqueia alteração direta de bi_status para VERIFIED
--    - Aplica a regra de 30 dias para alterações sensíveis no SERVIDOR
--    - Protege document_expires_at, verification_bonus_granted e wallet_balance_kz
CREATE OR REPLACE FUNCTION public.guard_sellers_mutations()
RETURNS trigger
LANGUAGE plpgsql
SET search_path = public
AS $$
DECLARE
    v_now BIGINT := (extract(epoch from now()) * 1000)::bigint;
    v_cooldown_ms BIGINT := 30::bigint * 24 * 60 * 60 * 1000;
    v_sensitive_changed BOOLEAN := false;
BEGIN
    IF current_setting('app.trusted_rpc', true) = 'true' THEN
        RETURN new;
    END IF;

    IF tg_op = 'INSERT' THEN
        new.wallet_balance_kz := 0;
        new.verification_bonus_granted := false;
        new.referred_by := '';
        -- Apenas BASIC ou STORE (pendente de verificação) podem ser criados diretamente
        IF upper(coalesce(new.seller_tier, 'BASIC')) IN ('STORE', 'COMPANY') THEN
            new.seller_tier := 'STORE';
        ELSE
            new.seller_tier := 'BASIC';
        END IF;
        IF upper(coalesce(new.bi_status, 'NONE')) = 'VERIFIED' THEN
            new.bi_status := 'NONE';
        END IF;
        new.document_expires_at := 0;
    ELSIF tg_op = 'UPDATE' THEN
        new.wallet_balance_kz := old.wallet_balance_kz;
        new.verification_bonus_granted := old.verification_bonus_granted;
        new.referred_by := old.referred_by;
        new.access_code := old.access_code;
        new.document_expires_at := old.document_expires_at;

        -- Impede auto-verificação de BI ou escalada de nível via REST
        IF old.bi_status <> 'VERIFIED' AND new.bi_status = 'VERIFIED' THEN
            new.bi_status := old.bi_status;
        END IF;
        IF new.seller_tier <> old.seller_tier
           AND upper(coalesce(new.seller_tier, '')) IN ('VERIFIED', 'COMPANY') THEN
            new.seller_tier := old.seller_tier;
        END IF;

        -- Impede extensão gratuita de plano
        IF old.plan_expires_at <> new.plan_expires_at AND new.plan_expires_at > old.plan_expires_at THEN
            new.plan_expires_at := old.plan_expires_at;
            new.plan_type := old.plan_type;
        END IF;

        -- Regra de 30 dias no servidor (nome, contacto, localização)
        v_sensitive_changed :=
            coalesce(new.name, '') <> coalesce(old.name, '') OR
            coalesce(new.contact, '') <> coalesce(old.contact, '') OR
            coalesce(new.origin_province, '') <> coalesce(old.origin_province, '') OR
            coalesce(new.origin_municipality, '') <> coalesce(old.origin_municipality, '') OR
            coalesce(new.target_province, '') <> coalesce(old.target_province, '') OR
            coalesce(new.target_municipality, '') <> coalesce(old.target_municipality, '');

        IF v_sensitive_changed THEN
            IF coalesce(old.last_sensitive_edit_at, 0) > 0
               AND (v_now - old.last_sensitive_edit_at) < v_cooldown_ms THEN
                new.name := old.name;
                new.contact := old.contact;
                new.origin_province := old.origin_province;
                new.origin_municipality := old.origin_municipality;
                new.target_province := old.target_province;
                new.target_municipality := old.target_municipality;
                new.last_sensitive_edit_at := old.last_sensitive_edit_at;
            ELSE
                new.last_sensitive_edit_at := v_now;
            END IF;
        ELSE
            new.last_sensitive_edit_at := old.last_sensitive_edit_at;
        END IF;
    END IF;
    RETURN new;
END;
$$;

-- 3. Coluna document_expires_at (se ainda não existir)
ALTER TABLE public.sellers
ADD COLUMN IF NOT EXISTS document_expires_at bigint NOT NULL DEFAULT 0;

-- 4. RPC atómica chamada exclusivamente pela Edge Function verify-document-ai (service_role)
CREATE OR REPLACE FUNCTION public.finalize_ai_document_verification(
    p_device_id text,
    p_target_tier text,
    p_status text,
    p_bi_number text default '',
    p_company_nif text default '',
    p_ai_summary text default '',
    p_rejection_reason text default '',
    p_document_expires_at bigint default 0
)
RETURNS jsonb
LANGUAGE plpgsql
SECURITY DEFINER
SET search_path = public
AS $$
DECLARE
    v_seller public.sellers%rowtype;
    v_now bigint := (extract(epoch from now()) * 1000)::bigint;
    v_tier text := upper(trim(coalesce(p_target_tier, 'VERIFIED')));
    v_status text := upper(trim(coalesce(p_status, 'PENDING')));
    v_bonus bigint := 0;
    v_new_balance bigint := 0;
    v_tx_id text := 'tx_bonus_' || substr(md5(random()::text || v_now::text), 1, 10);
    v_notif_id text := 'notif_doc_' || substr(md5(random()::text || (v_now + 1)::text), 1, 10);
    v_expiry bigint := CASE WHEN coalesce(p_document_expires_at, 0) > 0 THEN p_document_expires_at ELSE (v_now + 5::bigint * 365 * 86400000) END;
BEGIN
    IF v_tier NOT IN ('VERIFIED', 'STORE', 'COMPANY') THEN
        v_tier := 'VERIFIED';
    END IF;
    IF v_status NOT IN ('VERIFIED', 'PENDING', 'REJECTED') THEN
        v_status := 'PENDING';
    END IF;

    PERFORM set_config('app.trusted_rpc', 'true', true);

    SELECT * INTO v_seller FROM public.sellers WHERE device_id = p_device_id FOR UPDATE;
    IF NOT FOUND THEN
        RETURN jsonb_build_object('ok', false, 'error', 'Conta não encontrada.');
    END IF;

    IF v_status = 'VERIFIED' THEN
        IF coalesce(v_seller.verification_bonus_granted, false) = false THEN
            v_bonus := 300;
        END IF;
        v_new_balance := coalesce(v_seller.wallet_balance_kz, 0) + v_bonus;

        UPDATE public.sellers
        SET seller_tier = v_tier,
            account_type = CASE WHEN v_tier IN ('STORE', 'COMPANY') THEN 'STORE' ELSE 'PERSON' END,
            bi_number = COALESCE(NULLIF(trim(p_bi_number), ''), bi_number),
            company_nif = COALESCE(NULLIF(regexp_replace(coalesce(p_company_nif, ''), '\D', '', 'g'), ''), company_nif),
            bi_status = 'VERIFIED',
            bi_rejection_reason = '',
            ai_verification_summary = public.sanitize_clean_text(p_ai_summary, 700),
            -- Privacidade: limpa referências dos ficheiros após verificação com sucesso
            bi_photo_path = '',
            bi_back_photo_path = '',
            selfie_photo_path = '',
            document_expires_at = v_expiry,
            wallet_balance_kz = v_new_balance,
            verification_bonus_granted = true,
            updated_at = v_now
        WHERE device_id = v_seller.device_id;

        IF v_bonus > 0 THEN
            INSERT INTO public.wallet_transactions(id, device_id, type, amount_kz, description, created_at)
            VALUES (v_tx_id, v_seller.device_id, 'BONUS', v_bonus, 'Bónus de Conta Verificada (+300 DT)', v_now);
        END IF;

        INSERT INTO public.app_notifications(id, device_id, title, message, category, is_read, created_at)
        VALUES (
            v_notif_id,
            v_seller.device_id,
            'Conta Verificada com Sucesso!',
            'Os seus documentos foram validados e apagados com segurança. Apenas os dados e a validade foram guardados.',
            'BI',
            false,
            v_now
        );

        RETURN jsonb_build_object('ok', true, 'status', 'VERIFIED', 'new_balance', v_new_balance, 'bonus_granted', (v_bonus > 0), 'document_expires_at', v_expiry);
    ELSE
        UPDATE public.sellers
        SET bi_number = COALESCE(NULLIF(trim(p_bi_number), ''), bi_number),
            company_nif = COALESCE(NULLIF(regexp_replace(coalesce(p_company_nif, ''), '\D', '', 'g'), ''), company_nif),
            bi_status = v_status,
            bi_rejection_reason = CASE WHEN v_status = 'REJECTED' THEN public.sanitize_clean_text(p_rejection_reason, 200) ELSE '' END,
            ai_verification_summary = public.sanitize_clean_text(p_ai_summary, 700),
            bi_photo_path = CASE WHEN v_status = 'REJECTED' THEN '' ELSE bi_photo_path END,
            bi_back_photo_path = CASE WHEN v_status = 'REJECTED' THEN '' ELSE bi_back_photo_path END,
            selfie_photo_path = CASE WHEN v_status = 'REJECTED' THEN '' ELSE selfie_photo_path END,
            document_expires_at = v_expiry,
            updated_at = v_now
        WHERE device_id = v_seller.device_id;

        RETURN jsonb_build_object('ok', true, 'status', v_status, 'document_expires_at', v_expiry);
    END IF;
END;
$$;

-- Apenas o servidor (service_role) pode invocar finalize_ai_document_verification
REVOKE EXECUTE ON FUNCTION public.finalize_ai_document_verification(text, text, text, text, text, text, text, bigint) FROM PUBLIC, anon, authenticated;

-- 5. RPC segura para recuperação de conta via código de acesso (sem código mestre hardcoded!)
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

    SELECT * INTO v_secret FROM public.seller_secrets WHERE device_id = v_seller.device_id FOR UPDATE;
    IF FOUND AND v_secret.locked_until > v_now THEN
        RETURN jsonb_build_object('ok', false, 'error', 'Muitas tentativas incorretas. Aguarde 15 minutos.');
    END IF;

    IF coalesce(v_seller.access_code, '') = '' OR upper(v_seller.access_code) <> v_code THEN
        IF FOUND THEN
            UPDATE public.seller_secrets
            SET failed_attempts = failed_attempts + 1,
                locked_until = CASE WHEN failed_attempts + 1 >= 5 THEN v_now + 900000 ELSE 0 END,
                updated_at = v_now
            WHERE device_id = v_seller.device_id;
        END IF;
        RETURN jsonb_build_object('ok', false, 'error', 'Número anterior ou código de acesso incorretos.');
    END IF;

    v_salt := substr(md5(random()::text || clock_timestamp()::text || v_seller.device_id), 1, 24);
    v_computed := encode(sha256(convert_to(v_salt || ':' || v_pin_hash, 'UTF8')), 'hex');

    UPDATE public.sellers
    SET contact = v_new_clean,
        updated_at = v_now
    WHERE device_id = v_seller.device_id
    RETURNING * INTO v_seller;

    INSERT INTO public.seller_secrets(device_id, pin_salt, pin_hash, failed_attempts, locked_until, updated_at)
    VALUES (v_seller.device_id, v_salt, v_computed, 0, 0, v_now)
    ON CONFLICT (device_id) DO UPDATE
    SET pin_salt = excluded.pin_salt,
        pin_hash = excluded.pin_hash,
        failed_attempts = 0,
        locked_until = 0,
        updated_at = v_now;

    RETURN jsonb_build_object('ok', true, 'seller', to_jsonb(v_seller));
END;
$$;

GRANT EXECUTE ON FUNCTION public.complete_account_recovery(text, text, text, text) TO anon, authenticated;

-- 6. RPC de login seguro via código de acesso (evita expor access_code no cliente)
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

    SELECT * INTO v_secret FROM public.seller_secrets WHERE device_id = v_seller.device_id FOR UPDATE;
    IF FOUND AND v_secret.locked_until > v_now THEN
        RETURN jsonb_build_object('ok', false, 'locked', true, 'error', 'Muitas tentativas incorretas. Aguarde 15 minutos.');
    END IF;

    IF coalesce(v_seller.access_code, '') = '' OR upper(v_seller.access_code) <> v_code THEN
        IF FOUND THEN
            UPDATE public.seller_secrets
            SET failed_attempts = failed_attempts + 1,
                locked_until = CASE WHEN failed_attempts + 1 >= 5 THEN v_now + 900000 ELSE 0 END,
                updated_at = v_now
            WHERE device_id = v_seller.device_id;
        END IF;
        RETURN jsonb_build_object('ok', false, 'error', 'Código de acesso incorreto ou conta não encontrada.');
    END IF;

    IF FOUND THEN
        UPDATE public.seller_secrets SET failed_attempts = 0, locked_until = 0, updated_at = v_now WHERE device_id = v_seller.device_id;
    END IF;

    RETURN jsonb_build_object('ok', true, 'seller', to_jsonb(v_seller));
END;
$$;

GRANT EXECUTE ON FUNCTION public.verify_seller_access_code(text, text) TO anon, authenticated;

-- 7. Atualiza approve_bi_and_grant_bonus para limpar caminhos e preservar tier (VERIFIED, STORE ou COMPANY)
CREATE OR REPLACE FUNCTION public.approve_bi_and_grant_bonus(
    p_device_id text,
    p_admin_email text default '',
    p_admin_password_hash text default ''
)
RETURNS jsonb
LANGUAGE plpgsql
SECURITY DEFINER
SET search_path = public
AS $$
DECLARE
    v_seller public.sellers%rowtype;
    v_now bigint := (extract(epoch from now()) * 1000)::bigint;
    v_bonus bigint := 0;
    v_new_balance bigint := 0;
    v_target_tier text;
    v_tx_id text := 'tx_bonus_' || substr(md5(random()::text || v_now::text), 1, 10);
    v_notif_id text := 'notif_bi_' || substr(md5(random()::text || (v_now + 1)::text), 1, 10);
    v_expiry bigint := v_now + (5::bigint * 365 * 86400000);
BEGIN
    IF NOT public.verify_admin_permission(p_admin_email, p_admin_password_hash, 'BI') THEN
        RETURN jsonb_build_object('ok', false, 'error', 'Sessão ou permissão administrativa inválida.');
    END IF;

    PERFORM set_config('app.trusted_rpc', 'true', true);

    SELECT * INTO v_seller FROM public.sellers WHERE device_id = p_device_id FOR UPDATE;
    IF NOT FOUND THEN
        RETURN jsonb_build_object('ok', false, 'error', 'Utilizador não encontrado.');
    END IF;

    v_target_tier := CASE
        WHEN upper(coalesce(v_seller.seller_tier, '')) = 'COMPANY' THEN 'COMPANY'
        WHEN upper(coalesce(v_seller.seller_tier, '')) = 'STORE' OR upper(coalesce(v_seller.account_type, '')) = 'STORE' THEN 'STORE'
        ELSE 'VERIFIED'
    END;

    IF coalesce(v_seller.verification_bonus_granted, false) = false THEN
        v_bonus := 300;
    END IF;
    v_new_balance := coalesce(v_seller.wallet_balance_kz, 0) + v_bonus;

    UPDATE public.sellers
    SET seller_tier = v_target_tier,
        bi_status = 'VERIFIED',
        bi_rejection_reason = '',
        bi_photo_path = '',
        bi_back_photo_path = '',
        selfie_photo_path = '',
        document_expires_at = CASE WHEN coalesce(document_expires_at, 0) > v_now THEN document_expires_at ELSE v_expiry END,
        wallet_balance_kz = v_new_balance,
        verification_bonus_granted = true,
        updated_at = v_now
    WHERE device_id = v_seller.device_id;

    IF v_bonus > 0 THEN
        INSERT INTO public.wallet_transactions(id, device_id, type, amount_kz, description, created_at)
        VALUES (v_tx_id, v_seller.device_id, 'BONUS', v_bonus, 'Bónus de Conta Verificada (+300 DT)', v_now);
    END IF;

    INSERT INTO public.app_notifications(id, device_id, title, message, category, is_read, created_at)
    VALUES (
        v_notif_id,
        v_seller.device_id,
        'Conta Verificada + 300 DT!',
        'Os seus documentos foram validados e eliminados por privacidade! Recebeu 300 DT na carteira e o selo de verificação.',
        'BI',
        false,
        v_now
    );

    RETURN jsonb_build_object('ok', true, 'new_balance', v_new_balance, 'bonus_granted', (v_bonus > 0), 'seller_tier', v_target_tier);
END;
$$;

-- 8. View pública segura sem expor access_code, pin_hash, bi_number ou company_nif
CREATE OR REPLACE VIEW public.public_sellers_directory AS
SELECT
    device_id,
    account_number,
    seller_tier,
    account_type,
    name,
    bio,
    origin_province,
    origin_municipality,
    target_province,
    target_municipality,
    avatar_path,
    bi_status,
    connections_count,
    marital_status,
    updated_at
FROM public.sellers;

GRANT SELECT ON public.public_sellers_directory TO anon, authenticated;

NOTIFY pgrst, 'reload schema';
