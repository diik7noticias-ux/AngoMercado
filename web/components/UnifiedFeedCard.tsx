import Image from "next/image";
import Link from "next/link";
import {
  APP_DOWNLOAD_URL,
  UnifiedFeedItem,
  cleanProductDescription,
  extractUnifiedItemMedia,
  formatKwanza,
  getUnifiedItemAuthorAvatar,
  getUnifiedItemLocation,
  getUnifiedItemPrice,
  getUnifiedItemVerified,
  isCommercialAccount,
  isItemSponsoredOrFeatured,
  isProductItem,
} from "@/lib/format";

interface UnifiedFeedCardProps {
  item: UnifiedFeedItem;
}

export default function UnifiedFeedCard({ item }: UnifiedFeedCardProps) {
  const isProduct = isProductItem(item);
  const itemHref = `/item/${encodeURIComponent(item.id)}`;
  const locationText = getUnifiedItemLocation(item);
  const isVerified = getUnifiedItemVerified(item);
  const isHighlighted = isItemSponsoredOrFeatured(item);
  const { primaryImage, specialAction } = extractUnifiedItemMedia(item);

  if (isProduct) {
    const priceValue = getUnifiedItemPrice(item);
    const priceText = formatKwanza(priceValue, item.price_on_request);
    const isWanted = (item.post_mode || "").trim().toUpperCase() === "WANTED";
    const isCommercial = isCommercialAccount(item.account_type);
    const authorName = item.author_name?.trim() || "Anunciante Konexão";
    const profileIdentifier = isCommercial
      ? item.seller_contact?.trim() || item.author_id?.trim() || ""
      : item.author_id?.trim() || "";

    return (
      <article className="group flex flex-col overflow-hidden rounded-2xl border border-white/10 bg-konexao-surface/75 transition duration-200 hover:-translate-y-0.5 hover:border-konexao-primary/60 hover:shadow-lg hover:shadow-konexao-primary/10">
        <Link href={itemHref} className="block">
          <div className="relative aspect-[4/3] w-full overflow-hidden bg-black/50">
            {primaryImage ? (
              <Image
                src={primaryImage}
                alt={item.title}
                fill
                unoptimized
                sizes="(max-width: 768px) 100vw, (max-width: 1024px) 50vw, 33vw"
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
                  {specialAction ? specialAction.label : item.category || "Mercado"}
                </span>
              </div>
            )}

            <div className="absolute left-2.5 top-2.5 flex flex-wrap items-center gap-1.5">
              {item.category && (
                <span className="rounded-full border border-white/15 bg-black/70 px-2.5 py-0.5 text-[11px] font-semibold text-slate-100 backdrop-blur-sm">
                  {item.category}
                </span>
              )}
              {isWanted && (
                <span className="rounded-full bg-indigo-500/90 px-2 py-0.5 text-[10px] font-extrabold uppercase tracking-wide text-white">
                  Procura-se
                </span>
              )}
            </div>

            {isHighlighted && (
              <span className="absolute right-2.5 top-2.5 rounded-full bg-amber-500/95 px-2.5 py-0.5 text-[10px] font-extrabold uppercase tracking-wide text-slate-950">
                Destaque
              </span>
            )}
          </div>
        </Link>

        <div className="flex flex-1 flex-col justify-between gap-2.5 p-4">
          <div className="space-y-1.5">
            <Link
              href={itemHref}
              className="line-clamp-2 text-sm font-bold leading-snug text-white transition group-hover:text-konexao-primary sm:text-[15px]"
            >
              {item.title}
            </Link>

            <div className="flex flex-wrap items-center gap-1.5">
              <span className="text-sm font-extrabold text-konexao-accent sm:text-base">
                {priceText}
              </span>
              {item.is_negotiable && !item.price_on_request && priceValue > 0 && (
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

            <div className="flex items-center justify-between gap-2 border-t border-white/10 pt-2.5 text-xs text-slate-400">
              <div className="min-w-0 truncate">
                {profileIdentifier ? (
                  <Link
                    href={`/perfil/${encodeURIComponent(profileIdentifier)}`}
                    className="truncate font-medium text-slate-300 transition hover:text-white"
                  >
                    {authorName}
                  </Link>
                ) : (
                  <span className="truncate font-medium text-slate-300">{authorName}</span>
                )}
                <span className="block truncate text-[11px] text-slate-400" title={locationText}>
                  📍 {locationText}
                </span>
              </div>

              {isVerified && (
                <span
                  className="shrink-0 font-semibold text-sky-400"
                  title="Conta Verificada"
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

  // kind === "post"
  const authorAvatar = getUnifiedItemAuthorAvatar(item);
  const authorName = item.author_name?.trim() || "Membro Konexão";
  const cleanDesc = cleanProductDescription(item.description);
  const authorProfileHref =
    !item.is_seed && item.author_id?.trim()
      ? `/perfil/${encodeURIComponent(item.author_id.trim())}`
      : null;

  const authorHeaderContent = (
    <div className="flex min-w-0 items-center gap-2.5">
      <div className="relative flex h-9 w-9 shrink-0 items-center justify-center overflow-hidden rounded-full border border-konexao-primary/40 bg-konexao-primary/25 text-sm font-bold text-white">
        {authorAvatar ? (
          <Image src={authorAvatar} alt={authorName} fill unoptimized sizes="36px" className="object-cover" />
        ) : (
          <span>{authorName.charAt(0).toUpperCase()}</span>
        )}
      </div>
      <div className="min-w-0">
        <div className="flex items-center gap-1.5">
          <p className="truncate text-xs font-bold text-white">{authorName}</p>
          {isVerified && (
            <span className="shrink-0 text-[11px] font-bold text-sky-400" title="Conta Verificada">
              ✓
            </span>
          )}
        </div>
        <p className="truncate text-[11px] text-slate-400">📍 {locationText}</p>
      </div>
    </div>
  );

  return (
    <article className="group flex flex-col justify-between overflow-hidden rounded-2xl border border-white/10 bg-konexao-surface/75 p-4 transition duration-200 hover:-translate-y-0.5 hover:border-konexao-primary/60 hover:shadow-lg hover:shadow-konexao-primary/10 sm:p-5">
      <div>
        <div className="flex items-center justify-between gap-3 border-b border-white/10 pb-3">
          {authorProfileHref ? (
            <Link
              href={authorProfileHref}
              className="min-w-0 transition hover:opacity-85"
              title={`Ver perfil de ${authorName}`}
            >
              {authorHeaderContent}
            </Link>
          ) : (
            authorHeaderContent
          )}

          <div className="flex shrink-0 items-center gap-1.5">
            {isHighlighted && (
              <span className="rounded-full bg-amber-500/95 px-2 py-0.5 text-[10px] font-extrabold uppercase tracking-wide text-slate-950">
                Destaque
              </span>
            )}
            {(item.is_seed || item.author_badge || item.category) && (
              <span className="rounded-full border border-indigo-500/35 bg-indigo-500/15 px-2.5 py-0.5 text-[10px] font-semibold text-indigo-300">
                {item.is_seed
                  ? "🤖 Agente IA"
                  : item.author_badge || item.category}
              </span>
            )}
          </div>
        </div>

        {primaryImage && (
          <Link href={itemHref} className="block">
            <div className="relative mt-3 aspect-[16/9] w-full overflow-hidden rounded-xl bg-black/40">
              <Image
                src={primaryImage}
                alt={item.title || "Publicação"}
                fill
                unoptimized
                sizes="(max-width: 768px) 100vw, 33vw"
                className="object-cover transition duration-300 group-hover:scale-105"
              />
            </div>
          </Link>
        )}

        <div className="mt-3.5 space-y-2">
          {item.title && (
            <Link
              href={itemHref}
              className="line-clamp-2 text-sm font-extrabold leading-snug text-white transition group-hover:text-konexao-primary sm:text-[15px]"
            >
              {item.title}
            </Link>
          )}

          <p className="line-clamp-4 text-xs leading-relaxed text-slate-300 sm:text-sm">
            {cleanDesc}
          </p>
        </div>
      </div>

      <div className="mt-4 flex items-center justify-between border-t border-white/10 pt-3 text-xs text-slate-400">
        <div className="flex items-center gap-3">
          <span title="Reações">👍 {item.likes_count ?? 0}</span>
          <span title="Comentários">💬 {item.comments_count ?? 0}</span>
          <span title="Visualizações">👁️ {item.views_count ?? 0}</span>
        </div>

        <Link
          href={itemHref}
          className="font-semibold text-konexao-primary transition hover:underline"
        >
          Ver mais →
        </Link>
      </div>
    </article>
  );
}
