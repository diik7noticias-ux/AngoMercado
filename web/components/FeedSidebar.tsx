import Link from "next/link";
import { FilterX, LayoutGrid, SlidersHorizontal } from "lucide-react";
import { UNIFIED_CATEGORY_OPTIONS } from "@/lib/format";
import ProvinceSelect from "./ProvinceSelect";
import PWAInstallButton from "./PWAInstallButton";

interface FeedSidebarProps {
  activeCategorySlug: string;
  activeProvince: string;
  searchQuery?: string;
}

export default function FeedSidebar({
  activeCategorySlug,
  activeProvince,
  searchQuery,
}: FeedSidebarProps) {
  const hasActiveFilter =
    activeCategorySlug !== "tudo" ||
    (Boolean(activeProvince) && activeProvince !== "Todas") ||
    Boolean(searchQuery && searchQuery.trim().length > 0);

  const buildCategoryHref = (slug: string) => {
    const base = slug === "tudo" ? "/" : `/categoria/${slug}`;
    const params = new URLSearchParams();
    if (activeProvince && activeProvince !== "Todas") {
      params.set("provincia", activeProvince);
    }
    const qs = params.toString();
    return qs ? `${base}?${qs}` : base;
  };

  return (
    <aside className="hidden w-64 shrink-0 lg:block">
      <div className="sticky top-20 space-y-4">
        {hasActiveFilter && (
          <Link
            href="/"
            className="inline-flex min-h-[40px] w-full items-center justify-center gap-2 rounded-full border border-rose-500/40 bg-rose-500/15 px-4 py-2 text-xs font-bold text-rose-300 transition hover:bg-rose-500/25 hover:text-rose-200"
          >
            <FilterX className="h-4 w-4" aria-hidden="true" />
            <span>Limpar filtro</span>
          </Link>
        )}

        <div className="rounded-2xl border border-white/10 bg-konexao-surface p-4">
          <h2 className="mb-3 flex items-center gap-2 text-xs font-bold uppercase tracking-wider text-slate-400">
            <SlidersHorizontal className="h-3.5 w-3.5" aria-hidden="true" />
            Filtrar por província
          </h2>
          <ProvinceSelect
            activeProvince={activeProvince}
            basePath={activeCategorySlug === "tudo" ? "/" : `/categoria/${activeCategorySlug}`}
            searchQuery={searchQuery}
            fullWidth
          />
        </div>

        <nav
          aria-label="Categorias do feed"
          className="rounded-2xl border border-white/10 bg-konexao-surface p-3"
        >
          <h2 className="mb-2 flex items-center gap-2 px-2 text-xs font-bold uppercase tracking-wider text-slate-400">
            <LayoutGrid className="h-3.5 w-3.5" aria-hidden="true" />
            Categorias
          </h2>
          <ul className="space-y-0.5">
            {UNIFIED_CATEGORY_OPTIONS.map((cat) => {
              const isSelected = activeCategorySlug === cat.slug;
              return (
                <li key={cat.slug}>
                  <Link
                    href={buildCategoryHref(cat.slug)}
                    className={`flex items-center rounded-xl px-3 py-2 text-sm font-medium transition ${
                      isSelected
                        ? "bg-konexao-primary text-white shadow-sm shadow-konexao-primary/30"
                        : "text-slate-300 hover:bg-white/5 hover:text-white"
                    }`}
                  >
                    {cat.label}
                  </Link>
                </li>
              );
            })}
          </ul>
        </nav>

        <div className="rounded-2xl border border-white/10 bg-konexao-surface p-4">
          <p className="text-xs font-bold text-white">Konexão no telemóvel</p>
          <p className="mt-1 text-xs leading-relaxed text-slate-400">
            Instale o app para aceder rápido e conversar em tempo real.
          </p>
          <PWAInstallButton
            label="Instalar App"
            className="mt-3 inline-flex min-h-[42px] w-full items-center justify-center gap-2 rounded-xl bg-konexao-accent px-4 py-2 text-xs font-extrabold text-slate-950 transition hover:brightness-110"
          />
        </div>
      </div>
    </aside>
  );
}
