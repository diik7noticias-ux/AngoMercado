import Link from "next/link";
import {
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
import APKActionButton from "./APKActionButton";
import { SmartAvatar, SmartImage } from "./SmartImage";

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
  const authorAvatar = getUnifiedItemAuthorAvatar(item);
  const isCommercial = isCommercialAccount(item.account_type);
  const authorName =
    item.author_name?.trim() || (isProduct ? "Anunciante Konexão" : "Membro Konexão");
  const profileIdentifier = isCommercial
    ? item.seller_contact?.trim() || item.author_id?.trim() || ""
    : !item.is_seed
      ? item.author_id?.trim() || ""
      : "";
  const profileHref = profileIdentifier
    ? `/perfil/${encodeURIComponent(profileIdentifier)}`
    : null;
  const cleanDesc = cleanProductDescription(item.description);

  const tierLabel = isProduct
    ? isCommercial
      ? "Loja Oficial"
      : "Membro"
    : item.is_seed
      ? "Agente IA"
      : item.author_badge || (isCommercial ? "Loja Oficial" : item.category || "Membro");

  const tierClasses =
    isCommercial && isProduct
      ? "border-amber-500/35 bg-amber-500/15 text-amber-300"
      : item.is_seed
        ? "border-indigo-500/35 bg-indigo-500/15 text-indigo-300"
        : "border-sky-500/35 bg-sky-500/15 text-sky-300";

  const viewsCount = item.views_count ?? 0;
  const likesCount = item.likes_count ?? 0;
  const commentsCount = item.comments_count ?? 0;
  const connectionsCount = item.author_connections_count ?? 0;
  const connectionsLabel =
    connectionsCount === 1 ? "1 conexão" : `${connectionsCount} conexões`;

  const headerAvatarAndName = (
    <div className="flex min-w-0 flex-1 items-center gap-2.5">
      <div className="relative flex h-10 w-10 shrink-0 items-center justify-center overflow-hidden rounded-full border border-white/15 bg-konexao-primary/25 text-sm font-bold text-white">
        <SmartAvatar src={authorAvatar} name={authorName} />
      </div>
      <div className="min-w-0 flex-1 space-y-0.5">
        <div className="flex items-center justify-between gap-2">
          <div className="flex min-w-0 items-center gap-1">
            <p className="truncate text-sm font-bold text-white">{authorName}</p>
            {isVerified && (
              <span
                className="shrink-0 text-xs font-bold text-sky-400"
                title="Conta Verificada"
              >
                ✓
              </span>
            )}
          </div>
          <span
            className={`shrink-0 rounded-md border px-2 py-0.5 text-[10px] font-bold ${tierClasses}`}
          >
            {tierLabel}
          </span>
        </div>

        <div className="flex items-center justify-between gap-2 text-[11px] text-slate-400">
          <span className="truncate" title={locationText}>
            📍 {locationText}
          </span>
          <div className="flex shrink-0 items-center gap-1.5">
            {isHighlighted && (
              <span
                className="font-bold text-amber-400"
                title="Publicação em destaque"
              >
                ⚡ Destaque
              </span>
            )}
            {connectionsCount > 0 && <span>{connectionsLabel}</span>}
          </div>
        </div>
      </div>
    </div>
  );

  if (isProduct) {
    const priceValue = getUnifiedItemPrice(item);
    const priceText = formatKwanza(priceValue, item.price_on_request);
    const isWanted = (item.post_mode || "").trim().toUpperCase() === "WANTED";

    return (
      <article className="group flex flex-col overflow-hidden rounded-none border-y border-white/10 bg-konexao-surface/80 transition duration-200 hover:border-konexao-primary/60 sm:rounded-2xl sm:border sm:hover:-translate-y-0.5 sm:hover:shadow-lg sm:hover:shadow-konexao-primary/10">
        {/* 1. Cabeçalho igual ao app */}
        <div className="flex items-center gap-2 px-3 py-2.5 sm:px-3.5">
          {profileHref ? (
            <Link
              href={profileHref}
              className="flex min-w-0 flex-1 items-center gap-2.5 transition hover:opacity-90"
            >
              {headerAvatarAndName}
            </Link>
          ) : (
            headerAvatarAndName
          )}
        </div>

        {/* 2. Foto */}
        <Link href={itemHref} className="block">
          <div className="relative aspect-[5/4] w-full overflow-hidden bg-slate-800">
            <SmartImage
              src={primaryImage}
              alt={item.title}
              category={item.category}
              specialKind={specialAction?.kind ?? null}
              placeholderLabel={specialAction ? specialAction.label : item.category || "Sem imagem"}
              className="h-full w-full object-cover object-center transition duration-300 group-hover:scale-105"
            />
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
          </div>
        </Link>

        {/* 3. Preço + Título + Descrição */}
        <div className="flex flex-1 flex-col gap-2 px-3 py-3 sm:px-3.5">
          <div className="flex flex-wrap items-center gap-1.5">
            <span className="text-base font-extrabold text-konexao-accent sm:text-[17px]">
              {priceText}
            </span>
            {item.is_negotiable && !item.price_on_request && priceValue > 0 && (
              <span className="rounded-md border border-konexao-accent/30 bg-konexao-accent/10 px-1.5 py-0.5 text-[10px] font-semibold text-konexao-accent">
                Negociável
              </span>
            )}
          </div>

          <Link
            href={itemHref}
            className="line-clamp-2 text-[15px] font-bold leading-snug text-white transition group-hover:text-konexao-primary"
          >
            {item.title}
          </Link>

          {cleanDesc && (
            <p className="line-clamp-3 text-xs leading-relaxed text-slate-300 sm:text-[13px]">
              {cleanDesc}
            </p>
          )}

          {specialAction && (
            <APKActionButton
              context="publish"
              className="mt-1 inline-flex w-full items-center justify-center gap-1.5 rounded-xl border border-konexao-primary/40 bg-konexao-primary/15 px-3 py-1.5 text-xs font-semibold text-indigo-200 transition hover:bg-konexao-primary/30"
            >
              {specialAction.label}
            </APKActionButton>
          )}
        </div>

        {/* 4. Rodapé igual ao app: Alcances | Contactar / Conversar | Ver mais */}
        <div className="flex items-center justify-between gap-2 border-t border-white/10 px-3 py-2 text-xs text-slate-400 sm:px-3.5">
          <span className="inline-flex shrink-0 items-center gap-1 font-semibold" title="Visualizações">
            <span aria-hidden="true">👁</span>
            {viewsCount}
          </span>

          <div className="flex min-w-0 items-center justify-center gap-1.5">
            {isCommercial && item.seller_contact ? (
              <Link
                href={itemHref}
                className="inline-flex min-h-[34px] items-center rounded-full border border-konexao-primary/45 bg-konexao-primary/15 px-3 text-[11px] font-bold text-indigo-100 transition hover:bg-konexao-primary/30"
              >
                Contactar
              </Link>
            ) : (
              <APKActionButton
                context="chat"
                className="inline-flex min-h-[34px] items-center rounded-full border border-white/15 bg-white/5 px-3 text-[11px] font-bold text-slate-100 transition hover:border-konexao-primary"
              >
                Conversar
              </APKActionButton>
            )}
          </div>

          <Link
            href={itemHref}
            className="shrink-0 text-[11px] font-semibold text-konexao-primary transition hover:underline"
          >
            Ver mais →
          </Link>
        </div>
      </article>
    );
  }

  // kind === "post" (mesma ordem do UnifiedSocialCard no Android)
  return (
    <article className="group flex flex-col justify-between overflow-hidden rounded-none border-y border-white/10 bg-konexao-surface/80 transition duration-200 hover:border-konexao-primary/60 sm:rounded-2xl sm:border sm:hover:-translate-y-0.5 sm:hover:shadow-lg sm:hover:shadow-konexao-primary/10">
      <div>
        {/* 1. Cabeçalho igual ao app */}
        <div className="flex items-center gap-2 px-3 py-2.5 sm:px-3.5">
          {profileHref ? (
            <Link
              href={profileHref}
              className="flex min-w-0 flex-1 items-center gap-2.5 transition hover:opacity-90"
              title={`Ver perfil de ${authorName}`}
            >
              {headerAvatarAndName}
            </Link>
          ) : (
            headerAvatarAndName
          )}
        </div>

        {/* 2. Foto */}
        {primaryImage && (
          <Link href={itemHref} className="block">
            <div className="relative aspect-[4/3] w-full overflow-hidden bg-slate-800">
              <SmartImage
                src={primaryImage}
                alt={item.title || "Publicação"}
                category={item.category}
                placeholderLabel={item.category || "Sem imagem"}
                className="h-full w-full object-cover transition duration-300 group-hover:scale-105"
              />
            </div>
          </Link>
        )}

        {/* 3. Título & Descrição */}
        <div className="space-y-2 px-3 py-3 sm:px-3.5">
          {item.title && (
            <Link
              href={itemHref}
              className="line-clamp-2 text-[16px] font-bold leading-snug text-white transition group-hover:text-konexao-primary"
            >
              {item.title}
            </Link>
          )}
          <p className="line-clamp-4 text-xs leading-relaxed text-slate-300 sm:text-[13px]">
            {cleanDesc}
          </p>
        </div>
      </div>

      {/* 4. Rodapé igual ao app: 👁 à esquerda | Comentar no meio | Reagir + total à direita */}
      <div className="flex items-center justify-between gap-2 border-t border-white/10 px-3 py-2 text-xs text-slate-400 sm:px-3.5">
        <span className="inline-flex shrink-0 items-center gap-1 font-semibold" title="Visualizações">
          <span aria-hidden="true">👁</span>
          {viewsCount}
        </span>

        <Link
          href={`${itemHref}#comentarios`}
          className="inline-flex min-h-[34px] items-center gap-1.5 rounded-full border border-white/20 px-3.5 text-[11px] font-semibold text-slate-100 transition hover:border-konexao-primary hover:bg-konexao-primary/15"
        >
          <span aria-hidden="true">💬</span>
          <span>{commentsCount > 0 ? `Comentários (${commentsCount})` : "Comentar"}</span>
        </Link>

        <APKActionButton
          context="chat"
          className="inline-flex min-h-[34px] shrink-0 items-center gap-1 rounded-full px-2 text-[11px] font-semibold text-slate-200 transition hover:bg-white/10"
        >
          <span aria-hidden="true">😊</span>
          <span>{likesCount > 0 ? `Reagir ${likesCount}` : "Reagir"}</span>
        </APKActionButton>
      </div>
    </article>
  );
}
