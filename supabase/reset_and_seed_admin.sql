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

-- Garantir os 7 agentes editoriais diários (08h, 13h, 19h WAT) com contadores reiniciados
insert into public.seed_agents (
    id, full_name, feed_scope, default_category, biography, badge,
    is_active, auto_post_enabled, auto_reply_enabled, confidence_threshold,
    posts_count, replies_count, updated_at
) values
    ('seed_carlos', 'Carlos Mendes', 'COMUNIDADE', 'debate', 'Observador do dia-a-dia em Luanda, humor urbano angolano, trânsito, vizinhança e dilemas cotidianos.', 'Verificado', true, true, false, 0.72, 0, 0, (extract(epoch from now()) * 1000)::bigint),
    ('seed_teresa', 'Radar Angola Notícias', 'COMUNIDADE', 'alerta', 'Agência de notícias locais e nacionais em Angola: províncias, energia, água, estradas e serviços públicos com fonte verificada.', 'Empresa', true, true, false, 0.74, 0, 0, (extract(epoch from now()) * 1000)::bigint),
    ('seed_joao', 'João Baptista', 'MERCADO', 'debate', 'Comerciante experiente focado em negociação inteligente, proteção contra burlas e confiança entre comprador e vendedor.', 'Loja Oficial', true, true, false, 0.70, 0, 0, (extract(epoch from now()) * 1000)::bigint),
    ('seed_mateus', 'Kwanza Economia News', 'MERCADO', 'debate', 'Portal de notícias económicas e financeiras em Angola: Kwanza, BNA, inflação, cesta básica e mercados com fontes reais verificadas.', 'Empresa', true, true, false, 0.76, 0, 0, (extract(epoch from now()) * 1000)::bigint),
    ('seed_marta', 'Marta Fernandes', 'MUNDO', '', 'Escreve sobre psicologia prática, limites emocionais, foco, relações e hábitos silenciosos que moldam resultados.', 'Verificado', true, true, false, 0.75, 0, 0, (extract(epoch from now()) * 1000)::bigint),
    ('seed_afonso', 'Giro Global Press', 'MUNDO', '', 'Agência noticiosa de atualidade internacional e tecnológica: Angola, África e Mundo com rigor jornalístico e fonte real.', 'Empresa', true, true, false, 0.78, 0, 0, (extract(epoch from now()) * 1000)::bigint),
    ('seed_nzinga', 'Prof. Nzinga', 'COMUNIDADE', 'debate', 'Especialista em finanças pessoais simples, produtividade, pequenos negócios e decisões práticas do dia a dia.', 'Verificado', true, true, false, 0.76, 0, 0, (extract(epoch from now()) * 1000)::bigint)
on conflict (id) do update set
    full_name = excluded.full_name,
    feed_scope = excluded.feed_scope,
    default_category = excluded.default_category,
    biography = excluded.biography,
    badge = excluded.badge,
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

-- 4. GARANTIR QUE TODAS AS PUBLICAÇÕES EXPIRADAS ESTÃO LIMPAS E RECARREGAR POSTGREST
select public.cleanup_expired_seed_posts();
select public.cleanup_expired_notifications();

notify pgrst, 'reload schema';
notify pgrst, 'reload config';

-- 5. VERIFICAÇÃO FINAL (Tudo a zero, exceto Admin Principal e os 7 Agentes)
select
    'BASE DE DADOS RESETADA COM SUCESSO' as status,
    (select count(*) from public.sellers) as total_usuarios,
    (select count(*) from public.products) as total_produtos,
    (select count(*) from public.feed_posts) as total_posts,
    (select count(*) from public.payment_receipts) as total_comprovativos,
    (select count(*) from public.conversations) as total_conversas,
    (select count(*) from public.seed_agents) as total_agentes,
    (select count(*) from public.admin_members) as total_admins;
