-- ============================================================================
-- AngoMercado - Script SQL Completo e Seguro para o Supabase (SQL Editor)
-- Cole este código inteiro em SQL Editor -> New query -> Run
-- ============================================================================

-- 1. Tabela de Vendedores (Identidade por device_id + contacto)
create table if not exists public.sellers (
    device_id text primary key,
    account_number text not null default '',
    seller_tier text not null default 'BASIC',
    name text not null,
    bio text not null default '',
    contact text not null,
    origin_province text not null default 'Luanda',
    origin_municipality text not null default 'Luanda',
    target_province text not null default 'Luanda',
    target_municipality text not null default 'Luanda',
    avatar_path text not null default '',
    plan_type text not null default 'TRIAL',
    plan_started_at bigint not null,
    plan_expires_at bigint not null,
    wallet_balance_kz bigint not null default 0,
    verification_bonus_granted boolean not null default false,
    last_sensitive_edit_at bigint not null default 0,
    bi_number text not null default '',
    bi_photo_path text not null default '',
    bi_back_photo_path text not null default '',
    selfie_photo_path text not null default '',
    bi_status text not null default 'NONE',
    bi_rejection_reason text not null default '',
    ai_verification_summary text not null default '',
    updated_at bigint not null
);
alter table public.sellers add column if not exists account_number text not null default '';
alter table public.sellers add column if not exists bio text not null default '';
alter table public.sellers add column if not exists wallet_balance_kz bigint not null default 0;
alter table public.sellers add column if not exists verification_bonus_granted boolean not null default false;
alter table public.sellers add column if not exists last_sensitive_edit_at bigint not null default 0;
alter table public.sellers add column if not exists referred_by text not null default '';
alter table public.sellers add column if not exists connections_count integer not null default 0;
alter table public.sellers add column if not exists account_type text not null default 'PERSON';
alter table public.sellers add column if not exists access_code text not null default '';
alter table public.sellers add column if not exists pin_hash text not null default '';
alter table public.sellers add column if not exists marital_status text not null default '';
create unique index if not exists idx_sellers_account_number_unique on public.sellers (account_number) where account_number <> '';

-- 1b. Tabela privada para PIN de Segurança de Vendedores (nunca exposta via REST)
create table if not exists public.seller_secrets (
    device_id text primary key references public.sellers(device_id) on delete cascade,
    pin_salt text not null,
    pin_hash text not null,
    failed_attempts integer not null default 0,
    locked_until bigint not null default 0,
    updated_at bigint not null default 0
);

-- 2. Tabela de Produtos na Vitrine (Expira após 48h se não renovado)
create table if not exists public.products (
    id text primary key,
    title text not null,
    description text not null default '',
    price_kwanza bigint not null default 0,
    price_on_request boolean not null default false,
    is_negotiable boolean not null default false,
    category text not null default 'Outros',
    location text not null default '',
    seller_name text not null default '',
    seller_contact text not null default '',
    alternative_contact text not null default '',
    seller_avatar_path text not null default '',
    seller_verified boolean not null default false,
    origin_province text not null default 'Luanda',
    origin_municipality text not null default 'Luanda',
    target_province text not null default 'Luanda',
    target_municipality text not null default 'Luanda',
    is_featured boolean not null default false,
    sponsored_until bigint not null default 0,
    media_type text not null default 'PHOTOS',
    media_paths_json text not null default '[]',
    thumbnail_path text not null default '',
    video_duration_ms bigint not null default 0,
    total_media_bytes bigint not null default 0,
    created_at bigint not null,
    expires_at bigint not null,
    likes_count integer not null default 0,
    fires_count integer not null default 0,
    comments_count integer not null default 0,
    views_count integer not null default 0
);
alter table public.products add column if not exists sponsored_until bigint not null default 0;
alter table public.products add column if not exists alternative_contact text not null default '';
alter table public.products add column if not exists views_count integer not null default 0;
alter table public.products add column if not exists author_connections_count integer not null default 0;
alter table public.products add column if not exists account_type text not null default 'STORE';
alter table public.products add column if not exists sponsor_scope text not null default 'LOCAL';
create index if not exists idx_products_expires on public.products(expires_at);

-- 3. Tabela de Comentários e Respostas Encadeadas (Máx. 1 comentário por utilizador/dispositivo por anúncio)
create table if not exists public.product_comments (
    id text primary key,
    product_id text not null references public.products(id) on delete cascade,
    author_name text not null,
    author_location text not null default '',
    text text not null,
    parent_comment_id text null,
    is_seller_reply boolean not null default false,
    author_actor_id text not null default '',
    created_at bigint not null
);
alter table public.product_comments add column if not exists author_actor_id text not null default '';
create index if not exists idx_comments_product on public.product_comments(product_id);
create unique index if not exists idx_product_comments_unique_actor
    on public.product_comments (product_id, author_actor_id)
    where author_actor_id <> '' and (parent_comment_id is null or is_seller_reply = false);

-- 3b. Tabela de Reações (1 reação por utilizador/dispositivo por anúncio — anónimo ou registado)
create table if not exists public.product_reactions (
    id text primary key,
    product_id text not null references public.products(id) on delete cascade,
    actor_id text not null,
    reaction_type text not null check (reaction_type in ('LIKE', 'FIRE')),
    created_at bigint not null
);
create unique index if not exists idx_product_reactions_unique_actor
    on public.product_reactions (product_id, actor_id);

-- 3c. Tabela de Alcances / Visualizações únicas por anúncio e região
create table if not exists public.product_views (
    id text primary key,
    product_id text not null references public.products(id) on delete cascade,
    actor_id text not null,
    region text not null default 'Não informada',
    created_at bigint not null
);
alter table public.product_views add column if not exists region text not null default 'Não informada';
create unique index if not exists idx_product_views_unique_actor
    on public.product_views (product_id, actor_id);
create index if not exists idx_product_views_product_region
    on public.product_views (product_id, region);

-- 4. Tabela de Comprovativos (Dossiê IA + Bloqueio anti-reutilização em 3 camadas)
create table if not exists public.payment_receipts (
    id text primary key,
    seller_name text not null,
    seller_phone text not null,
    payer_name text not null default '',
    device_id text not null,
    plan_type text not null,
    amount_kz bigint not null,
    transaction_ref text not null unique,
    receipt_image_path text not null default '',
    tx_date_time text not null default '',
    bank_channel text not null default '',
    ai_risk_level text not null default 'PENDING',
    ai_dossier_summary text not null default '',
    destination_matches boolean not null default false,
    file_sha256 text not null default '',
    tx_fingerprint text not null default '',
    status text not null default 'PENDING',
    rejection_reason text not null default '',
    created_at bigint not null,
    reviewed_at bigint null
);
alter table public.payment_receipts add column if not exists payer_name text not null default '';
alter table public.payment_receipts add column if not exists tx_date_time text not null default '';
alter table public.payment_receipts add column if not exists bank_channel text not null default '';
alter table public.payment_receipts add column if not exists ai_risk_level text not null default 'PENDING';
alter table public.payment_receipts add column if not exists ai_dossier_summary text not null default '';
alter table public.payment_receipts add column if not exists destination_matches boolean not null default false;
alter table public.payment_receipts add column if not exists file_sha256 text not null default '';
alter table public.payment_receipts add column if not exists tx_fingerprint text not null default '';
create unique index if not exists idx_receipts_file_sha256_unique on public.payment_receipts (file_sha256) where file_sha256 <> '';
create unique index if not exists idx_receipts_tx_fingerprint_unique on public.payment_receipts (tx_fingerprint) where tx_fingerprint <> '';
create index if not exists idx_payment_receipts_device_created on public.payment_receipts (device_id, created_at desc);
create index if not exists idx_payment_receipts_status_created on public.payment_receipts (status, created_at desc);

-- 4b. Tabela de Movimentos da Carteira
create table if not exists public.wallet_transactions (
    id text primary key,
    device_id text not null default '',
    type text not null default 'TOPUP',
    amount_kz bigint not null default 0,
    description text not null default '',
    created_at bigint not null default 0
);
alter table public.wallet_transactions add column if not exists device_id text not null default '';
alter table public.wallet_transactions add column if not exists type text not null default 'TOPUP';
alter table public.wallet_transactions add column if not exists amount_kz bigint not null default 0;
alter table public.wallet_transactions add column if not exists description text not null default '';
alter table public.wallet_transactions add column if not exists created_at bigint not null default 0;
create index if not exists idx_wallet_tx_device on public.wallet_transactions(device_id);

-- 4c. Tabela de Convites / Referências (+100 DT por novo vendedor válido, Básico ou Verificado)
create table if not exists public.referral_claims (
    id text primary key,
    inviter_device_id text not null references public.sellers(device_id) on delete cascade,
    inviter_account_number text not null default '',
    invited_device_id text not null references public.sellers(device_id) on delete cascade,
    invited_phone_digits text not null default '',
    bonus_dt bigint not null default 100,
    created_at bigint not null default 0
);
create unique index if not exists idx_referral_invited_device_unique
    on public.referral_claims (invited_device_id);
create unique index if not exists idx_referral_invited_phone_unique
    on public.referral_claims (invited_phone_digits)
    where invited_phone_digits <> '';
create index if not exists idx_referral_inviter_device
    on public.referral_claims (inviter_device_id, created_at desc);

-- 5. Tabela de Notificações
create table if not exists public.app_notifications (
    id text primary key,
    device_id text not null,
    title text not null,
    message text not null,
    category text not null default 'SYSTEM',
    target_product_id text null,
    product_id text null,
    feed_post_id text null,
    open_comments boolean not null default false,
    suggested_title text null,
    is_read boolean not null default false,
    created_at bigint not null
);
alter table public.app_notifications add column if not exists suggested_title text null;
alter table public.app_notifications add column if not exists product_id text null;
alter table public.app_notifications add column if not exists feed_post_id text null;

-- 6. Configurações Globais e Coordenadas Bancárias (Protegida contra leitura/escrita direta de senha)
create table if not exists public.app_config (
    id integer primary key default 1,
    admin_email text not null default 'diik7noticias@gmail.com',
    password_hash text not null default '',
    payment_iban text not null default 'AO06 0000 0000 0000 0000 0000 0',
    payment_express_phone text not null default '923 000 000',
    payment_beneficiary text not null default 'AngoMercado Administração',
    updated_at bigint not null default 0
);
insert into public.app_config(id, admin_email)
values (1, 'diik7noticias@gmail.com')
on conflict (id) do update
set admin_email = case when public.app_config.admin_email = '' then 'diik7noticias@gmail.com' else public.app_config.admin_email end;

-- 7. Equipa de Administração, Cargos e Permissões (Protegida via RLS; acesso apenas por RPC)
create table if not exists public.admin_members (
    email text primary key,
    display_name text not null default '',
    password_hash text not null default '',
    role text not null default 'MODERATOR',
    can_review_payments boolean not null default false,
    can_review_bi boolean not null default false,
    can_moderate_products boolean not null default false,
    can_manage_payment_info boolean not null default false,
    can_manage_admins boolean not null default false,
    is_primary boolean not null default false,
    is_active boolean not null default true,
    created_at bigint not null default 0,
    updated_at bigint not null default 0
);
insert into public.admin_members (
    email, display_name, role,
    can_review_payments, can_review_bi, can_moderate_products, can_manage_payment_info, can_manage_admins,
    is_primary, is_active
)
values (
    'diik7noticias@gmail.com', 'Administrador Principal', 'SUPER_ADMIN',
    true, true, true, true, true,
    true, true
)
on conflict (email) do update
set is_primary = true,
    role = 'SUPER_ADMIN',
    can_review_payments = true,
    can_review_bi = true,
    can_moderate_products = true,
    can_manage_payment_info = true,
    can_manage_admins = true,
    is_active = true;

-- 8. Buckets de Storage (Fotos de Produtos + Documentos de Verificação)
insert into storage.buckets (id, name, public)
values ('product-media', 'product-media', true)
on conflict (id) do nothing;

insert into storage.buckets (id, name, public)
values ('verification-docs', 'verification-docs', true)
on conflict (id) do nothing;

-- 8b. Tabela de Procuras sem Resultado (Oportunidades para Vendedores)
create table if not exists public.search_demands (
    term_key text primary key,
    display_term text not null,
    province text not null default 'Todas',
    municipality text not null default 'Todos',
    searches_count integer not null default 1,
    last_searched_at bigint not null default 0,
    last_notified_at bigint not null default 0
);
alter table public.search_demands add column if not exists municipality text not null default 'Todos';

-- ============================================================================
-- 8c. Limites de Caracteres & Anti-Injeção nas Tabelas (NOT VALID para compatibilidade)
-- ============================================================================
alter table public.sellers drop constraint if exists chk_sellers_lengths;
alter table public.sellers add constraint chk_sellers_lengths check (
    char_length(name) <= 80 and
    char_length(bio) <= 220 and
    char_length(contact) <= 24 and
    char_length(bi_number) <= 24 and
    char_length(origin_province) <= 60 and
    char_length(origin_municipality) <= 60 and
    char_length(target_province) <= 60 and
    char_length(target_municipality) <= 60
) not valid;

alter table public.products drop constraint if exists chk_products_lengths;
alter table public.products add constraint chk_products_lengths check (
    char_length(title) <= 120 and
    char_length(description) <= 1000 and
    char_length(category) <= 40 and
    char_length(seller_name) <= 80 and
    char_length(seller_contact) <= 24 and
    char_length(alternative_contact) <= 24 and
    char_length(location) <= 120 and
    price_kwanza >= 0
) not valid;

alter table public.product_comments drop constraint if exists chk_comments_lengths;
alter table public.product_comments add constraint chk_comments_lengths check (
    char_length(author_name) <= 60 and
    char_length(author_location) <= 100 and
    char_length(text) <= 450
) not valid;

alter table public.product_views drop constraint if exists chk_views_region_len;
alter table public.product_views add constraint chk_views_region_len check (
    char_length(region) <= 60
) not valid;

alter table public.payment_receipts drop constraint if exists chk_receipts_lengths;
alter table public.payment_receipts add constraint chk_receipts_lengths check (
    char_length(seller_name) <= 80 and
    char_length(seller_phone) <= 24 and
    char_length(payer_name) <= 80 and
    char_length(transaction_ref) <= 60 and
    char_length(rejection_reason) <= 250 and
    char_length(ai_dossier_summary) <= 800
) not valid;

alter table public.search_demands drop constraint if exists chk_demands_lengths;
alter table public.search_demands add constraint chk_demands_lengths check (
    char_length(term_key) <= 80 and
    char_length(display_term) <= 80 and
    char_length(province) <= 60
) not valid;

-- ============================================================================
-- 9. Segurança RLS e Triggers de Integridade Server-Side
-- ============================================================================
alter table public.sellers enable row level security;
alter table public.seller_secrets enable row level security;
alter table public.products enable row level security;
alter table public.product_comments enable row level security;
alter table public.product_reactions enable row level security;
alter table public.product_views enable row level security;
alter table public.payment_receipts enable row level security;
alter table public.app_notifications enable row level security;
alter table public.app_config enable row level security;
alter table public.admin_members enable row level security;
alter table public.search_demands enable row level security;
alter table public.wallet_transactions enable row level security;
alter table public.referral_claims enable row level security;

-- Tabelas privadas / credenciais: bloqueio total de acesso REST direto
drop policy if exists "seller_secrets_deny_direct" on public.seller_secrets;
create policy "seller_secrets_deny_direct" on public.seller_secrets for all using (false) with check (false);

drop policy if exists "referral_claims_deny_direct" on public.referral_claims;
create policy "referral_claims_deny_direct" on public.referral_claims for all using (false) with check (false);

drop policy if exists "public_rw_config" on public.app_config;
drop policy if exists "app_config_deny_direct" on public.app_config;
create policy "app_config_deny_direct" on public.app_config for all using (false) with check (false);

drop policy if exists "public_rw_admin_members" on public.admin_members;
drop policy if exists "admin_members_deny_direct" on public.admin_members;
create policy "admin_members_deny_direct" on public.admin_members for all using (false) with check (false);

-- Demais tabelas com proteção adicional por triggers server-side
drop policy if exists "public_rw_sellers" on public.sellers;
create policy "public_rw_sellers" on public.sellers for all using (true) with check (true);

drop policy if exists "public_rw_products" on public.products;
create policy "public_rw_products" on public.products for all using (true) with check (true);

drop policy if exists "public_rw_comments" on public.product_comments;
create policy "public_rw_comments" on public.product_comments for all using (true) with check (true);

drop policy if exists "public_rw_product_reactions" on public.product_reactions;
create policy "public_rw_product_reactions" on public.product_reactions for all using (true) with check (true);

drop policy if exists "public_rw_product_views" on public.product_views;
create policy "public_rw_product_views" on public.product_views for all using (true) with check (true);

drop policy if exists "public_rw_receipts" on public.payment_receipts;
create policy "public_rw_receipts" on public.payment_receipts for all using (true) with check (true);

drop policy if exists "public_rw_notifications" on public.app_notifications;
create policy "public_rw_notifications" on public.app_notifications for all using (true) with check (true);

drop policy if exists "public_rw_search_demands" on public.search_demands;
create policy "public_rw_search_demands" on public.search_demands for all using (true) with check (true);

drop policy if exists "public_rw_wallet_tx" on public.wallet_transactions;
create policy "public_rw_wallet_tx" on public.wallet_transactions for all using (true) with check (true);

drop policy if exists "storage_public_all" on storage.objects;
create policy "storage_public_all" on storage.objects
for all using (bucket_id in ('product-media', 'verification-docs'))
with check (bucket_id in ('product-media', 'verification-docs'));

-- Função utilitária de sanitização de texto no PostgreSQL
create or replace function public.sanitize_clean_text(p_val text, p_max_len integer)
returns text
language plpgsql
immutable
set search_path = public
as $$
declare
    v_clean text := coalesce(p_val, '');
begin
    -- Remove bytes nulos, caracteres de controlo e direcionalidade Unicode
    v_clean := regexp_replace(v_clean, '[\x00-\x08\x0B\x0C\x0E-\x1F\x7F]', '', 'g');
    -- Remove eventuais tags HTML/script
    v_clean := regexp_replace(v_clean, '<\s*/?\s*[a-zA-Z!/?][^>]{0,120}>', '', 'g');
    return left(trim(v_clean), greatest(1, p_max_len));
end;
$$;

-- Trigger de proteção da tabela sellers (impede auto-crédito ou auto-verificação de BI via REST)
create or replace function public.guard_sellers_mutations()
returns trigger
language plpgsql
set search_path = public
as $$
begin
    if current_setting('app.trusted_rpc', true) = 'true' then
        return new;
    end if;

    if tg_op = 'INSERT' then
        new.wallet_balance_kz := 0;
        new.verification_bonus_granted := false;
        if upper(coalesce(new.seller_tier, 'BASIC')) = 'COMPANY' then
            new.seller_tier := 'COMPANY';
        else
            new.seller_tier := 'BASIC';
        end if;
        new.referred_by := '';
        if new.bi_status = 'VERIFIED' then
            new.bi_status := 'NONE';
        end if;
    elsif tg_op = 'UPDATE' then
        new.wallet_balance_kz := old.wallet_balance_kz;
        new.verification_bonus_granted := old.verification_bonus_granted;
        new.referred_by := old.referred_by;
        if old.bi_status <> 'VERIFIED' and new.bi_status = 'VERIFIED' then
            new.bi_status := old.bi_status;
            new.seller_tier := old.seller_tier;
        end if;
        if old.plan_expires_at <> new.plan_expires_at and new.plan_expires_at > old.plan_expires_at then
            new.plan_expires_at := old.plan_expires_at;
            new.plan_type := old.plan_type;
        end if;
    end if;
    return new;
end;
$$;

drop trigger if exists trg_guard_sellers_mutations on public.sellers;
create trigger trg_guard_sellers_mutations
before insert or update on public.sellers
for each row execute function public.guard_sellers_mutations();

-- Trigger de proteção da tabela wallet_transactions (impede criação/alteração de movimentos via REST fora de RPCs seguras)
create or replace function public.guard_wallet_transactions_mutations()
returns trigger
language plpgsql
set search_path = public
as $$
begin
    if current_setting('app.trusted_rpc', true) = 'true' then
        return case when tg_op = 'DELETE' then old else new end;
    end if;
    raise exception 'Movimentos da carteira só podem ser registados por funções seguras do servidor.';
end;
$$;

drop trigger if exists trg_guard_wallet_tx_mutations on public.wallet_transactions;
create trigger trg_guard_wallet_tx_mutations
before insert or update or delete on public.wallet_transactions
for each row execute function public.guard_wallet_transactions_mutations();

-- Trigger de proteção da tabela payment_receipts (impede aprovação/rejeição via REST fora de RPC admin)
create or replace function public.guard_receipts_mutations()
returns trigger
language plpgsql
set search_path = public
as $$
begin
    if current_setting('app.trusted_rpc', true) = 'true' then
        return new;
    end if;
    if tg_op = 'INSERT' then
        new.status := 'PENDING';
        new.rejection_reason := '';
        new.reviewed_at := null;
    elsif tg_op = 'UPDATE' then
        new.status := old.status;
        new.amount_kz := old.amount_kz;
        new.reviewed_at := old.reviewed_at;
    end if;
    return new;
end;
$$;

drop trigger if exists trg_guard_receipts_mutations on public.payment_receipts;
create trigger trg_guard_receipts_mutations
before insert or update on public.payment_receipts
for each row execute function public.guard_receipts_mutations();

-- ============================================================================
-- 9b. Autenticação e Gestão Segura da Administração (sem expor password_hash)
-- ============================================================================
create or replace function public.verify_admin_permission(
    p_email text,
    p_password_hash text,
    p_required_perm text default 'ANY'
)
returns boolean
language plpgsql
security definer
set search_path = public
as $$
declare
    v_clean_email text := lower(trim(coalesce(p_email, '')));
    v_hash text := trim(coalesce(p_password_hash, ''));
    v_member public.admin_members%rowtype;
    v_cfg public.app_config%rowtype;
begin
    if v_clean_email = '' or v_hash = '' then
        return false;
    end if;

    select * into v_member
    from public.admin_members
    where lower(email) = v_clean_email and is_active = true
    limit 1;

    if found and coalesce(v_member.password_hash, '') <> '' and v_member.password_hash = v_hash then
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
        return true;
    end if;

    return false;
end;
$$;

create or replace function public.get_public_payment_config()
returns jsonb
language plpgsql
security definer
set search_path = public
as $$
declare
    v_cfg public.app_config%rowtype;
    v_has_member_pw boolean := false;
begin
    select * into v_cfg from public.app_config where id = 1 limit 1;
    select exists(
        select 1 from public.admin_members where is_primary = true and coalesce(password_hash, '') <> ''
    ) into v_has_member_pw;

    return jsonb_build_object(
        'admin_email', coalesce(nullif(v_cfg.admin_email, ''), 'diik7noticias@gmail.com'),
        'has_admin_password', (coalesce(v_cfg.password_hash, '') <> '' or v_has_member_pw),
        'payment_iban', coalesce(nullif(v_cfg.payment_iban, ''), 'AO06 0000 0000 0000 0000 0000 0'),
        'payment_express_phone', coalesce(nullif(v_cfg.payment_express_phone, ''), '923 000 000'),
        'payment_beneficiary', coalesce(nullif(v_cfg.payment_beneficiary, ''), 'AngoMercado Administração'),
        'updated_at', coalesce(v_cfg.updated_at, 0)
    );
end;
$$;

create or replace function public.setup_primary_admin(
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
    v_already_configured boolean := false;
begin
    if v_clean_email = '' or position('@' in v_clean_email) = 0 or length(v_hash) < 32 then
        return jsonb_build_object('ok', false, 'error', 'Credenciais inválidas.');
    end if;

    select (
        coalesce((select password_hash from public.app_config where id = 1), '') <> ''
        or exists(select 1 from public.admin_members where is_primary = true and coalesce(password_hash, '') <> '')
    ) into v_already_configured;

    if v_already_configured then
        return jsonb_build_object('ok', false, 'error', 'O administrador principal já está configurado. Faça login com a sua senha.');
    end if;

    insert into public.app_config(id, admin_email, password_hash, updated_at)
    values (1, v_clean_email, v_hash, v_now)
    on conflict (id) do update
    set admin_email = v_clean_email,
        password_hash = v_hash,
        updated_at = v_now;

    insert into public.admin_members(
        email, display_name, password_hash, role,
        can_review_payments, can_review_bi, can_moderate_products, can_manage_payment_info, can_manage_admins,
        is_primary, is_active, created_at, updated_at
    )
    values (
        v_clean_email, 'Administrador Principal', v_hash, 'SUPER_ADMIN',
        true, true, true, true, true,
        true, true, v_now, v_now
    )
    on conflict (email) do update
    set password_hash = v_hash,
        role = 'SUPER_ADMIN',
        can_review_payments = true,
        can_review_bi = true,
        can_moderate_products = true,
        can_manage_payment_info = true,
        can_manage_admins = true,
        is_primary = true,
        is_active = true,
        updated_at = v_now;

    return jsonb_build_object('ok', true, 'email', v_clean_email);
end;
$$;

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
    v_member public.admin_members%rowtype;
    v_cfg public.app_config%rowtype;
begin
    if v_clean_email = '' or v_hash = '' then
        return jsonb_build_object('ok', false, 'error', 'Credenciais inválidas.');
    end if;

    select * into v_member
    from public.admin_members
    where lower(email) = v_clean_email and is_active = true
    limit 1;

    if found and coalesce(v_member.password_hash, '') <> '' and v_member.password_hash = v_hash then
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

    return jsonb_build_object('ok', false, 'error', 'E-mail ou senha incorretos.');
end;
$$;

create or replace function public.list_admin_members_safe(
    p_admin_email text,
    p_admin_password_hash text
)
returns jsonb
language plpgsql
security definer
set search_path = public
as $$
declare
    v_list jsonb := '[]'::jsonb;
begin
    if not public.verify_admin_permission(p_admin_email, p_admin_password_hash, 'ANY') then
        return jsonb_build_object('ok', false, 'error', 'Sessão administrativa inválida.');
    end if;

    select coalesce(
        jsonb_agg(
            jsonb_build_object(
                'email', email,
                'display_name', display_name,
                'role', role,
                'can_review_payments', can_review_payments,
                'can_review_bi', can_review_bi,
                'can_moderate_products', can_moderate_products,
                'can_manage_payment_info', can_manage_payment_info,
                'can_manage_admins', can_manage_admins,
                'is_primary', is_primary,
                'is_active', is_active,
                'created_at', created_at,
                'updated_at', updated_at
            )
            order by is_primary desc, created_at asc
        ),
        '[]'::jsonb
    ) into v_list
    from public.admin_members;

    return jsonb_build_object('ok', true, 'members', v_list);
end;
$$;

create or replace function public.upsert_admin_member_secure(
    p_admin_email text,
    p_admin_password_hash text,
    p_target_email text,
    p_display_name text,
    p_target_password_hash text default '',
    p_role text default 'MODERATOR',
    p_can_review_payments boolean default false,
    p_can_review_bi boolean default false,
    p_can_moderate_products boolean default false,
    p_can_manage_payment_info boolean default false,
    p_can_manage_admins boolean default false,
    p_is_active boolean default true
)
returns jsonb
language plpgsql
security definer
set search_path = public
as $$
declare
    v_target_email text := lower(trim(coalesce(p_target_email, '')));
    v_existing public.admin_members%rowtype;
    v_final_hash text;
    v_now bigint := (extract(epoch from now()) * 1000)::bigint;
    v_is_primary boolean := false;
begin
    if not public.verify_admin_permission(p_admin_email, p_admin_password_hash, 'ADMINS') then
        return jsonb_build_object('ok', false, 'error', 'Sem permissão para gerir a equipa.');
    end if;
    if v_target_email = '' or position('@' in v_target_email) = 0 then
        return jsonb_build_object('ok', false, 'error', 'E-mail de destino inválido.');
    end if;

    select * into v_existing from public.admin_members where email = v_target_email;
    v_final_hash := coalesce(nullif(trim(p_target_password_hash), ''), v_existing.password_hash, '');
    if v_final_hash = '' then
        return jsonb_build_object('ok', false, 'error', 'Defina uma senha inicial para o novo membro.');
    end if;

    v_is_primary := (v_target_email = 'diik7noticias@gmail.com') or coalesce(v_existing.is_primary, false);

    insert into public.admin_members(
        email, display_name, password_hash, role,
        can_review_payments, can_review_bi, can_moderate_products, can_manage_payment_info, can_manage_admins,
        is_primary, is_active, created_at, updated_at
    )
    values (
        v_target_email,
        public.sanitize_clean_text(coalesce(nullif(p_display_name, ''), split_part(v_target_email, '@', 1)), 60),
        v_final_hash,
        case when v_is_primary then 'SUPER_ADMIN' else coalesce(nullif(trim(p_role), ''), 'MODERATOR') end,
        case when v_is_primary then true else p_can_review_payments end,
        case when v_is_primary then true else p_can_review_bi end,
        case when v_is_primary then true else p_can_moderate_products end,
        case when v_is_primary then true else p_can_manage_payment_info end,
        case when v_is_primary then true else p_can_manage_admins end,
        v_is_primary,
        case when v_is_primary then true else p_is_active end,
        coalesce(v_existing.created_at, v_now),
        v_now
    )
    on conflict (email) do update
    set display_name = excluded.display_name,
        password_hash = excluded.password_hash,
        role = excluded.role,
        can_review_payments = excluded.can_review_payments,
        can_review_bi = excluded.can_review_bi,
        can_moderate_products = excluded.can_moderate_products,
        can_manage_payment_info = excluded.can_manage_payment_info,
        can_manage_admins = excluded.can_manage_admins,
        is_primary = excluded.is_primary,
        is_active = excluded.is_active,
        updated_at = v_now;

    return jsonb_build_object('ok', true);
end;
$$;

create or replace function public.delete_admin_member_secure(
    p_admin_email text,
    p_admin_password_hash text,
    p_target_email text
)
returns jsonb
language plpgsql
security definer
set search_path = public
as $$
declare
    v_target text := lower(trim(coalesce(p_target_email, '')));
begin
    if not public.verify_admin_permission(p_admin_email, p_admin_password_hash, 'ADMINS') then
        return jsonb_build_object('ok', false, 'error', 'Sem permissão para remover membros.');
    end if;
    if v_target = 'diik7noticias@gmail.com' or exists(select 1 from public.admin_members where email = v_target and is_primary = true) then
        return jsonb_build_object('ok', false, 'error', 'O administrador principal não pode ser removido.');
    end if;
    delete from public.admin_members where email = v_target;
    return jsonb_build_object('ok', true);
end;
$$;

create or replace function public.update_payment_config_secure(
    p_admin_email text,
    p_admin_password_hash text,
    p_iban text,
    p_express_phone text,
    p_beneficiary text
)
returns jsonb
language plpgsql
security definer
set search_path = public
as $$
declare
    v_now bigint := (extract(epoch from now()) * 1000)::bigint;
begin
    if not public.verify_admin_permission(p_admin_email, p_admin_password_hash, 'PAYMENT_INFO') then
        return jsonb_build_object('ok', false, 'error', 'Sem permissão para alterar coordenadas bancárias.');
    end if;
    update public.app_config
    set payment_iban = public.sanitize_clean_text(p_iban, 40),
        payment_express_phone = public.sanitize_clean_text(p_express_phone, 24),
        payment_beneficiary = public.sanitize_clean_text(p_beneficiary, 80),
        updated_at = v_now
    where id = 1;
    return jsonb_build_object('ok', true);
end;
$$;

-- ============================================================================
-- 9c. PIN de Segurança & Recuperação Segura de Conta de Vendedor
-- ============================================================================
create or replace function public.set_seller_pin(
    p_device_id text,
    p_old_client_hash text default '',
    p_new_client_hash text default ''
)
returns jsonb
language plpgsql
security definer
set search_path = public
as $$
declare
    v_dev text := trim(coalesce(p_device_id, ''));
    v_new_hash text := lower(trim(coalesce(p_new_client_hash, '')));
    v_old_hash text := lower(trim(coalesce(p_old_client_hash, '')));
    v_secret public.seller_secrets%rowtype;
    v_salt text;
    v_computed text;
    v_now bigint := (extract(epoch from now()) * 1000)::bigint;
begin
    if v_dev = '' or length(v_new_hash) <> 64 then
        return jsonb_build_object('ok', false, 'error', 'PIN de segurança inválido.');
    end if;

    if not exists(select 1 from public.sellers where device_id = v_dev) then
        return jsonb_build_object('ok', false, 'error', 'Conta não encontrada.');
    end if;

    select * into v_secret from public.seller_secrets where device_id = v_dev for update;
    if found then
        if v_old_hash = '' then
            return jsonb_build_object('ok', false, 'error', 'Informe o PIN atual para definir um novo PIN.');
        end if;
        v_computed := encode(sha256(convert_to(v_secret.pin_salt || ':' || v_old_hash, 'UTF8')), 'hex');
        if v_computed <> v_secret.pin_hash then
            return jsonb_build_object('ok', false, 'error', 'O PIN atual está incorreto.');
        end if;
    end if;

    v_salt := substr(md5(random()::text || clock_timestamp()::text || v_dev), 1, 24);
    v_computed := encode(sha256(convert_to(v_salt || ':' || v_new_hash, 'UTF8')), 'hex');

    insert into public.seller_secrets(device_id, pin_salt, pin_hash, failed_attempts, locked_until, updated_at)
    values (v_dev, v_salt, v_computed, 0, 0, v_now)
    on conflict (device_id) do update
    set pin_salt = excluded.pin_salt,
        pin_hash = excluded.pin_hash,
        failed_attempts = 0,
        locked_until = 0,
        updated_at = v_now;

    return jsonb_build_object('ok', true);
end;
$$;

create or replace function public.verify_seller_recovery(
    p_contact text,
    p_client_hash text default '',
    p_account_number text default ''
)
returns jsonb
language plpgsql
security definer
set search_path = public
as $$
declare
    v_digits text := regexp_replace(coalesce(p_contact, ''), '[^0-9]', '', 'g');
    v_suffix text := right(v_digits, 9);
    v_seller public.sellers%rowtype;
    v_secret public.seller_secrets%rowtype;
    v_now bigint := (extract(epoch from now()) * 1000)::bigint;
    v_client_hash text := lower(trim(coalesce(p_client_hash, '')));
    v_acct text := upper(trim(coalesce(p_account_number, '')));
    v_computed text;
    v_new_fails integer;
begin
    if length(v_digits) < 6 then
        return jsonb_build_object('ok', false, 'error', 'Número de telefone inválido.');
    end if;

    select * into v_seller
    from public.sellers
    where regexp_replace(contact, '[^0-9]', '', 'g') = v_digits
       or (length(v_suffix) >= 6 and right(regexp_replace(contact, '[^0-9]', '', 'g'), 9) = v_suffix)
    order by updated_at desc
    limit 1;

    if not found then
        return jsonb_build_object('ok', false, 'error', 'Não foi possível validar os dados de recuperação.');
    end if;

    select * into v_secret from public.seller_secrets where device_id = v_seller.device_id for update;
    if found then
        if v_secret.locked_until > v_now then
            return jsonb_build_object(
                'ok', false,
                'locked', true,
                'error', 'Muitas tentativas incorretas. Aguarde 15 minutos antes de tentar novamente.'
            );
        end if;
        if length(v_client_hash) <> 64 then
            return jsonb_build_object('ok', false, 'requires_pin', true, 'error', 'Introduza o seu PIN de segurança.');
        end if;
        v_computed := encode(sha256(convert_to(v_secret.pin_salt || ':' || v_client_hash, 'UTF8')), 'hex');
        if v_computed <> v_secret.pin_hash then
            v_new_fails := v_secret.failed_attempts + 1;
            update public.seller_secrets
            set failed_attempts = v_new_fails,
                locked_until = case when v_new_fails >= 5 then v_now + 900000 else 0 end,
                updated_at = v_now
            where device_id = v_seller.device_id;
            return jsonb_build_object(
                'ok', false,
                'requires_pin', true,
                'error', case when v_new_fails >= 5
                    then 'Muitas tentativas incorretas. Conta protegida durante 15 minutos.'
                    else 'PIN de segurança incorreto.'
                end
            );
        end if;

        update public.seller_secrets
        set failed_attempts = 0, locked_until = 0, updated_at = v_now
        where device_id = v_seller.device_id;

        return jsonb_build_object(
            'ok', true,
            'needs_pin_setup', false,
            'seller', to_jsonb(v_seller)
        );
    end if;

    -- Conta antiga criada antes do PIN: exige o Nº de Conta privado (AM-XXXXXX)
    if v_acct = '' or coalesce(v_seller.account_number, '') = '' or upper(v_seller.account_number) <> v_acct then
        return jsonb_build_object(
            'ok', false,
            'requires_legacy_account', true,
            'error', 'Conta antiga sem PIN definido. Confirme o seu Nº de Conta (ex: AM-123456) para recuperar e criar o PIN.'
        );
    end if;

    return jsonb_build_object(
        'ok', true,
        'needs_pin_setup', true,
        'seller', to_jsonb(v_seller)
    );
end;
$$;

-- ============================================================================
-- 10. Função atómica para transferência de DT entre contas via Número da Conta
-- ============================================================================
create or replace function public.transfer_dt(
    p_sender_device_id text,
    p_recipient_account text,
    p_amount bigint,
    p_note text default ''
)
returns jsonb
language plpgsql
security definer
set search_path = public
as $$
declare
    v_sender public.sellers%rowtype;
    v_recipient public.sellers%rowtype;
    v_now bigint := (extract(epoch from now()) * 1000)::bigint;
    v_clean_target text := upper(trim(coalesce(p_recipient_account, '')));
    v_clean_note text := public.sanitize_clean_text(p_note, 80);
    v_sender_new_balance bigint;
    v_recipient_new_balance bigint;
    v_tx_out_id text := 'tx_out_' || substr(md5(random()::text || v_now::text), 1, 10);
    v_tx_in_id text := 'tx_in_' || substr(md5(random()::text || (v_now + 1)::text), 1, 10);
    v_notif_id text := 'notif_dt_' || substr(md5(random()::text || (v_now + 2)::text), 1, 10);
begin
    perform set_config('app.trusted_rpc', 'true', true);

    if p_amount is null or p_amount < 10 then
        return jsonb_build_object('ok', false, 'error', 'O valor mínimo de transferência é 10 DT.');
    end if;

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

    update public.sellers
    set wallet_balance_kz = v_sender_new_balance, updated_at = v_now
    where device_id = v_sender.device_id;

    update public.sellers
    set wallet_balance_kz = v_recipient_new_balance, updated_at = v_now
    where device_id = v_recipient.device_id;

    insert into public.wallet_transactions(id, device_id, type, amount_kz, description, created_at)
    values (
        v_tx_out_id,
        v_sender.device_id,
        'TRANSFER_OUT',
        -p_amount,
        'Transferência para ' || v_recipient.name || ' (' || coalesce(nullif(v_recipient.account_number, ''), v_recipient.device_id) || ')' ||
            case when v_clean_note <> '' then ' • ' || v_clean_note else '' end,
        v_now
    );

    insert into public.wallet_transactions(id, device_id, type, amount_kz, description, created_at)
    values (
        v_tx_in_id,
        v_recipient.device_id,
        'TRANSFER_IN',
        p_amount,
        'Recebido de ' || v_sender.name || ' (' || coalesce(nullif(v_sender.account_number, ''), v_sender.device_id) || ')' ||
            case when v_clean_note <> '' then ' • ' || v_clean_note else '' end,
        v_now
    );

    insert into public.app_notifications(id, device_id, title, message, category, is_read, created_at)
    values (
        v_notif_id,
        v_recipient.device_id,
        'Recebeu ' || p_amount || ' DT!',
        v_sender.name || ' (' || coalesce(nullif(v_sender.account_number, ''), v_sender.device_id) || ') transferiu ' || p_amount || ' DT para a sua carteira.',
        'PAYMENT',
        false,
        v_now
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

-- 10b. Compra atómica de Plano ou Patrocínio com Carteira DT
create or replace function public.purchase_plan_with_wallet(
    p_device_id text,
    p_plan_type text
)
returns jsonb
language plpgsql
security definer
set search_path = public
as $$
declare
    v_seller public.sellers%rowtype;
    v_plan text := upper(trim(coalesce(p_plan_type, 'WEEKLY')));
    v_cost bigint;
    v_days bigint;
    v_label text;
    v_now bigint := (extract(epoch from now()) * 1000)::bigint;
    v_new_balance bigint;
    v_target_expiry bigint;
    v_tx_id text := 'tx_plan_' || substr(md5(random()::text || v_now::text), 1, 10);
    v_notif_id text := 'notif_plan_' || substr(md5(random()::text || (v_now + 1)::text), 1, 10);
begin
    perform set_config('app.trusted_rpc', 'true', true);

    v_cost := case v_plan
        when 'DAILY' then 50
        when 'WEEKLY' then 150
        when 'MONTHLY' then 450
        else 150
    end;
    v_days := case v_plan
        when 'DAILY' then 1
        when 'WEEKLY' then 7
        when 'MONTHLY' then 30
        else 7
    end;
    v_label := case v_plan
        when 'DAILY' then 'Plano Diário (24 horas)'
        when 'WEEKLY' then 'Plano Semanal (7 dias)'
        when 'MONTHLY' then 'Plano Mensal (30 dias)'
        else 'Plano Semanal (7 dias)'
    end;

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
    set wallet_balance_kz = v_new_balance,
        plan_type = v_plan,
        plan_started_at = v_now,
        plan_expires_at = v_target_expiry,
        updated_at = v_now
    where device_id = v_seller.device_id;

    insert into public.wallet_transactions(id, device_id, type, amount_kz, description, created_at)
    values (v_tx_id, v_seller.device_id, 'PLAN_PURCHASE', -v_cost, 'Aquisição do ' || v_label, v_now);

    insert into public.app_notifications(id, device_id, title, message, category, is_read, created_at)
    values (
        v_notif_id,
        v_seller.device_id,
        'Plano Ativado com a Carteira!',
        'O seu ' || v_label || ' foi ativado usando o saldo da carteira (-' || v_cost || ' DT).',
        'PAYMENT',
        false,
        v_now
    );

    return jsonb_build_object('ok', true, 'new_balance', v_new_balance, 'plan_expires_at', v_target_expiry);
end;
$$;

create or replace function public.sponsor_product_with_wallet(
    p_device_id text,
    p_product_id text,
    p_duration_hours integer default 24
)
returns jsonb
language plpgsql
security definer
set search_path = public
as $$
declare
    v_seller public.sellers%rowtype;
    v_prod public.products%rowtype;
    v_hours integer := coalesce(p_duration_hours, 24);
    v_cost bigint;
    v_now bigint := (extract(epoch from now()) * 1000)::bigint;
    v_new_balance bigint;
    v_sponsored_until bigint;
    v_tx_id text := 'tx_spon_' || substr(md5(random()::text || v_now::text), 1, 10);
begin
    perform set_config('app.trusted_rpc', 'true', true);

    v_cost := case
        when v_hours <= 12 then 50
        when v_hours <= 24 then 100
        when v_hours <= 72 then 300
        else 600
    end;

    select * into v_seller from public.sellers where device_id = p_device_id for update;
    if not found then
        return jsonb_build_object('ok', false, 'error', 'Conta não encontrada.');
    end if;
    select * into v_prod from public.products where id = p_product_id for update;
    if not found then
        return jsonb_build_object('ok', false, 'error', 'Produto não encontrado.');
    end if;
    if coalesce(v_seller.wallet_balance_kz, 0) < v_cost then
        return jsonb_build_object('ok', false, 'error', 'Saldo insuficiente (' || v_cost || ' DT necessários).');
    end if;

    v_new_balance := v_seller.wallet_balance_kz - v_cost;
    v_sponsored_until := v_now + (v_hours::bigint * 3600000::bigint);

    update public.sellers
    set wallet_balance_kz = v_new_balance, updated_at = v_now
    where device_id = v_seller.device_id;

    update public.products
    set is_featured = true,
        sponsored_until = v_sponsored_until,
        expires_at = greatest(coalesce(expires_at, 0), v_sponsored_until)
    where id = p_product_id;

    insert into public.wallet_transactions(id, device_id, type, amount_kz, description, created_at)
    values (v_tx_id, v_seller.device_id, 'SPONSOR_AD', -v_cost, 'Patrocínio (' || v_hours || 'h): ' || v_prod.title, v_now);

    return jsonb_build_object('ok', true, 'new_balance', v_new_balance, 'sponsored_until', v_sponsored_until);
end;
$$;

-- 10c. Política de Convites (+100 DT para quem convida — válido para Básico e Verificado)
create or replace function public.claim_referral_bonus(
    p_invited_device_id text,
    p_inviter_code text
)
returns jsonb
language plpgsql
security definer
set search_path = public
as $$
declare
    v_invited public.sellers%rowtype;
    v_inviter public.sellers%rowtype;
    v_code text := upper(trim(coalesce(p_inviter_code, '')));
    v_invited_phone text;
    v_inviter_phone text;
    v_now bigint := (extract(epoch from now()) * 1000)::bigint;
    v_bonus bigint := 100;
    v_inviter_new_balance bigint;
    v_claim_id text := 'ref_' || substr(md5(random()::text || v_now::text), 1, 12);
    v_tx_id text := 'tx_ref_' || substr(md5(random()::text || (v_now + 1)::text), 1, 12);
    v_notif_id text := 'notif_ref_' || substr(md5(random()::text || (v_now + 2)::text), 1, 12);
begin
    perform set_config('app.trusted_rpc', 'true', true);

    if trim(coalesce(p_invited_device_id, '')) = '' or length(v_code) < 4 then
        return jsonb_build_object('ok', false, 'error', 'Código de convite inválido.');
    end if;

    select * into v_invited from public.sellers where device_id = p_invited_device_id for update;
    if not found then
        return jsonb_build_object('ok', false, 'error', 'Conta recém-criada não encontrada.');
    end if;

    if coalesce(v_invited.referred_by, '') <> '' or exists(
        select 1 from public.referral_claims where invited_device_id = v_invited.device_id
    ) then
        return jsonb_build_object('ok', false, 'error', 'Esta conta já utilizou um código de convite.');
    end if;

    v_invited_phone := right(regexp_replace(coalesce(v_invited.contact, ''), '\D', '', 'g'), 9);
    if v_invited_phone <> '' and exists(
        select 1 from public.referral_claims where invited_phone_digits = v_invited_phone
    ) then
        return jsonb_build_object('ok', false, 'error', 'Este número de telefone já gerou um bónus de convite anteriormente.');
    end if;

    select * into v_inviter
    from public.sellers
    where upper(account_number) = v_code
       or upper(device_id) = v_code
    limit 1
    for update;

    if not found then
        return jsonb_build_object('ok', false, 'error', 'Código de convite não encontrado. Verifique o código (ex: AM-123456).');
    end if;

    v_inviter_phone := right(regexp_replace(coalesce(v_inviter.contact, ''), '\D', '', 'g'), 9);
    if v_inviter.device_id = v_invited.device_id or (v_inviter_phone <> '' and v_inviter_phone = v_invited_phone) then
        return jsonb_build_object('ok', false, 'error', 'Não pode utilizar o seu próprio código de convite ou o mesmo telefone.');
    end if;

    v_inviter_new_balance := coalesce(v_inviter.wallet_balance_kz, 0) + v_bonus;

    update public.sellers
    set wallet_balance_kz = v_inviter_new_balance,
        updated_at = v_now
    where device_id = v_inviter.device_id;

    update public.sellers
    set referred_by = coalesce(nullif(v_inviter.account_number, ''), v_inviter.device_id),
        updated_at = v_now
    where device_id = v_invited.device_id;

    insert into public.referral_claims(
        id, inviter_device_id, inviter_account_number, invited_device_id, invited_phone_digits, bonus_dt, created_at
    )
    values (
        v_claim_id,
        v_inviter.device_id,
        coalesce(nullif(v_inviter.account_number, ''), v_inviter.device_id),
        v_invited.device_id,
        v_invited_phone,
        v_bonus,
        v_now
    );

    insert into public.wallet_transactions(id, device_id, type, amount_kz, description, created_at)
    values (
        v_tx_id,
        v_inviter.device_id,
        'REFERRAL_BONUS',
        v_bonus,
        'Bónus de Convite (+100 DT): ' || v_invited.name,
        v_now
    );

    insert into public.app_notifications(id, device_id, title, message, category, is_read, created_at)
    values (
        v_notif_id,
        v_inviter.device_id,
        'Ganhou +100 DT por Convite!',
        v_invited.name || ' cadastrou-se com o seu código e ganhou +100 DT na sua carteira!',
        'PAYMENT',
        false,
        v_now
    );

    return jsonb_build_object(
        'ok', true,
        'inviter_name', v_inviter.name,
        'inviter_account', coalesce(nullif(v_inviter.account_number, ''), v_inviter.device_id),
        'bonus_dt', v_bonus
    );
exception
    when unique_violation then
        return jsonb_build_object('ok', false, 'error', 'Este convite já foi contabilizado anteriormente.');
end;
$$;

create or replace function public.get_referral_stats(
    p_device_id text
)
returns jsonb
language plpgsql
security definer
set search_path = public
as $$
declare
    v_total_invites integer := 0;
    v_total_bonus bigint := 0;
    v_referred_by text := '';
begin
    if trim(coalesce(p_device_id, '')) = '' then
        return jsonb_build_object('ok', false, 'total_invites', 0, 'total_bonus_dt', 0, 'referred_by', '');
    end if;

    select count(*)::integer, coalesce(sum(bonus_dt), 0)::bigint
    into v_total_invites, v_total_bonus
    from public.referral_claims
    where inviter_device_id = p_device_id;

    select coalesce(referred_by, '')
    into v_referred_by
    from public.sellers
    where device_id = p_device_id
    limit 1;

    return jsonb_build_object(
        'ok', true,
        'total_invites', v_total_invites,
        'total_bonus_dt', v_total_bonus,
        'referred_by', coalesce(v_referred_by, '')
    );
end;
$$;

-- 11. Função SQL atómica para submissão de comprovativo com bloqueio anti-reutilização em 3 camadas
create or replace function public.submit_receipt_dossier(
    p_id text,
    p_device_id text,
    p_seller_name text,
    p_seller_phone text,
    p_payer_name text default '',
    p_plan_type text default 'WALLET_TOPUP',
    p_amount_kz bigint default 0,
    p_transaction_ref text default '',
    p_receipt_image_path text default '',
    p_tx_date_time text default '',
    p_bank_channel text default '',
    p_ai_risk_level text default 'PENDING',
    p_ai_dossier_summary text default '',
    p_destination_matches boolean default false,
    p_file_sha256 text default '',
    p_tx_fingerprint text default '',
    p_created_at bigint default 0
)
returns jsonb
language plpgsql
security definer
set search_path = public
as $$
declare
    v_seller public.sellers%rowtype;
    v_now bigint := case when coalesce(p_created_at, 0) > 0 then p_created_at else (extract(epoch from now()) * 1000)::bigint end;
    v_sha text := lower(trim(coalesce(p_file_sha256, '')));
    v_ref text := upper(public.sanitize_clean_text(p_transaction_ref, 40));
    v_fp text := lower(trim(coalesce(p_tx_fingerprint, '')));
begin
    perform set_config('app.trusted_rpc', 'true', true);

    if trim(coalesce(p_id, '')) = '' or trim(coalesce(p_device_id, '')) = '' then
        return jsonb_build_object('ok', false, 'error', 'Identificador do comprovativo ou da conta inválido.');
    end if;

    if p_plan_type = 'WALLET_TOPUP' then
        select * into v_seller from public.sellers where device_id = p_device_id;
        if not found or v_seller.bi_status <> 'VERIFIED' then
            return jsonb_build_object('ok', false, 'error', 'Apenas contas verificadas podem carregar a carteira diretamente.');
        end if;
        if coalesce(p_amount_kz, 0) > 0 and p_amount_kz < 100 then
            return jsonb_build_object('ok', false, 'error', 'O valor mínimo de carregamento é 100 DT (100 Kz).');
        end if;
    end if;

    if v_sha <> '' and exists(select 1 from public.payment_receipts where file_sha256 = v_sha) then
        return jsonb_build_object('ok', false, 'error', 'Este ficheiro de comprovativo já foi utilizado anteriormente noutra conta.');
    end if;

    if v_ref <> '' and exists(select 1 from public.payment_receipts where upper(transaction_ref) = v_ref) then
        return jsonb_build_object('ok', false, 'error', 'Este código de operação já foi registado anteriormente.');
    end if;

    if v_fp <> '' and exists(select 1 from public.payment_receipts where tx_fingerprint = v_fp) then
        return jsonb_build_object('ok', false, 'error', 'Esta transação (valor/data/pagador) já foi utilizada anteriormente.');
    end if;

    insert into public.payment_receipts (
        id, seller_name, seller_phone, payer_name, device_id,
        plan_type, amount_kz, transaction_ref, receipt_image_path,
        tx_date_time, bank_channel, ai_risk_level, ai_dossier_summary,
        destination_matches, file_sha256, tx_fingerprint,
        status, rejection_reason, created_at
    )
    values (
        p_id,
        public.sanitize_clean_text(p_seller_name, 60),
        public.sanitize_clean_text(p_seller_phone, 18),
        public.sanitize_clean_text(p_payer_name, 60),
        p_device_id,
        coalesce(p_plan_type, 'WALLET_TOPUP'),
        coalesce(p_amount_kz, 0),
        case when v_ref <> '' then v_ref else 'SQL-' || upper(substr(p_id, 1, 10)) end,
        coalesce(p_receipt_image_path, ''),
        public.sanitize_clean_text(p_tx_date_time, 40),
        public.sanitize_clean_text(p_bank_channel, 50),
        coalesce(nullif(trim(p_ai_risk_level), ''), 'PENDING'),
        public.sanitize_clean_text(p_ai_dossier_summary, 700),
        coalesce(p_destination_matches, false),
        v_sha,
        v_fp,
        'PENDING',
        '',
        v_now
    );

    return jsonb_build_object('ok', true, 'id', p_id);
exception
    when unique_violation then
        return jsonb_build_object('ok', false, 'error', 'Este comprovativo já foi utilizado anteriormente noutra conta.');
end;
$$;

-- 12. Funções SQL administrativas atómicas (verificam credenciais e permissões do admin)
drop function if exists public.approve_receipt_and_credit(text, bigint);
create or replace function public.approve_receipt_and_credit(
    p_receipt_id text,
    p_confirmed_amount_kz bigint default null,
    p_admin_email text default '',
    p_admin_password_hash text default ''
)
returns jsonb
language plpgsql
security definer
set search_path = public
as $$
declare
    v_receipt public.payment_receipts%rowtype;
    v_seller public.sellers%rowtype;
    v_now bigint := (extract(epoch from now()) * 1000)::bigint;
    v_effective_amount bigint;
    v_new_balance bigint := 0;
    v_days bigint;
    v_target_expiry bigint;
    v_tx_id text := 'tx_topup_' || substr(md5(random()::text || v_now::text), 1, 10);
    v_notif_id text := 'notif_pay_' || substr(md5(random()::text || (v_now + 1)::text), 1, 10);
begin
    if not public.verify_admin_permission(p_admin_email, p_admin_password_hash, 'PAYMENTS') then
        return jsonb_build_object('ok', false, 'error', 'Sessão ou permissão administrativa inválida.');
    end if;

    perform set_config('app.trusted_rpc', 'true', true);

    select * into v_receipt from public.payment_receipts where id = p_receipt_id for update;
    if not found then
        return jsonb_build_object('ok', false, 'error', 'Comprovativo não encontrado.');
    end if;

    if v_receipt.status <> 'PENDING' then
        return jsonb_build_object('ok', false, 'error', 'Este comprovativo já foi analisado anteriormente.');
    end if;

    v_effective_amount := coalesce(nullif(p_confirmed_amount_kz, 0), v_receipt.amount_kz);

    if v_receipt.plan_type = 'WALLET_TOPUP' then
        if coalesce(v_effective_amount, 0) < 100 then
            return jsonb_build_object('ok', false, 'error', 'O valor mínimo de carregamento é 100 DT.');
        end if;

        select * into v_seller from public.sellers where device_id = v_receipt.device_id for update;
        if found then
            v_new_balance := coalesce(v_seller.wallet_balance_kz, 0) + v_effective_amount;
            update public.sellers
            set wallet_balance_kz = v_new_balance, updated_at = v_now
            where device_id = v_seller.device_id;
        else
            v_new_balance := v_effective_amount;
        end if;

        update public.payment_receipts
        set status = 'APPROVED',
            rejection_reason = '',
            amount_kz = v_effective_amount,
            reviewed_at = v_now
        where id = v_receipt.id;

        insert into public.wallet_transactions(id, device_id, type, amount_kz, description, created_at)
        values (
            v_tx_id,
            v_receipt.device_id,
            'TOPUP',
            v_effective_amount,
            'Carregamento aprovado (Op. ' || v_receipt.transaction_ref || ')',
            v_now
        );

        insert into public.app_notifications(id, device_id, title, message, category, is_read, created_at)
        values (
            v_notif_id,
            v_receipt.device_id,
            'Carteira Carregada!',
            'Foram creditados ' || v_effective_amount || ' DT na sua Carteira AngoMercado (Op. ' || v_receipt.transaction_ref || ').',
            'PAYMENT',
            false,
            v_now
        );

        return jsonb_build_object('ok', true, 'new_balance', v_new_balance, 'amount_kz', v_effective_amount);
    else
        v_days := case
            when v_receipt.plan_type = 'MONTHLY' then 30
            when v_receipt.plan_type = 'DAILY' then 1
            else 7
        end;
        select * into v_seller from public.sellers where device_id = v_receipt.device_id for update;
        if found then
            v_target_expiry := greatest(v_now, coalesce(v_seller.plan_expires_at, v_now)) + (v_days * 86400000::bigint);
            update public.sellers
            set plan_type = v_receipt.plan_type,
                plan_started_at = v_now,
                plan_expires_at = v_target_expiry,
                updated_at = v_now
            where device_id = v_seller.device_id;
        else
            v_target_expiry := v_now + (v_days * 86400000::bigint);
        end if;

        update public.payment_receipts
        set status = 'APPROVED',
            rejection_reason = '',
            amount_kz = coalesce(v_effective_amount, v_receipt.amount_kz),
            reviewed_at = v_now
        where id = v_receipt.id;

        insert into public.app_notifications(id, device_id, title, message, category, is_read, created_at)
        values (
            v_notif_id,
            v_receipt.device_id,
            'Pagamento Confirmado!',
            'O seu ' || case
                when v_receipt.plan_type = 'MONTHLY' then 'Plano Mensal (30 dias)'
                when v_receipt.plan_type = 'DAILY' then 'Plano Diário (24 horas)'
                else 'Plano Semanal (7 dias)'
            end || ' (Op. ' || v_receipt.transaction_ref || ') foi aprovado!',
            'PAYMENT',
            false,
            v_now
        );

        return jsonb_build_object('ok', true, 'plan_expires_at', v_target_expiry);
    end if;
end;
$$;

create or replace function public.reject_receipt_secure(
    p_receipt_id text,
    p_reason text,
    p_admin_email text,
    p_admin_password_hash text
)
returns jsonb
language plpgsql
security definer
set search_path = public
as $$
declare
    v_receipt public.payment_receipts%rowtype;
    v_now bigint := (extract(epoch from now()) * 1000)::bigint;
    v_clean_reason text := coalesce(nullif(public.sanitize_clean_text(p_reason, 200), ''), 'Não foi possível confirmar o valor na conta.');
    v_notif_id text := 'notif_rej_' || substr(md5(random()::text || v_now::text), 1, 10);
begin
    if not public.verify_admin_permission(p_admin_email, p_admin_password_hash, 'PAYMENTS') then
        return jsonb_build_object('ok', false, 'error', 'Sessão ou permissão administrativa inválida.');
    end if;

    perform set_config('app.trusted_rpc', 'true', true);

    select * into v_receipt from public.payment_receipts where id = p_receipt_id for update;
    if not found then
        return jsonb_build_object('ok', false, 'error', 'Comprovativo não encontrado.');
    end if;

    update public.payment_receipts
    set status = 'REJECTED',
        rejection_reason = v_clean_reason,
        reviewed_at = v_now
    where id = p_receipt_id;

    insert into public.app_notifications(id, device_id, title, message, category, is_read, created_at)
    values (
        v_notif_id,
        v_receipt.device_id,
        'Comprovativo Não Aprovado',
        'Op. ' || v_receipt.transaction_ref || ': ' || v_clean_reason,
        'PAYMENT',
        false,
        v_now
    );

    return jsonb_build_object('ok', true);
end;
$$;

-- 13. Função SQL atómica para aprovação / rejeição de BI
drop function if exists public.approve_bi_and_grant_bonus(text);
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
    v_tx_id text := 'tx_bonus_' || substr(md5(random()::text || v_now::text), 1, 10);
    v_notif_id text := 'notif_bi_' || substr(md5(random()::text || (v_now + 1)::text), 1, 10);
begin
    if not public.verify_admin_permission(p_admin_email, p_admin_password_hash, 'BI') then
        return jsonb_build_object('ok', false, 'error', 'Sessão ou permissão administrativa inválida.');
    end if;

    perform set_config('app.trusted_rpc', 'true', true);

    select * into v_seller from public.sellers where device_id = p_device_id for update;
    if not found then
        return jsonb_build_object('ok', false, 'error', 'Vendedor não encontrado.');
    end if;

    if coalesce(v_seller.verification_bonus_granted, false) = false then
        v_bonus := 300;
    end if;
    v_new_balance := coalesce(v_seller.wallet_balance_kz, 0) + v_bonus;

    update public.sellers
    set seller_tier = case when upper(coalesce(v_seller.seller_tier, 'BASIC')) = 'COMPANY' then 'COMPANY' else 'VERIFIED' end,
        bi_status = 'VERIFIED',
        bi_rejection_reason = '',
        bi_photo_path = '',
        bi_back_photo_path = '',
        selfie_photo_path = '',
        wallet_balance_kz = v_new_balance,
        verification_bonus_granted = true,
        updated_at = v_now
    where device_id = v_seller.device_id;

    if v_bonus > 0 then
        insert into public.wallet_transactions(id, device_id, type, amount_kz, description, created_at)
        values (
            v_tx_id,
            v_seller.device_id,
            'BONUS',
            v_bonus,
            'Bónus de Conta Verificada (+300 DT)',
            v_now
        );
    end if;

    insert into public.app_notifications(id, device_id, title, message, category, is_read, created_at)
    values (
        v_notif_id,
        v_seller.device_id,
        'Selo Vendedor Verificado + 300 DT!',
        'O seu BI e selfie foram validados! Recebeu 300 DT na carteira, selo ✓ e 5 publicações/dia.',
        'BI',
        false,
        v_now
    );

    return jsonb_build_object(
        'ok', true,
        'new_balance', v_new_balance,
        'bonus_granted', (v_bonus > 0)
    );
end;
$$;

create or replace function public.reject_bi_secure(
    p_device_id text,
    p_reason text,
    p_admin_email text,
    p_admin_password_hash text
)
returns jsonb
language plpgsql
security definer
set search_path = public
as $$
declare
    v_now bigint := (extract(epoch from now()) * 1000)::bigint;
    v_clean_reason text := coalesce(nullif(public.sanitize_clean_text(p_reason, 200), ''), 'Foto do BI ilegível ou selfie não coincide.');
begin
    if not public.verify_admin_permission(p_admin_email, p_admin_password_hash, 'BI') then
        return jsonb_build_object('ok', false, 'error', 'Sessão ou permissão administrativa inválida.');
    end if;

    perform set_config('app.trusted_rpc', 'true', true);

    update public.sellers
    set bi_status = 'REJECTED',
        bi_rejection_reason = v_clean_reason,
        bi_photo_path = '',
        bi_back_photo_path = '',
        selfie_photo_path = '',
        updated_at = v_now
    where device_id = p_device_id;

    return jsonb_build_object('ok', true);
end;
$$;

-- 14. Reação única por utilizador (registado ou anónimo) num anúncio
create or replace function public.react_to_product(
    p_product_id text,
    p_actor_id text,
    p_reaction_type text
)
returns jsonb
language plpgsql
security definer
set search_path = public
as $$
declare
    v_prod public.products%rowtype;
    v_existing_type text;
    v_now bigint := (extract(epoch from now()) * 1000)::bigint;
    v_clean_actor text := trim(coalesce(p_actor_id, ''));
    v_clean_type text := upper(trim(coalesce(p_reaction_type, '')));
    v_likes integer;
    v_fires integer;
    v_react_id text := 'react_' || substr(md5(random()::text || v_now::text), 1, 12);
begin
    if v_clean_actor = '' or v_clean_type not in ('LIKE', 'FIRE') then
        return jsonb_build_object('ok', false, 'error', 'Dados de reação inválidos.');
    end if;

    select * into v_prod from public.products where id = p_product_id for update;
    if not found then
        return jsonb_build_object('ok', false, 'error', 'Anúncio não encontrado.');
    end if;

    select reaction_type into v_existing_type
    from public.product_reactions
    where product_id = p_product_id and actor_id = v_clean_actor
    limit 1;

    if found then
        return jsonb_build_object(
            'ok', false,
            'already_reacted', true,
            'reaction_type', v_existing_type,
            'likes_count', v_prod.likes_count,
            'fires_count', v_prod.fires_count,
            'error', 'Só pode reagir uma vez a este anúncio.'
        );
    end if;

    insert into public.product_reactions(id, product_id, actor_id, reaction_type, created_at)
    values (v_react_id, p_product_id, v_clean_actor, v_clean_type, v_now);

    v_likes := v_prod.likes_count + case when v_clean_type = 'LIKE' then 1 else 0 end;
    v_fires := v_prod.fires_count + case when v_clean_type = 'FIRE' then 1 else 0 end;

    update public.products
    set likes_count = v_likes,
        fires_count = v_fires
    where id = p_product_id;

    return jsonb_build_object(
        'ok', true,
        'already_reacted', false,
        'reaction_type', v_clean_type,
        'likes_count', v_likes,
        'fires_count', v_fires
    );
exception
    when unique_violation then
        select * into v_prod from public.products where id = p_product_id;
        return jsonb_build_object(
            'ok', false,
            'already_reacted', true,
            'likes_count', coalesce(v_prod.likes_count, 0),
            'fires_count', coalesce(v_prod.fires_count, 0),
            'error', 'Só pode reagir uma vez a este anúncio.'
        );
end;
$$;

-- 15. Comentário único por utilizador (registado ou anónimo) num anúncio (com sanitização)
create or replace function public.add_product_comment(
    p_id text,
    p_product_id text,
    p_author_name text,
    p_author_location text default '',
    p_text text default '',
    p_parent_comment_id text default null,
    p_is_seller_reply boolean default false,
    p_author_actor_id text default '',
    p_created_at bigint default 0
)
returns jsonb
language plpgsql
security definer
set search_path = public
as $$
declare
    v_prod public.products%rowtype;
    v_now bigint := case when coalesce(p_created_at, 0) > 0 then p_created_at else (extract(epoch from now()) * 1000)::bigint end;
    v_actor text := trim(coalesce(p_author_actor_id, ''));
    v_is_reply boolean := coalesce(p_is_seller_reply, false) and p_parent_comment_id is not null;
    v_clean_author text := coalesce(nullif(public.sanitize_clean_text(p_author_name, 50), ''), 'Comprador');
    v_clean_location text := public.sanitize_clean_text(p_author_location, 80);
    v_clean_text text := public.sanitize_clean_text(p_text, 400);
    v_count integer := 0;
begin
    if v_clean_text = '' or v_actor = '' then
        return jsonb_build_object('ok', false, 'error', 'O comentário ou identificação não pode estar vazio.');
    end if;

    select * into v_prod from public.products where id = p_product_id for update;
    if not found then
        return jsonb_build_object('ok', false, 'error', 'Anúncio não encontrado.');
    end if;

    if not v_is_reply then
        if exists(
            select 1 from public.product_comments
            where product_id = p_product_id
              and author_actor_id = v_actor
              and (parent_comment_id is null or is_seller_reply = false)
        ) then
            return jsonb_build_object(
                'ok', false,
                'already_commented', true,
                'comments_count', v_prod.comments_count,
                'error', 'Só pode comentar uma vez neste anúncio.'
            );
        end if;
    else
        if exists(
            select 1 from public.product_comments
            where product_id = p_product_id
              and parent_comment_id = p_parent_comment_id
              and is_seller_reply = true
        ) then
            return jsonb_build_object(
                'ok', false,
                'already_commented', true,
                'comments_count', v_prod.comments_count,
                'error', 'Já respondeu a este comentário.'
            );
        end if;
    end if;

    insert into public.product_comments(
        id, product_id, author_name, author_location, text,
        parent_comment_id, is_seller_reply, author_actor_id, created_at
    )
    values (
        p_id,
        p_product_id,
        v_clean_author,
        v_clean_location,
        v_clean_text,
        p_parent_comment_id,
        v_is_reply,
        v_actor,
        v_now
    );

    select count(*)::integer into v_count
    from public.product_comments
    where product_id = p_product_id;

    update public.products
    set comments_count = v_count
    where id = p_product_id;

    return jsonb_build_object(
        'ok', true,
        'already_commented', false,
        'comments_count', v_count
    );
exception
    when unique_violation then
        return jsonb_build_object(
            'ok', false,
            'already_commented', true,
            'error', 'Só pode comentar uma vez neste anúncio.'
        );
end;
$$;

-- 16. RPC para estatísticas do dashboard administrativo de comprovativos
create or replace function public.get_receipt_dashboard_stats(p_days integer default 7)
returns jsonb
language plpgsql
security definer
set search_path = public
as $$
declare
    v_days integer := greatest(1, least(coalesce(p_days, 7), 90));
    v_pending_count bigint := 0;
    v_approved_count bigint := 0;
    v_rejected_count bigint := 0;
    v_confirmed_dt_total bigint := 0;
    v_pending_dt_total bigint := 0;
    v_daily jsonb := '[]'::jsonb;
begin
    select
        count(*) filter (where upper(status) = 'PENDING'),
        count(*) filter (where upper(status) = 'APPROVED'),
        count(*) filter (where upper(status) = 'REJECTED'),
        coalesce(sum(amount_kz) filter (where upper(status) = 'APPROVED'), 0),
        coalesce(sum(amount_kz) filter (where upper(status) = 'PENDING'), 0)
    into
        v_pending_count,
        v_approved_count,
        v_rejected_count,
        v_confirmed_dt_total,
        v_pending_dt_total
    from public.payment_receipts;

    with day_series as (
        select generate_series(
            ((now() at time zone 'Africa/Luanda')::date - (v_days - 1)),
            (now() at time zone 'Africa/Luanda')::date,
            interval '1 day'
        )::date as day_date
    ),
    grouped as (
        select
            (to_timestamp(created_at / 1000.0) at time zone 'Africa/Luanda')::date as day_date,
            count(*) filter (where upper(status) = 'PENDING') as pending_count,
            count(*) filter (where upper(status) = 'APPROVED') as approved_count,
            count(*) filter (where upper(status) = 'REJECTED') as rejected_count,
            coalesce(sum(amount_kz) filter (where upper(status) = 'APPROVED'), 0) as confirmed_dt
        from public.payment_receipts
        group by 1
    )
    select coalesce(
        jsonb_agg(
            jsonb_build_object(
                'day', to_char(ds.day_date, 'DD/MM'),
                'pending_count', coalesce(g.pending_count, 0),
                'approved_count', coalesce(g.approved_count, 0),
                'rejected_count', coalesce(g.rejected_count, 0),
                'confirmed_dt', coalesce(g.confirmed_dt, 0)
            )
            order by ds.day_date
        ),
        '[]'::jsonb
    )
    into v_daily
    from day_series ds
    left join grouped g on g.day_date = ds.day_date;

    return jsonb_build_object(
        'pending_count', v_pending_count,
        'approved_count', v_approved_count,
        'rejected_count', v_rejected_count,
        'confirmed_dt_total', v_confirmed_dt_total,
        'pending_dt_total', v_pending_dt_total,
        'daily', v_daily
    );
end;
$$;

-- 16b. Registo de alcance / visualização única por utilizador E por região (província)
drop function if exists public.record_product_view(text, text);
create or replace function public.record_product_view(
    p_product_id text,
    p_actor_id text,
    p_region text default 'Não informada'
)
returns jsonb
language plpgsql
security definer
set search_path = public
as $$
declare
    v_prod public.products%rowtype;
    v_now bigint := (extract(epoch from now()) * 1000)::bigint;
    v_clean_actor text := trim(coalesce(p_actor_id, ''));
    v_clean_region text := coalesce(nullif(public.sanitize_clean_text(p_region, 50), ''), 'Não informada');
    v_view_id text := 'view_' || substr(md5(random()::text || v_now::text), 1, 12);
    v_views integer := 0;
    v_regions jsonb := '{}'::jsonb;
begin
    if v_clean_actor = '' or trim(coalesce(p_product_id, '')) = '' then
        return jsonb_build_object('ok', false, 'error', 'Identificador inválido.');
    end if;

    select * into v_prod from public.products where id = p_product_id for update;
    if not found then
        return jsonb_build_object('ok', false, 'error', 'Anúncio não encontrado.');
    end if;

    insert into public.product_views(id, product_id, actor_id, region, created_at)
    values (v_view_id, p_product_id, v_clean_actor, v_clean_region, v_now)
    on conflict (product_id, actor_id) do nothing;

    if found then
        v_views := coalesce(v_prod.views_count, 0) + 1;
        update public.products set views_count = v_views where id = p_product_id;
    else
        v_views := coalesce(v_prod.views_count, 0);
    end if;

    select coalesce(jsonb_object_agg(reg, cnt), '{}'::jsonb)
    into v_regions
    from (
        select coalesce(nullif(trim(region), ''), 'Não informada') as reg, count(*)::integer as cnt
        from public.product_views
        where product_id = p_product_id
        group by 1
    ) t;

    return jsonb_build_object(
        'ok', true,
        'views_count', v_views,
        'region_stats', v_regions
    );
end;
$$;

-- 16c. Consulta agregada de alcances por região para múltiplos anúncios (para Meus Anúncios)
create or replace function public.get_products_reach_by_region(
    p_product_ids text[]
)
returns jsonb
language plpgsql
security definer
set search_path = public
as $$
declare
    v_result jsonb := '{}'::jsonb;
begin
    if p_product_ids is null or array_length(p_product_ids, 1) is null then
        return '{}'::jsonb;
    end if;

    select coalesce(jsonb_object_agg(product_id, region_map), '{}'::jsonb)
    into v_result
    from (
        select
            pv.product_id,
            jsonb_object_agg(pv.reg, pv.cnt) as region_map
        from (
            select
                product_id,
                coalesce(nullif(trim(region), ''), 'Não informada') as reg,
                count(*)::integer as cnt
            from public.product_views
            where product_id = any(p_product_ids)
            group by product_id, 2
        ) pv
        group by pv.product_id
    ) grouped;

    return v_result;
end;
$$;

-- 17. Permissões REST (anon/authenticated) e atualização do schema PostgREST
grant usage on schema public to anon, authenticated;
grant all on all tables in schema public to anon, authenticated;
grant all on all sequences in schema public to anon, authenticated;
grant execute on function public.verify_admin_permission(text, text, text) to anon, authenticated;
grant execute on function public.get_public_payment_config() to anon, authenticated;
grant execute on function public.setup_primary_admin(text, text) to anon, authenticated;
grant execute on function public.authenticate_admin_member(text, text) to anon, authenticated;
grant execute on function public.list_admin_members_safe(text, text) to anon, authenticated;
grant execute on function public.upsert_admin_member_secure(text, text, text, text, text, text, boolean, boolean, boolean, boolean, boolean, boolean) to anon, authenticated;
grant execute on function public.delete_admin_member_secure(text, text, text) to anon, authenticated;
grant execute on function public.update_payment_config_secure(text, text, text, text, text) to anon, authenticated;
grant execute on function public.set_seller_pin(text, text, text) to anon, authenticated;
grant execute on function public.verify_seller_recovery(text, text, text) to anon, authenticated;
grant execute on function public.transfer_dt(text, text, bigint, text) to anon, authenticated;
grant execute on function public.purchase_plan_with_wallet(text, text) to anon, authenticated;
grant execute on function public.sponsor_product_with_wallet(text, text, integer) to anon, authenticated;
grant execute on function public.claim_referral_bonus(text, text) to anon, authenticated;
grant execute on function public.get_referral_stats(text) to anon, authenticated;
grant execute on function public.submit_receipt_dossier(text, text, text, text, text, text, bigint, text, text, text, text, text, text, boolean, text, text, bigint) to anon, authenticated;
grant execute on function public.approve_receipt_and_credit(text, bigint, text, text) to anon, authenticated;
grant execute on function public.reject_receipt_secure(text, text, text, text) to anon, authenticated;
grant execute on function public.approve_bi_and_grant_bonus(text, text, text) to anon, authenticated;
grant execute on function public.reject_bi_secure(text, text, text, text) to anon, authenticated;
grant execute on function public.react_to_product(text, text, text) to anon, authenticated;
grant execute on function public.add_product_comment(text, text, text, text, text, text, boolean, text, bigint) to anon, authenticated;
grant execute on function public.get_receipt_dashboard_stats(integer) to anon, authenticated;
grant execute on function public.record_product_view(text, text, text) to anon, authenticated;
grant execute on function public.get_products_reach_by_region(text[]) to anon, authenticated;

-- 18. Extensões da Nova Estrutura: Conta Empresa (NIF), Modo Mercado (SELL/WANTED), Comunidade, Mundo, Chat (Texto) e Agentes IA
alter table public.sellers add column if not exists company_nif text not null default '';
alter table public.products add column if not exists post_mode text not null default 'SELL';
create index if not exists idx_products_post_mode on public.products(post_mode, created_at desc);

create table if not exists public.feed_posts (
    id text primary key,
    feed_type text not null default 'COMUNIDADE',
    emotional_category text not null default '',
    title text not null default '',
    description text not null,
    author_id text not null default '',
    author_name text not null,
    author_avatar text not null default '',
    author_location text not null default 'Luanda, AO',
    author_badge text not null default '',
    is_seed boolean not null default false,
    likes_count integer not null default 0,
    dislikes_count integer not null default 0,
    comments_count integer not null default 0,
    views_count integer not null default 0,
    author_connections_count integer not null default 0,
    media_paths_json text not null default '[]',
    created_at bigint not null default 0
);
alter table public.feed_posts add column if not exists dislikes_count integer not null default 0;
alter table public.feed_posts add column if not exists author_connections_count integer not null default 0;
alter table public.feed_posts add column if not exists media_paths_json text not null default '[]';
alter table public.feed_posts add column if not exists views_count integer not null default 0;
alter table public.feed_posts add column if not exists is_featured boolean not null default false;
alter table public.feed_posts add column if not exists sponsored_until bigint not null default 0;
alter table public.feed_posts add column if not exists sponsor_scope text not null default 'LOCAL';
alter table public.feed_posts add column if not exists account_type text not null default 'PERSON';
alter table public.feed_posts add column if not exists expires_at bigint not null default 0;
create index if not exists idx_feed_posts_type on public.feed_posts(feed_type, created_at desc);
create index if not exists idx_feed_posts_expires on public.feed_posts(expires_at);

create table if not exists public.feed_comments (
    id text primary key,
    post_id text not null references public.feed_posts(id) on delete cascade,
    author_name text not null,
    author_location text not null default '',
    text text not null,
    parent_comment_id text null,
    is_seed_reply boolean not null default false,
    created_at bigint not null default 0
);
alter table public.feed_comments add column if not exists parent_comment_id text null;
create index if not exists idx_feed_comments_post on public.feed_comments(post_id, created_at asc);

create table if not exists public.conversations (
    id text primary key,
    context_type text not null default 'MARKET',
    context_title text not null default '',
    peer_id text not null default '',
    peer_name text not null,
    peer_phone text not null default '',
    peer_avatar text not null default '',
    peer_account_type text not null default 'PERSON',
    peer_badge text not null default '',
    initiator_id text not null default '',
    initiator_name text not null default '',
    initiator_phone text not null default '',
    initiator_account_type text not null default 'PERSON',
    initiator_badge text not null default '',
    last_message_text text not null default '',
    last_message_at bigint not null default 0,
    last_sender_id text not null default ''
);
alter table public.conversations add column if not exists peer_account_type text not null default 'PERSON';
alter table public.conversations add column if not exists peer_badge text not null default '';
alter table public.conversations add column if not exists initiator_id text not null default '';
alter table public.conversations add column if not exists initiator_name text not null default '';
alter table public.conversations add column if not exists initiator_phone text not null default '';
alter table public.conversations add column if not exists initiator_account_type text not null default 'PERSON';
alter table public.conversations add column if not exists initiator_badge text not null default '';
alter table public.conversations add column if not exists last_sender_id text not null default '';
create index if not exists idx_conversations_last_msg on public.conversations(last_message_at desc);

-- Chat estritamente baseado em texto (sem áudio, vídeo ou chamadas)
create table if not exists public.messages (
    id text primary key,
    conversation_id text not null references public.conversations(id) on delete cascade,
    sender_id text not null,
    sender_name text not null,
    text text not null,
    reply_to_text text not null default '',
    reply_to_sender text not null default '',
    is_edited boolean not null default false,
    delivery_status text not null default 'SENT',
    created_at bigint not null default 0
);
alter table public.messages add column if not exists delivery_status text not null default 'SENT';
create index if not exists idx_messages_conv on public.messages(conversation_id, created_at asc);

create table if not exists public.seed_agents (
    id text primary key,
    full_name text not null,
    feed_scope text not null default 'COMUNIDADE',
    default_category text not null default '',
    biography text not null default '',
    badge text not null default '',
    is_active boolean not null default true,
    auto_post_enabled boolean not null default true,
    auto_reply_enabled boolean not null default true,
    confidence_threshold double precision not null default 0.72,
    posts_count integer not null default 0,
    replies_count integer not null default 0,
    updated_at bigint not null default 0
);

insert into public.seed_agents (
    id, full_name, feed_scope, default_category, biography, badge,
    is_active, auto_post_enabled, auto_reply_enabled, confidence_threshold
) values
    ('seed_carlos', 'Carlos Mendes', 'COMUNIDADE', 'debate', 'Observador do dia-a-dia em Luanda, humor urbano angolano, trânsito, vizinhança e dilemas cotidianos.', 'Verificado', true, true, false, 0.72),
    ('seed_teresa', 'Radar Angola Notícias', 'COMUNIDADE', 'alerta', 'Agência de notícias locais e nacionais em Angola: províncias, energia, água, estradas e serviços públicos com fonte verificada.', 'Empresa', true, true, false, 0.74),
    ('seed_joao', 'João Baptista', 'MERCADO', 'debate', 'Comerciante experiente focado em negociação inteligente, proteção contra burlas e confiança entre comprador e vendedor.', 'Loja Oficial', true, true, false, 0.70),
    ('seed_mateus', 'Kwanza Economia News', 'MERCADO', 'debate', 'Portal de notícias económicas e financeiras em Angola: Kwanza, BNA, inflação, cesta básica e mercados com fontes reais verificadas.', 'Empresa', true, true, false, 0.76),
    ('seed_marta', 'Marta Fernandes', 'MUNDO', '', 'Escreve sobre psicologia prática, limites emocionais, foco, relações e hábitos silenciosos que moldam resultados.', 'Verificado', true, true, false, 0.75),
    ('seed_afonso', 'Giro Global Press', 'MUNDO', '', 'Agência noticiosa de atualidade internacional e tecnológica: Angola, África e Mundo com rigor jornalístico e fonte real.', 'Empresa', true, true, false, 0.78),
    ('seed_nzinga', 'Prof. Nzinga', 'COMUNIDADE', 'debate', 'Especialista em finanças pessoais simples, produtividade, pequenos negócios e decisões práticas do dia a dia.', 'Verificado', true, true, false, 0.76)
on conflict (id) do update set
    full_name = excluded.full_name,
    feed_scope = excluded.feed_scope,
    default_category = excluded.default_category,
    biography = excluded.biography,
    badge = excluded.badge,
    auto_post_enabled = true,
    is_active = true;

-- Normalizar selos, nomes de empresas noticiosas e vida útil de 24h em publicações antigas dos agentes
update public.feed_posts
set
    author_name = case author_id
        when 'seed_teresa' then 'Radar Angola Notícias'
        when 'seed_mateus' then 'Kwanza Economia News'
        when 'seed_afonso' then 'Giro Global Press'
        else author_name
    end,
    author_badge = case author_id
        when 'seed_teresa' then 'Empresa'
        when 'seed_mateus' then 'Empresa'
        when 'seed_afonso' then 'Empresa'
        when 'seed_joao' then 'Loja Oficial'
        else 'Verificado'
    end,
    account_type = case
        when author_id in ('seed_teresa', 'seed_joao', 'seed_mateus', 'seed_afonso') then 'STORE'
        else 'PERSON'
    end,
    expires_at = case
        when expires_at <= 0 and created_at > 0 then created_at + 86400000::bigint
        else expires_at
    end
where is_seed = true;

create table if not exists public.user_connections (
    id text primary key,
    peer_name text not null,
    peer_phone text not null default '',
    peer_location text not null default 'Angola',
    peer_badge text not null default '',
    status text not null default 'ACCEPTED',
    created_at bigint not null default 0
);

create table if not exists public.saved_posts (
    target_id text primary key,
    target_type text not null default 'MERCADO',
    title text not null,
    subtitle text not null default '',
    author_name text not null default '',
    saved_at bigint not null default 0
);

create table if not exists public.feedback_reports (
    id text primary key,
    kind text not null default 'SUGGESTION',
    target_id text not null default '',
    target_author text not null default '',
    reason text not null,
    details text not null default '',
    reporter_name text not null default 'Visitante Konexão',
    reporter_contact text not null default '',
    status text not null default 'OPEN',
    created_at bigint not null default 0
);

-- Expiração automática de notificações após 48 horas
create index if not exists idx_app_notifications_created on public.app_notifications(created_at desc);

create or replace function public.cleanup_expired_notifications()
returns integer
language plpgsql
security definer
set search_path = public
as $$
declare
    v_cutoff bigint := ((extract(epoch from now()) * 1000)::bigint) - (48::bigint * 60 * 60 * 1000);
    v_deleted integer := 0;
begin
    delete from public.app_notifications where created_at > 0 and created_at < v_cutoff;
    get diagnostics v_deleted = row_count;
    return v_deleted;
end;
$$;

create or replace function public.cleanup_expired_seed_posts()
returns integer
language plpgsql
security definer
set search_path = public
as $$
declare
    v_now bigint := (extract(epoch from now()) * 1000)::bigint;
    v_deleted integer := 0;
begin
    delete from public.feed_posts
    where is_seed = true
      and expires_at > 0
      and expires_at <= v_now;
    get diagnostics v_deleted = row_count;
    return v_deleted;
end;
$$;

-- Políticas RLS explícitas para as tabelas sociais, chat e moderação
alter table public.feed_posts enable row level security;
alter table public.feed_comments enable row level security;
alter table public.conversations enable row level security;
alter table public.messages enable row level security;
alter table public.seed_agents enable row level security;
alter table public.user_connections enable row level security;
alter table public.saved_posts enable row level security;
alter table public.feedback_reports enable row level security;

drop policy if exists "public_rw_feed_posts" on public.feed_posts;
create policy "public_rw_feed_posts" on public.feed_posts for all using (true) with check (true);

drop policy if exists "public_rw_feed_comments" on public.feed_comments;
create policy "public_rw_feed_comments" on public.feed_comments for all using (true) with check (true);

drop policy if exists "public_rw_conversations" on public.conversations;
create policy "public_rw_conversations" on public.conversations for all using (true) with check (true);

drop policy if exists "public_rw_messages" on public.messages;
create policy "public_rw_messages" on public.messages for all using (true) with check (true);

drop policy if exists "public_rw_seed_agents" on public.seed_agents;
create policy "public_rw_seed_agents" on public.seed_agents for all using (true) with check (true);

drop policy if exists "public_rw_user_connections" on public.user_connections;
create policy "public_rw_user_connections" on public.user_connections for all using (true) with check (true);

drop policy if exists "public_rw_saved_posts" on public.saved_posts;
create policy "public_rw_saved_posts" on public.saved_posts for all using (true) with check (true);

drop policy if exists "public_rw_feedback_reports" on public.feedback_reports;
create policy "public_rw_feedback_reports" on public.feedback_reports for all using (true) with check (true);

grant all on all tables in schema public to anon, authenticated;
grant all on all sequences in schema public to anon, authenticated;
grant execute on function public.cleanup_expired_notifications() to anon, authenticated;
grant execute on function public.cleanup_expired_seed_posts() to anon, authenticated;

-- Automação no servidor: publicação automática às 08h, 13h e 19h WAT (07:00, 12:00, 18:00 UTC)
-- e limpeza automática de publicações de agentes com mais de 24h
create or replace function public.trigger_seed_agents_edge_slots()
returns bigint
language plpgsql
security definer
set search_path = public, extensions
as $$
declare
    v_auth_token text := null;
    v_headers jsonb;
    v_request_id bigint := 0;
begin
    begin
        execute $q$
            select decrypted_secret
            from vault.decrypted_secrets
            where name in ('supabase_anon_key', 'konexao_edge_auth')
            order by created_at desc
            limit 1
        $q$ into v_auth_token;
    exception when others then
        v_auth_token := null;
    end;

    v_headers := jsonb_build_object('Content-Type', 'application/json');
    if v_auth_token is not null and btrim(v_auth_token) <> '' then
        v_headers := v_headers || jsonb_build_object(
            'apikey', v_auth_token,
            'Authorization', 'Bearer ' || v_auth_token
        );
    end if;

    begin
        select net.http_post(
            url := 'https://ihemburcstvgrufrigzo.supabase.co/functions/v1/seed-agents-ai',
            headers := v_headers,
            body := '{"action":"publish_due_slots"}'::jsonb,
            timeout_milliseconds := 25000
        ) into v_request_id;
    exception when undefined_function or invalid_schema_name then
        v_request_id := 0;
    end;

    return coalesce(v_request_id, 0);
end;
$$;

revoke all on function public.trigger_seed_agents_edge_slots() from public, anon, authenticated;

create or replace function public.trigger_cleanup_expired_publications_edge()
returns bigint
language plpgsql
security definer
set search_path = public, extensions
as $$
declare
    v_auth_token text := null;
    v_headers jsonb;
    v_request_id bigint := 0;
begin
    begin
        execute $q$
            select decrypted_secret
            from vault.decrypted_secrets
            where name in ('supabase_service_role_key', 'supabase_anon_key', 'konexao_edge_auth')
            order by created_at desc
            limit 1
        $q$ into v_auth_token;
    exception when others then
        v_auth_token := null;
    end;

    v_headers := jsonb_build_object('Content-Type', 'application/json');
    if v_auth_token is not null and btrim(v_auth_token) <> '' then
        v_headers := v_headers || jsonb_build_object(
            'apikey', v_auth_token,
            'Authorization', 'Bearer ' || v_auth_token
        );
    end if;

    begin
        select net.http_post(
            url := 'https://ihemburcstvgrufrigzo.supabase.co/functions/v1/cleanup-expired-publications',
            headers := v_headers,
            body := '{"source":"pg_cron"}'::jsonb,
            timeout_milliseconds := 25000
        ) into v_request_id;
    exception when undefined_function or invalid_schema_name then
        v_request_id := 0;
    end;

    return coalesce(v_request_id, 0);
end;
$$;

revoke all on function public.trigger_cleanup_expired_publications_edge() from public, anon, authenticated;

do $$
begin
    begin
        create extension if not exists pg_cron with schema extensions;
    exception when others then null;
    end;
    begin
        create extension if not exists pg_net with schema extensions;
    exception when others then null;
    end;

    begin
        perform cron.unschedule('konexao_cleanup_expired_seed_posts');
    exception when others then null;
    end;
    begin
        perform cron.unschedule('konexao_cleanup_expired_publications');
    exception when others then null;
    end;
    begin
        perform cron.unschedule('konexao_seed_agents_daily_wat');
    exception when others then null;
    end;

    begin
        perform cron.schedule(
            'konexao_cleanup_expired_publications',
            '5 * * * *',
            'select public.trigger_cleanup_expired_publications_edge(); select public.cleanup_expired_notifications();'
        );
        perform cron.schedule(
            'konexao_seed_agents_daily_wat',
            '0 7,12,18 * * *',
            'select public.trigger_seed_agents_edge_slots();'
        );
    exception when others then null;
    end;
end $$;

select public.cleanup_expired_seed_posts();

-- Tabelas de Atualização Obrigatória e Estatísticas Regionais
create table if not exists public.app_settings (
    id integer primary key default 1,
    force_update boolean not null default false,
    download_url text not null default 'https://bit.ly/KonexaoOficial',
    updated_at bigint not null default 0
);
insert into public.app_settings (id, force_update, download_url, updated_at)
values (1, false, 'https://bit.ly/KonexaoOficial', (extract(epoch from now()) * 1000)::bigint)
on conflict (id) do nothing;
alter table public.app_settings enable row level security;
drop policy if exists "public_read_app_settings" on public.app_settings;
create policy "public_read_app_settings" on public.app_settings for select using (true);
drop policy if exists "admin_rw_app_settings" on public.app_settings;
create policy "admin_rw_app_settings" on public.app_settings for all using (true) with check (true);

create table if not exists public.post_views_by_region (
    id text primary key,
    post_id text not null,
    province text not null default 'Luanda',
    municipality text not null default 'Luanda',
    view_count integer not null default 1,
    updated_at bigint not null default 0
);
create index if not exists idx_post_views_region_post on public.post_views_by_region(post_id);
create unique index if not exists idx_post_views_region_unique on public.post_views_by_region(post_id, province, municipality);
alter table public.post_views_by_region enable row level security;
drop policy if exists "public_rw_post_views_region" on public.post_views_by_region;
create policy "public_rw_post_views_region" on public.post_views_by_region for all using (true) with check (true);

-- Ativar Supabase Realtime para atualizações imediatas (publicações, comentários, notificações, conexões, chat e app_settings)
do $$
declare
    tbl text;
begin
    foreach tbl in array array[
        'products',
        'product_comments',
        'feed_posts',
        'feed_comments',
        'app_notifications',
        'user_connections',
        'conversations',
        'messages',
        'app_settings'
    ] loop
        begin
            execute format('alter publication supabase_realtime add table public.%I', tbl);
        exception
            when duplicate_object then null;
            when undefined_object then null;
        end;
    end loop;
end $$;

-- ============================================================================
-- 19. Registo de Dispositivos Instalados (com ou sem conta) para Super Admin
-- ============================================================================
create table if not exists public.app_installations (
    install_id text primary key,
    device_fingerprint text not null default '',
    seller_device_id text not null default '',
    is_registered boolean not null default false,
    app_version text not null default '',
    app_version_code integer not null default 1,
    device_model text not null default '',
    os_version text not null default '',
    province text not null default '',
    municipality text not null default '',
    first_seen_at bigint not null default 0,
    last_seen_at bigint not null default 0
);
create index if not exists idx_app_installations_fingerprint on public.app_installations(device_fingerprint);
create index if not exists idx_app_installations_last_seen on public.app_installations(last_seen_at desc);
create index if not exists idx_app_installations_registered on public.app_installations(is_registered);

alter table public.app_installations enable row level security;
drop policy if exists "public_rw_app_installations" on public.app_installations;
-- Acesso direto bloqueado por RLS: escrita apenas via RPC register_app_device e leitura apenas via Super Admin RPC.

create or replace function public.register_app_device(
    p_install_id text,
    p_device_fingerprint text default '',
    p_seller_device_id text default '',
    p_is_registered boolean default false,
    p_app_version text default '',
    p_app_version_code integer default 1,
    p_device_model text default '',
    p_os_version text default '',
    p_province text default '',
    p_municipality text default ''
)
returns jsonb
language plpgsql
security definer
set search_path = public
as $$
declare
    v_install_id text := public.sanitize_clean_text(p_install_id, 64);
    v_fp text := public.sanitize_clean_text(p_device_fingerprint, 128);
    v_seller_id text := public.sanitize_clean_text(p_seller_device_id, 64);
    v_is_reg boolean := coalesce(p_is_registered, false) or (v_seller_id <> '');
    v_ver text := public.sanitize_clean_text(p_app_version, 24);
    v_ver_code integer := greatest(1, coalesce(p_app_version_code, 1));
    v_model text := public.sanitize_clean_text(p_device_model, 80);
    v_os text := public.sanitize_clean_text(p_os_version, 40);
    v_prov text := public.sanitize_clean_text(p_province, 60);
    v_mun text := public.sanitize_clean_text(p_municipality, 60);
    v_now bigint := (extract(epoch from now()) * 1000)::bigint;
begin
    if v_install_id = '' then
        return jsonb_build_object('ok', false, 'error', 'INVALID_INSTALL_ID');
    end if;

    insert into public.app_installations (
        install_id, device_fingerprint, seller_device_id, is_registered,
        app_version, app_version_code, device_model, os_version,
        province, municipality, first_seen_at, last_seen_at
    )
    values (
        v_install_id, v_fp, v_seller_id, v_is_reg,
        v_ver, v_ver_code, v_model, v_os,
        v_prov, v_mun, v_now, v_now
    )
    on conflict (install_id) do update set
        device_fingerprint = case when excluded.device_fingerprint <> '' then excluded.device_fingerprint else app_installations.device_fingerprint end,
        seller_device_id = case when excluded.seller_device_id <> '' then excluded.seller_device_id else app_installations.seller_device_id end,
        is_registered = app_installations.is_registered or excluded.is_registered,
        app_version = case when excluded.app_version <> '' then excluded.app_version else app_installations.app_version end,
        app_version_code = greatest(app_installations.app_version_code, excluded.app_version_code),
        device_model = case when excluded.device_model <> '' then excluded.device_model else app_installations.device_model end,
        os_version = case when excluded.os_version <> '' then excluded.os_version else app_installations.os_version end,
        province = case when excluded.province <> '' then excluded.province else app_installations.province end,
        municipality = case when excluded.municipality <> '' then excluded.municipality else app_installations.municipality end,
        first_seen_at = case when app_installations.first_seen_at > 0 then app_installations.first_seen_at else v_now end,
        last_seen_at = v_now;

    return jsonb_build_object('ok', true);
end;
$$;

create or replace function public.get_super_admin_device_stats(
    p_admin_email text,
    p_admin_password_hash text
)
returns jsonb
language plpgsql
security definer
set search_path = public
as $$
declare
    v_now bigint := (extract(epoch from now()) * 1000)::bigint;
    v_24h_ago bigint := v_now - 86400000::bigint;
    v_7d_ago bigint := v_now - 604800000::bigint;
    v_total_installs integer := 0;
    v_total_devices integer := 0;
    v_registered_devices integer := 0;
    v_unregistered_devices integer := 0;
    v_active_24h integer := 0;
    v_active_7d integer := 0;
    v_new_today integer := 0;
    v_by_province jsonb := '[]'::jsonb;
    v_by_version jsonb := '[]'::jsonb;
begin
    if not public.verify_admin_permission(p_admin_email, p_admin_password_hash, 'ADMINS') then
        return jsonb_build_object('ok', false, 'error', 'Apenas o Super Administrador pode consultar as estatísticas de dispositivos.');
    end if;

    select count(*)::integer into v_total_installs from public.app_installations;

    with dedup as (
        select
            coalesce(nullif(trim(device_fingerprint), ''), install_id) as device_key,
            bool_or(is_registered or trim(seller_device_id) <> '') as is_reg,
            min(nullif(first_seen_at, 0)) as first_seen,
            max(last_seen_at) as last_seen,
            (array_agg(coalesce(nullif(trim(province), ''), 'Não definida') order by last_seen_at desc))[1] as latest_province,
            (array_agg(coalesce(nullif(trim(app_version), ''), '1.0') order by last_seen_at desc))[1] as latest_version
        from public.app_installations
        group by 1
    )
    select
        count(*)::integer,
        count(*) filter (where is_reg)::integer,
        count(*) filter (where not is_reg)::integer,
        count(*) filter (where last_seen >= v_24h_ago)::integer,
        count(*) filter (where last_seen >= v_7d_ago)::integer,
        count(*) filter (where coalesce(first_seen, 0) >= v_24h_ago)::integer
    into
        v_total_devices,
        v_registered_devices,
        v_unregistered_devices,
        v_active_24h,
        v_active_7d,
        v_new_today
    from dedup;

    with dedup as (
        select
            coalesce(nullif(trim(device_fingerprint), ''), install_id) as device_key,
            (array_agg(coalesce(nullif(trim(province), ''), 'Não definida') order by last_seen_at desc))[1] as latest_province
        from public.app_installations
        group by 1
    )
    select coalesce(jsonb_agg(jsonb_build_object('label', prov, 'count', cnt) order by cnt desc, prov asc), '[]'::jsonb)
    into v_by_province
    from (
        select latest_province as prov, count(*)::integer as cnt
        from dedup
        group by latest_province
        order by cnt desc, latest_province asc
        limit 10
    ) p;

    with dedup as (
        select
            coalesce(nullif(trim(device_fingerprint), ''), install_id) as device_key,
            (array_agg(coalesce(nullif(trim(app_version), ''), '1.0') order by last_seen_at desc))[1] as latest_version
        from public.app_installations
        group by 1
    )
    select coalesce(jsonb_agg(jsonb_build_object('label', ver, 'count', cnt) order by cnt desc, ver asc), '[]'::jsonb)
    into v_by_version
    from (
        select latest_version as ver, count(*)::integer as cnt
        from dedup
        group by latest_version
        order by cnt desc, latest_version asc
        limit 6
    ) v;

    return jsonb_build_object(
        'ok', true,
        'total_devices', v_total_devices,
        'total_installations', v_total_installs,
        'registered_devices', v_registered_devices,
        'unregistered_devices', v_unregistered_devices,
        'active_last_24h', v_active_24h,
        'active_last_7d', v_active_7d,
        'new_today', v_new_today,
        'by_province', v_by_province,
        'by_version', v_by_version
    );
end;
$$;

grant execute on function public.register_app_device(text, text, text, boolean, text, integer, text, text, text, text) to anon, authenticated;
grant execute on function public.get_super_admin_device_stats(text, text) to anon, authenticated;

-- ============================================================================
-- 20. Estatísticas Macro do Painel Admin & Atualização Obrigatória (app_settings)
-- ============================================================================
create or replace function public.get_admin_macro_stats(
    p_admin_email text,
    p_admin_password_hash text,
    p_period text default 'MONTH'
)
returns jsonb
language plpgsql
security definer
set search_path = public
as $$
declare
    v_period text := upper(trim(coalesce(p_period, 'MONTH')));
    v_luanda_now timestamp := (now() at time zone 'Africa/Luanda');
    v_start_ts timestamp;
    v_since_ms bigint;
    v_total_users integer := 0;
    v_total_products integer := 0;
    v_total_social integer := 0;
    v_total_views bigint := 0;
    v_by_province jsonb := '[]'::jsonb;
    v_by_municipality jsonb := '[]'::jsonb;
begin
    if not exists (
        select 1
        from public.admin_members m
        where lower(trim(m.email)) = lower(trim(coalesce(p_admin_email, '')))
          and m.is_active = true
          and m.password_hash = coalesce(p_admin_password_hash, '')
    ) then
        return jsonb_build_object('ok', false, 'error', 'Sessão administrativa inválida.');
    end if;

    v_start_ts := case
        when v_period = 'TODAY' then date_trunc('day', v_luanda_now)
        when v_period = 'WEEK' then date_trunc('week', v_luanda_now)
        else date_trunc('month', v_luanda_now)
    end;
    v_since_ms := (extract(epoch from (v_start_ts at time zone 'Africa/Luanda')) * 1000)::bigint;

    select count(*)::integer
    into v_total_users
    from public.sellers
    where coalesce(nullif(plan_started_at, 0), updated_at) >= v_since_ms;

    select count(*)::integer, coalesce(sum(greatest(views_count, 0)), 0)::bigint
    into v_total_products, v_total_views
    from public.products
    where created_at >= v_since_ms;

    select
        count(*)::integer,
        v_total_views + coalesce(sum(greatest(views_count, 0)), 0)::bigint
    into v_total_social, v_total_views
    from public.feed_posts
    where created_at >= v_since_ms;

    with filtered_sellers as (
        select
            coalesce(nullif(trim(origin_province), ''), 'Luanda') as prov,
            coalesce(nullif(trim(origin_municipality), ''), 'Sede (' || coalesce(nullif(trim(origin_province), ''), 'Luanda') || ')') as mun
        from public.sellers
        where coalesce(nullif(plan_started_at, 0), updated_at) >= v_since_ms
    ),
    mun_counts as (
        select prov, mun, count(*)::integer as cnt
        from filtered_sellers
        group by prov, mun
    ),
    prov_counts as (
        select
            prov,
            sum(cnt)::integer as total_cnt,
            jsonb_agg(
                jsonb_build_object('municipality', mun, 'count', cnt)
                order by cnt desc, mun asc
            ) as municipalities
        from mun_counts
        group by prov
    )
    select coalesce(
        jsonb_agg(
            jsonb_build_object(
                'province', prov,
                'count', total_cnt,
                'municipalities', municipalities
            )
            order by total_cnt desc, prov asc
        ),
        '[]'::jsonb
    )
    into v_by_province
    from prov_counts;

    with filtered_sellers as (
        select
            coalesce(nullif(trim(origin_province), ''), 'Luanda') as prov,
            coalesce(nullif(trim(origin_municipality), ''), 'Sede (' || coalesce(nullif(trim(origin_province), ''), 'Luanda') || ')') as mun
        from public.sellers
        where coalesce(nullif(plan_started_at, 0), updated_at) >= v_since_ms
    )
    select coalesce(
        jsonb_agg(
            jsonb_build_object('municipality', mun_label, 'count', cnt)
            order by cnt desc, mun_label asc
        ),
        '[]'::jsonb
    )
    into v_by_municipality
    from (
        select (mun || ' (' || prov || ')') as mun_label, count(*)::integer as cnt
        from filtered_sellers
        group by prov, mun
        order by cnt desc, mun_label asc
        limit 25
    ) m;

    return jsonb_build_object(
        'ok', true,
        'total_registered_users', v_total_users,
        'total_publications', v_total_products + v_total_social,
        'total_products', v_total_products,
        'total_social_posts', v_total_social,
        'total_views', v_total_views,
        'by_province', v_by_province,
        'by_municipality', v_by_municipality
    );
end;
$$;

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
    v_url text := coalesce(nullif(trim(p_download_url), ''), 'https://bit.ly/KonexaoOficial');
    v_force boolean := coalesce(p_force_update, true);
begin
    if not exists (
        select 1
        from public.admin_members m
        where lower(trim(m.email)) = lower(trim(coalesce(p_admin_email, '')))
          and m.is_active = true
          and m.password_hash = coalesce(p_admin_password_hash, '')
    ) then
        return jsonb_build_object('ok', false, 'error', 'Sessão administrativa inválida.');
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

grant execute on function public.get_admin_macro_stats(text, text, text) to anon, authenticated;
grant execute on function public.set_app_force_update(text, text, boolean, text) to anon, authenticated;

-- ============================================================================
-- 21. Device Analytics & Monitorização de Dispositivos (device_analytics)
-- ============================================================================
create table if not exists public.device_analytics (
    device_id text primary key,
    installed_at bigint not null default 0,
    last_active_at bigint not null default 0,
    province text not null default 'Luanda',
    municipality text not null default 'Luanda',
    app_version text not null default '1.0'
);
create index if not exists idx_device_analytics_last_active on public.device_analytics(last_active_at desc);
create index if not exists idx_device_analytics_province on public.device_analytics(province);

alter table public.device_analytics enable row level security;
drop policy if exists "public_rw_device_analytics" on public.device_analytics;
create policy "public_rw_device_analytics" on public.device_analytics for all using (true) with check (true);

create or replace function public.track_device_analytics(
    p_device_id text,
    p_province text default 'Luanda',
    p_municipality text default 'Luanda',
    p_app_version text default '1.0'
)
returns jsonb
language plpgsql
security definer
set search_path = public
as $$
declare
    v_device_id text := public.sanitize_clean_text(p_device_id, 64);
    v_prov text := public.sanitize_clean_text(p_province, 60);
    v_mun text := public.sanitize_clean_text(p_municipality, 80);
    v_ver text := public.sanitize_clean_text(p_app_version, 24);
    v_now bigint := (extract(epoch from now()) * 1000)::bigint;
begin
    if v_device_id = '' then
        return jsonb_build_object('ok', false, 'error', 'INVALID_DEVICE_ID');
    end if;

    insert into public.device_analytics (
        device_id, installed_at, last_active_at, province, municipality, app_version
    )
    values (
        v_device_id, v_now, v_now, v_prov, v_mun, v_ver
    )
    on conflict (device_id) do update set
        last_active_at = v_now,
        province = case when excluded.province <> '' then excluded.province else device_analytics.province end,
        municipality = case when excluded.municipality <> '' then excluded.municipality else device_analytics.municipality end,
        app_version = case when excluded.app_version <> '' then excluded.app_version else device_analytics.app_version end;

    return jsonb_build_object('ok', true);
end;
$$;

create or replace function public.get_device_analytics_summary(
    p_admin_email text,
    p_admin_password_hash text
)
returns jsonb
language plpgsql
security definer
set search_path = public
as $$
declare
    v_now bigint := (extract(epoch from now()) * 1000)::bigint;
    v_threshold bigint := v_now - (30L * 24L * 60L * 60L * 1000L)::bigint;
    v_total integer := 0;
    v_active_30d integer := 0;
    v_inactive_30d integer := 0;
    v_by_province jsonb := '[]'::jsonb;
begin
    if not exists (
        select 1
        from public.admin_members m
        where lower(trim(m.email)) = lower(trim(coalesce(p_admin_email, '')))
          and m.is_active = true
          and m.password_hash = coalesce(p_admin_password_hash, '')
    ) then
        return jsonb_build_object('ok', false, 'error', 'Sessão administrativa inválida.');
    end if;

    select count(*)::integer into v_total from public.device_analytics;
    select count(*)::integer into v_active_30d from public.device_analytics where last_active_at >= v_threshold;
    v_inactive_30d := greatest(0, v_total - v_active_30d);

    with mun_agg as (
        select
            coalesce(nullif(trim(province), ''), 'Luanda') as prov,
            coalesce(nullif(trim(municipality), ''), 'Sede (' || coalesce(nullif(trim(province), ''), 'Luanda') || ')') as mun,
            count(*)::integer as cnt
        from public.device_analytics
        group by 1, 2
    ),
    prov_agg as (
        select
            prov,
            sum(cnt)::integer as total_cnt,
            jsonb_agg(
                jsonb_build_object('municipality', mun, 'count', cnt)
                order by cnt desc, mun asc
            ) as municipalities
        from mun_agg
        group by prov
    )
    select coalesce(
        jsonb_agg(
            jsonb_build_object(
                'province', prov,
                'count', total_cnt,
                'municipalities', municipalities
            )
            order by total_cnt desc, prov asc
        ),
        '[]'::jsonb
    )
    into v_by_province
    from prov_agg;

    return jsonb_build_object(
        'ok', true,
        'total_installations', v_total,
        'active_devices_30d', v_active_30d,
        'inactive_devices_30d', v_inactive_30d,
        'by_province', v_by_province
    );
end;
$$;

grant execute on function public.track_device_analytics(text, text, text, text) to anon, authenticated;
grant execute on function public.get_device_analytics_summary(text, text) to anon, authenticated;

-- ============================================================================
-- 22. Rate Limiting (rate_limit_counters & check_rate_limit RPC)
-- ============================================================================
create table if not exists public.rate_limit_counters (
    rate_key text primary key,
    request_count integer not null default 1,
    window_start_ms bigint not null default 0,
    updated_at_ms bigint not null default 0
);
create index if not exists idx_rate_limit_counters_updated on public.rate_limit_counters(updated_at_ms);

alter table public.rate_limit_counters enable row level security;
drop policy if exists "deny_direct_rate_limit_counters" on public.rate_limit_counters;
create policy "deny_direct_rate_limit_counters" on public.rate_limit_counters for all using (false) with check (false);

create or replace function public.check_rate_limit(
    p_key text,
    p_max integer default 10,
    p_window_seconds integer default 60
)
returns jsonb
language plpgsql
security definer
set search_path = public
as $$
declare
    v_key text := left(trim(coalesce(p_key, '')), 120);
    v_max integer := greatest(1, coalesce(p_max, 10));
    v_window_ms bigint := greatest(1, coalesce(p_window_seconds, 60))::bigint * 1000::bigint;
    v_now_ms bigint := (extract(epoch from now()) * 1000)::bigint;
    v_count integer;
    v_window_start bigint;
    v_retry_after integer;
begin
    if v_key = '' then
        return jsonb_build_object('ok', false, 'error', 'INVALID_RATE_KEY');
    end if;

    insert into public.rate_limit_counters (rate_key, request_count, window_start_ms, updated_at_ms)
    values (v_key, 1, v_now_ms, v_now_ms)
    on conflict (rate_key) do update set
        request_count = case
            when (v_now_ms - rate_limit_counters.window_start_ms) >= v_window_ms then 1
            else rate_limit_counters.request_count + 1
        end,
        window_start_ms = case
            when (v_now_ms - rate_limit_counters.window_start_ms) >= v_window_ms then v_now_ms
            else rate_limit_counters.window_start_ms
        end,
        updated_at_ms = v_now_ms
    returning request_count, window_start_ms into v_count, v_window_start;

    if v_count > v_max then
        v_retry_after := greatest(1, ceil(((v_window_start + v_window_ms) - v_now_ms)::numeric / 1000.0)::integer);
        return jsonb_build_object(
            'ok', false,
            'error', 'RATE_LIMIT_EXCEEDED',
            'count', v_count,
            'limit', v_max,
            'retry_after_seconds', v_retry_after
        );
    end if;

    return jsonb_build_object(
        'ok', true,
        'count', v_count,
        'limit', v_max,
        'remaining', greatest(0, v_max - v_count)
    );
end;
$$;

grant execute on function public.check_rate_limit(text, integer, integer) to anon, authenticated;

-- ============================================================================
-- 23. Views Públicas para o Site Web & Feed Unificado
-- ============================================================================
drop view if exists public.unified_feed;
drop view if exists public.public_feed_posts;
drop view if exists public.public_products;
drop view if exists public.public_sellers;

create or replace view public.public_sellers as
select
    s.device_id,
    s.account_number,
    s.seller_tier,
    s.name,
    s.bio,
    case
        when upper(coalesce(s.account_type, 'PERSON')) in ('STORE', 'COMPANY') then s.contact
        else ''
    end as contact,
    s.origin_province,
    s.origin_municipality,
    s.target_province,
    s.target_municipality,
    s.avatar_path,
    s.plan_type,
    s.plan_started_at,
    s.plan_expires_at,
    s.bi_status,
    s.connections_count,
    s.account_type,
    s.marital_status,
    s.company_nif,
    s.updated_at
from public.sellers s;

create or replace view public.public_products as
select
    p.id,
    p.title,
    p.description,
    p.price_kwanza,
    p.price_on_request,
    p.is_negotiable,
    p.category,
    p.location,
    p.seller_name,
    case
        when upper(coalesce(p.account_type, 'STORE')) in ('STORE', 'COMPANY') then p.seller_contact
        else ''
    end as seller_contact,
    case
        when upper(coalesce(p.account_type, 'STORE')) in ('STORE', 'COMPANY') then p.alternative_contact
        else ''
    end as alternative_contact,
    p.seller_avatar_path,
    p.seller_verified,
    p.origin_province,
    p.origin_municipality,
    p.target_province,
    p.target_municipality,
    p.is_featured,
    p.sponsored_until,
    p.sponsor_scope,
    p.media_type,
    p.media_paths_json,
    p.thumbnail_path,
    p.video_duration_ms,
    p.total_media_bytes,
    p.created_at,
    p.expires_at,
    p.likes_count,
    p.fires_count,
    p.comments_count,
    p.views_count,
    p.author_connections_count,
    p.account_type,
    p.post_mode
from public.products p;

create or replace view public.public_feed_posts as
select *
from public.feed_posts;

create or replace view public.unified_feed as
select
    p.id::text as id,
    'product'::text as kind,
    p.title::text as title,
    p.description::text as description,
    p.price_kwanza::bigint as price,
    p.price_kwanza::bigint as price_kwanza,
    p.price_on_request::boolean as price_on_request,
    p.is_negotiable::boolean as is_negotiable,
    p.category::text as category,
    p.location::text as location,
    coalesce(seller_ref.device_id, '')::text as author_id,
    p.seller_name::text as author_name,
    p.seller_avatar_path::text as author_avatar,
    p.seller_verified::boolean as author_verified,
    ''::text as author_badge,
    case
        when upper(coalesce(p.account_type, 'STORE')) in ('STORE', 'COMPANY') then p.seller_contact
        else ''
    end::text as author_contact,
    case
        when upper(coalesce(p.account_type, 'STORE')) in ('STORE', 'COMPANY') then p.seller_contact
        else ''
    end::text as seller_contact,
    case
        when upper(coalesce(p.account_type, 'STORE')) in ('STORE', 'COMPANY') then p.alternative_contact
        else ''
    end::text as alternative_contact,
    p.seller_avatar_path::text as seller_avatar_path,
    p.seller_verified::boolean as seller_verified,
    p.origin_province::text as origin_province,
    p.origin_municipality::text as origin_municipality,
    p.media_type::text as media_type,
    p.media_paths_json::text as media_paths_json,
    p.thumbnail_path::text as thumbnail_path,
    p.created_at::bigint as created_at,
    p.expires_at::bigint as expires_at,
    p.likes_count::integer as likes_count,
    0::integer as dislikes_count,
    p.fires_count::integer as fires_count,
    p.comments_count::integer as comments_count,
    p.views_count::integer as views_count,
    p.post_mode::text as post_mode,
    p.account_type::text as account_type,
    p.is_featured::boolean as is_featured,
    p.sponsored_until::bigint as sponsored_until,
    false::boolean as is_seed,
    'MERCADO'::text as feed_type
from public.products p
left join lateral (
    select s.device_id
    from public.sellers s
    where s.contact <> ''
      and p.seller_contact <> ''
      and s.contact = p.seller_contact
    order by s.updated_at desc
    limit 1
) seller_ref on true

union all

select
    fp.id::text as id,
    'post'::text as kind,
    fp.title::text as title,
    fp.description::text as description,
    0::bigint as price,
    0::bigint as price_kwanza,
    false::boolean as price_on_request,
    false::boolean as is_negotiable,
    case
        when upper(coalesce(fp.feed_type, '')) = 'MUNDO' then 'Notícias'
        when lower(coalesce(fp.emotional_category, '')) = 'humor' then 'Humor'
        when lower(coalesce(fp.emotional_category, '')) = 'alerta' then 'Alerta'
        when lower(coalesce(fp.emotional_category, '')) = 'debate' then 'Debate'
        when lower(coalesce(fp.emotional_category, '')) in ('noticias', 'notícias') then 'Notícias'
        when lower(coalesce(fp.emotional_category, '')) in ('motivacoes', 'motivações') then 'Motivações'
        when lower(coalesce(fp.emotional_category, '')) in ('relacionamento', 'relacionamentos') then 'Relacionamentos'
        when trim(coalesce(fp.emotional_category, '')) <> '' then fp.emotional_category
        else 'Debate'
    end::text as category,
    fp.author_location::text as location,
    fp.author_id::text as author_id,
    fp.author_name::text as author_name,
    coalesce(nullif(fp.author_avatar, ''), fp_seller.avatar_path, '')::text as author_avatar,
    (coalesce(fp_seller.bi_status, 'NONE') = 'VERIFIED')::boolean as author_verified,
    fp.author_badge::text as author_badge,
    case
        when upper(coalesce(nullif(fp.account_type, ''), fp_seller.account_type, 'PERSON')) in ('STORE', 'COMPANY')
            then coalesce(fp_seller.contact, '')
        else ''
    end::text as author_contact,
    case
        when upper(coalesce(nullif(fp.account_type, ''), fp_seller.account_type, 'PERSON')) in ('STORE', 'COMPANY')
            then coalesce(fp_seller.contact, '')
        else ''
    end::text as seller_contact,
    ''::text as alternative_contact,
    coalesce(nullif(fp.author_avatar, ''), fp_seller.avatar_path, '')::text as seller_avatar_path,
    (coalesce(fp_seller.bi_status, 'NONE') = 'VERIFIED')::boolean as seller_verified,
    coalesce(
        nullif(fp_seller.origin_province, ''),
        case
            when upper(trim(split_part(fp.author_location, ',', 2))) in ('', 'AO', 'ANGOLA')
                then nullif(trim(split_part(fp.author_location, ',', 1)), '')
            else trim(split_part(fp.author_location, ',', 2))
        end,
        'Luanda'
    )::text as origin_province,
    coalesce(
        nullif(fp_seller.origin_municipality, ''),
        nullif(trim(split_part(fp.author_location, ',', 1)), ''),
        'Luanda'
    )::text as origin_municipality,
    'PHOTOS'::text as media_type,
    fp.media_paths_json::text as media_paths_json,
    ''::text as thumbnail_path,
    fp.created_at::bigint as created_at,
    fp.expires_at::bigint as expires_at,
    fp.likes_count::integer as likes_count,
    fp.dislikes_count::integer as dislikes_count,
    0::integer as fires_count,
    fp.comments_count::integer as comments_count,
    fp.views_count::integer as views_count,
    'POST'::text as post_mode,
    coalesce(nullif(fp.account_type, ''), fp_seller.account_type, 'PERSON')::text as account_type,
    fp.is_featured::boolean as is_featured,
    fp.sponsored_until::bigint as sponsored_until,
    fp.is_seed::boolean as is_seed,
    fp.feed_type::text as feed_type
from public.feed_posts fp
left join public.sellers fp_seller
    on fp.author_id <> ''
   and fp_seller.device_id = fp.author_id;

grant select on public.public_sellers to anon, authenticated;
grant select on public.public_products to anon, authenticated;
grant select on public.public_feed_posts to anon, authenticated;
grant select on public.unified_feed to anon, authenticated;

notify pgrst, 'reload schema';
