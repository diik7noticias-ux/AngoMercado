import Link from "next/link";
import {
  Bot,
  CheckCircle2,
  Eye,
  Flame,
  MapPin,
  MessageCircle,
  Zap,
} from "lucide-react";
import {
  UnifiedFeedItem,
  buildWhatsAppUrl,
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
import CardActionsMenu from "./CardActionsMenu";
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
      ? "Loja"
      : "Membro"
    : item.is_seed
      ? "Agente IA"
      : item.author_badge || (isCommercial ? "Loja" : item.category || "Membro");

  const tierClasses =
    isCommercial && isProduct
      ? "border-amber-500/35 bg-amber-500/15 text-amber-300"
      : item.is_seed
        ? "border-indigo-500/35 bg-indigo-500/15 text-indigo-300"
        : "border-sky-500/35 bg-sky-500/15 text-sky-300";

  const viewsCount = item.views_count ?? 0;
  const reactionsCount = (item.likes_count ?? 0) + (item.fires_count ?? 0);
  const commentsCount = item.comments_count ?? 0;

  const priceValue = isProduct ? getUnifiedItemPrice(item) : 0;
  const priceText = isProduct ? formatKwanza(priceValue, item.price_on_request) : "";
  const isWanted = isProduct && (item.post_mode || "").trim().toUpperCase() === "WANTED";

  const whatsappUrl =
    isProduct && isCommercial && item.seller_contact
      ? buildWhatsAppUrl(
          item.seller_contact,
          `Olá! Vi "${item.title}" (${priceText}) na Konexão.`
        )
      : null;

  const headerContent = (
    <div className="flex min-w-0 flex-1 items-center gap-3">
      <div className="relative flex h-10 w-10 shrink-0 items-center justify-center overflow-hidden rounded-full border border-white/15 bg-konexao-primary/25 text-sm font-bold text-white">
        <SmartAvatar src={authorAvatar} name={authorName} />
      </div>

      <div className="min-w-0 flex-1 space-y-0.5">
        <div className="flex items-center justify-between gap-2">
          <div className="flex min-w-0 items-center gap-1.5">
            <p className="truncate text-sm font-bold text-white">{authorName}</p>
            {isVerified && (
              <CheckCircle2
                className="h-3.5 w-3.5 shrink-0 text-sky-400"
                aria-label="Conta Verificada"
              />
            )}
          </div>
          <span
            className={`inline-flex max-w-[96px] shrink-0 items-center gap-1 truncate rounded-md border px-2 py-0.5 text-[10px] font-bold ${tierClasses}`}
          >
            {item.is_seed && !isProduct && <Bot className="h-3 w-3 shrink-0" />}
            <span className="truncate">{tierLabel}</span>
          </span>
        </div>

        <div className="flex items-center justify-between gap-2 text-[11px] text-slate-400">
          <span className="inline-flex min-w-0 items-center gap-1" title={locationText}>
            <MapPin className="h-3 w-3 shrink-0" aria-hidden="true" />
            <span className="truncate">{locationText}</span>
          </span>
          {isHighlighted && (
            <span
              className="inline-flex shrink-0 items-center gap-0.5 font-bold text-amber-400"
              title="Publicação em destaque"
            >
              <Zap className="h-3 w-3" aria-hidden="true" />
              Destaque
            </span>
          )}
        </div>
      </div>
    </div>
  );

  return (
    <article className="group flex flex-col gap-3 rounded-2xl border border-white/10 bg-konexao-surface p-4 transition duration-200 hover:border-konexao-primary/50">
      {/* 1. Cabeçalho */}
      <div className="flex items-center gap-2">
        {profileHref ? (
          <Link
            href={profileHref}
            className="flex min-w-0 flex-1 items-center gap-3 transition hover:opacity-90"
          >
            {headerContent}
          </Link>
        ) : (
          headerContent
        )}
      </div>

      {/* 2. Mídia (aspect-[4/3] uniforme e arredondada) */}
      {(isProduct || primaryImage) && (
        <Link href={itemHref} className="block">
          <div className="relative aspect-[4/3] w-full overflow-hidden rounded-xl border border-white/5 bg-slate-900">
            <SmartImage
              src={primaryImage}
              alt={item.title || "Publicação"}
              category={item.category}
              specialKind={specialAction?.kind ?? null}
              placeholderLabel={
                specialAction ? specialAction.label : item.category || "Sem imagem"
              }
              className="h-full w-full object-cover object-center transition duration-300 group-hover:scale-[1.03]"
            />
            {(item.category || isWanted) && (
              <div className="absolute left-2.5 top-2.5 flex flex-wrap items-center gap-1.5">
                {item.category && (
                  <span className="rounded-full border border-white/15 bg-black/70 px-2.5 py-0.5 text-[11px] font-semibold text-slate-100 backdrop-blur-sm">
                    {item.category}
                  </span>
                )}
                {isWanted && (
                  <span className="rounded-full bg-konexao-primary/90 px-2 py-0.5 text-[10px] font-extrabold uppercase tracking-wide text-white">
                    Procura-se
                  </span>
                )}
              </div>
            )}
          </div>
        </Link>
      )}

      {/* 3. Preço (produtos) + Título + Descrição */}
      <div className="space-y-1.5">
        {isProduct && (
          <div className="flex flex-wrap items-center gap-2">
            <span className="text-lg font-extrabold text-konexao-accent">
              {priceText}
            </span>
            {item.is_negotiable && !item.price_on_request && priceValue > 0 && (
              <span className="rounded-md border border-konexao-accent/30 bg-konexao-accent/10 px-1.5 py-0.5 text-[10px] font-semibold text-konexao-accent">
                Negociável
              </span>
            )}
          </div>
        )}

        {item.title && (
          <Link
            href={itemHref}
            className="line-clamp-2 block text-base font-bold leading-snug text-white transition group-hover:text-konexao-primary"
          >
            {item.title}
          </Link>
        )}

        {cleanDesc && (
          <p className="line-clamp-3 text-sm leading-relaxed text-slate-300">
            {cleanDesc}
          </p>
        )}

        {isProduct && specialAction && (
          <APKActionButton
            context="publish"
            className="mt-2 inline-flex w-full items-center justify-center gap-1.5 rounded-xl border border-konexao-primary/40 bg-konexao-primary/15 px-3 py-2 text-xs font-semibold text-indigo-200 transition hover:bg-konexao-primary/30"
          >
            {specialAction.label}
          </APKActionButton>
        )}
      </div>

      {/* 4. Rodapé: stats + ação + menu ⋮ */}
      <div className="flex items-center justify-between gap-2 border-t border-white/10 pt-3 text-xs text-slate-400">
        <div className="flex min-w-0 items-center gap-3">
          <span className="inline-flex items-center gap-1 font-medium" title="Visualizações">
            <Eye className="h-3.5 w-3.5" aria-hidden="true" />
            {viewsCount}
          </span>
          <Link
            href={`${itemHref}#comentarios`}
            className="inline-flex items-center gap-1 font-medium transition hover:text-white"
            title="Ver comentários"
          >
            <MessageCircle className="h-3.5 w-3.5" aria-hidden="true" />
            {commentsCount}
          </Link>
          <span className="inline-flex items-center gap-1 font-medium" title="Reações">
            <Flame className="h-3.5 w-3.5" aria-hidden="true" />
            {reactionsCount}
          </span>
        </div>

        <div className="flex shrink-0 items-center gap-1.5">
          {isProduct ? (
            isCommercial && whatsappUrl ? (
              <a
                href={whatsappUrl}
                target="_blank"
                rel="noopener noreferrer"
                className="inline-flex min-h-[34px] items-center gap-1.5 rounded-xl bg-konexao-accent px-3 text-xs font-bold text-slate-950 transition hover:brightness-110"
              >
                <MessageCircle className="h-3.5 w-3.5" aria-hidden="true" />
                <span>WhatsApp</span>
              </a>
            ) : (
              <APKActionButton
                context="chat"
                className="inline-flex min-h-[34px] items-center gap-1.5 rounded-xl border border-white/15 bg-white/5 px-3 text-xs font-semibold text-slate-100 transition hover:border-konexao-primary hover:bg-konexao-primary/15"
              >
                <MessageCircle className="h-3.5 w-3.5" aria-hidden="true" />
                <span>Conversar</span>
              </APKActionButton>
            )
          ) : (
            <Link
              href={`${itemHref}#comentarios`}
              className="inline-flex min-h-[34px] items-center gap-1.5 rounded-xl border border-white/15 bg-white/5 px-3 text-xs font-semibold text-slate-100 transition hover:border-konexao-primary hover:bg-konexao-primary/15"
            >
              <MessageCircle className="h-3.5 w-3.5" aria-hidden="true" />
              <span>Comentar</span>
            </Link>
          )}

          <CardActionsMenu itemHref={itemHref} title={item.title || authorName} />
        </div>
      </div>
    </article>
  );
}
