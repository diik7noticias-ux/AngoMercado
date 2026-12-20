"use client";

import Link from "next/link";
import { useState } from "react";
import {
  Bot,
  CheckCircle2,
  ChevronDown,
  ChevronUp,
  Clock,
  Eye,
  MapPin,
  MessageCircle,
  Phone,
  Smile,
  Users,
  Zap,
} from "lucide-react";
import {
  UnifiedFeedItem,
  buildWhatsAppUrl,
  cleanProductDescription,
  extractUnifiedItemMedia,
  formatKwanza,
  formatRelativeTime,
  getUnifiedItemAuthorAvatar,
  getUnifiedItemLocation,
  getUnifiedItemPrice,
  getUnifiedItemVerified,
  isCommercialAccount,
  isItemSponsoredOrFeatured,
  isProductItem,
} from "@/lib/format";
import { getOrCreateGuestId } from "@/lib/guest";
import APKActionButton from "./APKActionButton";
import CardActionsMenu from "./CardActionsMenu";
import { SmartAvatar, SmartImage } from "./SmartImage";
import { useUIModals } from "./UIModalsContext";

interface UnifiedFeedCardProps {
  item: UnifiedFeedItem;
}

export default function UnifiedFeedCard({ item }: UnifiedFeedCardProps) {
  const { openCommentsSheet, openApkModal, showToast } = useUIModals();
  const [expanded, setExpanded] = useState(false);
  const [reactionsCount, setReactionsCount] = useState(
    (item.likes_count ?? 0) + (item.fires_count ?? 0)
  );
  const [reacted, setReacted] = useState(false);
  const [reacting, setReacting] = useState(false);

  const isProduct = isProductItem(item);
  const itemHref = `/item/${encodeURIComponent(item.id)}`;
  const locationText = getUnifiedItemLocation(item);
  const isVerified = getUnifiedItemVerified(item);
  const isHighlighted = isItemSponsoredOrFeatured(item);
  const { images, specialAction } = extractUnifiedItemMedia(item);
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
  const isLongDesc = cleanDesc.length > 150;

  const relativeTime = formatRelativeTime(item.created_at);
  const connectionsCount = item.author_connections_count ?? 0;
  const viewsCount = item.views_count ?? 0;
  const commentsCount = item.comments_count ?? 0;

  const priceValue = isProduct ? getUnifiedItemPrice(item) : 0;
  const showPriceOnRequest = isProduct && Boolean(item.price_on_request);
  const priceText = isProduct ? formatKwanza(priceValue, item.price_on_request) : "";
  const isWanted = isProduct && (item.post_mode || "").trim().toUpperCase() === "WANTED";

  const whatsappUrl =
    isProduct && isCommercial && item.seller_contact
      ? buildWhatsAppUrl(
          item.seller_contact,
          `Olá, vi o seu anúncio no Konexão: ${item.title}`
        )
      : null;

  const extraImagesCount = Math.max(0, images.length - 4);
  const rightThumbs = images.slice(1, 4);
  const emptyFillerCount = Math.max(0, 3 - rightThumbs.length);

  const handleReactClick = async () => {
    if (!isProduct) {
      openApkModal("chat");
      return;
    }
    if (reacting) return;
    setReacting(true);
    try {
      const res = await fetch("/api/reactions", {
        method: "POST",
        headers: { "Content-Type": "application/json" },
        body: JSON.stringify({
          productId: item.id,
          reactionType: "LIKE",
          guestId: getOrCreateGuestId(),
        }),
      });
      const data = (await res.json()) as {
        ok?: boolean;
        already_reacted?: boolean;
        total_reactions?: number;
        error?: string;
      };
      if (typeof data.total_reactions === "number") {
        setReactionsCount(data.total_reactions);
      }
      if (res.ok && data.ok) {
        setReacted(true);
        showToast("Reação registada!");
      } else if (res.status === 409 || data.already_reacted) {
        setReacted(true);
        showToast(data.error || "Só pode reagir uma vez a este anúncio.");
      } else {
        showToast(data.error || "Não foi possível reagir agora.");
      }
    } catch {
      showToast("Erro de ligação. Tente novamente.");
    } finally {
      setReacting(false);
    }
  };

  const headerContent = (
    <div className="flex min-w-0 flex-1 items-center gap-3">
      <div className="relative flex h-10 w-10 shrink-0 items-center justify-center overflow-hidden rounded-full border border-white/15 bg-konexao-primary/25 text-sm font-bold text-white">
        <SmartAvatar src={authorAvatar} name={authorName} />
      </div>

      <div className="min-w-0 flex-1 space-y-1">
        {/* Linha 1: Nome + ✓ + [Bot inline pequeno se is_seed] | Direita: [Loja Oficial | Verificado] [⚡] */}
        <div className="flex items-center justify-between gap-2">
          <div className="flex min-w-0 items-center gap-1">
            <p className="truncate text-sm font-bold text-white">{authorName}</p>
            {isVerified && (
              <CheckCircle2
                className="h-3.5 w-3.5 shrink-0 text-blue-400"
                aria-label="Conta Verificada"
              />
            )}
            {item.is_seed && (
              <span
                title="Publicação assistida por IA"
                className="inline-flex shrink-0 items-center text-indigo-400"
              >
                <Bot className="h-3.5 w-3.5" aria-label="Assistido por IA" />
              </span>
            )}
          </div>

          <div className="flex shrink-0 items-center gap-1">
            {isCommercial ? (
              <span className="inline-flex items-center rounded-md border border-orange-500/30 bg-orange-500/20 px-2 py-0.5 text-[10px] font-bold text-orange-400">
                Loja Oficial
              </span>
            ) : (
              isVerified && (
                <span className="inline-flex items-center rounded-md border border-blue-500/30 bg-blue-500/20 px-2 py-0.5 text-[10px] font-bold text-blue-400">
                  Verificado
                </span>
              )
            )}

            {isHighlighted && (
              <span
                className="inline-flex items-center rounded-md border border-amber-500/30 bg-amber-500/20 px-1.5 py-0.5 text-[10px] font-bold text-amber-400"
                title="Publicação patrocinada / em destaque"
              >
                <Zap className="h-3 w-3" aria-hidden="true" />
              </span>
            )}
          </div>
        </div>

        {/* Linha 2: Localização à esquerda | X conexões à direita */}
        <div className="flex items-center justify-between gap-2 text-[11px] text-slate-400">
          <span className="inline-flex min-w-0 items-center gap-1" title={locationText}>
            <MapPin className="h-3 w-3 shrink-0" aria-hidden="true" />
            <span className="truncate">{locationText}</span>
          </span>

          <div className="flex shrink-0 items-center gap-2">
            {connectionsCount > 0 && (
              <span className="inline-flex items-center gap-1 text-slate-400">
                <Users className="h-3 w-3 shrink-0" aria-hidden="true" />
                {connectionsCount} {connectionsCount === 1 ? "conexão" : "conexões"}
              </span>
            )}
            {images.length === 0 && !isProduct && relativeTime && (
              <span className="inline-flex items-center gap-1 text-slate-400">
                <Clock className="h-3 w-3 shrink-0" aria-hidden="true" />
                {relativeTime}
              </span>
            )}
          </div>
        </div>
      </div>
    </div>
  );

  return (
    <article className="group flex flex-col gap-3 rounded-2xl border border-white/10 bg-konexao-surface p-4 transition duration-200 hover:border-konexao-primary/50">
      {/* 1. HEADER */}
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

      {/* 2. MÍDIA (mosaico 16:10 com grid row-span-3) */}
      {(images.length >= 2 || images.length === 1 || isProduct) && (
        <Link href={itemHref} className="block">
          {images.length >= 2 ? (
            <div className="grid aspect-[16/10] grid-cols-[2fr_1fr] grid-rows-3 gap-1.5 overflow-hidden rounded-2xl border border-white/5 bg-slate-900">
              <div className="relative col-span-1 row-span-3 overflow-hidden bg-slate-900">
                <SmartImage
                  src={images[0]}
                  alt={item.title || "Publicação"}
                  category={item.category}
                  specialKind={specialAction?.kind ?? null}
                  placeholderLabel={item.category || "Sem imagem"}
                  className="absolute inset-0 h-full w-full object-cover object-center transition duration-300 group-hover:scale-[1.03]"
                />
                {relativeTime && (
                  <span className="absolute left-2 top-2 inline-flex items-center gap-1 rounded-full bg-black/75 px-2.5 py-0.5 text-[11px] font-semibold text-white backdrop-blur-sm">
                    <Clock className="h-3 w-3" aria-hidden="true" />
                    {relativeTime}
                  </span>
                )}
                {showPriceOnRequest && (
                  <span className="absolute bottom-2 left-2 rounded-full bg-amber-500/95 px-2.5 py-0.5 text-[11px] font-extrabold text-slate-950 shadow">
                    Sob consulta
                  </span>
                )}
                {isWanted && !showPriceOnRequest && (
                  <span className="absolute bottom-2 left-2 rounded-full bg-konexao-primary/95 px-2.5 py-0.5 text-[10px] font-extrabold uppercase tracking-wide text-white">
                    Procura-se
                  </span>
                )}
              </div>

              {rightThumbs.map((imgUrl, idx) => {
                const isLastWithExtra =
                  idx === rightThumbs.length - 1 && extraImagesCount > 0;
                return (
                  <div
                    key={`${imgUrl}-${idx}`}
                    className="relative col-span-1 row-span-1 overflow-hidden bg-slate-900"
                  >
                    <SmartImage
                      src={imgUrl}
                      alt={`${item.title || "Publicação"} — foto ${idx + 2}`}
                      category={item.category}
                      className="absolute inset-0 h-full w-full object-cover object-center"
                    />
                    {isLastWithExtra && (
                      <div className="absolute inset-0 flex items-center justify-center bg-black/60 text-sm font-extrabold text-white">
                        +{extraImagesCount}
                      </div>
                    )}
                  </div>
                );
              })}

              {Array.from({ length: emptyFillerCount }).map((_, idx) => (
                <div
                  key={`empty-slot-${idx}`}
                  className="col-span-1 row-span-1 bg-slate-800"
                  aria-hidden="true"
                />
              ))}
            </div>
          ) : (
            <div className="relative aspect-[16/10] w-full overflow-hidden rounded-2xl border border-white/5 bg-slate-900">
              <SmartImage
                src={images[0] ?? null}
                alt={item.title || "Publicação"}
                category={item.category}
                specialKind={specialAction?.kind ?? null}
                placeholderLabel={
                  specialAction ? specialAction.label : item.category || "Sem imagem"
                }
                className="absolute inset-0 h-full w-full object-cover object-center transition duration-300 group-hover:scale-[1.03]"
              />
              {relativeTime && (
                <span className="absolute left-2 top-2 inline-flex items-center gap-1 rounded-full bg-black/75 px-2.5 py-0.5 text-[11px] font-semibold text-white backdrop-blur-sm">
                  <Clock className="h-3 w-3" aria-hidden="true" />
                  {relativeTime}
                </span>
              )}
              {showPriceOnRequest && (
                <span className="absolute bottom-2 left-2 rounded-full bg-amber-500/95 px-2.5 py-0.5 text-[11px] font-extrabold text-slate-950 shadow">
                  Sob consulta
                </span>
              )}
              {isWanted && !showPriceOnRequest && (
                <span className="absolute bottom-2 left-2 rounded-full bg-konexao-primary/95 px-2.5 py-0.5 text-[10px] font-extrabold uppercase tracking-wide text-white">
                  Procura-se
                </span>
              )}
            </div>
          )}
        </Link>
      )}

      {/* 3. CORPO: Preço (produtos) + Título + Descrição expansível inline */}
      <div className="space-y-1.5">
        {isProduct && !showPriceOnRequest && priceValue > 0 && (
          <div className="flex flex-wrap items-center gap-2">
            <span className="text-lg font-extrabold text-konexao-accent">
              {priceText}
            </span>
            {item.is_negotiable && (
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
          <div>
            <p
              className={
                expanded
                  ? "whitespace-pre-line text-sm leading-relaxed text-slate-300"
                  : "line-clamp-3 text-sm leading-relaxed text-slate-300"
              }
            >
              {cleanDesc}
            </p>
            {isLongDesc && (
              <button
                type="button"
                onClick={() => setExpanded((prev) => !prev)}
                className="mt-1 inline-flex items-center gap-1 text-sm font-semibold text-indigo-400 transition hover:text-indigo-300"
              >
                <span>{expanded ? "Ver menos" : "Ver mais"}</span>
                {expanded ? (
                  <ChevronUp className="h-4 w-4" aria-hidden="true" />
                ) : (
                  <ChevronDown className="h-4 w-4" aria-hidden="true" />
                )}
              </button>
            )}
          </div>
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

      {/* 4. RODAPÉ: 👁 views | [Comentar] | [Contactar STORE/COMPANY] | 😊 Reagir N | ⋮ */}
      <div className="flex flex-wrap items-center justify-between gap-2 border-t border-white/10 pt-3 text-xs text-slate-400">
        <div className="flex min-w-0 flex-wrap items-center gap-2">
          <span className="inline-flex items-center gap-1 font-semibold" title="Visualizações">
            <Eye className="h-3.5 w-3.5" aria-hidden="true" />
            {viewsCount}
          </span>

          <button
            type="button"
            onClick={() =>
              openCommentsSheet({
                itemId: item.id,
                kind: isProduct ? "product" : "post",
                commentsCount,
              })
            }
            className="inline-flex min-h-[34px] items-center gap-1.5 rounded-full border border-white/20 px-3 text-xs font-semibold text-slate-100 transition hover:border-konexao-primary hover:bg-konexao-primary/15"
          >
            <MessageCircle className="h-3.5 w-3.5" aria-hidden="true" />
            <span>Comentar{commentsCount > 0 ? ` (${commentsCount})` : ""}</span>
          </button>

          {isCommercial && whatsappUrl && (
            <a
              href={whatsappUrl}
              target="_blank"
              rel="noopener noreferrer"
              className="inline-flex min-h-[34px] items-center gap-1.5 rounded-full bg-orange-500 px-3 text-xs font-bold text-white shadow-sm transition hover:bg-orange-400"
            >
              <Phone className="h-3.5 w-3.5" aria-hidden="true" />
              <span>Contactar</span>
            </a>
          )}
        </div>

        <div className="flex shrink-0 items-center gap-1">
          <button
            type="button"
            disabled={reacting}
            onClick={() => void handleReactClick()}
            className={`inline-flex min-h-[34px] items-center gap-1 rounded-full px-2.5 text-xs font-semibold transition ${
              reacted
                ? "bg-amber-500/20 text-amber-300"
                : "text-slate-200 hover:bg-white/10"
            } disabled:opacity-60`}
            title={
              isProduct
                ? "Reagir a este anúncio"
                : "Reagir no app Konexão"
            }
          >
            <Smile className="h-3.5 w-3.5 text-amber-400" aria-hidden="true" />
            <span>Reagir{reactionsCount > 0 ? ` ${reactionsCount}` : ""}</span>
          </button>

          <CardActionsMenu
            itemId={item.id}
            kind={isProduct ? "product" : "post"}
            itemHref={itemHref}
            title={item.title || authorName}
            description={cleanDesc}
            authorName={authorName}
          />
        </div>
      </div>
    </article>
  );
}
