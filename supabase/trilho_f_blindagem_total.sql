-- ============================================================================
-- TRILHO F — BLINDAGEM TOTAL (DO CRÍTICO AO BAIXO)
-- Execute no SQL Editor do Supabase (idempotente — seguro reexecutar).
-- Fecha:
--   1. RLS aberta (`using (true)`) em sellers, messages, conversations,
--      payment_receipts, wallet_transactions, user_connections, app_notifications
--      e DELETE anónimo em products / feed_posts
--   2. Revoga setup_primary_admin de anon/authenticated
--   3. Obriga JWT real do Supabase Auth para TODAS as ações de Admin
--      (elimina pass-the-hash de admin)
--   4. Exige device_secret ou PIN em request_or_accept_connection_rpc,
--      verify-document-ai (VERIFY / CREATE_UPLOAD_URL), upload de comprovativos
--      e operações privadas de conta
--   5. Backfill automático de peer_id em conversas antigas por telefone
--   6. Fecha upload anónimo livre em verification-docs (exige Signed Upload URL)
--      e limita MIME/tamanho/prefixo em product-media e verification-docs
--   7. Garante que public_sellers e public_sellers_directory não expõem dados privados
-- ============================================================================

create extension if not exists pgcrypto;

-- ─── 1. REVOGAR FUNÇÕES PERIGOSAS E REMOVER FALLBACK PASS-THE-HASH ADMIN ────
do $$
begin
    if exists (
        select 1 from pg_proc p
        join pg_namespace n on n.oid = p.pronamespace
        where n.nspname = 'public' and p.proname = 'setup_primary_admin'
    ) then
        execute 'revoke execute on function public.setup_primary_admin(text, text) from public, anon, authenticated';
    end if;
end $$;

-- Admin: passa a exigir JWT real do Supabase Auth (e-mail verificado em auth.users)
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
    v_member public.admin_members%rowtype;
begin
    if coalesce(auth.role(), '') <> 'authenticated' or v_jwt_email = '' then
        return false;
    end if;

    select * into v_member
    from public.admin_members
    where lower(email) = v_jwt_email and is_active = true
    limit 1;

    if not found then
        return false;
    end if;

    return case upper(coalesce(p_required_perm, 'ANY'))
        when 'PAYMENTS' then v_member.can_review_payments or v_member.is_primary
        when 'BI' then v_member.can_review_bi or v_member.is_primary
        when 'MODERATE' then v_member.can_moderate_products or v_member.is_primary
        when 'PAYMENT_INFO' then v_member.can_manage_payment_info or v_member.is_primary
        when 'ADMINS' then v_member.can_manage_admins or v_member.is_primary
        else true
    end;
end;
$$;

-- Validação para Edge Functions (somente service_role pode chamar)
create or replace function public.verify_device_or_pin_for_edge(
    p_device_id text,
    p_pin_hash text default '',
    p_device_secret text default ''
)
returns jsonb
language plpgsql
security definer
set search_path = public
as $$
begin
    return public.internal_verify_device_or_pin(p_device_id, p_pin_hash, p_device_secret);
end;
$$;
revoke execute on function public.verify_device_or_pin_for_edge(text, text, text) from public, anon, authenticated;

-- ─── 2. BACKFILL DE peer_id EM CONVERSAS ANTIGAS POR TELEFONE ────────────────
update public.conversations c
set peer_id = s.device_id
from (
    select distinct on (right(regexp_replace(coalesce(contact, ''), '[^0-9]', '', 'g'), 9))
           device_id,
           right(regexp_replace(coalesce(contact, ''), '[^0-9]', '', 'g'), 9) as phone9
    from public.sellers
    where length(regexp_replace(coalesce(contact, ''), '[^0-9]', '', 'g')) >= 9
    order by right(regexp_replace(coalesce(contact, ''), '[^0-9]', '', 'g'), 9), updated_at desc
) s
where trim(coalesce(c.peer_id, '')) = ''
  and length(regexp_replace(coalesce(c.peer_phone, ''), '[^0-9]', '', 'g')) >= 9
  and right(regexp_replace(coalesce(c.peer_phone, ''), '[^0-9]', '', 'g'), 9) = s.phone9
  and s.device_id <> trim(coalesce(c.initiator_id, ''));

-- ─── 3. RPCs PRIVADAS DE CONTA, CARTEIRA, COMPROVATIVOS E CONEXÕES ──────────
-- Permite leitura segura do próprio perfil (device_secret OU pin_hash)
create or replace function public.get_my_seller_profile_v2(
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
    v_verify jsonb;
    v_seller public.sellers%rowtype;
begin
    v_verify := public.internal_verify_device_or_pin(p_device_id, p_pin_hash, p_device_secret);
    if not coalesce((v_verify->>'ok')::boolean, false) then
        return v_verify;
    end if;

    select * into v_seller from public.sellers where device_id = trim(p_device_id) limit 1;
    if not found then
        return jsonb_build_object('ok', false, 'error', 'Conta não encontrada.');
    end if;

    return jsonb_build_object('ok', true, 'seller', to_jsonb(v_seller) - 'pin_hash' - 'bi_number_hash');
end;
$$;
grant execute on function public.get_my_seller_profile_v2(text, text, text) to anon, authenticated;

-- Criação / atualização segura do próprio perfil (sem permitir sobrescrever terceiros)
create or replace function public.upsert_my_seller_profile(
    p_payload jsonb,
    p_pin_hash text default '',
    p_device_secret text default ''
)
returns jsonb
language plpgsql
security definer
set search_path = public
as $$
declare
    v_dev text := trim(coalesce(p_payload->>'device_id', ''));
    v_exists boolean := false;
    v_verify jsonb;
    v_pin text := lower(trim(coalesce(p_payload->>'pin_hash', p_pin_hash, '')));
    v_salt text;
    v_now bigint := (extract(epoch from now()) * 1000)::bigint;
begin
    if v_dev = '' or length(v_dev) > 120 or v_dev !~ '^[A-Za-z0-9_-]{4,120}$' then
        return jsonb_build_object('ok', false, 'error', 'Identificador de dispositivo inválido.');
    end if;

    if not public.internal_enforce_rate_limit('upsert_seller:' || v_dev, 20, 300) then
        return jsonb_build_object('ok', false, 'error', 'Muitas atualizações seguidas. Aguarde alguns minutos.');
    end if;

    select exists(select 1 from public.sellers where device_id = v_dev) into v_exists;

    if v_exists then
        v_verify := public.internal_verify_device_or_pin(v_dev, p_pin_hash, p_device_secret);
        if not coalesce((v_verify->>'ok')::boolean, false) then
            return v_verify;
        end if;
    else
        -- Novo registo: exige hash SHA-256 de PIN válido
        if length(v_pin) <> 64 then
            return jsonb_build_object('ok', false, 'error', 'Defina um PIN de segurança válido para criar a conta.');
        end if;
    end if;

    perform set_config('app.trusted_rpc', 'true', true);

    if not v_exists then
        insert into public.sellers(
            device_id, account_number, seller_tier, account_type, access_code,
            pin_hash, marital_status, company_nif, name, bio, contact,
            origin_province, origin_municipality, target_province, target_municipality,
            avatar_path, plan_type, plan_started_at, plan_expires_at,
            wallet_balance_kz, verification_bonus_granted, bi_status,
            bi_rejection_reason, updated_at
        ) values (
            v_dev,
            left(coalesce(p_payload->>'account_number', ''), 32),
            case when upper(coalesce(p_payload->>'seller_tier', 'BASIC')) in ('STORE') then 'STORE' else 'BASIC' end,
            case when upper(coalesce(p_payload->>'account_type', 'PERSON')) in ('STORE') then 'STORE' else 'PERSON' end,
            left(upper(coalesce(p_payload->>'access_code', '')), 24),
            '',
            left(coalesce(p_payload->>'marital_status', ''), 32),
            left(regexp_replace(coalesce(p_payload->>'company_nif', ''), '[^0-9]', '', 'g'), 20),
            left(coalesce(p_payload->>'name', ''), 80),
            left(coalesce(p_payload->>'bio', ''), 400),
            left(coalesce(p_payload->>'contact', ''), 32),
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
        insert into public.seller_secrets(device_id, pin_salt, pin_hash, failed_attempts, locked_until, updated_at)
        values (
            v_dev, v_salt,
            encode(sha256(convert_to(v_salt || ':' || v_pin, 'UTF8')), 'hex'),
            0, 0, v_now
        )
        on conflict (device_id) do nothing;
    else
        update public.sellers
        set name = coalesce(nullif(left(coalesce(p_payload->>'name', ''), 80), ''), name),
            bio = left(coalesce(p_payload->>'bio', bio), 400),
            marital_status = left(coalesce(p_payload->>'marital_status', marital_status), 32),
            company_nif = case
                when bi_status = 'VERIFIED' then company_nif
                else left(regexp_replace(coalesce(p_payload->>'company_nif', company_nif), '[^0-9]', '', 'g'), 20)
            end,
            contact = coalesce(nullif(left(coalesce(p_payload->>'contact', ''), 32), ''), contact),
            origin_province = coalesce(nullif(left(coalesce(p_payload->>'origin_province', ''), 48), ''), origin_province),
            origin_municipality = coalesce(nullif(left(coalesce(p_payload->>'origin_municipality', ''), 48), ''), origin_municipality),
            target_province = coalesce(nullif(left(coalesce(p_payload->>'target_province', ''), 48), ''), target_province),
            target_municipality = coalesce(nullif(left(coalesce(p_payload->>'target_municipality', ''), 48), ''), target_municipality),
            avatar_path = coalesce(nullif(left(coalesce(p_payload->>'avatar_path', ''), 200), ''), avatar_path),
            bi_number = case
                when bi_status = 'VERIFIED' then bi_number
                else coalesce(nullif(left(upper(coalesce(p_payload->>'bi_number', '')), 32), ''), bi_number)
            end,
            bi_photo_path = case
                when coalesce(p_payload->>'bi_photo_path', '') like v_dev || '/%' and coalesce(p_payload->>'bi_photo_path', '') not like '%..%'
                then p_payload->>'bi_photo_path' else bi_photo_path
            end,
            bi_back_photo_path = case
                when coalesce(p_payload->>'bi_back_photo_path', '') like v_dev || '/%' and coalesce(p_payload->>'bi_back_photo_path', '') not like '%..%'
                then p_payload->>'bi_back_photo_path' else bi_back_photo_path
            end,
            selfie_photo_path = case
                when coalesce(p_payload->>'selfie_photo_path', '') like v_dev || '/%' and coalesce(p_payload->>'selfie_photo_path', '') not like '%..%'
                then p_payload->>'selfie_photo_path' else selfie_photo_path
            end,
            updated_at = v_now
        where device_id = v_dev;
    end if;

    return jsonb_build_object('ok', true);
end;
$$;
grant execute on function public.upsert_my_seller_profile(jsonb, text, text) to anon, authenticated;

-- Verifica se um comprovativo já existe sem abrir SELECT em payment_receipts
create or replace function public.check_receipt_sha256_exists(p_file_sha256 text)
returns jsonb
language plpgsql
security definer
set search_path = public
as $$
declare
    v_hash text := lower(trim(coalesce(p_file_sha256, '')));
begin
    if length(v_hash) < 32 then
        return jsonb_build_object('ok', true, 'exists', false);
    end if;
    return jsonb_build_object(
        'ok', true,
        'exists', exists(select 1 from public.payment_receipts where lower(file_sha256) = v_hash)
    );
end;
$$;
grant execute on function public.check_receipt_sha256_exists(text) to anon, authenticated;

-- Envio seguro de comprovativo de pagamento (exige device_secret ou pin_hash)
create or replace function public.submit_payment_receipt_v2(
    p_device_id text,
    p_pin_hash text default '',
    p_device_secret text default '',
    p_receipt jsonb default '{}'::jsonb
)
returns jsonb
language plpgsql
security definer
set search_path = public
as $$
declare
    v_dev text := trim(coalesce(p_device_id, ''));
    v_verify jsonb;
    v_id text := trim(coalesce(p_receipt->>'id', ''));
    v_sha text := lower(trim(coalesce(p_receipt->>'file_sha256', '')));
    v_fp text := trim(coalesce(p_receipt->>'tx_fingerprint', ''));
    v_img text := trim(coalesce(p_receipt->>'receipt_image_path', ''));
    v_now bigint := (extract(epoch from now()) * 1000)::bigint;
begin
    v_verify := public.internal_verify_device_or_pin(v_dev, p_pin_hash, p_device_secret);
    if not coalesce((v_verify->>'ok')::boolean, false) then
        return v_verify;
    end if;

    if not public.internal_enforce_rate_limit('submit_receipt:' || v_dev, 8, 3600) then
        return jsonb_build_object('ok', false, 'error', 'Muitos comprovativos enviados em pouco tempo. Aguarde antes de tentar novamente.');
    end if;

    if v_id = '' or length(v_id) > 80 then
        return jsonb_build_object('ok', false, 'error', 'Identificador de comprovativo inválido.');
    end if;

    if v_sha <> '' and exists(select 1 from public.payment_receipts where lower(file_sha256) = v_sha) then
        return jsonb_build_object('ok', false, 'duplicate', true, 'error', 'Este comprovativo já foi utilizado anteriormente noutra conta!');
    end if;

    if v_img <> '' and (v_img not like 'receipts/%' and v_img not like v_dev || '/%' or v_img like '%..%') then
        return jsonb_build_object('ok', false, 'error', 'Caminho do comprovativo inválido.');
    end if;

    insert into public.payment_receipts(
        id, seller_name, seller_phone, payer_name, device_id, plan_type,
        amount_kz, transaction_ref, receipt_image_path, tx_date_time,
        bank_channel, ai_risk_level, ai_dossier_summary, destination_matches,
        file_sha256, tx_fingerprint, status, rejection_reason, created_at
    ) values (
        v_id,
        left(coalesce(p_receipt->>'seller_name', ''), 80),
        left(coalesce(p_receipt->>'seller_phone', ''), 32),
        left(coalesce(p_receipt->>'payer_name', ''), 80),
        v_dev,
        case upper(coalesce(p_receipt->>'plan_type', 'WALLET_TOPUP'))
            when 'DAILY' then 'DAILY'
            when 'WEEKLY' then 'WEEKLY'
            when 'MONTHLY' then 'MONTHLY'
            else 'WALLET_TOPUP'
        end,
        greatest(0, coalesce((p_receipt->>'amount_kz')::bigint, 0)),
        left(coalesce(p_receipt->>'transaction_ref', ''), 80),
        v_img,
        left(coalesce(p_receipt->>'tx_date_time', ''), 48),
        left(coalesce(p_receipt->>'bank_channel', ''), 48),
        case upper(coalesce(p_receipt->>'ai_risk_level', 'PENDING'))
            when 'LOW' then 'LOW'
            when 'MEDIUM' then 'MEDIUM'
            when 'HIGH' then 'HIGH'
            else 'PENDING'
        end,
        left(coalesce(p_receipt->>'ai_dossier_summary', ''), 600),
        coalesce((p_receipt->>'destination_matches')::boolean, false),
        v_sha,
        left(v_fp, 120),
        'PENDING',
        '',
        v_now
    );

    return jsonb_build_object('ok', true, 'id', v_id);
exception when unique_violation then
    return jsonb_build_object('ok', false, 'duplicate', true, 'error', 'Este comprovativo já foi utilizado anteriormente noutra conta!');
end;
$$;
grant execute on function public.submit_payment_receipt_v2(text, text, text, jsonb) to anon, authenticated;

-- Comprovativos e carteira do próprio utilizador (aceita device_secret OU pin_hash)
create or replace function public.get_my_receipts_v2(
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
    v_verify jsonb;
    v_rows jsonb;
begin
    v_verify := public.internal_verify_device_or_pin(p_device_id, p_pin_hash, p_device_secret);
    if not coalesce((v_verify->>'ok')::boolean, false) then
        return v_verify;
    end if;

    select coalesce(jsonb_agg(r), '[]'::jsonb) into v_rows from (
        select * from public.payment_receipts
        where device_id = trim(p_device_id)
        order by created_at desc
        limit 60
    ) r;

    return jsonb_build_object('ok', true, 'receipts', v_rows);
end;
$$;
grant execute on function public.get_my_receipts_v2(text, text, text) to anon, authenticated;

create or replace function public.get_my_wallet_transactions_v2(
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
    v_verify jsonb;
    v_rows jsonb;
begin
    v_verify := public.internal_verify_device_or_pin(p_device_id, p_pin_hash, p_device_secret);
    if not coalesce((v_verify->>'ok')::boolean, false) then
        return v_verify;
    end if;

    select coalesce(jsonb_agg(t), '[]'::jsonb) into v_rows from (
        select * from public.wallet_transactions
        where device_id = trim(p_device_id)
        order by created_at desc
        limit 60
    ) t;

    return jsonb_build_object('ok', true, 'transactions', v_rows);
end;
$$;
grant execute on function public.get_my_wallet_transactions_v2(text, text, text) to anon, authenticated;

-- Conexões seguras (exige device_secret ou pin_hash do próprio utilizador!)
drop function if exists public.request_or_accept_connection_rpc(text, text, text, text, text, text, bigint);
create or replace function public.request_or_accept_connection_rpc(
    p_my_id text,
    p_peer_id text,
    p_my_name text default '',
    p_my_phone text default '',
    p_my_location text default 'Angola',
    p_my_badge text default '',
    p_created_at bigint default 0,
    p_pin_hash text default '',
    p_device_secret text default ''
)
returns jsonb
language plpgsql
security definer
set search_path = public
as $$
declare
    v_my_id text := trim(coalesce(p_my_id, ''));
    v_peer_id text := trim(coalesce(p_peer_id, ''));
    v_verify jsonb;
    v_now bigint := case when coalesce(p_created_at, 0) > 0 then p_created_at else (extract(epoch from now()) * 1000)::bigint end;
    v_direct_id text;
    v_reverse_id text;
    v_rev public.user_connections%rowtype;
    v_dir public.user_connections%rowtype;
begin
    if v_my_id = '' or v_peer_id = '' or v_my_id = v_peer_id then
        return jsonb_build_object('ok', false, 'error', 'Identificadores de conexão inválidos.');
    end if;

    v_verify := public.internal_verify_device_or_pin(v_my_id, p_pin_hash, p_device_secret);
    if not coalesce((v_verify->>'ok')::boolean, false) then
        return v_verify;
    end if;

    if not public.internal_enforce_rate_limit('conn_req:' || v_my_id, 30, 3600) then
        return jsonb_build_object('ok', false, 'error', 'Muitos pedidos de conexão em pouco tempo. Aguarde.');
    end if;

    v_direct_id := 'creq__' || v_my_id || '__' || v_peer_id;
    v_reverse_id := 'creq__' || v_peer_id || '__' || v_my_id;

    select * into v_rev from public.user_connections where id = v_reverse_id for update;
    if found then
        if v_rev.status = 'BLOCKED' then
            return jsonb_build_object('ok', false, 'error', 'Não é possível conectar com este contacto.');
        end if;
        if v_rev.status <> 'ACCEPTED' then
            update public.user_connections set status = 'ACCEPTED' where id = v_reverse_id;
        end if;
        delete from public.user_connections where id = v_direct_id;
        insert into public.app_notifications(
            id, device_id, title, message, category, target_product_id, open_comments, is_read, created_at
        ) values (
            'conn_acc_' || v_reverse_id,
            v_peer_id,
            'Conexão aceite!',
            left(coalesce(nullif(trim(p_my_name), ''), 'Um utilizador'), 60) || ' aceitou o teu pedido de conexão. Já podes enviar mensagem!',
            'CONNECTION_ACCEPTED',
            'MENU:CONNECTIONS',
            false,
            false,
            v_now
        ) on conflict (id) do nothing;
        return jsonb_build_object('ok', true, 'action', 'ACCEPTED', 'id', v_reverse_id, 'status', 'ACCEPTED');
    end if;

    select * into v_dir from public.user_connections where id = v_direct_id for update;
    if found then
        return jsonb_build_object('ok', true, 'action', 'ALREADY_EXISTS', 'id', v_direct_id, 'status', v_dir.status);
    end if;

    insert into public.user_connections(id, peer_name, peer_phone, peer_location, peer_badge, status, created_at)
    values (
        v_direct_id,
        left(coalesce(nullif(trim(p_my_name), ''), 'Utilizador Konexão'), 80),
        left(coalesce(trim(p_my_phone), ''), 32),
        left(coalesce(nullif(trim(p_my_location), ''), 'Angola'), 80),
        left(coalesce(trim(p_my_badge), ''), 32),
        'PENDING_INCOMING',
        v_now
    )
    on conflict (id) do nothing;

    insert into public.app_notifications(
        id, device_id, title, message, category, target_product_id, open_comments, is_read, created_at
    ) values (
        'creq_notif_' || v_my_id || '_' || v_peer_id,
        v_peer_id,
        'Novo pedido de conexão',
        left(coalesce(nullif(trim(p_my_name), ''), 'Alguém'), 60) || ' quer conectar-se contigo. Aceite em Menu > Konexões > Pedidos.',
        'CONNECTION_REQUEST',
        'MENU:CONNECTIONS',
        false,
        false,
        v_now
    ) on conflict (id) do nothing;

    return jsonb_build_object('ok', true, 'action', 'CREATED', 'id', v_direct_id, 'status', 'PENDING_INCOMING');
end;
$$;
grant execute on function public.request_or_accept_connection_rpc(text, text, text, text, text, text, bigint, text, text) to anon, authenticated;

create or replace function public.get_my_connections_v2(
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
    v_verify jsonb;
    v_rows jsonb;
begin
    v_verify := public.internal_verify_device_or_pin(v_dev, p_pin_hash, p_device_secret);
    if not coalesce((v_verify->>'ok')::boolean, false) then
        return v_verify;
    end if;

    select coalesce(jsonb_agg(c), '[]'::jsonb) into v_rows from (
        select * from public.user_connections
        where id like 'creq__' || v_dev || '__%'
           or id like 'creq__%__' || v_dev
        order by created_at desc
        limit 100
    ) c;

    return jsonb_build_object('ok', true, 'connections', v_rows);
end;
$$;
grant execute on function public.get_my_connections_v2(text, text, text) to anon, authenticated;

create or replace function public.update_my_connection_rpc(
    p_device_id text,
    p_pin_hash text default '',
    p_device_secret text default '',
    p_connection_id text default '',
    p_status text default 'ACCEPTED',
    p_peer_name text default '',
    p_peer_phone text default '',
    p_peer_location text default 'Angola',
    p_peer_badge text default ''
)
returns jsonb
language plpgsql
security definer
set search_path = public
as $$
declare
    v_dev text := trim(coalesce(p_device_id, ''));
    v_cid text := trim(coalesce(p_connection_id, ''));
    v_status text := upper(trim(coalesce(p_status, 'ACCEPTED')));
    v_verify jsonb;
begin
    v_verify := public.internal_verify_device_or_pin(v_dev, p_pin_hash, p_device_secret);
    if not coalesce((v_verify->>'ok')::boolean, false) then
        return v_verify;
    end if;

    if v_cid not like 'creq__' || v_dev || '__%' and v_cid not like 'creq__%__' || v_dev then
        return jsonb_build_object('ok', false, 'error', 'Sem permissão para alterar esta conexão.');
    end if;

    if v_status not in ('PENDING_INCOMING', 'PENDING_OUTGOING', 'ACCEPTED', 'BLOCKED') then
        return jsonb_build_object('ok', false, 'error', 'Estado de conexão inválido.');
    end if;

    insert into public.user_connections(id, peer_name, peer_phone, peer_location, peer_badge, status, created_at)
    values (
        v_cid,
        left(coalesce(nullif(trim(p_peer_name), ''), 'Utilizador Konexão'), 80),
        left(coalesce(trim(p_peer_phone), ''), 32),
        left(coalesce(nullif(trim(p_peer_location), ''), 'Angola'), 80),
        left(coalesce(trim(p_peer_badge), ''), 32),
        v_status,
        (extract(epoch from now()) * 1000)::bigint
    )
    on conflict (id) do update set status = excluded.status;

    if v_status = 'ACCEPTED' and v_cid like 'creq__%__' || v_dev then
        insert into public.app_notifications(
            id, device_id, title, message, category, target_product_id, open_comments, is_read, created_at
        )
        select
            'conn_acc_' || v_cid,
            split_part(v_cid, '__', 2),
            'Conexão aceite!',
            coalesce(nullif(s.name, ''), 'Um utilizador') || ' aceitou o teu pedido de conexão. Já podes enviar mensagem!',
            'CONNECTION_ACCEPTED',
            'MENU:CONNECTIONS',
            false,
            false,
            (extract(epoch from now()) * 1000)::bigint
        from public.sellers s
        where s.device_id = v_dev
          and split_part(v_cid, '__', 2) <> ''
        on conflict (id) do nothing;
    end if;

    return jsonb_build_object('ok', true);
end;
$$;
grant execute on function public.update_my_connection_rpc(text, text, text, text, text, text, text, text, text) to anon, authenticated;

create or replace function public.delete_my_connection_rpc(
    p_device_id text,
    p_pin_hash text default '',
    p_device_secret text default '',
    p_connection_id text default ''
)
returns jsonb
language plpgsql
security definer
set search_path = public
as $$
declare
    v_dev text := trim(coalesce(p_device_id, ''));
    v_cid text := trim(coalesce(p_connection_id, ''));
    v_verify jsonb;
begin
    v_verify := public.internal_verify_device_or_pin(v_dev, p_pin_hash, p_device_secret);
    if not coalesce((v_verify->>'ok')::boolean, false) then
        return v_verify;
    end if;

    if v_cid not like 'creq__' || v_dev || '__%' and v_cid not like 'creq__%__' || v_dev then
        return jsonb_build_object('ok', false, 'error', 'Sem permissão para remover esta conexão.');
    end if;

    delete from public.user_connections where id = v_cid;
    return jsonb_build_object('ok', true);
end;
$$;
grant execute on function public.delete_my_connection_rpc(text, text, text, text) to anon, authenticated;

-- Notificações seguras (elimina injeção de "Recebeu 50.000 DT!" por terceiros)
create or replace function public.get_my_notifications_v2(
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
    v_verify jsonb;
    v_rows jsonb;
begin
    v_verify := public.internal_verify_device_or_pin(p_device_id, p_pin_hash, p_device_secret);
    if not coalesce((v_verify->>'ok')::boolean, false) then
        return v_verify;
    end if;

    select coalesce(jsonb_agg(n), '[]'::jsonb) into v_rows from (
        select * from public.app_notifications
        where device_id = trim(p_device_id) or device_id = 'ALL_SELLERS'
        order by created_at desc
        limit 80
    ) n;

    return jsonb_build_object('ok', true, 'notifications', v_rows);
end;
$$;
grant execute on function public.get_my_notifications_v2(text, text, text) to anon, authenticated;

create or replace function public.sync_my_connections_count_rpc(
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
    v_verify jsonb;
    v_count integer := 0;
begin
    v_verify := public.internal_verify_device_or_pin(v_dev, p_pin_hash, p_device_secret);
    if not coalesce((v_verify->>'ok')::boolean, false) then
        return v_verify;
    end if;

    select count(*)::integer into v_count
    from public.user_connections
    where status = 'ACCEPTED'
      and (id like 'creq__' || v_dev || '__%' or id like 'creq__%__' || v_dev);

    perform set_config('app.trusted_rpc', 'true', true);

    update public.sellers set connections_count = v_count where device_id = v_dev;
    update public.feed_posts set author_connections_count = v_count where author_id = v_dev;
    update public.products set author_connections_count = v_count where seller_device_id = v_dev;

    return jsonb_build_object('ok', true, 'connections_count', v_count);
end;
$$;
grant execute on function public.sync_my_connections_count_rpc(text, text, text) to anon, authenticated;

-- ─── 4. FECHAR RLS EM TODAS AS TABELAS SENSÍVEIS ────────────────────────────
-- sellers: ZERO leitura/escrita direta por anon/authenticated!
drop policy if exists "public_rw_sellers" on public.sellers;
alter table public.sellers enable row level security;
revoke all on table public.sellers from public, anon, authenticated;

-- conversations & messages: 100% via RPCs autenticadas
drop policy if exists "public_rw_conversations" on public.conversations;
alter table public.conversations enable row level security;
revoke all on table public.conversations from public, anon, authenticated;

drop policy if exists "public_rw_messages" on public.messages;
alter table public.messages enable row level security;
revoke all on table public.messages from public, anon, authenticated;

-- payment_receipts & wallet_transactions: ZERO acesso direto
drop policy if exists "public_rw_receipts" on public.payment_receipts;
alter table public.payment_receipts enable row level security;
revoke all on table public.payment_receipts from public, anon, authenticated;

drop policy if exists "public_rw_wallet_tx" on public.wallet_transactions;
alter table public.wallet_transactions enable row level security;
revoke all on table public.wallet_transactions from public, anon, authenticated;

-- user_connections & app_notifications: ZERO acesso direto
drop policy if exists "public_rw_user_connections" on public.user_connections;
alter table public.user_connections enable row level security;
revoke all on table public.user_connections from public, anon, authenticated;

drop policy if exists "public_rw_notifications" on public.app_notifications;
alter table public.app_notifications enable row level security;
revoke all on table public.app_notifications from public, anon, authenticated;

-- products & feed_posts: leitura pública, sem DELETE direto anónimo
drop policy if exists "public_rw_products" on public.products;
drop policy if exists "public_read_products" on public.products;
drop policy if exists "public_insert_products" on public.products;
create policy "public_read_products" on public.products for select using (true);
create policy "public_insert_products" on public.products for insert with check (true);
revoke delete, update on table public.products from public, anon, authenticated;

drop policy if exists "public_rw_feed_posts" on public.feed_posts;
drop policy if exists "public_read_feed_posts" on public.feed_posts;
drop policy if exists "public_insert_feed_posts" on public.feed_posts;
create policy "public_read_feed_posts" on public.feed_posts for select using (true);
create policy "public_insert_feed_posts" on public.feed_posts for insert with check (true);
revoke delete, update on table public.feed_posts from public, anon, authenticated;

-- comments / seed_agents / feedback_reports / device_analytics: sem DELETE/UPDATE livre
drop policy if exists "public_rw_comments" on public.product_comments;
drop policy if exists "public_read_comments" on public.product_comments;
drop policy if exists "public_insert_comments" on public.product_comments;
create policy "public_read_comments" on public.product_comments for select using (true);
create policy "public_insert_comments" on public.product_comments for insert with check (true);
revoke delete, update on table public.product_comments from public, anon, authenticated;

drop policy if exists "public_rw_feed_comments" on public.feed_comments;
drop policy if exists "public_read_feed_comments" on public.feed_comments;
drop policy if exists "public_insert_feed_comments" on public.feed_comments;
create policy "public_read_feed_comments" on public.feed_comments for select using (true);
create policy "public_insert_feed_comments" on public.feed_comments for insert with check (true);
revoke delete, update on table public.feed_comments from public, anon, authenticated;

drop policy if exists "public_rw_seed_agents" on public.seed_agents;
drop policy if exists "public_read_seed_agents" on public.seed_agents;
create policy "public_read_seed_agents" on public.seed_agents for select using (true);
revoke insert, update, delete on table public.seed_agents from public, anon, authenticated;

drop policy if exists "public_rw_feedback_reports" on public.feedback_reports;
drop policy if exists "public_insert_feedback_reports" on public.feedback_reports;
create policy "public_insert_feedback_reports" on public.feedback_reports for insert with check (true);
revoke select, update, delete on table public.feedback_reports from public, anon, authenticated;

-- View pública garantida sem segredos nem dados sensíveis
create or replace view public.public_sellers_directory as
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
    updated_at
from public.sellers;
grant select on public.public_sellers_directory to anon, authenticated;

do $$
begin
    if to_regclass('public.public_sellers') is not null then
        execute 'drop view if exists public.public_sellers';
    end if;
end $$;
create or replace view public.public_sellers as
select * from public.public_sellers_directory;
grant select on public.public_sellers to anon, authenticated;

-- RPC segura para apagar o próprio anúncio ou publicação
create or replace function public.delete_my_product_rpc(
    p_device_id text,
    p_product_id text,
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
    v_verify jsonb;
    v_owner text;
begin
    v_verify := public.internal_verify_device_or_pin(v_dev, p_pin_hash, p_device_secret);
    if not coalesce((v_verify->>'ok')::boolean, false) then
        return v_verify;
    end if;

    select seller_device_id into v_owner from public.products where id = trim(p_product_id) limit 1;
    if not found then
        return jsonb_build_object('ok', true);
    end if;

    if coalesce(v_owner, '') <> v_dev then
        return jsonb_build_object('ok', false, 'error', 'Só pode apagar os seus próprios anúncios.');
    end if;

    delete from public.products where id = trim(p_product_id);
    return jsonb_build_object('ok', true);
end;
$$;
grant execute on function public.delete_my_product_rpc(text, text, text, text) to anon, authenticated;

create or replace function public.delete_my_feed_post_rpc(
    p_device_id text,
    p_post_id text,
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
    v_verify jsonb;
    v_owner text;
begin
    v_verify := public.internal_verify_device_or_pin(v_dev, p_pin_hash, p_device_secret);
    if not coalesce((v_verify->>'ok')::boolean, false) then
        return v_verify;
    end if;

    select author_id into v_owner from public.feed_posts where id = trim(p_post_id) limit 1;
    if not found then
        return jsonb_build_object('ok', true);
    end if;

    if coalesce(v_owner, '') <> v_dev then
        return jsonb_build_object('ok', false, 'error', 'Só pode apagar as suas próprias publicações.');
    end if;

    delete from public.feed_posts where id = trim(p_post_id);
    return jsonb_build_object('ok', true);
end;
$$;
grant execute on function public.delete_my_feed_post_rpc(text, text, text, text) to anon, authenticated;

-- ─── 5. BLINDAR STORAGE (MIME, TAMANHO E UPLOAD ASSINADO) ───────────────────
-- verification-docs: privado, max 5 MB, apenas imagens, ZERO INSERT anónimo direto
update storage.buckets
set public = false,
    file_size_limit = 5242880,
    allowed_mime_types = array['image/jpeg', 'image/png', 'image/webp']
where id = 'verification-docs';

drop policy if exists "verification_docs_upload_only" on storage.objects;
drop policy if exists "storage_public_all" on storage.objects;

-- product-media: max 10 MB, apenas imagens/áudio seguros e prefixos permitidos
update storage.buckets
set file_size_limit = 10485760,
    allowed_mime_types = array['image/jpeg', 'image/png', 'image/webp', 'audio/mp4', 'audio/aac', 'audio/mpeg']
where id = 'product-media';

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
        and (
            name like 'products/%'
            or name like 'social/%'
            or name like 'avatars/%'
        )
        and lower(name) ~ '\.(jpg|jpeg|png|webp|m4a|aac|mp3)$'
    );

notify pgrst, 'reload schema';
notify pgrst, 'reload config';
