import type { Metadata } from "next";
import Link from "next/link";
import ProvinceSelect from "@/components/ProvinceSelect";
import UnifiedFeedGrid from "@/components/UnifiedFeedGrid";
import { UNIFIED_CATEGORY_OPTIONS, categoryFromSlug } from "@/lib/format";
import { fetchUnifiedFeed } from "@/lib/supabase";

export const dynamic = "force-dynamic";
export const revalidate = 0;

interface CategoryPageProps {
  params: {
    slug: string;
  };
  searchParams?: {
    categoria?: string;
    provincia?: string;
  };
}

export async function generateMetadata({
  params,
  searchParams,
}: CategoryPageProps): Promise<Metadata> {
  const resolvedCategory =
    searchParams?.categoria?.trim() || categoryFromSlug(params.slug) || "Tudo";
  return {
    title: `${resolvedCategory} — Feed Konexão`,
    description: `Explore anúncios e publicações da categoria ${resolvedCategory} em Angola na Konexão.`,
  };
}

export default async function CategoryPage({
  params,
  searchParams,
}: CategoryPageProps) {
  const categoryFromQuery = searchParams?.categoria?.trim();
  const resolvedCategory = categoryFromQuery || categoryFromSlug(params.slug);
  const activeProvince = searchParams?.provincia?.trim() || "Todas";

  const items = await fetchUnifiedFeed({
    category: resolvedCategory,
    province: activeProvince === "Todas" ? null : activeProvince,
    limit: 40,
  });

  const activeLabel = resolvedCategory || "Tudo";

  return (
    <div className="mx-auto max-w-7xl px-4 py-8 sm:px-6 sm:py-10">
      <div className="mb-6 flex flex-col justify-between gap-4 sm:flex-row sm:items-end">
        <div>
          <Link
            href="/"
            className="text-xs font-semibold text-slate-400 transition hover:text-white sm:text-sm"
          >
            ← Voltar ao feed unificado
          </Link>
          <h1 className="mt-2 text-2xl font-extrabold text-white sm:text-3xl">
            Categoria: {activeLabel}
            {activeProvince !== "Todas" ? ` · ${activeProvince}` : ""}
          </h1>
          <p className="mt-1 text-sm text-slate-400">
            {items.length}{" "}
            {items.length === 1 ? "publicação encontrada" : "publicações encontradas"}
          </p>
        </div>

        <ProvinceSelect
          activeProvince={activeProvince}
          activeCategory={activeLabel}
          basePath={`/categoria/${encodeURIComponent(params.slug)}`}
        />
      </div>

      <nav
        aria-label="Categorias"
        className="mb-6 flex items-center gap-2 overflow-x-auto pb-2"
      >
        {UNIFIED_CATEGORY_OPTIONS.map((cat) => {
          const isSelected = activeLabel.toLowerCase() === cat.label.toLowerCase();
          const href =
            activeProvince !== "Todas"
              ? `/categoria/${cat.slug}?provincia=${encodeURIComponent(activeProvince)}`
              : `/categoria/${cat.slug}`;
          return (
            <Link
              key={cat.slug}
              href={href}
              className={`shrink-0 rounded-full border px-4 py-2 text-xs font-semibold transition sm:text-sm ${
                isSelected
                  ? "border-konexao-primary bg-konexao-primary text-white"
                  : "border-white/10 bg-konexao-surface/70 text-slate-300 hover:border-white/25 hover:text-white"
              }`}
            >
              {cat.label}
            </Link>
          );
        })}
      </nav>

      <UnifiedFeedGrid
        items={items}
        emptyMessage={`Sem publicações na categoria "${activeLabel}" por agora.`}
      />
    </div>
  );
}
