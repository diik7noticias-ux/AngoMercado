import Link from "next/link";
import { FilterX, Search, X } from "lucide-react";
import FeedSidebar from "@/components/FeedSidebar";
import ProvinceSelect from "@/components/ProvinceSelect";
import UnifiedFeedList from "@/components/UnifiedFeedList";
import { UNIFIED_CATEGORY_OPTIONS } from "@/lib/format";
import { fetchUnifiedFeed, searchUnifiedFeed } from "@/lib/supabase";

export const dynamic = "force-dynamic";
export const revalidate = 0;

const PAGE_SIZE = 30;
const MAX_LIMIT = 150;

interface HomePageProps {
  searchParams?: {
    provincia?: string;
    q?: string;
    limit?: string;
  };
}

export default async function HomePage({ searchParams }: HomePageProps) {
  const activeProvince = searchParams?.provincia?.trim() || "Todas";
  const searchQuery = searchParams?.q?.trim() || "";
  const hasActiveFilter = activeProvince !== "Todas" || Boolean(searchQuery);
  const parsedLimit = Number.parseInt(searchParams?.limit || "", 10);
  const currentLimit = Number.isFinite(parsedLimit)
    ? Math.max(PAGE_SIZE, Math.min(parsedLimit, MAX_LIMIT))
    : PAGE_SIZE;

  const rawItems = searchQuery
    ? await searchUnifiedFeed(searchQuery, {
        province: activeProvince === "Todas" ? null : activeProvince,
        limit: currentLimit + 1,
      })
    : await fetchUnifiedFeed({
        province: activeProvince === "Todas" ? null : activeProvince,
        limit: currentLimit + 1,
      });

  const hasMore = rawItems.length > currentLimit && currentLimit < MAX_LIMIT;
  const items = rawItems.slice(0, currentLimit);

  const buildCategoryHref = (slug: string) => {
    const base = slug === "tudo" ? "/" : `/categoria/${slug}`;
    const params = new URLSearchParams();
    if (activeProvince !== "Todas") {
      params.set("provincia", activeProvince);
    }
    const qs = params.toString();
    return qs ? `${base}?${qs}` : base;
  };

  const buildLoadMoreHref = () => {
    const params = new URLSearchParams();
    if (searchQuery) params.set("q", searchQuery);
    if (activeProvince !== "Todas") params.set("provincia", activeProvince);
    params.set("limit", String(Math.min(currentLimit + PAGE_SIZE, MAX_LIMIT)));
    return `/?${params.toString()}`;
  };

  const clearSearchHref =
    activeProvince !== "Todas"
      ? `/?provincia=${encodeURIComponent(activeProvince)}`
      : "/";

  return (
    <div className="mx-auto max-w-6xl px-0 py-4 pb-12 sm:px-6 sm:py-6">
      <div className="flex items-start gap-6 lg:gap-8">
        {/* Sidebar esquerda (sticky no desktop) */}
        <FeedSidebar
          activeCategorySlug="tudo"
          activeProvince={activeProvince}
          searchQuery={searchQuery}
        />

        {/* Coluna central: feed único */}
        <section id="feed" className="mx-auto w-full min-w-0 max-w-[700px] flex-1">
          {/* Cabeçalho compacto do feed */}
          <div className="mb-3 flex flex-col justify-between gap-2.5 px-3 sm:flex-row sm:items-center sm:px-0">
            <div className="min-w-0">
              <h1 className="truncate text-lg font-extrabold text-white sm:text-xl">
                {searchQuery
                  ? `Resultados para "${searchQuery}"`
                  : activeProvince !== "Todas"
                    ? `Feed · ${activeProvince}`
                    : "Feed Konexão"}
              </h1>
              <p className="text-xs text-slate-400">
                {items.length}{" "}
                {items.length === 1 ? "publicação" : "publicações"}
                {hasMore ? " (a mostrar primeiras " + currentLimit + ")" : ""}
              </p>
            </div>

            <div className="flex items-center gap-2 lg:hidden">
              <ProvinceSelect
                activeProvince={activeProvince}
                basePath="/"
                searchQuery={searchQuery}
              />
            </div>
          </div>

          {/* Chip de pesquisa ativa */}
          {searchQuery && (
            <div className="mb-3 flex items-center gap-2 px-3 sm:px-0">
              <span className="inline-flex items-center gap-1.5 rounded-full border border-konexao-primary/40 bg-konexao-primary/15 px-3 py-1 text-xs font-semibold text-indigo-200">
                <Search className="h-3.5 w-3.5" aria-hidden="true" />
                <span>{searchQuery}</span>
                <Link
                  href={clearSearchHref}
                  aria-label="Limpar pesquisa"
                  className="ml-0.5 rounded-full p-0.5 hover:bg-white/15"
                >
                  <X className="h-3 w-3" />
                </Link>
              </span>
            </div>
          )}

          {/* Faixa horizontal de categorias (mobile/tablet) */}
          <nav
            aria-label="Filtrar feed por categoria"
            className="no-scrollbar mb-4 flex items-center gap-2 overflow-x-auto px-3 pb-1 lg:hidden"
          >
            {hasActiveFilter && (
              <Link
                href="/"
                className="inline-flex shrink-0 items-center gap-1 rounded-full border border-rose-500/40 bg-rose-500/15 px-3.5 py-1.5 text-xs font-bold text-rose-300 transition hover:bg-rose-500/25"
              >
                <FilterX className="h-3.5 w-3.5" aria-hidden="true" />
                <span>Limpar filtro</span>
              </Link>
            )}
            {UNIFIED_CATEGORY_OPTIONS.map((cat) => {
              const isSelected = cat.slug === "tudo";
              return (
                <Link
                  key={cat.slug}
                  href={buildCategoryHref(cat.slug)}
                  className={`shrink-0 rounded-full border px-3.5 py-1.5 text-xs font-semibold transition ${
                    isSelected
                      ? "border-konexao-primary bg-konexao-primary text-white shadow-sm shadow-konexao-primary/30"
                      : "border-white/10 bg-konexao-surface text-slate-300 hover:border-white/25 hover:text-white"
                  }`}
                >
                  {cat.label}
                </Link>
              );
            })}
          </nav>

          {/* Lista em coluna única */}
          <UnifiedFeedList
            items={items}
            emptyMessage={
              searchQuery
                ? `Nenhuma publicação encontrada para "${searchQuery}".`
                : activeProvince !== "Todas"
                  ? `Nenhuma publicação encontrada em ${activeProvince}.`
                  : "Ainda não há publicações carregadas no feed."
            }
          />

          {/* Paginação: Carregar mais */}
          {hasMore && (
            <div className="mt-6 flex justify-center px-3 sm:px-0">
              <Link
                href={buildLoadMoreHref()}
                scroll={false}
                className="inline-flex min-h-[44px] items-center justify-center rounded-xl border border-white/15 bg-konexao-surface px-6 py-2.5 text-sm font-semibold text-white transition hover:border-konexao-primary hover:bg-konexao-primary/15"
              >
                Carregar mais
              </Link>
            </div>
          )}
        </section>
      </div>
    </div>
  );
}
