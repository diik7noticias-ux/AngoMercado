-- ============================================================================
-- Migration: Registo automático de versões (app_versions) + min_version_code
-- Segura e idempotente para execução repetida no SQL Editor do Supabase.
-- ============================================================================

-- 1. Tabela de versões publicadas pelo GitHub Actions (leitura pública, escrita só service_role)
create table if not exists public.app_versions (
    version_code integer primary key,
    version_name text not null default '',
    download_url text not null default 'https://bit.ly/KonexaoOficial',
    created_at bigint not null default ((extract(epoch from now()) * 1000)::bigint)
);

alter table public.app_versions add column if not exists version_name text not null default '';
alter table public.app_versions add column if not exists download_url text not null default 'https://bit.ly/KonexaoOficial';
alter table public.app_versions add column if not exists created_at bigint not null default ((extract(epoch from now()) * 1000)::bigint);

alter table public.app_versions enable row level security;
drop policy if exists "public_rw_app_versions" on public.app_versions;
drop policy if exists "public_read_app_versions" on public.app_versions;
create policy "public_read_app_versions"
    on public.app_versions for select
    using (true);

revoke insert, update, delete on table public.app_versions from public, anon, authenticated;
grant select on table public.app_versions to anon, authenticated;

-- 2. Coluna min_version_code em app_settings (separada de app_versions para evitar conflitos)
alter table public.app_settings
    add column if not exists min_version_code integer not null default 0;

-- 3. Atualiza set_app_force_update para aceitar versão mínima opcional (0 = usa última de app_versions)
drop function if exists public.set_app_force_update(text, text, boolean, text);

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
        updated_at = excluded.updated_at;

    return jsonb_build_object(
        'ok', true,
        'force_update', v_force,
        'download_url', v_url,
        'min_version_code', v_min_version,
        'updated_at', v_now
    );
end;
$$;

revoke execute on function public.set_app_force_update(text, text, boolean, text, integer) from public, anon;
grant execute on function public.set_app_force_update(text, text, boolean, text, integer) to authenticated;

-- 4. Recarrega cache do PostgREST
notify pgrst, 'reload schema';
