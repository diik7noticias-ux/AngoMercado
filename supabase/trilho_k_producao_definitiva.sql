-- ═════════════════════════════════════════════════════════════════════════════
-- TRILHO K — PRONTIDÃO DEFINITIVA PARA PRODUÇÃO E ESCALA (KONEXÃO)
-- Execute este script completo no SQL Editor do Supabase.
-- 100% seguro e idempotente (pode re-executar sem perder dados).
--
-- O que este script resolve:
--   1. Propriedade real em public.products (seller_device_id + sponsor_scope + backfill)
--   2. Unicidade de número de telefone no registo (upsert_my_seller_profile)
--   3. Eliminação/edição/renovação autenticada de produtos (delete_my_product_rpc, update_my_product_rpc)
--   4. Impulsionamento atómico na carteira para Mercado e Feed Social (boost_item_with_wallet_rpc)
--      + suporte a produtos legados em sponsor_product_with_wallet
--   5. Chat sem congelamento após 250 mensagens (get_messages retorna as 400 mais recentes em ordem)
--      + get_my_conversations até 250 conversas
--   6. Conexões até 5.000 utilizadores + índices B-tree prefixo/reverso (get_my_connections_v2)
--   7. Lookup seguro de conta para transferências DT (find_seller_by_account_rpc)
--   8. Notificações seguras via RPC com proteção anti-spoofing (push/read/delete)
-- ═════════════════════════════════════════════════════════════════════════════

-- ─── 1. COLUNAS E BACKFILL EM PRODUCTS ────────────────────────────────────────
ALTER TABLE public.products ADD COLUMN IF NOT EXISTS seller_device_id text NOT NULL DEFAULT '';
ALTER TABLE public.products ADD COLUMN IF NOT EXISTS sponsor_scope text NOT NULL DEFAULT 'LOCAL';

UPDATE public.products p
   SET seller_device_id = s.device_id
  FROM (
      SELECT DISTINCT ON (right(regexp_replace(coalesce(contact, ''), '[^0-9]', '', 'g'), 9))
             device_id,
             right(regexp_replace(coalesce(contact, ''), '[^0-9]', '', 'g'), 9) AS phone9
        FROM public.sellers
       WHERE length(regexp_replace(coalesce(contact, ''), '[^0-9]', '', 'g')) >= 9
       ORDER BY right(regexp_replace(coalesce(contact, ''), '[^0-9]', '', 'g'), 9), updated_at DESC
  ) s
 WHERE trim(coalesce(p.seller_device_id, '')) = ''
   AND length(regexp_replace(coalesce(p.seller_contact, ''), '[^0-9]', '', 'g')) >= 9
   AND right(regexp_replace(coalesce(p.seller_contact, ''), '[^0-9]', '', 'g'), 9) = s.phone9;

-- ─── 2. ÍNDICES DE PERFORMANCE PARA ESCALA ───────────────────────────────────
CREATE INDEX IF NOT EXISTS idx_sellers_phone9
    ON public.sellers ((right(regexp_replace(coalesce(contact, ''), '[^0-9]', '', 'g'), 9)), updated_at DESC);
CREATE INDEX IF NOT EXISTS idx_sellers_acct_upper
    ON public.sellers (upper(account_number));
CREATE INDEX IF NOT EXISTS idx_products_seller_device
    ON public.products (seller_device_id);
CREATE INDEX IF NOT EXISTS idx_products_active_feed
    ON public.products (expires_at DESC, is_featured DESC, created_at DESC);
CREATE INDEX IF NOT EXISTS idx_feed_posts_active_feed
    ON public.feed_posts (expires_at DESC, is_featured DESC, created_at DESC);
CREATE INDEX IF NOT EXISTS idx_user_connections_id_pattern
    ON public.user_connections (id text_pattern_ops);
CREATE INDEX IF NOT EXISTS idx_user_connections_id_rev_pattern
    ON public.user_connections ((reverse(id)) text_pattern_ops);
CREATE INDEX IF NOT EXISTS idx_app_notifications_dev_created
    ON public.app_notifications (device_id, created_at DESC);
CREATE INDEX IF NOT EXISTS idx_messages_conv_created_desc
    ON public.messages (conversation_id, created_at DESC);

-- ─── 3. UNICIDADE DE TELEFONE NO REGISTO E ATUALIZAÇÃO DE PERFIL ─────────────
CREATE OR REPLACE FUNCTION public.upsert_my_seller_profile(
    p_payload jsonb,
    p_pin_hash text DEFAULT '',
    p_device_secret text DEFAULT ''
)
RETURNS jsonb
LANGUAGE plpgsql
SECURITY DEFINER
SET search_path = public
AS $$
DECLARE
    v_dev text := trim(coalesce(p_payload->>'device_id', ''));
    v_exists boolean := false;
    v_verify jsonb;
    v_pin text := lower(trim(coalesce(p_payload->>'pin_hash', p_pin_hash, '')));
    v_phone_raw text := left(coalesce(p_payload->>'contact', ''), 32);
    v_phone9 text := right(regexp_replace(v_phone_raw, '[^0-9]', '', 'g'), 9);
    v_current_phone9 text := '';
    v_salt text;
    v_now bigint := (extract(epoch from now()) * 1000)::bigint;
BEGIN
    IF v_dev = '' OR length(v_dev) > 120 OR v_dev !~ '^[A-Za-z0-9_-]{4,120}$' THEN
        RETURN jsonb_build_object('ok', false, 'error', 'Identificador de dispositivo inválido.');
    END IF;

    IF NOT public.internal_enforce_rate_limit('upsert_seller:' || v_dev, 20, 300) THEN
        RETURN jsonb_build_object('ok', false, 'error', 'Muitas atualizações seguidas. Aguarde alguns minutos.');
    END IF;

    SELECT exists(SELECT 1 FROM public.sellers WHERE device_id = v_dev) INTO v_exists;

    IF v_exists THEN
        v_verify := public.internal_verify_device_or_pin(v_dev, p_pin_hash, p_device_secret);
        IF NOT coalesce((v_verify->>'ok')::boolean, false) THEN
            RETURN v_verify;
        END IF;

        IF length(v_phone9) >= 9 THEN
            SELECT right(regexp_replace(coalesce(contact, ''), '[^0-9]', '', 'g'), 9)
              INTO v_current_phone9
              FROM public.sellers WHERE device_id = v_dev LIMIT 1;
            IF v_phone9 <> coalesce(v_current_phone9, '') AND exists(
                SELECT 1 FROM public.sellers
                 WHERE device_id <> v_dev
                   AND right(regexp_replace(coalesce(contact, ''), '[^0-9]', '', 'g'), 9) = v_phone9
            ) THEN
                RETURN jsonb_build_object('ok', false, 'error', 'Este número de telefone já está associado a outra conta Konexão.');
            END IF;
        END IF;
    ELSE
        IF length(v_pin) <> 64 THEN
            RETURN jsonb_build_object('ok', false, 'error', 'Defina um PIN de segurança válido para criar a conta.');
        END IF;
        IF length(v_phone9) >= 9 AND exists(
            SELECT 1 FROM public.sellers
             WHERE right(regexp_replace(coalesce(contact, ''), '[^0-9]', '', 'g'), 9) = v_phone9
        ) THEN
            RETURN jsonb_build_object(
                'ok', false,
                'error', 'Já existe uma conta Konexão registada com este número. Use "Entrar" ou "Recuperar Conta".'
            );
        END IF;
    END IF;

    PERFORM set_config('app.trusted_rpc', 'true', true);

    IF NOT v_exists THEN
        INSERT INTO public.sellers(
            device_id, account_number, seller_tier, account_type, access_code,
            pin_hash, marital_status, company_nif, name, bio, contact,
            origin_province, origin_municipality, target_province, target_municipality,
            avatar_path, plan_type, plan_started_at, plan_expires_at,
            wallet_balance_kz, verification_bonus_granted, bi_status,
            bi_rejection_reason, updated_at
        ) VALUES (
            v_dev,
            left(coalesce(p_payload->>'account_number', ''), 32),
            CASE WHEN upper(coalesce(p_payload->>'seller_tier', 'BASIC')) IN ('STORE') THEN 'STORE' ELSE 'BASIC' END,
            CASE WHEN upper(coalesce(p_payload->>'account_type', 'PERSON')) IN ('STORE') THEN 'STORE' ELSE 'PERSON' END,
            left(upper(coalesce(p_payload->>'access_code', '')), 24),
            '',
            left(coalesce(p_payload->>'marital_status', ''), 32),
            left(regexp_replace(coalesce(p_payload->>'company_nif', ''), '[^0-9]', '', 'g'), 20),
            left(coalesce(p_payload->>'name', ''), 80),
            left(coalesce(p_payload->>'bio', ''), 400),
            v_phone_raw,
            left(coalesce(p_payload->>'origin_province', 'Luanda'), 48),
            left(coalesce(p_payload->>'origin_municipality', 'Luanda'), 48),
            left(coalesce(p_payload->>'target_province', 'Luanda'), 48),
            left(coalesce(p_payload->>'target_municipality', 'Luanda'), 48),
            left(coalesce(p_payload->>'avatar_path', ''), 200),
            'NONE', 0, 0,
            0, false, 'NONE',
            '', v_now
        );

        v_salt := encode(gen_random_bytes(24), 'hex');
        INSERT INTO public.seller_secrets(device_id, pin_salt, pin_hash, failed_attempts, locked_until, updated_at)
        VALUES (
            v_dev, v_salt,
            encode(sha256(convert_to(v_salt || ':' || v_pin, 'UTF8')), 'hex'),
            0, 0, v_now
        )
        ON CONFLICT (device_id) DO NOTHING;
    ELSE
        UPDATE public.sellers
        SET name = coalesce(nullif(left(coalesce(p_payload->>'name', ''), 80), ''), name),
            bio = left(coalesce(p_payload->>'bio', bio), 400),
            marital_status = left(coalesce(p_payload->>'marital_status', marital_status), 32),
            company_nif = CASE
                WHEN bi_status = 'VERIFIED' THEN company_nif
                ELSE left(regexp_replace(coalesce(p_payload->>'company_nif', company_nif), '[^0-9]', '', 'g'), 20)
            END,
            contact = coalesce(nullif(v_phone_raw, ''), contact),
            origin_province = coalesce(nullif(left(coalesce(p_payload->>'origin_province', ''), 48), ''), origin_province),
            origin_municipality = coalesce(nullif(left(coalesce(p_payload->>'origin_municipality', ''), 48), ''), origin_municipality),
            target_province = coalesce(nullif(left(coalesce(p_payload->>'target_province', ''), 48), ''), target_province),
            target_municipality = coalesce(nullif(left(coalesce(p_payload->>'target_municipality', ''), 48), ''), target_municipality),
            avatar_path = coalesce(nullif(left(coalesce(p_payload->>'avatar_path', ''), 200), ''), avatar_path),
            bi_number = CASE
                WHEN bi_status = 'VERIFIED' THEN bi_number
                ELSE coalesce(nullif(left(upper(coalesce(p_payload->>'bi_number', '')), 32), ''), bi_number)
            END,
            bi_photo_path = CASE
                WHEN coalesce(p_payload->>'bi_photo_path', '') LIKE v_dev || '/%' AND coalesce(p_payload->>'bi_photo_path', '') NOT LIKE '%..%'
                THEN p_payload->>'bi_photo_path' ELSE bi_photo_path
            END,
            bi_back_photo_path = CASE
                WHEN coalesce(p_payload->>'bi_back_photo_path', '') LIKE v_dev || '/%' AND coalesce(p_payload->>'bi_back_photo_path', '') NOT LIKE '%..%'
                THEN p_payload->>'bi_back_photo_path' ELSE bi_back_photo_path
            END,
            selfie_photo_path = CASE
                WHEN coalesce(p_payload->>'selfie_photo_path', '') LIKE v_dev || '/%' AND coalesce(p_payload->>'selfie_photo_path', '') NOT LIKE '%..%'
                THEN p_payload->>'selfie_photo_path' ELSE selfie_photo_path
            END,
            updated_at = v_now
        WHERE device_id = v_dev;
    END IF;

    RETURN jsonb_build_object('ok', true);
END;
$$;
GRANT EXECUTE ON FUNCTION public.upsert_my_seller_profile(jsonb, text, text) TO anon, authenticated;

-- ─── 4. GESTÃO AUTENTICADA DE PRODUTOS E IMPULSIONAMENTO NA CARTEIRA ─────────
CREATE OR REPLACE FUNCTION public.delete_my_product_rpc(
    p_device_id text,
    p_product_id text,
    p_pin_hash text DEFAULT '',
    p_device_secret text DEFAULT ''
)
RETURNS jsonb
LANGUAGE plpgsql
SECURITY DEFINER
SET search_path = public
AS $$
DECLARE
    v_dev text := trim(coalesce(p_device_id, ''));
    v_verify jsonb;
    v_prod public.products%rowtype;
    v_seller_phone9 text := '';
    v_prod_phone9 text := '';
BEGIN
    v_verify := public.internal_verify_device_or_pin(v_dev, p_pin_hash, p_device_secret);
    IF NOT coalesce((v_verify->>'ok')::boolean, false) THEN
        RETURN v_verify;
    END IF;

    SELECT * INTO v_prod FROM public.products WHERE id = trim(coalesce(p_product_id, '')) LIMIT 1;
    IF NOT FOUND THEN
        RETURN jsonb_build_object('ok', true);
    END IF;

    IF trim(coalesce(v_prod.seller_device_id, '')) <> '' THEN
        IF trim(v_prod.seller_device_id) <> v_dev THEN
            RETURN jsonb_build_object('ok', false, 'error', 'Só pode apagar os seus próprios anúncios.');
        END IF;
    ELSE
        SELECT right(regexp_replace(coalesce(contact, ''), '[^0-9]', '', 'g'), 9)
          INTO v_seller_phone9 FROM public.sellers WHERE device_id = v_dev LIMIT 1;
        v_prod_phone9 := right(regexp_replace(coalesce(v_prod.seller_contact, ''), '[^0-9]', '', 'g'), 9);
        IF coalesce(v_seller_phone9, '') = '' OR v_prod_phone9 <> v_seller_phone9 THEN
            RETURN jsonb_build_object('ok', false, 'error', 'Só pode apagar os seus próprios anúncios.');
        END IF;
    END IF;

    DELETE FROM public.products WHERE id = v_prod.id;
    RETURN jsonb_build_object('ok', true);
END;
$$;
GRANT EXECUTE ON FUNCTION public.delete_my_product_rpc(text, text, text, text) TO anon, authenticated;

CREATE OR REPLACE FUNCTION public.update_my_product_rpc(
    p_device_id text,
    p_pin_hash text DEFAULT '',
    p_device_secret text DEFAULT '',
    p_product_id text DEFAULT '',
    p_title text DEFAULT NULL,
    p_description text DEFAULT NULL,
    p_price_kwanza bigint DEFAULT NULL,
    p_price_on_request boolean DEFAULT NULL,
    p_is_negotiable boolean DEFAULT NULL,
    p_expires_at bigint DEFAULT NULL
)
RETURNS jsonb
LANGUAGE plpgsql
SECURITY DEFINER
SET search_path = public
AS $$
DECLARE
    v_dev text := trim(coalesce(p_device_id, ''));
    v_prod_id text := trim(coalesce(p_product_id, ''));
    v_verify jsonb;
    v_prod public.products%rowtype;
    v_seller_phone9 text := '';
    v_prod_phone9 text := '';
    v_now bigint := (extract(epoch from now()) * 1000)::bigint;
    v_max_exp bigint := v_now + (72::bigint * 60 * 60 * 1000);
    v_safe_exp bigint;
BEGIN
    v_verify := public.internal_verify_device_or_pin(v_dev, p_pin_hash, p_device_secret);
    IF NOT coalesce((v_verify->>'ok')::boolean, false) THEN
        RETURN v_verify;
    END IF;

    IF v_prod_id = '' THEN
        RETURN jsonb_build_object('ok', false, 'error', 'Identificador do anúncio em falta.');
    END IF;

    SELECT * INTO v_prod FROM public.products WHERE id = v_prod_id LIMIT 1 FOR UPDATE;
    IF NOT FOUND THEN
        RETURN jsonb_build_object('ok', false, 'error', 'Anúncio não encontrado.');
    END IF;

    IF trim(coalesce(v_prod.seller_device_id, '')) <> '' THEN
        IF trim(v_prod.seller_device_id) <> v_dev THEN
            RETURN jsonb_build_object('ok', false, 'error', 'Só pode editar os seus próprios anúncios.');
        END IF;
    ELSE
        SELECT right(regexp_replace(coalesce(contact, ''), '[^0-9]', '', 'g'), 9)
          INTO v_seller_phone9 FROM public.sellers WHERE device_id = v_dev LIMIT 1;
        v_prod_phone9 := right(regexp_replace(coalesce(v_prod.seller_contact, ''), '[^0-9]', '', 'g'), 9);
        IF coalesce(v_seller_phone9, '') = '' OR v_prod_phone9 <> v_seller_phone9 THEN
            RETURN jsonb_build_object('ok', false, 'error', 'Só pode editar os seus próprios anúncios.');
        END IF;
    END IF;

    IF p_expires_at IS NOT NULL THEN
        v_safe_exp := LEAST(GREATEST(p_expires_at, v_now), v_max_exp);
    END IF;

    PERFORM set_config('app.trusted_rpc', 'true', true);

    UPDATE public.products
       SET seller_device_id = CASE WHEN trim(coalesce(seller_device_id, '')) = '' THEN v_dev ELSE seller_device_id END,
           title = CASE WHEN p_title IS NOT NULL AND trim(p_title) <> '' THEN left(trim(p_title), 160) ELSE title END,
           description = CASE WHEN p_description IS NOT NULL THEN left(p_description, 4000) ELSE description END,
           price_kwanza = CASE WHEN p_price_kwanza IS NOT NULL THEN GREATEST(p_price_kwanza, 0) ELSE price_kwanza END,
           price_on_request = coalesce(p_price_on_request, price_on_request),
           is_negotiable = coalesce(p_is_negotiable, is_negotiable),
           expires_at = CASE WHEN v_safe_exp IS NOT NULL THEN v_safe_exp ELSE expires_at END
     WHERE id = v_prod_id;

    RETURN jsonb_build_object('ok', true);
END;
$$;
GRANT EXECUTE ON FUNCTION public.update_my_product_rpc(text, text, text, text, text, text, bigint, boolean, boolean, bigint) TO anon, authenticated;

CREATE OR REPLACE FUNCTION public.sponsor_product_with_wallet(
    p_device_id text,
    p_product_id text,
    p_duration_hours integer DEFAULT 24,
    p_pin_hash text DEFAULT '',
    p_device_secret text DEFAULT ''
)
RETURNS jsonb
LANGUAGE plpgsql
SECURITY DEFINER
SET search_path = public
AS $$
DECLARE
    v_dev text := trim(coalesce(p_device_id, ''));
    v_verify jsonb;
    v_seller public.sellers%rowtype;
    v_prod public.products%rowtype;
    v_hours integer := coalesce(p_duration_hours, 24);
    v_cost bigint;
    v_now bigint := (extract(epoch from now()) * 1000)::bigint;
    v_new_balance bigint;
    v_sponsored_until bigint;
    v_seller_phone9 text := '';
    v_prod_phone9 text := '';
    v_tx_id text := 'tx_spon_' || substr(encode(gen_random_bytes(8), 'hex'), 1, 12);
BEGIN
    v_verify := public.internal_verify_device_or_pin(v_dev, p_pin_hash, p_device_secret);
    IF NOT coalesce((v_verify->>'ok')::boolean, false) THEN
        RETURN v_verify;
    END IF;

    PERFORM set_config('app.trusted_rpc', 'true', true);

    v_cost := CASE WHEN v_hours <= 12 THEN 50 WHEN v_hours <= 24 THEN 100 WHEN v_hours <= 72 THEN 300 ELSE 600 END;

    SELECT * INTO v_seller FROM public.sellers WHERE device_id = v_dev FOR UPDATE;
    IF NOT FOUND THEN
        RETURN jsonb_build_object('ok', false, 'error', 'Conta não encontrada.');
    END IF;

    SELECT * INTO v_prod FROM public.products WHERE id = trim(coalesce(p_product_id, '')) FOR UPDATE;
    IF NOT FOUND THEN
        RETURN jsonb_build_object('ok', false, 'error', 'Produto não encontrado.');
    END IF;

    IF trim(coalesce(v_prod.seller_device_id, '')) <> '' THEN
        IF trim(v_prod.seller_device_id) <> v_seller.device_id THEN
            RETURN jsonb_build_object('ok', false, 'error', 'Só pode patrocinar os seus próprios anúncios.');
        END IF;
    ELSE
        v_seller_phone9 := right(regexp_replace(coalesce(v_seller.contact, ''), '[^0-9]', '', 'g'), 9);
        v_prod_phone9 := right(regexp_replace(coalesce(v_prod.seller_contact, ''), '[^0-9]', '', 'g'), 9);
        IF v_seller_phone9 = '' OR v_prod_phone9 <> v_seller_phone9 THEN
            RETURN jsonb_build_object('ok', false, 'error', 'Só pode patrocinar os seus próprios anúncios.');
        END IF;
    END IF;

    IF coalesce(v_seller.wallet_balance_kz, 0) < v_cost THEN
        RETURN jsonb_build_object('ok', false, 'error', 'Saldo insuficiente (' || v_cost || ' DT necessários).');
    END IF;

    v_new_balance := v_seller.wallet_balance_kz - v_cost;
    v_sponsored_until := v_now + (v_hours::bigint * 3600000::bigint);

    UPDATE public.sellers SET wallet_balance_kz = v_new_balance, updated_at = v_now WHERE device_id = v_seller.device_id;
    UPDATE public.products
       SET is_featured = true,
           sponsored_until = v_sponsored_until,
           expires_at = greatest(coalesce(expires_at, 0), v_sponsored_until),
           seller_device_id = CASE WHEN trim(coalesce(seller_device_id, '')) = '' THEN v_seller.device_id ELSE seller_device_id END
     WHERE id = v_prod.id;

    INSERT INTO public.wallet_transactions(id, device_id, type, amount_kz, description, created_at)
    VALUES (v_tx_id, v_seller.device_id, 'SPONSOR_AD', -v_cost, 'Patrocínio (' || v_hours || 'h): ' || v_prod.title, v_now);

    RETURN jsonb_build_object('ok', true, 'new_balance', v_new_balance, 'sponsored_until', v_sponsored_until);
END;
$$;
GRANT EXECUTE ON FUNCTION public.sponsor_product_with_wallet(text, text, integer, text, text) TO anon, authenticated;

CREATE OR REPLACE FUNCTION public.boost_item_with_wallet_rpc(
    p_device_id text,
    p_item_type text,
    p_target_id text,
    p_scope text DEFAULT 'LOCAL',
    p_days integer DEFAULT 1,
    p_pin_hash text DEFAULT '',
    p_device_secret text DEFAULT ''
)
RETURNS jsonb
LANGUAGE plpgsql
SECURITY DEFINER
SET search_path = public
AS $$
DECLARE
    v_dev text := trim(coalesce(p_device_id, ''));
    v_type text := upper(trim(coalesce(p_item_type, 'PRODUCT')));
    v_target_id text := trim(coalesce(p_target_id, ''));
    v_scope text := CASE WHEN upper(trim(coalesce(p_scope, 'LOCAL'))) = 'NATIONAL' THEN 'NATIONAL' ELSE 'LOCAL' END;
    v_days integer := LEAST(GREATEST(coalesce(p_days, 1), 1), 30);
    v_verify jsonb;
    v_seller public.sellers%rowtype;
    v_prod public.products%rowtype;
    v_post public.feed_posts%rowtype;
    v_nat_cost bigint;
    v_cost bigint;
    v_now bigint := (extract(epoch from now()) * 1000)::bigint;
    v_until bigint;
    v_new_balance bigint;
    v_title text := '';
    v_seller_phone9 text := '';
    v_prod_phone9 text := '';
    v_tx_id text := 'tx_boost_' || substr(encode(gen_random_bytes(8), 'hex'), 1, 12);
    v_scope_label text;
BEGIN
    v_verify := public.internal_verify_device_or_pin(v_dev, p_pin_hash, p_device_secret);
    IF NOT coalesce((v_verify->>'ok')::boolean, false) THEN
        RETURN v_verify;
    END IF;

    IF NOT public.internal_enforce_rate_limit('boost_item:' || v_dev, 15, 300) THEN
        RETURN jsonb_build_object('ok', false, 'error', 'Muitos impulsionamentos seguidos. Aguarde alguns minutos.');
    END IF;

    v_nat_cost := CASE
        WHEN v_days = 1 THEN 100
        WHEN v_days = 3 THEN 300
        WHEN v_days >= 7 THEN 600
        ELSE v_days::bigint * 100
    END;
    v_cost := CASE WHEN v_scope = 'NATIONAL' THEN v_nat_cost ELSE GREATEST(v_nat_cost / 2, 50) END;
    v_until := v_now + (v_days::bigint * 24 * 60 * 60 * 1000);
    v_scope_label := CASE WHEN v_scope = 'NATIONAL' THEN 'Todo o Angola' ELSE 'Região Local' END;

    PERFORM set_config('app.trusted_rpc', 'true', true);

    SELECT * INTO v_seller FROM public.sellers WHERE device_id = v_dev FOR UPDATE;
    IF NOT FOUND THEN
        RETURN jsonb_build_object('ok', false, 'error', 'Conta não encontrada.');
    END IF;

    IF coalesce(v_seller.wallet_balance_kz, 0) < v_cost THEN
        RETURN jsonb_build_object('ok', false, 'error', 'Saldo insuficiente na carteira (' || v_cost || ' DT necessários).');
    END IF;

    IF v_type = 'PRODUCT' THEN
        SELECT * INTO v_prod FROM public.products WHERE id = v_target_id FOR UPDATE;
        IF NOT FOUND THEN
            RETURN jsonb_build_object('ok', false, 'error', 'Anúncio não encontrado.');
        END IF;

        IF trim(coalesce(v_prod.seller_device_id, '')) <> '' THEN
            IF trim(v_prod.seller_device_id) <> v_seller.device_id THEN
                RETURN jsonb_build_object('ok', false, 'error', 'Só pode impulsionar os seus próprios anúncios.');
            END IF;
        ELSE
            v_seller_phone9 := right(regexp_replace(coalesce(v_seller.contact, ''), '[^0-9]', '', 'g'), 9);
            v_prod_phone9 := right(regexp_replace(coalesce(v_prod.seller_contact, ''), '[^0-9]', '', 'g'), 9);
            IF v_seller_phone9 = '' OR v_prod_phone9 <> v_seller_phone9 THEN
                RETURN jsonb_build_object('ok', false, 'error', 'Só pode impulsionar os seus próprios anúncios.');
            END IF;
        END IF;

        IF coalesce(v_prod.is_featured, false) AND (coalesce(v_prod.sponsored_until, 0) <= 0 OR v_prod.sponsored_until > v_now) THEN
            RETURN jsonb_build_object('ok', false, 'error', 'Este anúncio já está impulsionado.');
        END IF;

        v_title := left(coalesce(nullif(v_prod.title, ''), 'Anúncio Konexão'), 80);
        UPDATE public.products
           SET is_featured = true,
               sponsored_until = v_until,
               sponsor_scope = v_scope,
               expires_at = greatest(coalesce(expires_at, 0), v_until),
               seller_device_id = CASE WHEN trim(coalesce(seller_device_id, '')) = '' THEN v_seller.device_id ELSE seller_device_id END
         WHERE id = v_target_id;
    ELSE
        SELECT * INTO v_post FROM public.feed_posts WHERE id = v_target_id FOR UPDATE;
        IF NOT FOUND THEN
            RETURN jsonb_build_object('ok', false, 'error', 'Publicação não encontrada.');
        END IF;
        IF trim(coalesce(v_post.author_id, '')) <> v_seller.device_id THEN
            RETURN jsonb_build_object('ok', false, 'error', 'Só pode impulsionar as suas próprias publicações.');
        END IF;
        IF coalesce(v_post.is_featured, false) AND (coalesce(v_post.sponsored_until, 0) <= 0 OR v_post.sponsored_until > v_now) THEN
            RETURN jsonb_build_object('ok', false, 'error', 'Esta publicação já está impulsionada.');
        END IF;

        v_title := left(coalesce(nullif(v_post.title, ''), 'Publicação Konexão'), 80);
        UPDATE public.feed_posts
           SET is_featured = true,
               sponsored_until = v_until,
               sponsor_scope = v_scope,
               expires_at = greatest(coalesce(expires_at, 0), v_until)
         WHERE id = v_target_id;
    END IF;

    v_new_balance := v_seller.wallet_balance_kz - v_cost;
    UPDATE public.sellers SET wallet_balance_kz = v_new_balance, updated_at = v_now WHERE device_id = v_seller.device_id;

    INSERT INTO public.wallet_transactions(id, device_id, type, amount_kz, description, created_at)
    VALUES (
        v_tx_id,
        v_seller.device_id,
        'SPONSOR_AD',
        -v_cost,
        'Impulsionar (' || v_scope_label || ' • ' || v_days || 'd): ' || v_title,
        v_now
    );

    RETURN jsonb_build_object('ok', true, 'new_balance', v_new_balance, 'sponsored_until', v_until);
END;
$$;
GRANT EXECUTE ON FUNCTION public.boost_item_with_wallet_rpc(text, text, text, text, integer, text, text) TO anon, authenticated;

-- ─── 5. CHAT SEM CONGELAMENTO APÓS 250 MENSAGENS ─────────────────────────────
CREATE OR REPLACE FUNCTION public.get_my_conversations(
    p_device_id text,
    p_pin_hash text DEFAULT '',
    p_device_secret text DEFAULT ''
) RETURNS jsonb
LANGUAGE plpgsql
SECURITY DEFINER
SET search_path = public
AS $$
DECLARE
    v_dev text := trim(coalesce(p_device_id, ''));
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
        LIMIT 250
    ) c;

    RETURN jsonb_build_object('ok', true, 'conversations', v_convs);
END;
$$;
GRANT EXECUTE ON FUNCTION public.get_my_conversations(text, text, text) TO anon, authenticated;

CREATE OR REPLACE FUNCTION public.get_messages(
    p_device_id text,
    p_pin_hash text DEFAULT '',
    p_conversation_id text DEFAULT '',
    p_device_secret text DEFAULT ''
) RETURNS jsonb
LANGUAGE plpgsql
SECURITY DEFINER
SET search_path = public
AS $$
DECLARE
    v_dev text := trim(coalesce(p_device_id, ''));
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

    -- Devolve as 400 mensagens mais recentes em ordem cronológica crescente
    SELECT coalesce(jsonb_agg(m ORDER BY m.created_at ASC), '[]'::jsonb) INTO v_msgs FROM (
        SELECT * FROM public.messages
         WHERE conversation_id = p_conversation_id
         ORDER BY created_at DESC
         LIMIT 400
    ) m;

    RETURN jsonb_build_object('ok', true, 'messages', v_msgs);
END;
$$;
GRANT EXECUTE ON FUNCTION public.get_messages(text, text, text, text) TO anon, authenticated;

-- ─── 6. CONEXÕES ATÉ 5.000 UTILIZADORES + CONTADOR COMPLETO ──────────────────
CREATE OR REPLACE FUNCTION public.get_my_connections_v2(
    p_device_id text,
    p_pin_hash text DEFAULT '',
    p_device_secret text DEFAULT ''
)
RETURNS jsonb
LANGUAGE plpgsql
SECURITY DEFINER
SET search_path = public
AS $$
DECLARE
    v_dev text := trim(coalesce(p_device_id, ''));
    v_verify jsonb;
    v_rows jsonb;
BEGIN
    v_verify := public.internal_verify_device_or_pin(v_dev, p_pin_hash, p_device_secret);
    IF NOT coalesce((v_verify->>'ok')::boolean, false) THEN
        RETURN v_verify;
    END IF;

    SELECT coalesce(jsonb_agg(row_obj), '[]'::jsonb) INTO v_rows FROM (
        SELECT jsonb_build_object(
            'id', c.id,
            'peer_name', CASE
                WHEN s.device_id IS NOT NULL AND trim(coalesce(s.name, '')) <> '' THEN s.name
                WHEN c.id LIKE 'creq__' || v_dev || '__%' THEN 'Utilizador Konexão'
                ELSE coalesce(nullif(trim(c.peer_name), ''), 'Utilizador Konexão')
            END,
            'peer_phone', CASE
                WHEN s.device_id IS NOT NULL AND upper(coalesce(s.account_type, 'PERSON')) IN ('STORE', 'COMPANY')
                    THEN coalesce(s.contact, '')
                WHEN c.id LIKE 'creq__' || v_dev || '__%' THEN ''
                ELSE coalesce(c.peer_phone, '')
            END,
            'peer_location', CASE
                WHEN s.device_id IS NOT NULL AND trim(coalesce(s.origin_province, '')) <> ''
                    THEN trim(coalesce(s.origin_municipality, '') || CASE WHEN trim(coalesce(s.origin_municipality, '')) <> '' THEN ', ' ELSE '' END || s.origin_province)
                ELSE coalesce(nullif(trim(c.peer_location), ''), 'Angola')
            END,
            'peer_badge', CASE
                WHEN s.device_id IS NOT NULL THEN CASE
                    WHEN upper(coalesce(s.account_type, '')) = 'COMPANY' THEN 'Empresa'
                    WHEN upper(coalesce(s.account_type, '')) = 'STORE' OR upper(coalesce(s.seller_tier, '')) = 'STORE' THEN 'Loja Oficial'
                    WHEN upper(coalesce(s.bi_status, '')) = 'VERIFIED' THEN 'Verificado'
                    ELSE coalesce(c.peer_badge, '')
                END
                ELSE coalesce(c.peer_badge, '')
            END,
            'status', c.status,
            'created_at', c.created_at
        ) AS row_obj
        FROM public.user_connections c
        LEFT JOIN public.sellers s
          ON s.device_id = CASE
              WHEN c.id LIKE 'creq__' || v_dev || '__%' THEN split_part(c.id, '__', 3)
              ELSE split_part(c.id, '__', 2)
          END
        WHERE c.id LIKE 'creq__' || v_dev || '__%'
           OR reverse(c.id) LIKE reverse(v_dev) || '__%'
        ORDER BY c.created_at DESC
        LIMIT 5000
    ) q;

    RETURN jsonb_build_object('ok', true, 'connections', v_rows);
END;
$$;
GRANT EXECUTE ON FUNCTION public.get_my_connections_v2(text, text, text) TO anon, authenticated;

CREATE OR REPLACE FUNCTION public.sync_my_connections_count_rpc(
    p_device_id text,
    p_pin_hash text DEFAULT '',
    p_device_secret text DEFAULT ''
)
RETURNS jsonb
LANGUAGE plpgsql
SECURITY DEFINER
SET search_path = public
AS $$
DECLARE
    v_dev text := trim(coalesce(p_device_id, ''));
    v_verify jsonb;
    v_count integer := 0;
    v_phone9 text := '';
BEGIN
    v_verify := public.internal_verify_device_or_pin(v_dev, p_pin_hash, p_device_secret);
    IF NOT coalesce((v_verify->>'ok')::boolean, false) THEN
        RETURN v_verify;
    END IF;

    SELECT count(*)::integer INTO v_count
    FROM public.user_connections
    WHERE status = 'ACCEPTED'
      AND (id LIKE 'creq__' || v_dev || '__%' OR reverse(id) LIKE reverse(v_dev) || '__%');

    SELECT right(regexp_replace(coalesce(contact, ''), '[^0-9]', '', 'g'), 9)
      INTO v_phone9 FROM public.sellers WHERE device_id = v_dev LIMIT 1;

    PERFORM set_config('app.trusted_rpc', 'true', true);

    UPDATE public.sellers SET connections_count = v_count WHERE device_id = v_dev;
    UPDATE public.feed_posts SET author_connections_count = v_count WHERE author_id = v_dev;
    UPDATE public.products
       SET author_connections_count = v_count
     WHERE seller_device_id = v_dev
        OR (
            trim(coalesce(seller_device_id, '')) = ''
            AND coalesce(v_phone9, '') <> ''
            AND right(regexp_replace(coalesce(seller_contact, ''), '[^0-9]', '', 'g'), 9) = v_phone9
        );

    RETURN jsonb_build_object('ok', true, 'connections_count', v_count);
END;
$$;
GRANT EXECUTE ON FUNCTION public.sync_my_connections_count_rpc(text, text, text) TO anon, authenticated;

-- ─── 7. LOOKUP SEGURO PARA TRANSFERÊNCIAS DT (find_seller_by_account_rpc) ───
CREATE OR REPLACE FUNCTION public.find_seller_by_account_rpc(
    p_query text
)
RETURNS jsonb
LANGUAGE plpgsql
SECURITY DEFINER
SET search_path = public
AS $$
DECLARE
    v_q text := upper(trim(coalesce(p_query, '')));
    v_seller jsonb;
BEGIN
    IF length(v_q) < 4 THEN
        RETURN jsonb_build_object('ok', false, 'error', 'Código de conta inválido.');
    END IF;

    IF NOT public.internal_enforce_rate_limit('find_acct:' || v_q, 60, 60) THEN
        RETURN jsonb_build_object('ok', false, 'error', 'Muitas consultas seguidas. Aguarde.');
    END IF;

    SELECT jsonb_build_object(
        'device_id', s.device_id,
        'account_number', s.account_number,
        'seller_tier', s.seller_tier,
        'account_type', s.account_type,
        'name', s.name,
        'bio', s.bio,
        'origin_province', s.origin_province,
        'origin_municipality', s.origin_municipality,
        'target_province', s.target_province,
        'target_municipality', s.target_municipality,
        'avatar_path', s.avatar_path,
        'bi_status', s.bi_status,
        'connections_count', s.connections_count,
        'updated_at', s.updated_at
    )
    INTO v_seller
    FROM public.sellers s
    WHERE upper(s.account_number) = v_q
       OR upper(s.device_id) = v_q
    ORDER BY s.updated_at DESC
    LIMIT 1;

    IF v_seller IS NULL THEN
        RETURN jsonb_build_object('ok', false, 'error', 'Conta destinatária não encontrada.');
    END IF;

    RETURN jsonb_build_object('ok', true, 'seller', v_seller);
END;
$$;
GRANT EXECUTE ON FUNCTION public.find_seller_by_account_rpc(text) TO anon, authenticated;

-- ─── 8. NOTIFICAÇÕES SEGURAS VIA RPC (PUSH / LER / APAGAR) ──────────────────
CREATE OR REPLACE FUNCTION public.push_notification_rpc(
    p_target_device_id text,
    p_notif_id text,
    p_title text,
    p_message text,
    p_category text DEFAULT 'SYSTEM',
    p_target_product_id text DEFAULT '',
    p_product_id text DEFAULT '',
    p_feed_post_id text DEFAULT '',
    p_open_comments boolean DEFAULT false,
    p_suggested_title text DEFAULT '',
    p_created_at bigint DEFAULT 0,
    p_sender_device_id text DEFAULT '',
    p_pin_hash text DEFAULT '',
    p_device_secret text DEFAULT ''
)
RETURNS jsonb
LANGUAGE plpgsql
SECURITY DEFINER
SET search_path = public
AS $$
DECLARE
    v_target text := trim(coalesce(p_target_device_id, ''));
    v_nid text := left(trim(coalesce(p_notif_id, '')), 120);
    v_cat text := upper(trim(coalesce(p_category, 'SYSTEM')));
    v_title text := left(regexp_replace(coalesce(p_title, ''), '[\r\n\t]+', ' ', 'g'), 140);
    v_msg text := left(regexp_replace(coalesce(p_message, ''), '[\r\n\t]+', ' ', 'g'), 400);
    v_sender text := trim(coalesce(p_sender_device_id, ''));
    v_now bigint := CASE WHEN coalesce(p_created_at, 0) > 0 THEN p_created_at ELSE (extract(epoch from now()) * 1000)::bigint END;
    v_verify jsonb;
BEGIN
    IF v_target = '' OR v_nid = '' OR v_title = '' THEN
        RETURN jsonb_build_object('ok', false, 'error', 'Dados de notificação inválidos.');
    END IF;

    -- Categorias financeiras/verificação (PAYMENT, BI, BONUS) só podem ser geradas por RPCs do servidor
    IF v_cat NOT IN ('COMMENT', 'CONNECTION_POST', 'CONNECTION_REQUEST', 'CONNECTION_ACCEPTED', 'DEMAND', 'SYSTEM') THEN
        RETURN jsonb_build_object('ok', false, 'error', 'Categoria de notificação não permitida.');
    END IF;

    -- Bloqueia spoofing de notificações financeiras falsas
    IF v_title ~* '(recebeu|creditad|carregamento|b[oó]nus|aprovado).*(dt|kz)' THEN
        RETURN jsonb_build_object('ok', false, 'error', 'Conteúdo reservado ao servidor.');
    END IF;

    IF v_target = 'ALL_SELLERS' THEN
        IF v_cat <> 'DEMAND' THEN
            RETURN jsonb_build_object('ok', false, 'error', 'Broadcast permitido apenas para procura.');
        END IF;
        IF NOT public.internal_enforce_rate_limit('notif_demand:' || coalesce(nullif(v_sender, ''), 'visitor'), 10, 300) THEN
            RETURN jsonb_build_object('ok', false, 'error', 'Muitos alertas de procura seguidos.');
        END IF;
    ELSIF v_cat = 'COMMENT' THEN
        IF NOT public.internal_enforce_rate_limit('notif_com:' || coalesce(nullif(v_sender, ''), v_target), 40, 300) THEN
            RETURN jsonb_build_object('ok', false, 'error', 'Muitas notificações de comentários seguidas.');
        END IF;
    ELSE
        IF v_sender = '' THEN
            RETURN jsonb_build_object('ok', false, 'error', 'Remetente não identificado.');
        END IF;
        IF coalesce(p_pin_hash, '') <> '' OR coalesce(p_device_secret, '') <> '' THEN
            v_verify := public.internal_verify_device_or_pin(v_sender, p_pin_hash, p_device_secret);
            IF NOT coalesce((v_verify->>'ok')::boolean, false) THEN
                RETURN v_verify;
            END IF;
        ELSIF NOT EXISTS (SELECT 1 FROM public.sellers WHERE device_id = v_sender) THEN
            RETURN jsonb_build_object('ok', false, 'error', 'Conta remetente inválida.');
        END IF;

        IF NOT public.internal_enforce_rate_limit('notif_peer:' || v_sender, 120, 60) THEN
            RETURN jsonb_build_object('ok', false, 'error', 'Limite de envio de notificações atingido.');
        END IF;
    END IF;

    INSERT INTO public.app_notifications(
        id, device_id, title, message, category, target_product_id,
        product_id, feed_post_id, open_comments, suggested_title, is_read, created_at
    ) VALUES (
        v_nid,
        v_target,
        v_title,
        v_msg,
        v_cat,
        nullif(left(trim(coalesce(p_target_product_id, '')), 120), ''),
        nullif(left(trim(coalesce(p_product_id, '')), 120), ''),
        nullif(left(trim(coalesce(p_feed_post_id, '')), 120), ''),
        coalesce(p_open_comments, false),
        nullif(left(trim(coalesce(p_suggested_title, '')), 120), ''),
        false,
        v_now
    )
    ON CONFLICT (id) DO NOTHING;

    RETURN jsonb_build_object('ok', true);
END;
$$;
GRANT EXECUTE ON FUNCTION public.push_notification_rpc(text, text, text, text, text, text, text, text, boolean, text, bigint, text, text, text) TO anon, authenticated;

CREATE OR REPLACE FUNCTION public.mark_my_notifications_read_rpc(
    p_device_id text,
    p_pin_hash text DEFAULT '',
    p_device_secret text DEFAULT '',
    p_ids jsonb DEFAULT NULL
)
RETURNS jsonb
LANGUAGE plpgsql
SECURITY DEFINER
SET search_path = public
AS $$
DECLARE
    v_dev text := trim(coalesce(p_device_id, ''));
    v_verify jsonb;
    v_id_list text[];
BEGIN
    v_verify := public.internal_verify_device_or_pin(v_dev, p_pin_hash, p_device_secret);
    IF NOT coalesce((v_verify->>'ok')::boolean, false) THEN
        RETURN v_verify;
    END IF;

    IF p_ids IS NOT NULL AND jsonb_typeof(p_ids) = 'array' AND jsonb_array_length(p_ids) > 0 THEN
        SELECT array_agg(elem) INTO v_id_list
          FROM jsonb_array_elements_text(p_ids) AS elem;
        UPDATE public.app_notifications
           SET is_read = true
         WHERE device_id = v_dev
           AND id = ANY(v_id_list);
    ELSE
        UPDATE public.app_notifications
           SET is_read = true
         WHERE device_id = v_dev;
    END IF;

    RETURN jsonb_build_object('ok', true);
END;
$$;
GRANT EXECUTE ON FUNCTION public.mark_my_notifications_read_rpc(text, text, text, jsonb) TO anon, authenticated;

CREATE OR REPLACE FUNCTION public.delete_my_notifications_rpc(
    p_device_id text,
    p_pin_hash text DEFAULT '',
    p_device_secret text DEFAULT '',
    p_ids jsonb DEFAULT NULL
)
RETURNS jsonb
LANGUAGE plpgsql
SECURITY DEFINER
SET search_path = public
AS $$
DECLARE
    v_dev text := trim(coalesce(p_device_id, ''));
    v_verify jsonb;
    v_id_list text[];
BEGIN
    v_verify := public.internal_verify_device_or_pin(v_dev, p_pin_hash, p_device_secret);
    IF NOT coalesce((v_verify->>'ok')::boolean, false) THEN
        RETURN v_verify;
    END IF;

    IF p_ids IS NOT NULL AND jsonb_typeof(p_ids) = 'array' AND jsonb_array_length(p_ids) > 0 THEN
        SELECT array_agg(elem) INTO v_id_list
          FROM jsonb_array_elements_text(p_ids) AS elem;
        DELETE FROM public.app_notifications
         WHERE device_id = v_dev
           AND id = ANY(v_id_list);
    ELSE
        DELETE FROM public.app_notifications
         WHERE device_id = v_dev;
    END IF;

    RETURN jsonb_build_object('ok', true);
END;
$$;
GRANT EXECUTE ON FUNCTION public.delete_my_notifications_rpc(text, text, text, jsonb) TO anon, authenticated;

-- Garantir permissões públicas na view de diretório usada por Online Authors e Pesquisa
GRANT SELECT ON public.public_sellers_directory TO anon, authenticated;
GRANT SELECT ON public.public_sellers TO anon, authenticated;

NOTIFY pgrst, 'reload schema';
NOTIFY pgrst, 'reload config';
