import Image from "next/image";
import Link from "next/link";
import {
  APP_DOWNLOAD_URL,
  PublicProduct,
  extractProductMedia,
  formatKwanza,
  formatLocation,
} from "@/lib/format";

interface ProductCardProps {
  product: PublicProduct;
}

export default function ProductCard({ product }: ProductCardProps) {
  const { primaryImage, specialAction } = extractProductMedia(product);
  const priceText = formatKwanza(product.price_kwanza, product.price_on_request);
  const locationText = formatLocation(
    product.origin_municipality,
    product.origin_province,
    product.location
  );

  return (
    <article className="group flex flex-col overflow-hidden rounded-2xl border border-white/10 bg-konexao-surface/75 transition duration-200 hover:-translate-y-0.5 hover:border-konexao-primary/60 hover:shadow-lg hover:shadow-konexao-primary/10">
      <Link href={`/produto/${encodeURIComponent(product.id)}`} className="block">
        <div className="relative aspect-[4/3] w-full overflow-hidden bg-black/50">
          {primaryImage ? (
            <Image
              src={primaryImage}
              alt={product.title}
              fill
              unoptimized
              sizes="(max-width: 768px) 50vw, (max-width: 1024px) 33vw, 25vw"
              className="object-cover object-center transition duration-300 group-hover:scale-105"
            />
          ) : (
            <div className="flex h-full w-full flex-col items-center justify-center gap-2 bg-gradient-to-br from-konexao-surface via-slate-900 to-konexao-bg p-4 text-center">
              <div className="flex h-11 w-11 items-center justify-center rounded-full border border-white/15 bg-white/5 text-konexao-primary">
                {specialAction?.kind === "VIDEO" ? (
                  <svg className="h-5 w-5" viewBox="0 0 24 24" fill="currentColor" aria-hidden="true">
                    <path d="M8 5v14l11-7z" />
                  </svg>
                ) : specialAction?.kind === "AUDIO" ? (
                  <svg className="h-5 w-5" viewBox="0 0 24 24" fill="currentColor" aria-hidden="true">
                    <path d="M12 3v10.55c-.59-.34-1.27-.55-2-.55-2.21 0-4 1.79-4 4s1.79 4 4 4 4-1.79 4-4V7h4V3h-6z" />
                  </svg>
                ) : specialAction?.kind === "FILE" ? (
                  <svg className="h-5 w-5" viewBox="0 0 24 24" fill="currentColor" aria-hidden="true">
                    <path d="M14 2H6a2 2 0 0 0-2 2v16a2 2 0 0 0 2 2h12a2 2 0 0 0 2-2V8l-6-6zm1 7V3.5L19.5 9H15z" />
                  </svg>
                ) : (
                  <svg className="h-5 w-5" viewBox="0 0 24 24" fill="none" stroke="currentColor" strokeWidth="1.8" aria-hidden="true">
                    <rect x="3" y="5" width="18" height="14" rx="2" />
                    <circle cx="8.5" cy="10.5" r="1.5" />
                    <path d="M21 15l-5-5L5 19" />
                  </svg>
                )}
              </div>
              <span className="text-[11px] font-medium text-slate-400">
                {specialAction ? specialAction.label : product.category || "Sem imagem"}
              </span>
            </div>
          )}

          {product.category && (
            <span className="absolute left-2.5 top-2.5 rounded-full border border-white/15 bg-black/70 px-2.5 py-0.5 text-[11px] font-semibold text-slate-100 backdrop-blur-sm">
              {product.category}
            </span>
          )}

          {product.is_featured && (
            <span className="absolute right-2.5 top-2.5 rounded-full bg-amber-500/90 px-2 py-0.5 text-[10px] font-extrabold uppercase tracking-wide text-slate-950">
              Destaque
            </span>
          )}
        </div>
      </Link>

      <div className="flex flex-1 flex-col justify-between gap-2.5 p-3.5">
        <div className="space-y-1.5">
          <Link
            href={`/produto/${encodeURIComponent(product.id)}`}
            className="line-clamp-2 text-sm font-bold leading-snug text-white transition group-hover:text-konexao-primary sm:text-[15px]"
          >
            {product.title}
          </Link>

          <div className="flex flex-wrap items-center gap-1.5">
            <span className="text-sm font-extrabold text-konexao-accent sm:text-base">
              {priceText}
            </span>
            {product.is_negotiable && !product.price_on_request && product.price_kwanza > 0 && (
              <span className="rounded-md border border-konexao-accent/30 bg-konexao-accent/10 px-1.5 py-0.5 text-[10px] font-semibold text-konexao-accent">
                Negociável
              </span>
            )}
          </div>
        </div>

        <div className="space-y-2 pt-1">
          {specialAction && (
            <a
              href={APP_DOWNLOAD_URL}
              target="_blank"
              rel="noopener noreferrer"
              className="inline-flex w-full items-center justify-center gap-1.5 rounded-xl border border-konexao-primary/40 bg-konexao-primary/15 px-3 py-1.5 text-xs font-semibold text-indigo-200 transition hover:bg-konexao-primary/30"
            >
              {specialAction.label}
            </a>
          )}

          <div className="flex items-center justify-between gap-2 border-t border-white/10 pt-2 text-xs text-slate-400">
            <span className="truncate" title={locationText}>
              📍 {locationText}
            </span>
            {product.seller_verified && (
              <span
                className="shrink-0 font-semibold text-sky-400"
                title="Vendedor Verificado"
              >
                ✓ Verificado
              </span>
            )}
          </div>
        </div>
      </div>
    </article>
  );
}
