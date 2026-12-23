-- ═════════════════════════════════════════════════════════════════════════════
-- TRILHO L — SITE VISITANTE SEGURO, LIMITES DE TEXTO & REMOÇÃO DE LOGIN WEB
-- Execute este script completo no SQL Editor do Supabase.
-- 100% seguro, idempotente e compatível com o aplicativo Android.
--
-- O que este script garante:
--   1. Corrige as views public_sellers_directory e public_sellers expondo
--      `contact` APENAS para contas comerciais (STORE/COMPANY), e NUNCA
--      para contas pessoais (PERSON) — corrigindo a página /perfil/[id].
--   2. Remove eventuais RPCs legadas de login/sessão/edição web (se existirem).
--   3. Endurece add_product_comment com limites estritos (nome <= 40, texto 2..400).
--   4. Cria a RPC segura add_feed_comment para comentários em publicações
--      sociais com limites estritos e atualização atómica de comments_count.
--   5. Cria a RPC segura submit_public_feedback_rpc para Sugestões de Melhoria
--      e Denúncias com validação e limites estritos de caracteres.
-- ═════════════════════════════════════════════════════════════════════════════

-- ─── 1. Remover eventuais funções de autenticação/sessão web legadas ─────────
DROP FUNCTION IF EXISTS public.web_login(text, text, text, text);
DROP FUNCTION IF EXISTS public.web_login(text, text);
DROP FUNCTION IF EXISTS public.web_validate_session(text);
DROP FUNCTION IF EXISTS public.web_logout(text);
DROP FUNCTION IF EXISTS public.web_update_profile(text, text, text, text, text);

-- ─── 2. Views públicas de perfis com `contact` mascarado para PERSON ─────────
DROP VIEW IF EXISTS public.public_sellers;
DROP VIEW IF EXISTS public.public_sellers_directory;

CREATE VIEW public.public_sellers_directory AS
SELECT
    device_id,
    account_number,
    seller_tier,
    account_type,
    name,
    bio,
    CASE
        WHEN upper(trim(coalesce(account_type, 'PERSON'))) IN ('STORE', 'COMPANY')
            THEN coalesce(contact, '')
        ELSE ''
    END AS contact,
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

CREATE VIEW public.public_sellers AS
SELECT * FROM public.public_sellers_directory;

GRANT SELECT ON public.public_sellers TO anon, authenticated;

-- ─── 3. Endurecer add_product_comment (nome <= 40, texto 2..400) ──────────────
CREATE OR REPLACE FUNCTION public.add_product_comment(
    p_id text,
    p_product_id text,
    p_author_name text,
    p_author_location text DEFAULT '',
    p_text text DEFAULT '',
    p_parent_comment_id text DEFAULT NULL,
    p_is_seller_reply boolean DEFAULT false,
    p_author_actor_id text DEFAULT '',
    p_created_at bigint DEFAULT 0
)
RETURNS jsonb
LANGUAGE plpgsql
SECURITY DEFINER
SET search_path = public
AS $$
DECLARE
    v_prod public.products%rowtype;
    v_now bigint := CASE WHEN coalesce(p_created_at, 0) > 0 THEN p_created_at ELSE (extract(epoch from now()) * 1000)::bigint END;
    v_actor text := trim(coalesce(p_author_actor_id, ''));
    v_is_reply boolean := coalesce(p_is_seller_reply, false) AND p_parent_comment_id IS NOT NULL;
    v_raw_author text := public.sanitize_clean_text(p_author_name, 40);
    v_clean_author text := CASE
        WHEN lower(coalesce(v_raw_author, '')) IN ('', 'anonimo', 'anónimo') THEN 'Anónimo'
        ELSE v_raw_author
    END;
    v_clean_location text := public.sanitize_clean_text(p_author_location, 80);
    v_clean_text text := public.sanitize_clean_text(p_text, 400);
    v_count integer := 0;
BEGIN
    IF v_actor = '' THEN
        RETURN jsonb_build_object('ok', false, 'error', 'Identificação inválida.');
    END IF;

    IF char_length(v_clean_text) < 2 THEN
        RETURN jsonb_build_object('ok', false, 'error', 'O comentário deve ter pelo menos 2 caracteres.');
    END IF;

    SELECT * INTO v_prod FROM public.products WHERE id = trim(p_product_id) FOR UPDATE;
    IF NOT FOUND THEN
        RETURN jsonb_build_object('ok', false, 'error', 'Anúncio não encontrado.');
    END IF;

    IF NOT v_is_reply THEN
        IF EXISTS (
            SELECT 1 FROM public.product_comments
            WHERE product_id = v_prod.id
              AND author_actor_id = v_actor
              AND (parent_comment_id IS NULL OR is_seller_reply = false)
        ) THEN
            RETURN jsonb_build_object(
                'ok', false,
                'already_commented', true,
                'comments_count', v_prod.comments_count,
                'error', 'Só pode comentar uma vez neste anúncio.'
            );
        END IF;
    ELSE
        IF EXISTS (
            SELECT 1 FROM public.product_comments
            WHERE product_id = v_prod.id
              AND parent_comment_id = p_parent_comment_id
              AND is_seller_reply = true
        ) THEN
            RETURN jsonb_build_object(
                'ok', false,
                'already_commented', true,
                'comments_count', v_prod.comments_count,
                'error', 'Já respondeu a este comentário.'
            );
        END IF;
    END IF;

    INSERT INTO public.product_comments(
        id, product_id, author_name, author_location, text,
        parent_comment_id, is_seller_reply, author_actor_id, created_at
    )
    VALUES (
        left(trim(coalesce(p_id, '')), 64),
        v_prod.id,
        v_clean_author,
        v_clean_location,
        v_clean_text,
        nullif(trim(coalesce(p_parent_comment_id, '')), ''),
        v_is_reply,
        left(v_actor, 80),
        v_now
    );

    SELECT count(*)::integer INTO v_count
    FROM public.product_comments
    WHERE product_id = v_prod.id;

    UPDATE public.products
    SET comments_count = v_count
    WHERE id = v_prod.id;

    RETURN jsonb_build_object(
        'ok', true,
        'already_commented', false,
        'comments_count', v_count
    );
EXCEPTION
    WHEN unique_violation THEN
        RETURN jsonb_build_object(
            'ok', false,
            'already_commented', true,
            'error', 'Só pode comentar uma vez neste anúncio.'
        );
END;
$$;
GRANT EXECUTE ON FUNCTION public.add_product_comment(text, text, text, text, text, text, boolean, text, bigint) TO anon, authenticated;

-- ─── 4. Nova RPC atómica para comentários em publicações (feed_posts) ───────
CREATE OR REPLACE FUNCTION public.add_feed_comment(
    p_id text,
    p_post_id text,
    p_author_name text,
    p_author_location text DEFAULT '',
    p_text text DEFAULT '',
    p_parent_comment_id text DEFAULT NULL,
    p_actor_id text DEFAULT '',
    p_created_at bigint DEFAULT 0
)
RETURNS jsonb
LANGUAGE plpgsql
SECURITY DEFINER
SET search_path = public
AS $$
DECLARE
    v_post public.feed_posts%rowtype;
    v_now bigint := CASE WHEN coalesce(p_created_at, 0) > 0 THEN p_created_at ELSE (extract(epoch from now()) * 1000)::bigint END;
    v_raw_author text := public.sanitize_clean_text(p_author_name, 40);
    v_clean_author text := CASE
        WHEN lower(coalesce(v_raw_author, '')) IN ('', 'anonimo', 'anónimo') THEN 'Anónimo'
        ELSE v_raw_author
    END;
    v_clean_location text := public.sanitize_clean_text(p_author_location, 80);
    v_clean_text text := public.sanitize_clean_text(p_text, 400);
    v_count integer := 0;
BEGIN
    IF char_length(v_clean_text) < 2 THEN
        RETURN jsonb_build_object('ok', false, 'error', 'O comentário deve ter pelo menos 2 caracteres.');
    END IF;

    SELECT * INTO v_post FROM public.feed_posts WHERE id = trim(p_post_id) FOR UPDATE;
    IF NOT FOUND THEN
        RETURN jsonb_build_object('ok', false, 'error', 'Publicação não encontrada.');
    END IF;

    INSERT INTO public.feed_comments(
        id, post_id, author_name, author_location, text,
        parent_comment_id, is_seed_reply, created_at
    )
    VALUES (
        left(trim(coalesce(p_id, '')), 64),
        v_post.id,
        v_clean_author,
        v_clean_location,
        v_clean_text,
        nullif(trim(coalesce(p_parent_comment_id, '')), ''),
        false,
        v_now
    )
    ON CONFLICT (id) DO NOTHING;

    SELECT count(*)::integer INTO v_count
    FROM public.feed_comments
    WHERE post_id = v_post.id;

    UPDATE public.feed_posts
    SET comments_count = v_count
    WHERE id = v_post.id;

    RETURN jsonb_build_object(
        'ok', true,
        'comments_count', v_count
    );
END;
$$;
GRANT EXECUTE ON FUNCTION public.add_feed_comment(text, text, text, text, text, text, text, bigint) TO anon, authenticated;

-- ─── 5. Nova RPC segura para Sugestões de Melhoria e Denúncias ───────────────
CREATE OR REPLACE FUNCTION public.submit_public_feedback_rpc(
    p_id text,
    p_kind text DEFAULT 'SUGGESTION',
    p_target_id text DEFAULT '',
    p_target_author text DEFAULT '',
    p_reason text DEFAULT '',
    p_details text DEFAULT '',
    p_reporter_name text DEFAULT 'Anónimo',
    p_created_at bigint DEFAULT 0
)
RETURNS jsonb
LANGUAGE plpgsql
SECURITY DEFINER
SET search_path = public
AS $$
DECLARE
    v_kind text := CASE
        WHEN upper(trim(coalesce(p_kind, 'SUGGESTION'))) = 'REPORT' THEN 'REPORT'
        ELSE 'SUGGESTION'
    END;
    v_reason text := public.sanitize_clean_text(p_reason, 100);
    v_details text := public.sanitize_clean_text(p_details, 600);
    v_raw_name text := public.sanitize_clean_text(p_reporter_name, 40);
    v_name text := CASE
        WHEN lower(coalesce(v_raw_name, '')) IN ('', 'anonimo', 'anónimo') THEN 'Anónimo'
        ELSE v_raw_name
    END;
    v_now bigint := CASE WHEN coalesce(p_created_at, 0) > 0 THEN p_created_at ELSE (extract(epoch from now()) * 1000)::bigint END;
BEGIN
    IF char_length(v_reason) < 3 THEN
        RETURN jsonb_build_object('ok', false, 'error', 'Indique um assunto ou motivo válido (mínimo 3 caracteres).');
    END IF;

    IF v_kind = 'SUGGESTION' AND char_length(v_details) < 10 THEN
        RETURN jsonb_build_object('ok', false, 'error', 'Descreva a sua sugestão com pelo menos 10 caracteres.');
    END IF;

    INSERT INTO public.feedback_reports(
        id, kind, target_id, target_author, reason, details,
        reporter_name, reporter_contact, status, created_at
    )
    VALUES (
        left(trim(coalesce(p_id, '')), 64),
        v_kind,
        left(trim(coalesce(p_target_id, '')), 120),
        left(public.sanitize_clean_text(p_target_author, 80), 80),
        v_reason,
        v_details,
        v_name,
        '',
        'OPEN',
        v_now
    )
    ON CONFLICT (id) DO NOTHING;

    RETURN jsonb_build_object('ok', true);
END;
$$;
GRANT EXECUTE ON FUNCTION public.submit_public_feedback_rpc(text, text, text, text, text, text, text, bigint) TO anon, authenticated;

NOTIFY pgrst, 'reload schema';
NOTIFY pgrst, 'reload config';
