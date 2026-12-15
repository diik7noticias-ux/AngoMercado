import type { Metadata } from "next";
import Link from "next/link";
import ProductGrid from "@/components/ProductGrid";
import { CATEGORY_OPTIONS, categoryFromSlug } from "@/lib/format";
import { fetchLatestProducts } from "@/lib/supabase";

export const dynamic = "force-dynamic";
export const revalidate = 0;

interface CategoryPageProps {
  params: {
    slug: string;
  };
  searchParams?: {
    categoria?: string;
  };
}

export async function generateMetadata({
  params,
  searchParams,
}: CategoryPageProps): Promise<Metadata> {
  const resolvedCategory =
    searchParams?.categoria?.trim() || categoryFromSlug(params.slug) || "Todas";
  return {
    title: `${resolvedCategory} — Produtos na Konexão`,
    description: `Explore anúncios da categoria ${resolvedCategory} em Angola na vitrine pública da Konexão.`,
  };
}

export default async function CategoryPage({
  params,
  searchParams,
}: CategoryPageProps) {
  const categoryFromQuery = searchParams?.categoria?.trim();
  const resolvedCategory =
    categoryFromQuery || categoryFromSlug(params.slug);

  const products = await fetchLatestProducts({
    category: resolvedCategory,
    limit: 40,
  });

  const activeLabel = resolvedCategory || "Todas";

  return (
    <div className="mx-auto max-w-7xl px-4 py-8 sm:px-6 sm:py-10">
      <div className="mb-6">
        <Link
          href="/"
          className="text-xs font-semibold text-slate-400 transition hover:text-white sm:text-sm"
        >
          ← Voltar ao início
        </Link>
        <h1 className="mt-2 text-2xl font-extrabold text-white sm:text-3xl">
          Categoria: {activeLabel}
        </h1>
        <p className="mt-1 text-sm text-slate-400">
          {products.length} {products.length === 1 ? "produto encontrado" : "produtos encontrados"}
        </p>
      </div>

      <nav
        aria-label="Categorias"
        className="mb-6 flex items-center gap-2 overflow-x-auto pb-2"
      >
        {CATEGORY_OPTIONS.map((cat) => {
          const isSelected = activeLabel.toLowerCase() === cat.label.toLowerCase();
          return (
            <Link
              key={cat.slug}
              href={`/categoria/${cat.slug}`}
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

      <ProductGrid
        products={products}
        emptyMessage={`Sem produtos publicados na categoria "${activeLabel}" por agora.`}
      />
    </div>
  );
}
