-- ============================================================================
-- TRILHO C — FILA DE ADMIN MULTI-DISPOSITIVO, AUDITORIA PERMANENTE E IA RECOMENDA
-- Execute no SQL Editor do Supabase (após trilho_b_seguranca_verificacao.sql).
-- ============================================================================

-- 1. Novas colunas para recomendação da IA, categoria alvo e mapa completo de documentos
ALTER TABLE public.sellers ADD COLUMN IF NOT EXISTS document_expires_at bigint NOT NULL DEFAULT 0;
ALTER TABLE public.sellers ADD COLUMN IF NOT EXISTS ai_recommendation text NOT NULL DEFAULT '';
ALTER TABLE public.sellers ADD COLUMN IF NOT EXISTS ai_confidence double precision NOT NULL DEFAULT 0;
ALTER TABLE public.sellers ADD COLUMN IF NOT EXISTS ai_reason text NOT NULL DEFAULT '';
ALTER TABLE public.sellers ADD COLUMN IF NOT EXISTS target_verification_tier text NOT NULL DEFAULT '';
ALTER TABLE public.sellers ADD COLUMN IF NOT EXISTS document_paths_json text NOT NULL DEFAULT '{}';

-- 2. Reforça guard_sellers_mutations para proteger campos de IA e auditoria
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
        IF upper(coalesce(new.seller_tier, 'BASIC')) IN ('STORE', 'COMPANY') THEN
            new.seller_tier := 'STORE';
        ELSE
            new.seller_tier := 'BASIC';
        END IF;
        IF upper(coalesce(new.bi_status, 'NONE')) = 'VERIFIED' THEN
            new.bi_status := 'NONE';
        END IF;
        new.document_expires_at := 0;
        new.ai_recommendation := '';
        new.ai_confidence := 0;
        new.ai_reason := '';
        new.target_verification_tier := '';
        new.document_paths_json := '{}';
    ELSIF tg_op = 'UPDATE' THEN
        new.wallet_balance_kz := old.wallet_balance_kz;
        new.verification_bonus_granted := old.verification_bonus_granted;
        new.referred_by := old.referred_by;
        new.access_code := old.access_code;
        new.document_expires_at := old.document_expires_at;
        new.ai_recommendation := old.ai_recommendation;
        new.ai_confidence := old.ai_confidence;
        new.ai_reason := old.ai_reason;
        new.target_verification_tier := old.target_verification_tier;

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

-- 3. Atualiza finalize_ai_document_verification (chamada apenas por service_role via Edge Function):
--    - Estado final é SEMPRE 'PENDING' (IA apenas recomenda; Admin confirma sempre)
--    - Mantém todos os caminhos no Storage e na tabela (auditoria permanente)
DROP FUNCTION IF EXISTS public.finalize_ai_document_verification(text, text, text, text, text, text, text, bigint);
CREATE OR REPLACE FUNCTION public.finalize_ai_document_verification(
    p_device_id text,
    p_target_tier text,
    p_status text default 'PENDING',
    p_bi_number text default '',
    p_company_nif text default '',
    p_ai_summary text default '',
    p_ai_recommendation text default 'MANUAL_REVIEW',
    p_ai_confidence double precision default 0,
    p_ai_reason text default '',
    p_document_paths_json text default '{}',
    p_bi_photo_path text default '',
    p_bi_back_photo_path text default '',
    p_selfie_photo_path text default '',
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
    v_rec text := upper(trim(coalesce(p_ai_recommendation, 'MANUAL_REVIEW')));
    v_conf double precision := least(1.0, greatest(0.0, coalesce(p_ai_confidence, 0)));
    v_notif_id text := 'notif_doc_' || substr(md5(random()::text || (v_now + 1)::text), 1, 10);
    v_expiry bigint := CASE WHEN coalesce(p_document_expires_at, 0) > 0 THEN p_document_expires_at ELSE (v_now + 5::bigint * 365 * 86400000) END;
BEGIN
    IF v_tier NOT IN ('VERIFIED', 'STORE', 'COMPANY') THEN
        v_tier := 'VERIFIED';
    END IF;
    IF v_rec NOT IN ('APPROVE', 'REJECT', 'MANUAL_REVIEW') THEN
        v_rec := 'MANUAL_REVIEW';
    END IF;

    PERFORM set_config('app.trusted_rpc', 'true', true);

    SELECT * INTO v_seller FROM public.sellers WHERE device_id = p_device_id FOR UPDATE;
    IF NOT FOUND THEN
        RETURN jsonb_build_object('ok', false, 'error', 'Conta não encontrada.');
    END IF;

    UPDATE public.sellers
    SET target_verification_tier = v_tier,
        bi_number = COALESCE(NULLIF(trim(p_bi_number), ''), bi_number),
        company_nif = COALESCE(NULLIF(regexp_replace(coalesce(p_company_nif, ''), '\D', '', 'g'), ''), company_nif),
        -- Regra: IA recomenda, Admin decide sempre
        bi_status = 'PENDING',
        bi_rejection_reason = '',
        ai_verification_summary = public.sanitize_clean_text(p_ai_summary, 700),
        ai_recommendation = v_rec,
        ai_confidence = v_conf,
        ai_reason = public.sanitize_clean_text(p_ai_reason, 350),
        -- Auditoria: mantém todos os caminhos guardados
        bi_photo_path = COALESCE(NULLIF(trim(p_bi_photo_path), ''), bi_photo_path),
        bi_back_photo_path = COALESCE(NULLIF(trim(p_bi_back_photo_path), ''), bi_back_photo_path),
        selfie_photo_path = COALESCE(NULLIF(trim(p_selfie_photo_path), ''), selfie_photo_path),
        document_paths_json = COALESCE(NULLIF(trim(p_document_paths_json), ''), document_paths_json),
        document_expires_at = v_expiry,
        updated_at = v_now
    WHERE device_id = v_seller.device_id;

    INSERT INTO public.app_notifications(id, device_id, title, message, category, is_read, created_at)
    VALUES (
        v_notif_id,
        v_seller.device_id,
        'Documentos em Análise',
        'Os seus documentos foram recebidos e avaliados pela verificação inicial. Um administrador irá confirmar em breve.',
        'BI',
        false,
        v_now
    );

    RETURN jsonb_build_object(
        'ok', true,
        'status', 'PENDING',
        'target_verification_tier', v_tier,
        'ai_recommendation', v_rec,
        'ai_confidence', v_conf,
        'document_expires_at', v_expiry
    );
END;
$$;

REVOKE EXECUTE ON FUNCTION public.finalize_ai_document_verification(
    text, text, text, text, text, text, text, double precision, text, text, text, text, text, bigint
) FROM PUBLIC, anon, authenticated;

-- 4. RPC para o Painel Admin listar TODOS os pedidos pendentes de qualquer telemóvel
CREATE OR REPLACE FUNCTION public.get_pending_verifications(
    p_admin_email text,
    p_admin_hash text
)
RETURNS jsonb
LANGUAGE plpgsql
SECURITY DEFINER
SET search_path = public
AS $$
DECLARE
    v_items jsonb := '[]'::jsonb;
BEGIN
    IF NOT public.verify_admin_permission(p_admin_email, p_admin_hash, 'BI') THEN
        RETURN jsonb_build_object('ok', false, 'error', 'Sessão ou permissão administrativa inválida.');
    END IF;

    SELECT coalesce(
        jsonb_agg(
            jsonb_build_object(
                'device_id', s.device_id,
                'name', s.name,
                'contact', s.contact,
                'bi_number', s.bi_number,
                'company_nif', s.company_nif,
                'seller_tier', s.seller_tier,
                'target_verification_tier', COALESCE(NULLIF(s.target_verification_tier, ''), s.seller_tier),
                'bi_status', s.bi_status,
                'submitted_at', s.updated_at,
                'bi_photo_path', s.bi_photo_path,
                'bi_back_photo_path', s.bi_back_photo_path,
                'selfie_photo_path', s.selfie_photo_path,
                'document_paths_json', s.document_paths_json,
                'ai_recommendation', COALESCE(NULLIF(s.ai_recommendation, ''), 'MANUAL_REVIEW'),
                'ai_confidence', COALESCE(s.ai_confidence, 0),
                'ai_reason', COALESCE(s.ai_reason, ''),
                'ai_verification_summary', COALESCE(s.ai_verification_summary, ''),
                'document_expires_at', s.document_expires_at,
                'signed_bi_front', null,
                'signed_bi_back', null,
                'signed_selfie', null
            )
            ORDER BY s.updated_at DESC
        ),
        '[]'::jsonb
    )
    INTO v_items
    FROM public.sellers s
    WHERE upper(coalesce(s.bi_status, '')) = 'PENDING';

    RETURN jsonb_build_object('ok', true, 'items', v_items);
END;
$$;

GRANT EXECUTE ON FUNCTION public.get_pending_verifications(text, text) TO anon, authenticated;

-- 5. Atualiza approve_bi_and_grant_bonus:
--    - Promove para target_verification_tier ('VERIFIED' | 'STORE' | 'COMPANY')
--    - NÃO apaga os ficheiros nem limpa os caminhos (auditoria permanente)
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
        WHEN upper(coalesce(v_seller.target_verification_tier, '')) IN ('VERIFIED', 'STORE', 'COMPANY')
            THEN upper(v_seller.target_verification_tier)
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
        account_type = CASE WHEN v_target_tier IN ('STORE', 'COMPANY') THEN 'STORE' ELSE 'PERSON' END,
        bi_status = 'VERIFIED',
        bi_rejection_reason = '',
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
        'Os seus documentos foram confirmados pela administração! Recebeu 300 DT na carteira e o selo da sua conta.',
        'BI',
        false,
        v_now
    );

    RETURN jsonb_build_object('ok', true, 'new_balance', v_new_balance, 'bonus_granted', (v_bonus > 0), 'seller_tier', v_target_tier);
END;
$$;

-- 6. Atualiza reject_bi_secure: NÃO apaga ficheiros/caminhos (mantém no Storage para auditoria)
CREATE OR REPLACE FUNCTION public.reject_bi_secure(
    p_device_id text,
    p_reason text,
    p_admin_email text,
    p_admin_password_hash text
)
RETURNS jsonb
LANGUAGE plpgsql
SECURITY DEFINER
SET search_path = public
AS $$
DECLARE
    v_now bigint := (extract(epoch from now()) * 1000)::bigint;
    v_clean_reason text := coalesce(nullif(public.sanitize_clean_text(p_reason, 200), ''), 'Foto do BI ilegível ou selfie não coincide.');
    v_notif_id text := 'notif_rej_' || substr(md5(random()::text || v_now::text), 1, 10);
BEGIN
    IF NOT public.verify_admin_permission(p_admin_email, p_admin_password_hash, 'BI') THEN
        RETURN jsonb_build_object('ok', false, 'error', 'Sessão ou permissão administrativa inválida.');
    END IF;

    PERFORM set_config('app.trusted_rpc', 'true', true);

    UPDATE public.sellers
    SET bi_status = 'REJECTED',
        bi_rejection_reason = v_clean_reason,
        updated_at = v_now
    WHERE device_id = p_device_id;

    INSERT INTO public.app_notifications(id, device_id, title, message, category, is_read, created_at)
    VALUES (
        v_notif_id,
        p_device_id,
        'Verificação Recusada',
        'Motivo: ' || v_clean_reason || '. Pode capturar novas fotos nítidas com a câmara no seu perfil.',
        'BI',
        false,
        v_now
    );

    RETURN jsonb_build_object('ok', true);
END;
$$;

-- 7. RPC privada (service_role) para quando o próprio utilizador pede "Apagar os meus documentos"
CREATE OR REPLACE FUNCTION public.clear_my_verification_docs_meta(
    p_device_id text,
    p_pin_hash text
)
RETURNS jsonb
LANGUAGE plpgsql
SECURITY DEFINER
SET search_path = public
AS $$
DECLARE
    v_seller public.sellers%rowtype;
    v_secret public.seller_secrets%rowtype;
    v_pin text := lower(trim(coalesce(p_pin_hash, '')));
    v_computed text;
    v_now bigint := (extract(epoch from now()) * 1000)::bigint;
    v_paths text[];
BEGIN
    IF coalesce(trim(p_device_id), '') = '' OR length(v_pin) <> 64 THEN
        RETURN jsonb_build_object('ok', false, 'error', 'Credenciais inválidas.');
    END IF;

    SELECT * INTO v_seller FROM public.sellers WHERE device_id = p_device_id FOR UPDATE;
    IF NOT FOUND THEN
        RETURN jsonb_build_object('ok', false, 'error', 'Conta não encontrada.');
    END IF;

    SELECT * INTO v_secret FROM public.seller_secrets WHERE device_id = p_device_id;
    IF FOUND THEN
        v_computed := encode(sha256(convert_to(v_secret.pin_salt || ':' || v_pin, 'UTF8')), 'hex');
        IF v_computed <> v_secret.pin_hash THEN
            RETURN jsonb_build_object('ok', false, 'error', 'PIN de segurança inválido.');
        END IF;
    ELSIF coalesce(v_seller.pin_hash, '') = '' OR lower(v_seller.pin_hash) <> v_pin THEN
        RETURN jsonb_build_object('ok', false, 'error', 'PIN de segurança inválido.');
    END IF;

    v_paths := ARRAY(
        SELECT p FROM unnest(ARRAY[v_seller.bi_photo_path, v_seller.bi_back_photo_path, v_seller.selfie_photo_path]) AS p
        WHERE coalesce(trim(p), '') <> ''
    );

    PERFORM set_config('app.trusted_rpc', 'true', true);

    UPDATE public.sellers
    SET bi_photo_path = '',
        bi_back_photo_path = '',
        selfie_photo_path = '',
        document_paths_json = '{}',
        updated_at = v_now
    WHERE device_id = p_device_id;

    RETURN jsonb_build_object('ok', true, 'removed_paths', to_jsonb(v_paths));
END;
$$;

REVOKE EXECUTE ON FUNCTION public.clear_my_verification_docs_meta(text, text) FROM PUBLIC, anon, authenticated;

NOTIFY pgrst, 'reload schema';
