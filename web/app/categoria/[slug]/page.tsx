import type { Metadata } from "next";
import Link from "next/link";
import { ArrowLeft, FilterX } from "lucide-react";
import FeedSidebar from "@/components/FeedSidebar";
import ProvinceSelect from "@/components/ProvinceSelect";
import UnifiedFeedList from "@/components/UnifiedFeedList";
import {
  UNIFIED_CATEGORY_OPTIONS,
  categoryFromSlug,
  slugFromCategory,
} from "@/lib/format";
import { fetchUnifiedFeed } from "@/lib/supabase";

export const dynamic = "force-dynamic";
export const revalidate = 0;

const PAGE_SIZE = 30;
const MAX_LIMIT = 150;

interface CategoryPageProps {
  params: {
    slug: string;
  };
  searchParams?: {
    provincia?: string;
    limit?: string;
  };
}

export async function generateMetadata({
  params,
}: CategoryPageProps): Promise<Metadata> {
  const resolvedCategory = categoryFromSlug(params.slug) || "Tudo";
  return {
    title: `${resolvedCategory} — Feed Konexão`,
    description: `Explore anúncios e publicações da categoria ${resolvedCategory} em Angola na Konexão.`,
  };
}

export default async function CategoryPage({
  params,
  searchParams,
}: CategoryPageProps) {
  const resolvedCategory = categoryFromSlug(params.slug);
  const activeLabel = resolvedCategory || "Tudo";
  const activeSlug = resolvedCategory ? slugFromCategory(resolvedCategory) : "tudo";
  const activeProvince = searchParams?.provincia?.trim() || "Todas";
  const hasActiveFilter = activeSlug !== "tudo" || activeProvince !== "Todas";
  const parsedLimit = Number.parseInt(searchParams?.limit || "", 10);
  const currentLimit = Number.isFinite(parsedLimit)
    ? Math.max(PAGE_SIZE, Math.min(parsedLimit, MAX_LIMIT))
    : PAGE_SIZE;

  const rawItems = await fetchUnifiedFeed({
    category: resolvedCategory,
    province: activeProvince === "Todas" ? null : activeProvince,
    limit: currentLimit + 1,
  });

  const hasMore = rawItems.length > currentLimit && currentLimit < MAX_LIMIT;
  const items = rawItems.slice(0, currentLimit);

  const buildCategoryHref = (slug: string) => {
    const base = slug === "tudo" ? "/" : `/categoria/${slug}`;
    return activeProvince !== "Todas"
      ? `${base}?provincia=${encodeURIComponent(activeProvince)}`
      : base;
  };

  const buildLoadMoreHref = () => {
    const qs = new URLSearchParams();
    if (activeProvince !== "Todas") qs.set("provincia", activeProvince);
    qs.set("limit", String(Math.min(currentLimit + PAGE_SIZE, MAX_LIMIT)));
    return `/categoria/${encodeURIComponent(params.slug)}?${qs.toString()}`;
  };

  return (
    <div className="mx-auto max-w-6xl px-0 py-4 pb-12 sm:px-6 sm:py-6">
      <div className="flex items-start gap-6 lg:gap-8">
        <FeedSidebar
          activeCategorySlug={activeSlug}
          activeProvince={activeProvince}
        />

        <section className="mx-auto w-full min-w-0 max-w-[700px] flex-1">
          <div className="mb-3 flex flex-col justify-between gap-2.5 px-3 sm:flex-row sm:items-end sm:px-0">
            <div className="min-w-0">
              <Link
                href={
                  activeProvince !== "Todas"
                    ? `/?provincia=${encodeURIComponent(activeProvince)}`
                    : "/"
                }
                className="inline-flex items-center gap-1 text-xs font-semibold text-slate-400 transition hover:text-white"
              >
                <ArrowLeft className="h-3.5 w-3.5" aria-hidden="true" />
                <span>Voltar ao feed</span>
              </Link>
              <h1 className="mt-1.5 truncate text-lg font-extrabold text-white sm:text-xl">
                {activeLabel}
                {activeProvince !== "Todas" ? ` · ${activeProvince}` : ""}
              </h1>
              <p className="text-xs text-slate-400">
                {items.length}{" "}
                {items.length === 1 ? "publicação encontrada" : "publicações encontradas"}
              </p>
            </div>

            <div className="lg:hidden">
              <ProvinceSelect
                activeProvince={activeProvince}
                basePath={`/categoria/${encodeURIComponent(params.slug)}`}
              />
            </div>
          </div>

          <nav
            aria-label="Categorias"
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
              const isSelected = activeSlug === cat.slug;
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

          <UnifiedFeedList
            items={items}
            emptyMessage={`Sem publicações na categoria "${activeLabel}" por agora.`}
          />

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
