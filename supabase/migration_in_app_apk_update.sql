-- ============================================================================
-- Migration: Atualização interna segura via GitHub Releases (APK + SHA-256)
-- + Interruptor Admin in_app_update_enabled (para alternar ao ir p/ Play Store)
-- Segura e idempotente para execução repetida no SQL Editor do Supabase.
-- ============================================================================

-- 1. Colunas de download direto do APK e integridade SHA-256 em app_versions
alter table public.app_versions
    add column if not exists version_name text not null default '',
    add column if not exists apk_url text not null default '',
    add column if not exists apk_sha256 text not null default '';

create unique index if not exists app_versions_version_code_uidx
    on public.app_versions (version_code);

-- 2. Interruptor global em app_settings (true = download interno via GitHub; false = link externo / Play Store)
alter table public.app_settings
    add column if not exists in_app_update_enabled boolean not null default true;

-- 3. RPC protegida para o Administrador ativar/desativar o download interno
create or replace function public.set_in_app_update_enabled(
    p_admin_email text,
    p_admin_password_hash text,
    p_enabled boolean default true
)
returns jsonb
language plpgsql
security definer
set search_path = public
as $$
declare
    v_now bigint := (extract(epoch from now()) * 1000)::bigint;
    v_enabled boolean := coalesce(p_enabled, true);
begin
    if not public.verify_admin_permission(p_admin_email, p_admin_password_hash, 'ADMINS') then
        return jsonb_build_object('ok', false, 'error', 'Sessão ou permissão administrativa inválida.');
    end if;

    insert into public.app_settings (id, force_update, download_url, min_version_code, in_app_update_enabled, updated_at)
    values (1, false, 'https://bit.ly/KonexaoOficial', 0, v_enabled, v_now)
    on conflict (id) do update set
        in_app_update_enabled = excluded.in_app_update_enabled,
        updated_at = excluded.updated_at;

    return jsonb_build_object(
        'ok', true,
        'in_app_update_enabled', v_enabled,
        'updated_at', v_now
    );
end;
$$;

revoke execute on function public.set_in_app_update_enabled(text, text, boolean) from public, anon;
grant execute on function public.set_in_app_update_enabled(text, text, boolean) to authenticated;

-- 4. Garante que set_app_force_update devolve também in_app_update_enabled (não reseta o estado local)
create or replace function public.set_app_force_update(
    p_admin_email text,
    p_admin_password_hash text,
    p_force_update boolean default true,
    p_download_url text default 'https://bit.ly/KonexaoOficial',
    p_min_version_code integer default 0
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
    v_min_version integer := greatest(0, coalesce(p_min_version_code, 0));
    v_in_app boolean := true;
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

    if v_force then
        if v_min_version = 0 then
            select coalesce(max(version_code), 0)
            into v_min_version
            from public.app_versions;
        end if;
    else
        v_min_version := 0;
    end if;

    insert into public.app_settings (id, force_update, download_url, min_version_code, updated_at)
    values (1, v_force, v_url, v_min_version, v_now)
    on conflict (id) do update set
        force_update = excluded.force_update,
        download_url = excluded.download_url,
        min_version_code = excluded.min_version_code,
        updated_at = excluded.updated_at
    returning in_app_update_enabled into v_in_app;

    return jsonb_build_object(
        'ok', true,
        'force_update', v_force,
        'download_url', v_url,
        'min_version_code', v_min_version,
        'in_app_update_enabled', coalesce(v_in_app, true),
        'updated_at', v_now
    );
end;
$$;

revoke execute on function public.set_app_force_update(text, text, boolean, text, integer) from public, anon;
grant execute on function public.set_app_force_update(text, text, boolean, text, integer) to authenticated;

-- 5. Garante que app_settings e app_versions estejam na publicação supabase_realtime (idempotente)
do $$
begin
    if not exists (
        select 1 from pg_publication_tables
        where pubname = 'supabase_realtime'
          and schemaname = 'public'
          and tablename = 'app_settings'
    ) then
        alter publication supabase_realtime add table public.app_settings;
    end if;

    if not exists (
        select 1 from pg_publication_tables
        where pubname = 'supabase_realtime'
          and schemaname = 'public'
          and tablename = 'app_versions'
    ) then
        alter publication supabase_realtime add table public.app_versions;
    end if;
end $$;

-- 6. Recarrega cache do PostgREST
notify pgrst, 'reload schema';
