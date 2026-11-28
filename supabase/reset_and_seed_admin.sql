-- ============================================================================
-- KONEXÃO - RESET COMPLETO DE DADOS & REGISTO DO ADMINISTRADOR PRINCIPAL
-- Copie e cole este script no Supabase SQL Editor -> Run
-- ============================================================================

-- 1. LIMPAR DADOS DAS TABELAS DINÂMICAS (MEMÓRIA / REGISTOS)
-- Trunca todas as tabelas preservando as funções, permissões e estrutura RLS.
truncate table 
    public.product_comments,
    public.product_reactions,
    public.product_views,
    public.payment_receipts,
    public.wallet_transactions,
    public.referral_claims,
    public.app_notifications,
    public.feed_comments,
    public.messages,
    public.conversations,
    public.user_connections,
    public.saved_posts,
    public.feedback_reports,
    public.search_demands,
    public.seller_secrets,
    public.products,
    public.feed_posts,
    public.sellers
restart identity cascade;

-- Garantir os 3 agentes editoriais diários (08h, 13h, 19h WAT) com contadores reiniciados
insert into public.seed_agents (
    id, full_name, feed_scope, default_category, biography, badge,
    is_active, auto_post_enabled, auto_reply_enabled, confidence_threshold,
    posts_count, replies_count, updated_at
) values
    ('seed_carlos', 'Carlos Mendes', 'COMUNIDADE', 'debate', 'Observador do dia-a-dia em Luanda, humor urbano angolano, debates sociais e alertas comunitários.', 'Voz da Comunidade', true, true, false, 0.72, 0, 0, (extract(epoch from now()) * 1000)::bigint),
    ('seed_marta', 'Marta Fernandes', 'MUNDO', '', 'Psicologia prática, relações saudáveis, desenvolvimento pessoal e reflexões do mundo contemporâneo.', 'Colunista Mundo', true, true, false, 0.75, 0, 0, (extract(epoch from now()) * 1000)::bigint),
    ('seed_joao', 'João Baptista', 'MERCADO', '', 'Especialista em comércio local, segurança nas trocas e dicas práticas para vendedores e compradores.', 'Mentor de Vendas', true, true, false, 0.70, 0, 0, (extract(epoch from now()) * 1000)::bigint)
on conflict (id) do update set
    is_active = true,
    auto_post_enabled = true,
    auto_reply_enabled = false,
    posts_count = 0,
    replies_count = 0,
    updated_at = (extract(epoch from now()) * 1000)::bigint;

-- 2. REGISTAR O ADMINISTRADOR PRINCIPAL NA TABELA DE MEMBROS ADMIN
-- Senha definida: api-key-kling-QwJwJuhRNFAL8yLrqdTebPsx3fs3kbEpUsGn9Eeob8A
-- Hash SHA-256 interno do app (diik7noticias@gmail.com:api-key-kling-...:angomercado_salt_v1):
-- 360c33b62bc6e4512da196c8696acac0801bdc44ab81d9e05540e45c193751aa

delete from public.admin_members where email <> 'diik7noticias@gmail.com';

insert into public.admin_members (
    email,
    display_name,
    password_hash,
    role,
    can_review_payments,
    can_review_bi,
    can_moderate_products,
    can_manage_payment_info,
    can_manage_admins,
    is_primary,
    is_active,
    created_at,
    updated_at
) values (
    'diik7noticias@gmail.com',
    'Diik Notícias (Admin)',
    '360c33b62bc6e4512da196c8696acac0801bdc44ab81d9e05540e45c193751aa',
    'SUPER_ADMIN',
    true,
    true,
    true,
    true,
    true,
    true,
    true,
    (extract(epoch from now()) * 1000)::bigint,
    (extract(epoch from now()) * 1000)::bigint
)
on conflict (email) do update set
    display_name = 'Diik Notícias (Admin)',
    password_hash = '360c33b62bc6e4512da196c8696acac0801bdc44ab81d9e05540e45c193751aa',
    role = 'SUPER_ADMIN',
    can_review_payments = true,
    can_review_bi = true,
    can_moderate_products = true,
    can_manage_payment_info = true,
    can_manage_admins = true,
    is_primary = true,
    is_active = true,
    updated_at = (extract(epoch from now()) * 1000)::bigint;

-- 3. ATUALIZAR CONFIGURAÇÃO GLOBAL (APP_CONFIG)
insert into public.app_config (
    id,
    admin_email,
    password_hash,
    payment_iban,
    payment_express_phone,
    payment_beneficiary,
    updated_at
) values (
    1,
    'diik7noticias@gmail.com',
    '360c33b62bc6e4512da196c8696acac0801bdc44ab81d9e05540e45c193751aa',
    'AO06 0000 0000 0000 0000 0000 0',
    '923 000 000',
    'Konexão Administração',
    (extract(epoch from now()) * 1000)::bigint
)
on conflict (id) do update set
    admin_email = 'diik7noticias@gmail.com',
    password_hash = '360c33b62bc6e4512da196c8696acac0801bdc44ab81d9e05540e45c193751aa',
    payment_beneficiary = 'Konexão Administração',
    updated_at = (extract(epoch from now()) * 1000)::bigint;

-- 4. REGISTAR CONTA OFICIAL DO ADMINISTRADOR COMO VENDEDOR VERIFICADO
insert into public.sellers (
    device_id,
    account_number,
    seller_tier,
    name,
    bio,
    contact,
    origin_province,
    origin_municipality,
    target_province,
    target_municipality,
    avatar_path,
    plan_type,
    plan_started_at,
    plan_expires_at,
    wallet_balance_kz,
    verification_bonus_granted,
    last_sensitive_edit_at,
    bi_number,
    bi_status,
    company_nif,
    referred_by,
    updated_at
) values (
    'admin_device_diik',
    'AM-000001',
    'VERIFIED',
    'Diik Notícias',
    'Administração e Notícias Oficiais da Konexão',
    'diik7noticias@gmail.com',
    'Luanda',
    'Luanda',
    'Luanda',
    'Luanda',
    '',
    'UNLIMITED',
    (extract(epoch from now()) * 1000)::bigint,
    ((extract(epoch from now()) + 315360000) * 1000)::bigint,
    500000,
    true,
    0,
    '000000000LA000',
    'VERIFIED',
    '',
    '',
    (extract(epoch from now()) * 1000)::bigint
)
on conflict (device_id) do update set
    seller_tier = 'VERIFIED',
    name = 'Diik Notícias',
    account_number = 'AM-000001',
    bi_status = 'VERIFIED',
    wallet_balance_kz = 500000,
    updated_at = (extract(epoch from now()) * 1000)::bigint;

-- 5. RECARREGAR O CACHE DO POSTGREST
notify pgrst, 'reload schema';
notify pgrst, 'reload config';

-- 6. VERIFICAÇÃO FINAL
select 'BANCO DE DADOS LIMPO E ADMIN REGISTADO COM SUCESSO' as status, email, role, is_active 
from public.admin_members where email = 'diik7noticias@gmail.com';
