import Link from "next/link";
import DownloadBanner from "@/components/DownloadBanner";
import ProductGrid from "@/components/ProductGrid";
import FeedPostGrid from "@/components/FeedPostGrid";
import { APP_DOWNLOAD_URL, CATEGORY_OPTIONS } from "@/lib/format";
import { fetchLatestProducts, fetchLatestFeedPosts } from "@/lib/supabase";

export const dynamic = "force-dynamic";
export const revalidate = 0;

interface HomePageProps {
  searchParams?: {
    categoria?: string;
  };
}

export default async function HomePage({ searchParams }: HomePageProps) {
  const activeCategory = searchParams?.categoria?.trim() || "Todas";
  const [products, feedPosts] = await Promise.all([
    fetchLatestProducts({
      category: activeCategory === "Todas" ? null : activeCategory,
      limit: 20,
    }),
    fetchLatestFeedPosts(20),
  ]);

  return (
    <div className="mx-auto max-w-7xl px-4 py-8 sm:px-6 sm:py-10">
      {/* Hero */}
      <section className="relative overflow-hidden rounded-3xl border border-white/10 bg-gradient-to-br from-konexao-surface via-[#15152b] to-konexao-bg p-6 shadow-2xl sm:p-10">
        <div className="pointer-events-none absolute -right-24 -top-24 h-64 w-64 rounded-full bg-konexao-primary/20 blur-3xl" />
        <div className="pointer-events-none absolute -bottom-24 left-1/3 h-56 w-56 rounded-full bg-konexao-accent/15 blur-3xl" />

        <div className="relative max-w-3xl">
          <span className="inline-flex items-center gap-2 rounded-full border border-konexao-primary/40 bg-konexao-primary/15 px-3 py-1 text-xs font-bold text-indigo-200">
            Marketplace &amp; Comunidade em Angola
          </span>

          <h1 className="mt-4 text-3xl font-extrabold tracking-tight text-white sm:text-5xl">
            Konexão — onde tudo é mais fácil
          </h1>

          <p className="mt-3 max-w-2xl text-sm leading-relaxed text-slate-300 sm:text-base">
            Descubra produtos locais, lojas verificadas e oportunidades perto de si em toda Angola.
            Consulte os anúncios e publicações aqui no navegador ou descarregue a aplicação Android para conversar e publicar.
          </p>

          <div className="mt-6 flex flex-wrap items-center gap-3">
            <a
              href={APP_DOWNLOAD_URL}
              target="_blank"
              rel="noopener noreferrer"
              className="inline-flex min-h-[46px] items-center justify-center rounded-xl bg-konexao-primary px-5 py-3 text-sm font-extrabold text-white shadow-lg shadow-konexao-primary/25 transition hover:brightness-110"
            >
              Baixar Android
            </a>
          </div>

          <DownloadBanner downloadUrl={APP_DOWNLOAD_URL} browseTargetId="vitrine" />
        </div>
      </section>

      {/* Filtros por categoria em cima (query params) */}
      <section id="vitrine" className="mt-10">
        <div className="mb-4 flex flex-col justify-between gap-3 sm:flex-row sm:items-center">
          <div>
            <h2 className="text-xl font-extrabold text-white sm:text-2xl">
              Últimos Produtos {activeCategory !== "Todas" ? `· ${activeCategory}` : ""}
            </h2>
            <p className="text-xs text-slate-400 sm:text-sm">
              {products.length} {products.length === 1 ? "anúncio recente" : "anúncios recentes"} na vitrine pública
            </p>
          </div>
          <Link
            href={`/categoria/${activeCategory === "Todas" ? "todas" : encodeURIComponent(activeCategory.toLowerCase())}`}
            className="text-xs font-semibold text-konexao-primary transition hover:underline sm:text-sm"
          >
            Explorar por categoria →
          </Link>
        </div>

        <nav
          aria-label="Filtrar por categoria"
          className="mb-6 flex items-center gap-2 overflow-x-auto pb-2"
        >
          {CATEGORY_OPTIONS.map((cat) => {
            const isSelected = activeCategory.toLowerCase() === cat.label.toLowerCase();
            const href =
              cat.label === "Todas" ? "/" : `/?categoria=${encodeURIComponent(cat.label)}`;
            return (
              <Link
                key={cat.slug}
                href={href}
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

        <ProductGrid
          products={products}
          emptyMessage={
            activeCategory !== "Todas"
              ? `Nenhum produto encontrado na categoria "${activeCategory}".`
              : "Ainda não há produtos públicos carregados."
          }
        />
      </section>

      {/* Secção Comunidade */}
      <section className="mt-14">
        <div className="mb-4 flex items-center justify-between">
          <div>
            <h2 className="text-xl font-extrabold text-white sm:text-2xl">
              Comunidade &amp; Publicações
            </h2>
            <p className="text-xs text-slate-400 sm:text-sm">
              Debates, conversas e publicações dos utilizadores na Konexão
            </p>
          </div>
        </div>

        <FeedPostGrid
          posts={feedPosts}
          emptyMessage="Sem publicações ainda"
        />
      </section>
    </div>
  );
}
