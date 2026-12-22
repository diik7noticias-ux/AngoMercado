-- ═════════════════════════════════════════════════════════════════════════════
-- TRILHO G — CORREÇÃO DE PESQUISA DE UTILIZADORES, CONEXÕES & DESCONEXÕES
-- Execute este script completo no SQL Editor do Supabase.
-- 100% seguro e idempotente (pode re-executar sem perder dados).
--
-- O que este script resolve:
--   1. Garante que public_sellers_directory e public_sellers têm todas as
--      colunas públicas necessárias (sem expor contactos privados/PIN/BI)
--   2. Atualiza get_my_connections_v2 para devolver o nome/local/selo REAL do
--      outro utilizador mesmo em conexões enviadas (creq__EU__OUTRO) — evitando
--      conexões perdidas após reinstalar ou limpar cache
--   3. Atualiza delete_my_connection_rpc para remover ambos os sentidos
--      (creq__A__B e creq__B__A) de forma atómica ao desconectar
--   4. Limpa quaisquer conexões duplicadas mútuas que obriguem a conectar ou
--      desconectar mais de uma vez
--   5. Garante resolve_chat_peer público e seguro (resolve por ID, telefone ou nome)
-- ═════════════════════════════════════════════════════════════════════════════

-- ─── 1. Views públicas de pesquisa de utilizadores ───────────────────────────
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

DO $$
BEGIN
    IF to_regclass('public.public_sellers') IS NOT NULL THEN
        EXECUTE 'DROP VIEW IF EXISTS public.public_sellers';
    END IF;
END $$;

CREATE OR REPLACE VIEW public.public_sellers AS
SELECT * FROM public.public_sellers_directory;

GRANT SELECT ON public.public_sellers TO anon, authenticated;

-- Índices úteis para pesquisa rápida de utilizadores
CREATE INDEX IF NOT EXISTS idx_sellers_name_lower ON public.sellers (lower(name));
CREATE INDEX IF NOT EXISTS idx_sellers_updated_at ON public.sellers (updated_at DESC);

-- ─── 2. Limpar conexões duplicadas mútuas existentes (creq__A__B + creq__B__A)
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
            IF r.status = 'BLOCKED' OR v_rev_status = 'BLOCKED' THEN
                UPDATE public.user_connections SET status = 'BLOCKED' WHERE id = r.id;
            ELSIF r.status = 'ACCEPTED' OR v_rev_status = 'ACCEPTED'
               OR (r.status = 'PENDING_INCOMING' AND v_rev_status = 'PENDING_INCOMING') THEN
                UPDATE public.user_connections SET status = 'ACCEPTED' WHERE id = r.id;
            END IF;
            DELETE FROM public.user_connections WHERE id = v_rev_id;
        END IF;
    END LOOP;
END $$;

-- ─── 3. get_my_connections_v2 enriquecido com o perfil real da outra pessoa ──
CREATE OR REPLACE FUNCTION public.get_my_connections_v2(
    p_device_id text,
    p_pin_hash text default '',
    p_device_secret text default ''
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
           OR c.id LIKE 'creq__%__' || v_dev
        ORDER BY c.created_at DESC
        LIMIT 200
    ) q;

    RETURN jsonb_build_object('ok', true, 'connections', v_rows);
END;
$$;

GRANT EXECUTE ON FUNCTION public.get_my_connections_v2(text, text, text) TO anon, authenticated;

-- ─── 4. delete_my_connection_rpc remove ambos os sentidos (A->B e B->A) ──────
CREATE OR REPLACE FUNCTION public.delete_my_connection_rpc(
    p_device_id text,
    p_pin_hash text default '',
    p_device_secret text default '',
    p_connection_id text default ''
)
RETURNS jsonb
LANGUAGE plpgsql
SECURITY DEFINER
SET search_path = public
AS $$
DECLARE
    v_dev text := trim(coalesce(p_device_id, ''));
    v_cid text := trim(coalesce(p_connection_id, ''));
    v_part_a text;
    v_part_b text;
    v_reverse_id text;
    v_verify jsonb;
BEGIN
    v_verify := public.internal_verify_device_or_pin(v_dev, p_pin_hash, p_device_secret);
    IF NOT coalesce((v_verify->>'ok')::boolean, false) THEN
        RETURN v_verify;
    END IF;

    IF v_cid NOT LIKE 'creq__' || v_dev || '__%' AND v_cid NOT LIKE 'creq__%__' || v_dev THEN
        RETURN jsonb_build_object('ok', false, 'error', 'Sem permissão para remover esta conexão.');
    END IF;

    v_part_a := split_part(v_cid, '__', 2);
    v_part_b := split_part(v_cid, '__', 3);
    v_reverse_id := CASE
        WHEN v_part_a <> '' AND v_part_b <> '' THEN 'creq__' || v_part_b || '__' || v_part_a
        ELSE ''
    END;

    DELETE FROM public.user_connections
     WHERE id = v_cid
        OR (v_reverse_id <> '' AND id = v_reverse_id);

    RETURN jsonb_build_object('ok', true);
END;
$$;

GRANT EXECUTE ON FUNCTION public.delete_my_connection_rpc(text, text, text, text) TO anon, authenticated;

-- ─── 5. Recarregar contagem de conexões de todos os utilizadores ─────────────
DO $$
BEGIN
    PERFORM set_config('app.trusted_rpc', 'true', true);
    UPDATE public.sellers s
       SET connections_count = (
           SELECT count(*)::integer
             FROM public.user_connections c
            WHERE c.status = 'ACCEPTED'
              AND (c.id LIKE 'creq__' || s.device_id || '__%'
                OR c.id LIKE 'creq__%__' || s.device_id)
       );
END $$;

-- ─── 6. Garantir resolve_chat_peer acessível para pesquisa / conexões ────────
GRANT EXECUTE ON FUNCTION public.resolve_chat_peer(text, text, text) TO anon, authenticated;

NOTIFY pgrst, 'reload schema';
NOTIFY pgrst, 'reload config';
