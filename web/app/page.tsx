import Link from "next/link";
import GlobeMenuFab from "@/components/GlobeMenuFab";
import ProvinceSelect from "@/components/ProvinceSelect";
import PWAInstallButton from "@/components/PWAInstallButton";
import UnifiedFeedGrid from "@/components/UnifiedFeedGrid";
import { UNIFIED_CATEGORY_OPTIONS } from "@/lib/format";
import { fetchUnifiedFeed } from "@/lib/supabase";

export const dynamic = "force-dynamic";
export const revalidate = 0;

interface HomePageProps {
  searchParams?: {
    categoria?: string;
    provincia?: string;
  };
}

export default async function HomePage({ searchParams }: HomePageProps) {
  const rawCategory = searchParams?.categoria?.trim() || "Tudo";
  const activeCategory = rawCategory.toLowerCase() === "todas" ? "Tudo" : rawCategory;
  const activeProvince = searchParams?.provincia?.trim() || "Todas";

  const items = await fetchUnifiedFeed({
    category: activeCategory === "Tudo" ? null : activeCategory,
    province: activeProvince === "Todas" ? null : activeProvince,
    limit: 30,
  });

  const buildFilterHref = (categoryLabel: string) => {
    const params = new URLSearchParams();
    if (categoryLabel !== "Tudo") {
      params.set("categoria", categoryLabel);
    }
    if (activeProvince !== "Todas") {
      params.set("provincia", activeProvince);
    }
    const qs = params.toString();
    return qs ? `/?${qs}` : "/";
  };

  return (
    <div className="mx-auto max-w-7xl px-0 py-4 pb-24 sm:px-6 sm:py-8 sm:pb-24">
      {/* Hero compacto */}
      <section className="relative mx-3 overflow-hidden rounded-3xl border border-white/10 bg-gradient-to-br from-konexao-surface via-[#15152b] to-konexao-bg px-5 py-5 shadow-xl sm:mx-0 sm:px-8 sm:py-7">
        <div className="pointer-events-none absolute -right-20 -top-20 h-48 w-48 rounded-full bg-konexao-primary/20 blur-3xl" />

        <div className="relative flex flex-col items-start justify-between gap-4 sm:flex-row sm:items-center">
          <div className="max-w-2xl">
            <h1 className="text-2xl font-extrabold tracking-tight text-white sm:text-3xl">
              Konexão — onde tudo é mais fácil
            </h1>
            <p className="mt-1.5 text-sm text-slate-300">
              Marketplace &amp; comunidade em tempo real em toda Angola.
            </p>
          </div>

          <PWAInstallButton className="inline-flex min-h-[44px] shrink-0 items-center justify-center rounded-xl bg-konexao-accent px-5 py-2.5 text-sm font-extrabold text-slate-950 shadow-lg shadow-konexao-accent/20 transition hover:brightness-110" />
        </div>
      </section>

      {/* Feed Unificado */}
      <section id="feed" className="mt-6 sm:mt-8">
        <div className="mb-3 flex flex-col justify-between gap-3 px-3 sm:mb-4 sm:flex-row sm:items-center sm:px-0">
          <div>
            <h2 className="text-xl font-extrabold text-white sm:text-2xl">
              Feed Konexão
              {activeCategory !== "Tudo" ? ` · ${activeCategory}` : ""}
              {activeProvince !== "Todas" ? ` · ${activeProvince}` : ""}
            </h2>
            <p className="text-xs text-slate-400 sm:text-sm">
              {items.length}{" "}
              {items.length === 1 ? "publicação disponível" : "publicações disponíveis"} no feed unificado
            </p>
          </div>

          <ProvinceSelect
            activeProvince={activeProvince}
            activeCategory={activeCategory}
            basePath="/"
          />
        </div>

        <nav
          aria-label="Filtrar feed por categoria"
          className="mb-4 flex items-center gap-2 overflow-x-auto px-3 pb-2 sm:mb-6 sm:px-0"
        >
          {UNIFIED_CATEGORY_OPTIONS.map((cat) => {
            const isSelected = activeCategory.toLowerCase() === cat.label.toLowerCase();
            return (
              <Link
                key={cat.slug}
                href={buildFilterHref(cat.label)}
                className={`shrink-0 rounded-full border px-4 py-2 text-xs font-semibold transition sm:text-sm ${
                  isSelected
                    ? "border-konexao-primary bg-konexao-primary text-white shadow-sm shadow-konexao-primary/30"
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
          emptyMessage={
            activeCategory !== "Tudo" || activeProvince !== "Todas"
              ? "Nenhuma publicação encontrada com os filtros selecionados."
              : "Ainda não há publicações carregadas no feed."
          }
        />
      </section>

      {/* Menu Globo flutuante igual ao app */}
      <GlobeMenuFab />
    </div>
  );
}
