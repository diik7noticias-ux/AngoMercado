-- ============================================================================
-- Migration: Atualização interna segura via GitHub Releases (APK + SHA-256)
-- + Interruptor Admin in_app_update_enabled (para alternar ao ir p/ Play Store)
-- Segura e idempotente para execução repetida no SQL Editor do Supabase.
-- ============================================================================

-- 1. Colunas de download direto do APK e integridade SHA-256 em app_versions
alter table public.app_versions
    add column if not exists apk_url text not null default '',
    add column if not exists apk_sha256 text not null default '';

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

-- 4. Recarrega cache do PostgREST
notify pgrst, 'reload schema';
