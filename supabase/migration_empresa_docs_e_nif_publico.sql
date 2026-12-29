-- Migration: Documentos de Empresa (extração IA estruturada) + NIF público seguro
-- Execute no SQL Editor do projeto Supabase principal da Konexão.

alter table public.sellers
    add column if not exists extracted_documents_json jsonb not null default '[]'::jsonb;

drop function if exists public.finalize_ai_document_verification(
    text, text, text, text, text, text, text, double precision, text, text, text, text, text, bigint
);

create or replace function public.finalize_ai_document_verification(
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
    p_document_expires_at bigint default 0,
    p_extracted_documents_json jsonb default '[]'::jsonb
)
returns jsonb
language plpgsql
security definer
set search_path = public
as $$
declare
    v_seller public.sellers%rowtype;
    v_now bigint := (extract(epoch from now()) * 1000)::bigint;
    v_tier text := upper(trim(coalesce(p_target_tier, 'VERIFIED')));
    v_rec text := upper(trim(coalesce(p_ai_recommendation, 'MANUAL_REVIEW')));
    v_conf double precision := least(1.0, greatest(0.0, coalesce(p_ai_confidence, 0)));
    v_notif_id text := 'notif_doc_' || substr(md5(random()::text || (v_now + 1)::text), 1, 10);
    v_expiry bigint := case when coalesce(p_document_expires_at, 0) > 0 then p_document_expires_at else (v_now + 5::bigint * 365 * 86400000) end;
    v_docs jsonb := case when jsonb_typeof(coalesce(p_extracted_documents_json, '[]'::jsonb)) = 'array' then coalesce(p_extracted_documents_json, '[]'::jsonb) else '[]'::jsonb end;
begin
    if v_tier not in ('VERIFIED', 'STORE', 'COMPANY') then
        v_tier := 'VERIFIED';
    end if;
    if v_rec not in ('APPROVE', 'REJECT', 'MANUAL_REVIEW') then
        v_rec := 'MANUAL_REVIEW';
    end if;

    perform set_config('app.trusted_rpc', 'true', true);

    select * into v_seller from public.sellers where device_id = p_device_id for update;
    if not found then
        return jsonb_build_object('ok', false, 'error', 'Conta não encontrada.');
    end if;

    update public.sellers
    set target_verification_tier = v_tier,
        bi_number = coalesce(nullif(trim(p_bi_number), ''), bi_number),
        company_nif = coalesce(nullif(regexp_replace(coalesce(p_company_nif, ''), '\D', '', 'g'), ''), company_nif),
        bi_status = 'PENDING',
        bi_rejection_reason = '',
        ai_verification_summary = public.sanitize_clean_text(p_ai_summary, 700),
        ai_recommendation = v_rec,
        ai_confidence = v_conf,
        ai_reason = public.sanitize_clean_text(p_ai_reason, 350),
        bi_photo_path = coalesce(nullif(trim(p_bi_photo_path), ''), bi_photo_path),
        bi_back_photo_path = coalesce(nullif(trim(p_bi_back_photo_path), ''), bi_back_photo_path),
        selfie_photo_path = coalesce(nullif(trim(p_selfie_photo_path), ''), selfie_photo_path),
        document_paths_json = coalesce(nullif(trim(p_document_paths_json), ''), document_paths_json),
        extracted_documents_json = v_docs,
        document_expires_at = v_expiry,
        updated_at = v_now
    where device_id = v_seller.device_id;

    insert into public.app_notifications(id, device_id, title, message, category, is_read, created_at)
    values (
        v_notif_id,
        v_seller.device_id,
        'Documentos em Análise',
        'Os seus documentos foram recebidos e avaliados pela verificação inicial. Um administrador irá confirmar em breve.',
        'BI',
        false,
        v_now
    );

    return jsonb_build_object(
        'ok', true,
        'status', 'PENDING',
        'target_verification_tier', v_tier,
        'ai_recommendation', v_rec,
        'ai_confidence', v_conf,
        'document_expires_at', v_expiry
    );
end;
$$;

revoke execute on function public.finalize_ai_document_verification(
    text, text, text, text, text, text, text, double precision, text, text, text, text, text, bigint, jsonb
) from public, anon, authenticated;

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
                'extracted_documents_json', coalesce(s.extracted_documents_json, '[]'::jsonb),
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

-- Expor NIF publicamente APENAS para Empresas e Lojas Verificadas (quando preenchido).
-- Remove a view dependente public_sellers (se for view) e public_sellers_directory antes de recriar,
-- evitando o erro 42P16 caso a view antiga ainda tenha a coluna "contact".
do $$
begin
    if exists (
        select 1 from information_schema.views
        where table_schema = 'public' and table_name = 'public_sellers'
    ) then
        execute 'drop view public.public_sellers';
    end if;
end $$;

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

do $$
begin
    if to_regclass('public.public_sellers') is null then
        execute 'create view public.public_sellers as select * from public.public_sellers_directory';
        execute 'grant select on public.public_sellers to anon, authenticated';
    end if;
end $$;

notify pgrst, 'reload schema';
