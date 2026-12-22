-- Tabela de cache de traduções (acesso exclusivo via Edge Function translate-post / service_role)
create table if not exists public.translation_cache (
    cache_key text primary key,
    target_lang text not null,
    translated_title text not null default '',
    translated_text text not null default '',
    provider text not null default 'mymemory',
    hits integer not null default 1,
    created_at bigint not null default (extract(epoch from now()) * 1000)::bigint,
    updated_at bigint not null default (extract(epoch from now()) * 1000)::bigint
);

create index if not exists idx_translation_cache_updated_at
    on public.translation_cache (updated_at desc);

alter table public.translation_cache enable row level security;
revoke all on table public.translation_cache from public, anon, authenticated;

notify pgrst, 'reload schema';
