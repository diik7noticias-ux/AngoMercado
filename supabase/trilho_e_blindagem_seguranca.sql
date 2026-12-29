-- ============================================================================
-- TRILHO E — BLINDAGEM DE SEGURANÇA (ARQUITETURA HÍBRIDA ECONÓMICA)
-- Admin: Supabase Auth (JWT) + fallback com bloqueio anti-força-bruta
-- Utilizadores: device_id + device_secret (256-bit) + PIN com bloqueio
-- Execute no SQL Editor do Supabase (idempotente — seguro reexecutar).
-- ============================================================================

create extension if not exists pgcrypto;

-- ─── 1. COLUNAS DE SEGURANÇA E UNICIDADE DO BI ──────────────────────────────
alter table public.sellers
    add column if not exists bi_number_hash text not null default '';

-- Impede que o mesmo BI verifique múltiplas contas (anti-Sybil real no servidor)
create unique index if not exists idx_sellers_verified_bi_unique
    on public.sellers (bi_number_hash)
    where bi_status = 'VERIFIED' and bi_number_hash <> '';

-- Segredo criptográfico do dispositivo (armazenado apenas como hash com salt)
alter table public.seller_secrets
    add column if not exists device_secret_salt text not null default '';
alter table public.seller_secrets
    add column if not exists device_secret_hash text not null default '';

-- Bloqueio anti-força-bruta para logins de Admin (5 falhas -> 15 min)
create table if not exists public.admin_auth_guards (
    email text primary key,
    failed_attempts integer not null default 0,
    locked_until bigint not null default 0,
    updated_at bigint not null default 0
);

-- Rate limit interno do servidor (Edge Functions & RPCs sensíveis)
create table if not exists public.security_rate_limits (
    bucket_key text primary key,
    hits integer not null default 0,
    window_started_at bigint not null default 0
);

alter table public.admin_auth_guards enable row level security;
alter table public.security_rate_limits enable row level security;

revoke all on table public.admin_auth_guards from public, anon, authenticated;
revoke all on table public.security_rate_limits from public, anon, authenticated;
revoke all on table public.seller_secrets from public, anon, authenticated;
revoke all on table public.admin_members from public, anon, authenticated;
revoke all on table public.app_config from public, anon, authenticated;

-- ─── 2. FECHO DE RLS EM TABELAS SENSÍVEIS ──────────────────────────────────
-- app_settings: leitura pública (verificar atualização obrigatória); escrita APENAS via RPC admin
alter table public.app_settings enable row level security;
drop policy if exists "admin_rw_app_settings" on public.app_settings;
drop policy if exists "public_read_app_settings" on public.app_settings;
drop policy if exists "public_rw_app_settings" on public.app_settings;
create policy "public_read_app_settings"
    on public.app_settings for select
    using (true);
revoke insert, update, delete on table public.app_settings from public, anon, authenticated;

-- app_versions: apenas leitura pública
do $$
begin
    if to_regclass('public.app_versions') is not null then
        execute 'alter table public.app_versions enable row level security';
        execute 'drop policy if exists "public_rw_app_versions" on public.app_versions';
        execute 'drop policy if exists "public_read_app_versions" on public.app_versions';
        execute 'create policy "public_read_app_versions" on public.app_versions for select using (true)';
        execute 'revoke insert, update, delete on table public.app_versions from public, anon, authenticated';
    end if;
end $$;

-- Impedir DELETE direto via REST nas tabelas financeiras / contas
revoke delete on table public.sellers from public, anon, authenticated;
revoke delete on table public.payment_receipts from public, anon, authenticated;
revoke insert, update, delete on table public.wallet_transactions from public, anon, authenticated;

-- Storage: product-media deixa de permitir UPDATE/DELETE anónimo (apenas leitura + upload)
drop policy if exists "product_media_public_all" on storage.objects;
drop policy if exists "product_media_public_read" on storage.objects;
drop policy if exists "product_media_public_insert" on storage.objects;
create policy "product_media_public_read"
    on storage.objects for select
    using (bucket_id = 'product-media');
create policy "product_media_public_insert"
    on storage.objects for insert
    with check (
        bucket_id = 'product-media'
        and name not like '%..%'
    );

-- Storage: verification-docs continua privado (apenas INSERT com prefixo de pasta válido)
update storage.buckets set public = false where id = 'verification-docs';
drop policy if exists "verification_docs_upload_only" on storage.objects;
create policy "verification_docs_upload_only"
    on storage.objects for insert
    with check (
        bucket_id = 'verification-docs'
        and position('/' in name) > 1
        and name not like '%..%'
    );

-- ─── 3. HELPERS INTERNOS (NUNCA EXPOSTOS AO CLIENTE) ────────────────────────
create or replace function public.internal_normalize_bi_hash(p_bi text)
returns text
language sql
immutable
as $$
    select case
        when length(upper(regexp_replace(coalesce(p_bi, ''), '[^A-Za-z0-9]', '', 'g'))) < 6 then ''
        else encode(
            sha256(convert_to('konexao_bi_v1:' || upper(regexp_replace(coalesce(p_bi, ''), '[^A-Za-z0-9]', '', 'g')), 'UTF8')),
            'hex'
        )
    end;
$$;
revoke execute on function public.internal_normalize_bi_hash(text) from public, anon, authenticated;

create or replace function public.internal_enforce_rate_limit(
    p_bucket_key text,
    p_max integer,
    p_window_seconds integer
)
returns boolean
language plpgsql
security definer
set search_path = public
as $$
declare
    v_key text := left(trim(coalesce(p_bucket_key, '')), 180);
    v_now bigint := (extract(epoch from now()) * 1000)::bigint;
    v_window_ms bigint := greatest(1, coalesce(p_window_seconds, 60))::bigint * 1000;
    v_limit integer := greatest(1, coalesce(p_max, 10));
    v_row public.security_rate_limits%rowtype;
begin
    if v_key = '' then
        return false;
    end if;

    insert into public.security_rate_limits(bucket_key, hits, window_started_at)
    values (v_key, 1, v_now)
    on conflict (bucket_key) do update set
        hits = case
            when (v_now - public.security_rate_limits.window_started_at) >= v_window_ms then 1
            else public.security_rate_limits.hits + 1
        end,
        window_started_at = case
            when (v_now - public.security_rate_limits.window_started_at) >= v_window_ms then v_now
            else public.security_rate_limits.window_started_at
        end
    returning * into v_row;

    return v_row.hits <= v_limit;
end;
$$;
revoke execute on function public.internal_enforce_rate_limit(text, integer, integer) from public, anon, authenticated;

-- Exposta apenas a service_role (Edge Functions)
create or replace function public.check_edge_rate_limit(
    p_bucket_key text,
    p_max integer,
    p_window_seconds integer
)
returns jsonb
language plpgsql
security definer
set search_path = public
as $$
declare
    v_allowed boolean;
begin
    v_allowed := public.internal_enforce_rate_limit(p_bucket_key, p_max, p_window_seconds);
    return jsonb_build_object('ok', v_allowed);
end;
$$;
revoke execute on function public.check_edge_rate_limit(text, integer, integer) from public, anon, authenticated;

-- Leitura oficial de dados bancários (apenas service_role -> Edge Function analyze-receipt-ai)
create or replace function public.get_official_payment_config()
returns jsonb
language plpgsql
security definer
set search_path = public
as $$
declare
    v_cfg public.app_config%rowtype;
begin
    select * into v_cfg from public.app_config where id = 1 limit 1;
    return jsonb_build_object(
        'payment_iban', coalesce(nullif(v_cfg.payment_iban, ''), ''),
        'payment_express_phone', coalesce(nullif(v_cfg.payment_express_phone, ''), ''),
        'payment_beneficiary', coalesce(nullif(v_cfg.payment_beneficiary, ''), 'Konexão Administração')
    );
end;
$$;
revoke execute on function public.get_official_payment_config() from public, anon, authenticated;

-- ─── 4. VERIFICAÇÃO DE PIN COM BLOQUEIO REAL CONTRA FORÇA BRUTA ─────────────
create or replace function public.internal_verify_pin(
    p_device_id text,
    p_pin_hash text
)
returns jsonb
language plpgsql
security definer
set search_path = public
as $$
declare
    v_dev text := trim(coalesce(p_device_id, ''));
    v_pin text := lower(trim(coalesce(p_pin_hash, '')));
    v_now bigint := (extract(epoch from now()) * 1000)::bigint;
    v_seller public.sellers%rowtype;
    v_secret public.seller_secrets%rowtype;
    v_salt text;
    v_computed text;
    v_match boolean := false;
    v_attempts integer := 0;
begin
    if v_dev = '' or length(v_pin) <> 64 then
        return jsonb_build_object('ok', false, 'error', 'PIN de segurança inválido.');
    end if;

    select * into v_seller from public.sellers where device_id = v_dev;
    if not found then
        return jsonb_build_object('ok', false, 'error', 'Conta não encontrada.');
    end if;

    -- Garante linha em seller_secrets para contas legadas (para poder contar falhas!)
    insert into public.seller_secrets(device_id, pin_salt, pin_hash, failed_attempts, locked_until, updated_at)
    values (
        v_dev,
        encode(gen_random_bytes(24), 'hex'),
        '',
        0,
        0,
        v_now
    )
    on conflict (device_id) do nothing;

    select * into v_secret from public.seller_secrets where device_id = v_dev for update;
    if v_secret.locked_until > v_now then
        return jsonb_build_object(
            'ok', false,
            'locked', true,
            'error', 'Muitas tentativas incorretas. Aguarde 15 minutos.'
        );
    end if;

    if coalesce(v_secret.pin_hash, '') <> '' then
        v_computed := encode(sha256(convert_to(v_secret.pin_salt || ':' || v_pin, 'UTF8')), 'hex');
        v_match := (v_computed = v_secret.pin_hash);
    elsif coalesce(v_seller.pin_hash, '') <> '' then
        v_match := (lower(trim(v_seller.pin_hash)) = v_pin);
        if v_match then
            -- Migra automaticamente para salt criptográfico em seller_secrets
            v_salt := encode(gen_random_bytes(24), 'hex');
            update public.seller_secrets
            set pin_salt = v_salt,
                pin_hash = encode(sha256(convert_to(v_salt || ':' || v_pin, 'UTF8')), 'hex'),
                failed_attempts = 0,
                locked_until = 0,
                updated_at = v_now
            where device_id = v_dev;
        end if;
    end if;

    if not v_match then
        v_attempts := coalesce(v_secret.failed_attempts, 0) + 1;
        update public.seller_secrets
        set failed_attempts = v_attempts,
            locked_until = case when v_attempts >= 5 then v_now + 900000 else 0 end,
            updated_at = v_now
        where device_id = v_dev;

        if v_attempts >= 5 then
            return jsonb_build_object(
                'ok', false,
                'locked', true,
                'error', 'PIN bloqueado por 15 minutos após 5 tentativas incorretas.'
            );
        end if;
        return jsonb_build_object('ok', false, 'error', 'PIN de segurança incorreto.');
    end if;

    update public.seller_secrets
    set failed_attempts = 0, locked_until = 0, updated_at = v_now
    where device_id = v_dev;

    return jsonb_build_object('ok', true);
end;
$$;
revoke execute on function public.internal_verify_pin(text, text) from public, anon, authenticated;

-- Emissão e validação de segredo criptográfico por dispositivo (sem gastar Supabase Auth MAU)
create or replace function public.issue_device_secret(
    p_device_id text,
    p_pin_hash text default ''
)
returns jsonb
language plpgsql
security definer
set search_path = public
as $$
declare
    v_dev text := trim(coalesce(p_device_id, ''));
    v_now bigint := (extract(epoch from now()) * 1000)::bigint;
    v_secret public.seller_secrets%rowtype;
    v_raw_secret text;
    v_salt text;
    v_verify jsonb;
begin
    if v_dev = '' or length(v_dev) > 120 then
        return jsonb_build_object('ok', false, 'error', 'Identificador de dispositivo inválido.');
    end if;

    if not public.internal_enforce_rate_limit('issue_secret:' || v_dev, 6, 300) then
        return jsonb_build_object('ok', false, 'error', 'Muitos pedidos seguidos. Aguarde alguns minutos.');
    end if;

    if not exists (select 1 from public.sellers where device_id = v_dev) then
        return jsonb_build_object('ok', false, 'error', 'Conta não encontrada.');
    end if;

    select * into v_secret from public.seller_secrets where device_id = v_dev for update;
    if found and coalesce(v_secret.device_secret_hash, '') <> '' then
        -- Já existe segredo: só permite renovar provando posse com o PIN!
        v_verify := public.internal_verify_pin(v_dev, p_pin_hash);
        if not coalesce((v_verify->>'ok')::boolean, false) then
            return jsonb_build_object('ok', false, 'error', coalesce(v_verify->>'error', 'PIN necessário para renovar a sessão do dispositivo.'));
        end if;
    end if;

    v_raw_secret := encode(gen_random_bytes(32), 'hex');
    v_salt := encode(gen_random_bytes(24), 'hex');

    insert into public.seller_secrets(
        device_id, pin_salt, pin_hash, device_secret_salt, device_secret_hash, failed_attempts, locked_until, updated_at
    ) values (
        v_dev, encode(gen_random_bytes(24), 'hex'), '', v_salt,
        encode(sha256(convert_to(v_salt || ':' || v_raw_secret, 'UTF8')), 'hex'),
        0, 0, v_now
    )
    on conflict (device_id) do update set
        device_secret_salt = excluded.device_secret_salt,
        device_secret_hash = excluded.device_secret_hash,
        updated_at = v_now;

    return jsonb_build_object('ok', true, 'device_secret', v_raw_secret);
end;
$$;
grant execute on function public.issue_device_secret(text, text) to anon, authenticated;

create or replace function public.internal_verify_device_or_pin(
    p_device_id text,
    p_pin_hash text default '',
    p_device_secret text default ''
)
returns jsonb
language plpgsql
security definer
set search_path = public
as $$
declare
    v_dev text := trim(coalesce(p_device_id, ''));
    v_sec_token text := lower(trim(coalesce(p_device_secret, '')));
    v_pin text := lower(trim(coalesce(p_pin_hash, '')));
    v_secret public.seller_secrets%rowtype;
    v_computed text;
begin
    if v_dev = '' then
        return jsonb_build_object('ok', false, 'error', 'Identificador em falta.');
    end if;

    -- 1. Se apresentou device_secret válido, autoriza
    if length(v_sec_token) >= 32 then
        select * into v_secret from public.seller_secrets where device_id = v_dev;
        if found and coalesce(v_secret.device_secret_hash, '') <> '' then
            v_computed := encode(sha256(convert_to(v_secret.device_secret_salt || ':' || v_sec_token, 'UTF8')), 'hex');
            if v_computed = v_secret.device_secret_hash then
                return jsonb_build_object('ok', true, 'method', 'DEVICE_SECRET');
            end if;
        end if;
    end if;

    -- 2. Caso contrário, exige PIN válido (com lockout anti-força-bruta)
    if length(v_pin) = 64 then
        return public.internal_verify_pin(v_dev, v_pin);
    end if;

    return jsonb_build_object('ok', false, 'error', 'Autenticação do dispositivo ou PIN obrigatório.');
end;
$$;
revoke execute on function public.internal_verify_device_or_pin(text, text, text) from public, anon, authenticated;

-- Corrigir internal_is_conversation_member: correspondência EXATA (sem colisão por substring LIKE)
create or replace function public.internal_is_conversation_member(
    p_conv_id text,
    p_peer_id text,
    p_initiator_id text,
    p_device_id text
)
returns boolean
language plpgsql
immutable
as $$
declare
    v_clean_dev text := trim(coalesce(p_device_id, ''));
begin
    if v_clean_dev = '' then
        return false;
    end if;
    return coalesce(p_peer_id, '') = v_clean_dev
        or coalesce(p_initiator_id, '') = v_clean_dev;
end;
$$;
revoke execute on function public.internal_is_conversation_member(text, text, text, text) from public, anon, authenticated;

-- ─── 5. ADMIN: SUPABASE AUTH JWT + BLOQUEIO ANTI-FORÇA-BRUTA ────────────────
create or replace function public.verify_admin_permission(
    p_email text default '',
    p_password_hash text default '',
    p_required_perm text default 'ANY'
)
returns boolean
language plpgsql
security definer
set search_path = public
as $$
declare
    v_jwt_email text := lower(trim(coalesce(auth.jwt() ->> 'email', '')));
    v_clean_email text := lower(trim(coalesce(p_email, '')));
    v_hash text := trim(coalesce(p_password_hash, ''));
    v_now bigint := (extract(epoch from now()) * 1000)::bigint;
    v_member public.admin_members%rowtype;
    v_guard public.admin_auth_guards%rowtype;
    v_cfg public.app_config%rowtype;
    v_attempts integer := 0;
begin
    -- 1. Caminho preferencial e mais seguro: JWT real do Supabase Auth (e-mail verificado)
    if coalesce(auth.role(), '') = 'authenticated' and v_jwt_email <> '' then
        select * into v_member
        from public.admin_members
        where lower(email) = v_jwt_email and is_active = true
        limit 1;

        if found then
            return case upper(coalesce(p_required_perm, 'ANY'))
                when 'PAYMENTS' then v_member.can_review_payments or v_member.is_primary
                when 'BI' then v_member.can_review_bi or v_member.is_primary
                when 'MODERATE' then v_member.can_moderate_products or v_member.is_primary
                when 'PAYMENT_INFO' then v_member.can_manage_payment_info or v_member.is_primary
                when 'ADMINS' then v_member.can_manage_admins or v_member.is_primary
                else true
            end;
        end if;
        return false;
    end if;

    -- 2. Fallback transitório por hash com bloqueio obrigatório (5 falhas -> 15 min)
    if v_clean_email = '' or v_hash = '' then
        return false;
    end if;

    select * into v_guard from public.admin_auth_guards where email = v_clean_email for update;
    if found and v_guard.locked_until > v_now then
        return false;
    end if;

    select * into v_member
    from public.admin_members
    where lower(email) = v_clean_email and is_active = true
    limit 1;

    if found and coalesce(v_member.password_hash, '') <> '' and v_member.password_hash = v_hash then
        insert into public.admin_auth_guards(email, failed_attempts, locked_until, updated_at)
        values (v_clean_email, 0, 0, v_now)
        on conflict (email) do update set failed_attempts = 0, locked_until = 0, updated_at = v_now;

        return case upper(coalesce(p_required_perm, 'ANY'))
            when 'PAYMENTS' then v_member.can_review_payments or v_member.is_primary
            when 'BI' then v_member.can_review_bi or v_member.is_primary
            when 'MODERATE' then v_member.can_moderate_products or v_member.is_primary
            when 'PAYMENT_INFO' then v_member.can_manage_payment_info or v_member.is_primary
            when 'ADMINS' then v_member.can_manage_admins or v_member.is_primary
            else true
        end;
    end if;

    select * into v_cfg from public.app_config where id = 1 limit 1;
    if found and lower(coalesce(v_cfg.admin_email, '')) = v_clean_email
       and coalesce(v_cfg.password_hash, '') <> ''
       and v_cfg.password_hash = v_hash then
        insert into public.admin_auth_guards(email, failed_attempts, locked_until, updated_at)
        values (v_clean_email, 0, 0, v_now)
        on conflict (email) do update set failed_attempts = 0, locked_until = 0, updated_at = v_now;
        return true;
    end if;

    -- Regista falha e bloqueia após 5 erros
    v_attempts := coalesce(v_guard.failed_attempts, 0) + 1;
    insert into public.admin_auth_guards(email, failed_attempts, locked_until, updated_at)
    values (v_clean_email, v_attempts, case when v_attempts >= 5 then v_now + 900000 else 0 end, v_now)
    on conflict (email) do update set
        failed_attempts = v_attempts,
        locked_until = case when v_attempts >= 5 then v_now + 900000 else 0 end,
        updated_at = v_now;

    return false;
end;
$$;

-- Perfil do Admin autenticado via Supabase Auth (JWT)
create or replace function public.get_my_admin_profile()
returns jsonb
language plpgsql
security definer
set search_path = public
as $$
declare
    v_jwt_email text := lower(trim(coalesce(auth.jwt() ->> 'email', '')));
    v_member public.admin_members%rowtype;
begin
    if coalesce(auth.role(), '') <> 'authenticated' or v_jwt_email = '' then
        return jsonb_build_object('ok', false, 'error', 'Sessão Supabase Auth necessária.');
    end if;

    select * into v_member
    from public.admin_members
    where lower(email) = v_jwt_email and is_active = true
    limit 1;

    if not found then
        return jsonb_build_object('ok', false, 'error', 'Este e-mail não tem permissão de administrador.');
    end if;

    return jsonb_build_object(
        'ok', true,
        'member', jsonb_build_object(
            'email', v_member.email,
            'display_name', v_member.display_name,
            'role', v_member.role,
            'can_review_payments', v_member.can_review_payments,
            'can_review_bi', v_member.can_review_bi,
            'can_moderate_products', v_member.can_moderate_products,
            'can_manage_payment_info', v_member.can_manage_payment_info,
            'can_manage_admins', v_member.can_manage_admins,
            'is_primary', v_member.is_primary,
            'is_active', v_member.is_active,
            'created_at', v_member.created_at,
            'updated_at', v_member.updated_at
        )
    );
end;
$$;
grant execute on function public.get_my_admin_profile() to authenticated;

-- Endurecer authenticate_admin_member com bloqueio anti-força-bruta
create or replace function public.authenticate_admin_member(
    p_email text,
    p_password_hash text
)
returns jsonb
language plpgsql
security definer
set search_path = public
as $$
declare
    v_clean_email text := lower(trim(coalesce(p_email, '')));
    v_hash text := trim(coalesce(p_password_hash, ''));
    v_now bigint := (extract(epoch from now()) * 1000)::bigint;
    v_guard public.admin_auth_guards%rowtype;
    v_member public.admin_members%rowtype;
    v_cfg public.app_config%rowtype;
    v_attempts integer := 0;
begin
    if v_clean_email = '' or v_hash = '' then
        return jsonb_build_object('ok', false, 'error', 'Credenciais inválidas.');
    end if;

    select * into v_guard from public.admin_auth_guards where email = v_clean_email for update;
    if found and v_guard.locked_until > v_now then
        return jsonb_build_object('ok', false, 'locked', true, 'error', 'Conta administrativa bloqueada por 15 minutos devido a várias tentativas incorretas.');
    end if;

    select * into v_member
    from public.admin_members
    where lower(email) = v_clean_email and is_active = true
    limit 1;

    if found and coalesce(v_member.password_hash, '') <> '' and v_member.password_hash = v_hash then
        insert into public.admin_auth_guards(email, failed_attempts, locked_until, updated_at)
        values (v_clean_email, 0, 0, v_now)
        on conflict (email) do update set failed_attempts = 0, locked_until = 0, updated_at = v_now;

        return jsonb_build_object(
            'ok', true,
            'member', jsonb_build_object(
                'email', v_member.email,
                'display_name', v_member.display_name,
                'role', v_member.role,
                'can_review_payments', v_member.can_review_payments,
                'can_review_bi', v_member.can_review_bi,
                'can_moderate_products', v_member.can_moderate_products,
                'can_manage_payment_info', v_member.can_manage_payment_info,
                'can_manage_admins', v_member.can_manage_admins,
                'is_primary', v_member.is_primary,
                'is_active', v_member.is_active,
                'created_at', v_member.created_at,
                'updated_at', v_member.updated_at
            )
        );
    end if;

    select * into v_cfg from public.app_config where id = 1 limit 1;
    if found and lower(coalesce(v_cfg.admin_email, '')) = v_clean_email
       and coalesce(v_cfg.password_hash, '') <> ''
       and v_cfg.password_hash = v_hash then
        insert into public.admin_auth_guards(email, failed_attempts, locked_until, updated_at)
        values (v_clean_email, 0, 0, v_now)
        on conflict (email) do update set failed_attempts = 0, locked_until = 0, updated_at = v_now;

        return jsonb_build_object(
            'ok', true,
            'member', jsonb_build_object(
                'email', v_clean_email,
                'display_name', 'Administrador Principal',
                'role', 'SUPER_ADMIN',
                'can_review_payments', true,
                'can_review_bi', true,
                'can_moderate_products', true,
                'can_manage_payment_info', true,
                'can_manage_admins', true,
                'is_primary', true,
                'is_active', true,
                'created_at', 0,
                'updated_at', v_cfg.updated_at
            )
        );
    end if;

    v_attempts := coalesce(v_guard.failed_attempts, 0) + 1;
    insert into public.admin_auth_guards(email, failed_attempts, locked_until, updated_at)
    values (v_clean_email, v_attempts, case when v_attempts >= 5 then v_now + 900000 else 0 end, v_now)
    on conflict (email) do update set
        failed_attempts = v_attempts,
        locked_until = case when v_attempts >= 5 then v_now + 900000 else 0 end,
        updated_at = v_now;

    return jsonb_build_object('ok', false, 'error', 'E-mail ou senha administrativa incorretos.');
end;
$$;

-- Endurecer set_app_force_update: exige HTTPS e validação via verify_admin_permission
create or replace function public.set_app_force_update(
    p_admin_email text,
    p_admin_password_hash text,
    p_force_update boolean default true,
    p_download_url text default 'https://bit.ly/KonexaoOficial'
)
returns jsonb
language plpgsql
security definer
set search_path = public
as $$
declare
    v_now bigint := (extract(epoch from now()) * 1000)::bigint;
    v_url text := trim(coalesce(p_download_url, ''));
    v_force boolean := coalesce(p_force_update, true);
begin
    if not public.verify_admin_permission(p_admin_email, p_admin_password_hash, 'ADMINS') then
        return jsonb_build_object('ok', false, 'error', 'Sessão ou permissão administrativa inválida.');
    end if;

    if v_url = '' then
        v_url := 'https://bit.ly/KonexaoOficial';
    end if;

    if v_url !~* '^https://[a-z0-9.-]+\.[a-z]{2,}(/.*)?$' then
        return jsonb_build_object('ok', false, 'error', 'O link de atualização deve começar com https:// válido.');
    end if;

    insert into public.app_settings (id, force_update, download_url, updated_at)
    values (1, v_force, v_url, v_now)
    on conflict (id) do update set
        force_update = excluded.force_update,
        download_url = excluded.download_url,
        updated_at = excluded.updated_at;

    return jsonb_build_object(
        'ok', true,
        'force_update', v_force,
        'download_url', v_url,
        'updated_at', v_now
    );
end;
$$;

-- Proteger estatísticas administrativas (revogar acesso anónimo sem credenciais)
revoke execute on function public.get_receipt_dashboard_stats(integer) from public, anon;
grant execute on function public.get_receipt_dashboard_stats(integer) to authenticated;

-- ─── 6. PROTEGER RPCs FINANCEIRAS COM PROVA CRIPTOGRÁFICA ───────────────────
drop function if exists public.transfer_dt(text, text, bigint, text);
create or replace function public.transfer_dt(
    p_sender_device_id text,
    p_recipient_account text,
    p_amount bigint,
    p_note text default '',
    p_pin_hash text default '',
    p_device_secret text default ''
)
returns jsonb
language plpgsql
security definer
set search_path = public
as $$
declare
    v_verify jsonb;
    v_sender public.sellers%rowtype;
    v_recipient public.sellers%rowtype;
    v_now bigint := (extract(epoch from now()) * 1000)::bigint;
    v_clean_target text := upper(trim(coalesce(p_recipient_account, '')));
    v_clean_note text := public.sanitize_clean_text(p_note, 80);
    v_sender_new_balance bigint;
    v_recipient_new_balance bigint;
    v_tx_out_id text := 'tx_out_' || substr(encode(gen_random_bytes(8), 'hex'), 1, 12);
    v_tx_in_id text := 'tx_in_' || substr(encode(gen_random_bytes(8), 'hex'), 1, 12);
    v_notif_id text := 'notif_dt_' || substr(encode(gen_random_bytes(8), 'hex'), 1, 12);
begin
    -- Transferência DT exige PIN válido (com lockout) — nunca só device_id!
    if coalesce(trim(p_pin_hash), '') = '' then
        return jsonb_build_object('ok', false, 'error', 'Confirme o seu PIN de segurança para transferir DT.');
    end if;

    v_verify := public.internal_verify_pin(p_sender_device_id, p_pin_hash);
    if not coalesce((v_verify->>'ok')::boolean, false) then
        return v_verify;
    end if;

    if not public.internal_enforce_rate_limit('transfer_dt:' || trim(p_sender_device_id), 10, 300) then
        return jsonb_build_object('ok', false, 'error', 'Muitas transferências num curto período. Aguarde alguns minutos.');
    end if;

    if p_amount is null or p_amount < 10 then
        return jsonb_build_object('ok', false, 'error', 'O valor mínimo de transferência é 10 DT.');
    end if;

    perform set_config('app.trusted_rpc', 'true', true);

    select * into v_sender from public.sellers where device_id = p_sender_device_id for update;
    if not found then
        return jsonb_build_object('ok', false, 'error', 'Conta remetente não encontrada.');
    end if;
    if v_sender.bi_status <> 'VERIFIED' then
        return jsonb_build_object('ok', false, 'error', 'Apenas contas verificadas podem transferir DT.');
    end if;
    if v_sender.wallet_balance_kz < p_amount then
        return jsonb_build_object('ok', false, 'error', 'Saldo insuficiente em DT para esta transferência.');
    end if;

    select * into v_recipient
    from public.sellers
    where upper(account_number) = v_clean_target
       or upper(device_id) = v_clean_target
    limit 1
    for update;

    if not found then
        return jsonb_build_object('ok', false, 'error', 'Nenhuma conta encontrada com esse Número de Conta.');
    end if;
    if v_recipient.device_id = v_sender.device_id then
        return jsonb_build_object('ok', false, 'error', 'Não pode transferir DT para a sua própria conta.');
    end if;

    v_sender_new_balance := v_sender.wallet_balance_kz - p_amount;
    v_recipient_new_balance := v_recipient.wallet_balance_kz + p_amount;

    update public.sellers set wallet_balance_kz = v_sender_new_balance, updated_at = v_now where device_id = v_sender.device_id;
    update public.sellers set wallet_balance_kz = v_recipient_new_balance, updated_at = v_now where device_id = v_recipient.device_id;

    insert into public.wallet_transactions(id, device_id, type, amount_kz, description, created_at)
    values (
        v_tx_out_id, v_sender.device_id, 'TRANSFER_OUT', -p_amount,
        'Transferência para ' || v_recipient.name || ' (' || coalesce(nullif(v_recipient.account_number, ''), v_recipient.device_id) || ')' ||
            case when v_clean_note <> '' then ' • ' || v_clean_note else '' end,
        v_now
    );

    insert into public.wallet_transactions(id, device_id, type, amount_kz, description, created_at)
    values (
        v_tx_in_id, v_recipient.device_id, 'TRANSFER_IN', p_amount,
        'Recebido de ' || v_sender.name || ' (' || coalesce(nullif(v_sender.account_number, ''), v_sender.device_id) || ')' ||
            case when v_clean_note <> '' then ' • ' || v_clean_note else '' end,
        v_now
    );

    insert into public.app_notifications(id, device_id, title, message, category, is_read, created_at)
    values (
        v_notif_id, v_recipient.device_id, 'Recebeu ' || p_amount || ' DT!',
        v_sender.name || ' (' || coalesce(nullif(v_sender.account_number, ''), v_sender.device_id) || ') transferiu ' || p_amount || ' DT para a sua carteira.',
        'PAYMENT', false, v_now
    );

    return jsonb_build_object(
        'ok', true,
        'sender_new_balance', v_sender_new_balance,
        'recipient_name', v_recipient.name,
        'recipient_account', coalesce(nullif(v_recipient.account_number, ''), v_recipient.device_id),
        'tx_out_id', v_tx_out_id
    );
end;
$$;
grant execute on function public.transfer_dt(text, text, bigint, text, text, text) to anon, authenticated;

drop function if exists public.purchase_plan_with_wallet(text, text);
create or replace function public.purchase_plan_with_wallet(
    p_device_id text,
    p_plan_type text,
    p_pin_hash text default '',
    p_device_secret text default ''
)
returns jsonb
language plpgsql
security definer
set search_path = public
as $$
declare
    v_verify jsonb;
    v_seller public.sellers%rowtype;
    v_plan text := upper(trim(coalesce(p_plan_type, 'WEEKLY')));
    v_cost bigint;
    v_days bigint;
    v_label text;
    v_now bigint := (extract(epoch from now()) * 1000)::bigint;
    v_new_balance bigint;
    v_target_expiry bigint;
    v_tx_id text := 'tx_plan_' || substr(encode(gen_random_bytes(8), 'hex'), 1, 12);
    v_notif_id text := 'notif_plan_' || substr(encode(gen_random_bytes(8), 'hex'), 1, 12);
begin
    v_verify := public.internal_verify_device_or_pin(p_device_id, p_pin_hash, p_device_secret);
    if not coalesce((v_verify->>'ok')::boolean, false) then
        return v_verify;
    end if;

    perform set_config('app.trusted_rpc', 'true', true);

    v_cost := case v_plan when 'DAILY' then 50 when 'WEEKLY' then 150 when 'MONTHLY' then 450 else 150 end;
    v_days := case v_plan when 'DAILY' then 1 when 'WEEKLY' then 7 when 'MONTHLY' then 30 else 7 end;
    v_label := case v_plan when 'DAILY' then 'Plano Diário (24 horas)' when 'WEEKLY' then 'Plano Semanal (7 dias)' when 'MONTHLY' then 'Plano Mensal (30 dias)' else 'Plano Semanal (7 dias)' end;

    select * into v_seller from public.sellers where device_id = p_device_id for update;
    if not found then
        return jsonb_build_object('ok', false, 'error', 'Conta não encontrada.');
    end if;
    if coalesce(v_seller.wallet_balance_kz, 0) < v_cost then
        return jsonb_build_object('ok', false, 'error', 'Saldo insuficiente na carteira (' || v_cost || ' DT necessários).');
    end if;

    v_new_balance := v_seller.wallet_balance_kz - v_cost;
    v_target_expiry := greatest(v_now, coalesce(v_seller.plan_expires_at, v_now)) + (v_days * 86400000::bigint);

    update public.sellers
    set wallet_balance_kz = v_new_balance, plan_type = v_plan, plan_started_at = v_now, plan_expires_at = v_target_expiry, updated_at = v_now
    where device_id = v_seller.device_id;

    insert into public.wallet_transactions(id, device_id, type, amount_kz, description, created_at)
    values (v_tx_id, v_seller.device_id, 'PLAN_PURCHASE', -v_cost, 'Aquisição do ' || v_label, v_now);

    insert into public.app_notifications(id, device_id, title, message, category, is_read, created_at)
    values (v_notif_id, v_seller.device_id, 'Plano Ativado com a Carteira!', 'O seu ' || v_label || ' foi ativado usando o saldo da carteira (-' || v_cost || ' DT).', 'PAYMENT', false, v_now);

    return jsonb_build_object('ok', true, 'new_balance', v_new_balance, 'plan_expires_at', v_target_expiry);
end;
$$;
grant execute on function public.purchase_plan_with_wallet(text, text, text, text) to anon, authenticated;

drop function if exists public.sponsor_product_with_wallet(text, text, integer);
create or replace function public.sponsor_product_with_wallet(
    p_device_id text,
    p_product_id text,
    p_duration_hours integer default 24,
    p_pin_hash text default '',
    p_device_secret text default ''
)
returns jsonb
language plpgsql
security definer
set search_path = public
as $$
declare
    v_verify jsonb;
    v_seller public.sellers%rowtype;
    v_prod public.products%rowtype;
    v_hours integer := coalesce(p_duration_hours, 24);
    v_cost bigint;
    v_now bigint := (extract(epoch from now()) * 1000)::bigint;
    v_new_balance bigint;
    v_sponsored_until bigint;
    v_tx_id text := 'tx_spon_' || substr(encode(gen_random_bytes(8), 'hex'), 1, 12);
begin
    v_verify := public.internal_verify_device_or_pin(p_device_id, p_pin_hash, p_device_secret);
    if not coalesce((v_verify->>'ok')::boolean, false) then
        return v_verify;
    end if;

    perform set_config('app.trusted_rpc', 'true', true);

    v_cost := case when v_hours <= 12 then 50 when v_hours <= 24 then 100 when v_hours <= 72 then 300 else 600 end;

    select * into v_seller from public.sellers where device_id = p_device_id for update;
    if not found then
        return jsonb_build_object('ok', false, 'error', 'Conta não encontrada.');
    end if;
    select * into v_prod from public.products where id = p_product_id for update;
    if not found then
        return jsonb_build_object('ok', false, 'error', 'Produto não encontrado.');
    end if;
    -- Valida que o anúncio pertence ao próprio vendedor
    if coalesce(v_prod.seller_device_id, '') <> '' and v_prod.seller_device_id <> v_seller.device_id then
        return jsonb_build_object('ok', false, 'error', 'Só pode patrocinar os seus próprios anúncios.');
    end if;
    if coalesce(v_seller.wallet_balance_kz, 0) < v_cost then
        return jsonb_build_object('ok', false, 'error', 'Saldo insuficiente (' || v_cost || ' DT necessários).');
    end if;

    v_new_balance := v_seller.wallet_balance_kz - v_cost;
    v_sponsored_until := v_now + (v_hours::bigint * 3600000::bigint);

    update public.sellers set wallet_balance_kz = v_new_balance, updated_at = v_now where device_id = v_seller.device_id;
    update public.products set is_featured = true, sponsored_until = v_sponsored_until, expires_at = greatest(coalesce(expires_at, 0), v_sponsored_until) where id = p_product_id;

    insert into public.wallet_transactions(id, device_id, type, amount_kz, description, created_at)
    values (v_tx_id, v_seller.device_id, 'SPONSOR_AD', -v_cost, 'Patrocínio (' || v_hours || 'h): ' || v_prod.title, v_now);

    return jsonb_build_object('ok', true, 'new_balance', v_new_balance, 'sponsored_until', v_sponsored_until);
end;
$$;
grant execute on function public.sponsor_product_with_wallet(text, text, integer, text, text) to anon, authenticated;

-- Impedir forjar extrato via record_my_wallet_transaction
revoke execute on function public.record_my_wallet_transaction(text, text, text, text, bigint, text, bigint) from public, anon, authenticated;

-- ─── 7. ENDURECER RECUPERAÇÃO DE CONTA & EXCLUSÃO DE DOCUMENTOS ───────────────
create or replace function public.clear_my_verification_docs_meta(
    p_device_id text,
    p_pin_hash text
)
returns jsonb
language plpgsql
security definer
set search_path = public
as $$
declare
    v_dev text := trim(coalesce(p_device_id, ''));
    v_verify jsonb;
    v_seller public.sellers%rowtype;
    v_now bigint := (extract(epoch from now()) * 1000)::bigint;
    v_paths text[];
begin
    if v_dev = '' or v_dev ~ '[/\\.]' and v_dev like '%..%' then
        return jsonb_build_object('ok', false, 'error', 'Identificador inválido.');
    end if;

    v_verify := public.internal_verify_pin(v_dev, p_pin_hash);
    if not coalesce((v_verify->>'ok')::boolean, false) then
        return v_verify;
    end if;

    select * into v_seller from public.sellers where device_id = v_dev for update;
    if not found then
        return jsonb_build_object('ok', false, 'error', 'Conta não encontrada.');
    end if;

    v_paths := array(
        select p from unnest(array[v_seller.bi_photo_path, v_seller.bi_back_photo_path, v_seller.selfie_photo_path]) as p
        where coalesce(trim(p), '') <> ''
          and p like v_dev || '/%'
          and p not like '%..%'
    );

    perform set_config('app.trusted_rpc', 'true', true);

    update public.sellers
    set bi_photo_path = '',
        bi_back_photo_path = '',
        selfie_photo_path = '',
        document_paths_json = '{}',
        updated_at = v_now
    where device_id = v_dev;

    return jsonb_build_object('ok', true, 'removed_paths', to_jsonb(v_paths));
end;
$$;
revoke execute on function public.clear_my_verification_docs_meta(text, text) from public, anon, authenticated;

-- Endurecer verify_seller_access_code: sempre cria seller_secrets p/ bloquear força bruta e NÃO devolve access_code/pin_hash
create or replace function public.verify_seller_access_code(
    p_contact text,
    p_access_code text
)
returns jsonb
language plpgsql
security definer
set search_path = public
as $$
declare
    v_digits text := regexp_replace(coalesce(p_contact, ''), '[^0-9]', '', 'g');
    v_code text := upper(trim(coalesce(p_access_code, '')));
    v_seller public.sellers%rowtype;
    v_secret public.seller_secrets%rowtype;
    v_now bigint := (extract(epoch from now()) * 1000)::bigint;
    v_attempts integer := 0;
begin
    if length(v_digits) < 9 or v_code = '' then
        return jsonb_build_object('ok', false, 'error', 'Código de acesso incorreto ou conta não encontrada.');
    end if;

    select * into v_seller
    from public.sellers
    where right(regexp_replace(contact, '[^0-9]', '', 'g'), 9) = right(v_digits, 9)
    order by updated_at desc
    limit 1;

    if not found then
        return jsonb_build_object('ok', false, 'error', 'Código de acesso incorreto ou conta não encontrada.');
    end if;

    insert into public.seller_secrets(device_id, pin_salt, pin_hash, failed_attempts, locked_until, updated_at)
    values (v_seller.device_id, encode(gen_random_bytes(24), 'hex'), '', 0, 0, v_now)
    on conflict (device_id) do nothing;

    select * into v_secret from public.seller_secrets where device_id = v_seller.device_id for update;
    if v_secret.locked_until > v_now then
        return jsonb_build_object('ok', false, 'locked', true, 'error', 'Muitas tentativas incorretas. Aguarde 15 minutos.');
    end if;

    if coalesce(v_seller.access_code, '') = '' or upper(v_seller.access_code) <> v_code then
        v_attempts := coalesce(v_secret.failed_attempts, 0) + 1;
        update public.seller_secrets
        set failed_attempts = v_attempts,
            locked_until = case when v_attempts >= 5 then v_now + 900000 else 0 end,
            updated_at = v_now
        where device_id = v_seller.device_id;
        return jsonb_build_object('ok', false, 'error', 'Código de acesso incorreto ou conta não encontrada.');
    end if;

    update public.seller_secrets set failed_attempts = 0, locked_until = 0, updated_at = v_now where device_id = v_seller.device_id;

    return jsonb_build_object(
        'ok', true,
        'seller', to_jsonb(v_seller) - 'access_code' - 'pin_hash'
    );
end;
$$;
grant execute on function public.verify_seller_access_code(text, text) to anon, authenticated;

-- Endurecer complete_account_recovery: lockout garantido + salt criptográfico + remove segredos da resposta
create or replace function public.complete_account_recovery(
    p_old_contact text,
    p_access_code text,
    p_new_contact text,
    p_new_pin_hash text
)
returns jsonb
language plpgsql
security definer
set search_path = public
as $$
declare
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
    v_attempts integer := 0;
begin
    if length(v_old_digits) < 9 or length(v_new_digits) < 9 or v_code = '' or length(v_pin_hash) <> 64 then
        return jsonb_build_object('ok', false, 'error', 'Dados inválidos para recuperação de conta.');
    end if;

    perform set_config('app.trusted_rpc', 'true', true);

    select * into v_seller
    from public.sellers
    where right(regexp_replace(contact, '[^0-9]', '', 'g'), 9) = right(v_old_digits, 9)
    order by updated_at desc
    limit 1
    for update;

    if not found then
        return jsonb_build_object('ok', false, 'error', 'Número anterior ou código de acesso incorretos.');
    end if;

    insert into public.seller_secrets(device_id, pin_salt, pin_hash, failed_attempts, locked_until, updated_at)
    values (v_seller.device_id, encode(gen_random_bytes(24), 'hex'), '', 0, 0, v_now)
    on conflict (device_id) do nothing;

    select * into v_secret from public.seller_secrets where device_id = v_seller.device_id for update;
    if v_secret.locked_until > v_now then
        return jsonb_build_object('ok', false, 'error', 'Muitas tentativas incorretas. Aguarde 15 minutos.');
    end if;

    if coalesce(v_seller.access_code, '') = '' or upper(v_seller.access_code) <> v_code then
        v_attempts := coalesce(v_secret.failed_attempts, 0) + 1;
        update public.seller_secrets
        set failed_attempts = v_attempts,
            locked_until = case when v_attempts >= 5 then v_now + 900000 else 0 end,
            updated_at = v_now
        where device_id = v_seller.device_id;
        return jsonb_build_object('ok', false, 'error', 'Número anterior ou código de acesso incorretos.');
    end if;

    v_salt := encode(gen_random_bytes(24), 'hex');
    v_computed := encode(sha256(convert_to(v_salt || ':' || v_pin_hash, 'UTF8')), 'hex');

    update public.sellers set contact = v_new_clean, updated_at = v_now where device_id = v_seller.device_id returning * into v_seller;

    update public.seller_secrets
    set pin_salt = v_salt,
        pin_hash = v_computed,
        failed_attempts = 0,
        locked_until = 0,
        updated_at = v_now
    where device_id = v_seller.device_id;

    return jsonb_build_object('ok', true, 'seller', to_jsonb(v_seller) - 'access_code' - 'pin_hash');
end;
$$;
grant execute on function public.complete_account_recovery(text, text, text, text) to anon, authenticated;

-- ─── 8. GARANTIR UNICIDADE DE BI AO APROVAR E BLOQUEAR ESCALADA VIA REST ────
create or replace function public.approve_bi_and_grant_bonus(
    p_device_id text,
    p_admin_email text default '',
    p_admin_password_hash text default ''
)
returns jsonb
language plpgsql
security definer
set search_path = public
as $$
declare
    v_seller public.sellers%rowtype;
    v_now bigint := (extract(epoch from now()) * 1000)::bigint;
    v_bonus bigint := 0;
    v_new_balance bigint := 0;
    v_target_tier text;
    v_bi_hash text;
    v_tx_id text := 'tx_bonus_' || substr(encode(gen_random_bytes(8), 'hex'), 1, 12);
    v_notif_id text := 'notif_bi_' || substr(encode(gen_random_bytes(8), 'hex'), 1, 12);
    v_expiry bigint := v_now + (5::bigint * 365 * 86400000);
begin
    if not public.verify_admin_permission(p_admin_email, p_admin_password_hash, 'BI') then
        return jsonb_build_object('ok', false, 'error', 'Sessão ou permissão administrativa inválida.');
    end if;

    perform set_config('app.trusted_rpc', 'true', true);

    select * into v_seller from public.sellers where device_id = p_device_id for update;
    if not found then
        return jsonb_build_object('ok', false, 'error', 'Utilizador não encontrado.');
    end if;

    v_bi_hash := public.internal_normalize_bi_hash(v_seller.bi_number);
    if v_bi_hash <> '' and exists (
        select 1 from public.sellers
        where bi_number_hash = v_bi_hash
          and bi_status = 'VERIFIED'
          and device_id <> v_seller.device_id
    ) then
        return jsonb_build_object('ok', false, 'error', 'Este número de BI já está verificado em outra conta.');
    end if;

    v_target_tier := case
        when upper(coalesce(v_seller.target_verification_tier, '')) in ('VERIFIED', 'STORE', 'COMPANY')
            then upper(v_seller.target_verification_tier)
        when upper(coalesce(v_seller.seller_tier, '')) = 'COMPANY' then 'COMPANY'
        when upper(coalesce(v_seller.seller_tier, '')) = 'STORE' or upper(coalesce(v_seller.account_type, '')) = 'STORE' then 'STORE'
        else 'VERIFIED'
    end;

    if coalesce(v_seller.verification_bonus_granted, false) = false then
        v_bonus := 300;
    end if;
    v_new_balance := coalesce(v_seller.wallet_balance_kz, 0) + v_bonus;

    update public.sellers
    set seller_tier = v_target_tier,
        account_type = case when v_target_tier in ('STORE', 'COMPANY') then 'STORE' else 'PERSON' end,
        bi_status = 'VERIFIED',
        bi_number_hash = v_bi_hash,
        bi_rejection_reason = '',
        document_expires_at = case when coalesce(document_expires_at, 0) > v_now then document_expires_at else v_expiry end,
        wallet_balance_kz = v_new_balance,
        verification_bonus_granted = true,
        updated_at = v_now
    where device_id = v_seller.device_id;

    if v_bonus > 0 then
        insert into public.wallet_transactions(id, device_id, type, amount_kz, description, created_at)
        values (v_tx_id, v_seller.device_id, 'BONUS', v_bonus, 'Bónus de Conta Verificada (+300 DT)', v_now);
    end if;

    insert into public.app_notifications(id, device_id, title, message, category, is_read, created_at)
    values (
        v_notif_id, v_seller.device_id, 'Conta Verificada + 300 DT!',
        'Os seus documentos foram confirmados pela administração! Recebeu 300 DT na carteira e o selo da sua conta.',
        'BI', false, v_now
    );

    return jsonb_build_object('ok', true, 'new_balance', v_new_balance, 'bonus_granted', (v_bonus > 0), 'seller_tier', v_target_tier);
end;
$$;

-- Proteger também bi_number_hash no trigger guard_sellers_mutations
create or replace function public.guard_sellers_mutations()
returns trigger
language plpgsql
set search_path = public
as $$
declare
    v_now bigint := (extract(epoch from now()) * 1000)::bigint;
    v_cooldown_ms bigint := 30::bigint * 24 * 60 * 60 * 1000;
    v_sensitive_changed boolean := false;
begin
    if current_setting('app.trusted_rpc', true) = 'true' then
        return new;
    end if;

    if tg_op = 'INSERT' then
        new.wallet_balance_kz := 0;
        new.verification_bonus_granted := false;
        new.referred_by := '';
        new.bi_number_hash := '';
        if upper(coalesce(new.seller_tier, 'BASIC')) in ('STORE', 'COMPANY') then
            new.seller_tier := 'STORE';
        else
            new.seller_tier := 'BASIC';
        end if;
        if upper(coalesce(new.bi_status, 'NONE')) = 'VERIFIED' then
            new.bi_status := 'NONE';
        end if;
        new.document_expires_at := 0;
        new.ai_recommendation := '';
        new.ai_confidence := 0;
        new.ai_reason := '';
        new.target_verification_tier := '';
        new.document_paths_json := '{}';
    elsif tg_op = 'UPDATE' then
        new.wallet_balance_kz := old.wallet_balance_kz;
        new.verification_bonus_granted := old.verification_bonus_granted;
        new.referred_by := old.referred_by;
        new.access_code := old.access_code;
        new.bi_number_hash := old.bi_number_hash;
        new.document_expires_at := old.document_expires_at;
        new.ai_recommendation := old.ai_recommendation;
        new.ai_confidence := old.ai_confidence;
        new.ai_reason := old.ai_reason;
        new.target_verification_tier := old.target_verification_tier;

        if old.bi_status <> 'VERIFIED' and new.bi_status = 'VERIFIED' then
            new.bi_status := old.bi_status;
        end if;
        if new.seller_tier <> old.seller_tier
           and upper(coalesce(new.seller_tier, '')) in ('VERIFIED', 'COMPANY') then
            new.seller_tier := old.seller_tier;
        end if;
        if old.plan_expires_at <> new.plan_expires_at and new.plan_expires_at > old.plan_expires_at then
            new.plan_expires_at := old.plan_expires_at;
            new.plan_type := old.plan_type;
        end if;

        v_sensitive_changed :=
            coalesce(new.name, '') <> coalesce(old.name, '') or
            coalesce(new.contact, '') <> coalesce(old.contact, '') or
            coalesce(new.origin_province, '') <> coalesce(old.origin_province, '') or
            coalesce(new.origin_municipality, '') <> coalesce(old.origin_municipality, '') or
            coalesce(new.target_province, '') <> coalesce(old.target_province, '') or
            coalesce(new.target_municipality, '') <> coalesce(old.target_municipality, '');

        if v_sensitive_changed then
            if coalesce(old.last_sensitive_edit_at, 0) > 0
               and (v_now - old.last_sensitive_edit_at) < v_cooldown_ms then
                new.name := old.name;
                new.contact := old.contact;
                new.origin_province := old.origin_province;
                new.origin_municipality := old.origin_municipality;
                new.target_province := old.target_province;
                new.target_municipality := old.target_municipality;
                new.last_sensitive_edit_at := old.last_sensitive_edit_at;
            else
                new.last_sensitive_edit_at := v_now;
            end if;
        else
            new.last_sensitive_edit_at := old.last_sensitive_edit_at;
        end if;
    end if;
    return new;
end;
$$;

-- ─── 9. ATUALIZAR get_pending_verifications (valida prefixo dos ficheiros) ───
create or replace function public.get_pending_verifications(
    p_admin_email text,
    p_admin_hash text
)
returns jsonb
language plpgsql
security definer
set search_path = public
as $$
declare
    v_items jsonb := '[]'::jsonb;
begin
    if not public.verify_admin_permission(p_admin_email, p_admin_hash, 'BI') then
        return jsonb_build_object('ok', false, 'error', 'Sessão ou permissão administrativa inválida.');
    end if;

    select coalesce(
        jsonb_agg(
            jsonb_build_object(
                'device_id', s.device_id,
                'name', s.name,
                'contact', s.contact,
                'bi_number', s.bi_number,
                'company_nif', s.company_nif,
                'seller_tier', s.seller_tier,
                'target_verification_tier', coalesce(nullif(s.target_verification_tier, ''), s.seller_tier),
                'bi_status', s.bi_status,
                'submitted_at', s.updated_at,
                'bi_photo_path', case when s.bi_photo_path like s.device_id || '/%' and s.bi_photo_path not like '%..%' then s.bi_photo_path else '' end,
                'bi_back_photo_path', case when s.bi_back_photo_path like s.device_id || '/%' and s.bi_back_photo_path not like '%..%' then s.bi_back_photo_path else '' end,
                'selfie_photo_path', case when s.selfie_photo_path like s.device_id || '/%' and s.selfie_photo_path not like '%..%' then s.selfie_photo_path else '' end,
                'document_paths_json', s.document_paths_json,
                'ai_recommendation', coalesce(nullif(s.ai_recommendation, ''), 'MANUAL_REVIEW'),
                'ai_confidence', coalesce(s.ai_confidence, 0),
                'ai_reason', coalesce(s.ai_reason, ''),
                'ai_verification_summary', coalesce(s.ai_verification_summary, ''),
                'document_expires_at', s.document_expires_at,
                'signed_bi_front', null,
                'signed_bi_back', null,
                'signed_selfie', null
            )
            order by s.updated_at desc
        ),
        '[]'::jsonb
    )
    into v_items
    from public.sellers s
    where upper(coalesce(s.bi_status, '')) = 'PENDING';

    return jsonb_build_object('ok', true, 'items', v_items);
end;
$$;
grant execute on function public.get_pending_verifications(text, text) to anon, authenticated;

-- ─── 10. VIEW PÚBLICA SEGURA (NIF APENAS P/ EMPRESA E LOJA VERIFICADA) ──────
drop view if exists public.public_sellers_directory;
create view public.public_sellers_directory as
select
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
    updated_at,
    case
        when upper(coalesce(seller_tier, '')) = 'COMPANY'
            then nullif(trim(company_nif), '')
        when upper(coalesce(seller_tier, '')) = 'STORE'
            and upper(coalesce(bi_status, '')) = 'VERIFIED'
            then nullif(trim(company_nif), '')
        else null
    end as company_nif
from public.sellers;
grant select on public.public_sellers_directory to anon, authenticated;

notify pgrst, 'reload schema';
notify pgrst, 'reload config';

-- NOTA DE CONFIGURAÇÃO (PASSO MANUAL NO SUPABASE):
-- 1. Em Project Settings -> Edge Functions -> Secrets, adiciona um segredo forte:
--      CRON_SECRET = <string aleatória longa>
-- 2. Para Admins com Supabase Auth: cria o utilizador em Authentication -> Users
--    com o mesmo e-mail existente em public.admin_members (ex: diik7noticias@gmail.com)
--    e ativa MFA se desejado.
-- 3. No Vault (se usares pg_cron), guarda o mesmo valor em `konexao_cron_secret`
--    para as chamadas automáticas a cleanup-expired-publications e seed-agents-ai.
