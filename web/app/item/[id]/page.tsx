import type { Metadata } from "next";
import Link from "next/link";
import { notFound } from "next/navigation";
import {
  ArrowLeft,
  Bot,
  CheckCircle2,
  Eye,
  MapPin,
  MessageCircle,
  Phone,
  Smile,
  Users,
  Zap,
} from "lucide-react";
import APKActionButton from "@/components/APKActionButton";
import CommentsTriggerButton from "@/components/CommentsTriggerButton";
import ProductGallery from "@/components/ProductGallery";
import ShareButton from "@/components/ShareButton";
import { SmartAvatar } from "@/components/SmartImage";
import {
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
  slugFromCategory,
} from "@/lib/format";
import {
  fetchCommentsForItem,
  fetchSellerByIdentifier,
  fetchUnifiedItemById,
} from "@/lib/supabase";

export const dynamic = "force-dynamic";
export const revalidate = 0;

interface UnifiedItemPageProps {
  params: {
    id: string;
  };
}

export async function generateMetadata({
  params,
}: UnifiedItemPageProps): Promise<Metadata> {
  const item = await fetchUnifiedItemById(decodeURIComponent(params.id));
  if (!item) {
    return {
      title: "Publicação não encontrada — Konexão",
      description: "Este conteúdo já não está disponível na Konexão.",
    };
  }

  const isProduct = isProductItem(item);
  const priceText = formatKwanza(getUnifiedItemPrice(item), item.price_on_request);
  const locationText = getUnifiedItemLocation(item);
  const cleanDesc = cleanProductDescription(item.description);
  const { primaryImage } = extractUnifiedItemMedia(item);

  if (isProduct) {
    const desc =
      cleanDesc.slice(0, 155) ||
      `${item.title} disponível por ${priceText} em ${locationText}.`;
    return {
      title: `${item.title} — ${priceText}`,
      description: desc,
      openGraph: {
        title: `${item.title} — ${priceText} | Konexão`,
        description: desc,
        type: "website",
        images: primaryImage ? [{ url: primaryImage, alt: item.title }] : undefined,
      },
    };
  }

  const postTitle = item.title || cleanDesc.slice(0, 60) || "Publicação na Konexão";
  const authorName = item.author_name?.trim() || "Konexão";
  return {
    title: `${postTitle} — ${authorName}`,
    description: cleanDesc.slice(0, 160),
    openGraph: {
      title: `${postTitle} — ${authorName} | Konexão`,
      description: cleanDesc.slice(0, 160),
      type: "article",
      images: primaryImage ? [{ url: primaryImage, alt: postTitle }] : undefined,
    },
  };
}

export default async function UnifiedItemDetailPage({
  params,
}: UnifiedItemPageProps) {
  const itemId = decodeURIComponent(params.id);
  const item = await fetchUnifiedItemById(itemId);
  if (!item) {
    notFound();
  }

  const isProduct = isProductItem(item);
  const itemKind = isProduct ? "product" : "post";
  const sellerLookupIdentifier =
    item.author_id?.trim() ||
    (isCommercialAccount(item.account_type) ? item.seller_contact?.trim() || "" : "");

  const [sellerLookup, comments] = await Promise.all([
    sellerLookupIdentifier
      ? fetchSellerByIdentifier(sellerLookupIdentifier)
      : Promise.resolve({ seller: null, matchedBy: null }),
    fetchCommentsForItem(item.id, itemKind, 60),
  ]);

  const seller = sellerLookup.seller;
  const { images, specialAction } = extractUnifiedItemMedia(item);
  const locationText = getUnifiedItemLocation(item);
  const cleanDesc = cleanProductDescription(item.description);
  const authorName =
    seller?.name?.trim() ||
    item.author_name?.trim() ||
    (isProduct ? "Vendedor Konexão" : "Membro Konexão");
  const authorAvatar =
    (seller?.avatar_path
      ? getUnifiedItemAuthorAvatar({
          author_avatar: seller.avatar_path,
          seller_avatar_path: null,
        })
      : null) || getUnifiedItemAuthorAvatar(item);
  const isVerified =
    seller?.bi_status === "VERIFIED" || getUnifiedItemVerified(item);
  const isHighlighted = isItemSponsoredOrFeatured(item);

  // Privacidade: apenas contas comerciais (STORE/COMPANY) expõem contacto direto
  const isCommercial = isCommercialAccount(seller?.account_type || item.account_type);
  const commercialContact = isCommercial
    ? seller?.contact?.trim() || item.seller_contact?.trim() || ""
    : "";

  const profileIdentifier = isCommercial
    ? commercialContact || seller?.device_id?.trim() || item.author_id?.trim() || ""
    : !item.is_seed
      ? seller?.device_id?.trim() || item.author_id?.trim() || ""
      : "";

  const authorProfileHref = profileIdentifier
    ? `/perfil/${encodeURIComponent(profileIdentifier)}`
    : null;

  const commentsCount = Math.max(comments.length, item.comments_count ?? 0);
  const reactionsCount = (item.likes_count ?? 0) + (item.fires_count ?? 0);
  const connectionsCount =
    seller?.connections_count ?? item.author_connections_count ?? 0;

  const commentsPreview = (
    <section className="rounded-2xl border border-white/10 bg-konexao-surface p-5 sm:p-6">
      <div className="flex flex-wrap items-center justify-between gap-3 border-b border-white/10 pb-4">
        <h2 className="text-lg font-extrabold text-white">
          Comentários ({commentsCount})
        </h2>
        <CommentsTriggerButton
          itemId={item.id}
          kind={itemKind}
          commentsCount={commentsCount}
          className="inline-flex min-h-[38px] items-center gap-1.5 rounded-full border border-white/20 px-4 text-xs font-semibold text-slate-100 transition hover:border-konexao-primary hover:bg-konexao-primary/15"
        >
          <MessageCircle className="h-3.5 w-3.5" aria-hidden="true" />
          <span>Comentar</span>
        </CommentsTriggerButton>
      </div>

      {comments.length === 0 ? (
        <p className="mt-4 text-sm text-slate-400">
          Ainda não há comentários nesta publicação.
        </p>
      ) : (
        <div className="mt-4 space-y-3">
          {comments.slice(0, 3).map((c) => (
            <div
              key={c.id}
              className="flex gap-3 rounded-2xl border border-white/10 bg-black/25 p-3.5"
            >
              <div className="flex h-9 w-9 shrink-0 items-center justify-center overflow-hidden rounded-full border border-white/10 bg-konexao-primary/25 text-xs font-bold text-white">
                <SmartAvatar name={c.author_name || "U"} />
              </div>
              <div className="min-w-0 flex-1">
                <div className="flex items-center justify-between gap-2">
                  <span className="truncate text-xs font-bold text-white sm:text-sm">
                    {c.author_name}
                  </span>
                  <span className="shrink-0 text-[11px] text-slate-400">
                    {formatRelativeTime(c.created_at)}
                  </span>
                </div>
                <p className="mt-1 text-sm leading-relaxed text-slate-200">{c.text}</p>
              </div>
            </div>
          ))}

          {comments.length > 3 && (
            <CommentsTriggerButton
              itemId={item.id}
              kind={itemKind}
              commentsCount={commentsCount}
              className="inline-flex min-h-[40px] w-full items-center justify-center rounded-xl border border-white/15 bg-white/5 px-4 text-xs font-semibold text-indigo-300 transition hover:border-konexao-primary hover:bg-konexao-primary/15"
            >
              Ver todos os {commentsCount} comentários
            </CommentsTriggerButton>
          )}
        </div>
      )}
    </section>
  );

  const badgePills = (
    <div className="flex flex-wrap items-center gap-1.5">
      {isCommercial ? (
        <span className="inline-flex items-center rounded-md border border-orange-500/30 bg-orange-500/20 px-2.5 py-0.5 text-[11px] font-bold text-orange-400">
          Loja Oficial
        </span>
      ) : (
        isVerified && (
          <span className="inline-flex items-center rounded-md border border-blue-500/30 bg-blue-500/20 px-2.5 py-0.5 text-[11px] font-bold text-blue-400">
            Verificado
          </span>
        )
      )}
      {isHighlighted && (
        <span
          className="inline-flex items-center gap-1 rounded-md border border-amber-500/30 bg-amber-500/20 px-2 py-0.5 text-[11px] font-bold text-amber-400"
          title="Publicação em destaque"
        >
          <Zap className="h-3 w-3" aria-hidden="true" />
          Destaque
        </span>
      )}
    </div>
  );

  if (isProduct) {
    const priceValue = getUnifiedItemPrice(item);
    const priceText = formatKwanza(priceValue, item.price_on_request);
    const isWanted = (item.post_mode || "").trim().toUpperCase() === "WANTED";
    const whatsappUrl = isCommercial
      ? buildWhatsAppUrl(
          commercialContact,
          `Olá, vi o seu anúncio no Konexão: ${item.title}`
        )
      : null;

    return (
      <div className="mx-auto max-w-6xl px-3 py-6 sm:px-6 sm:py-8">
        <div className="mb-5 flex items-center gap-2 text-xs text-slate-400 sm:text-sm">
          <Link href="/" className="transition hover:text-white">
            Início
          </Link>
          <span>/</span>
          {item.category && (
            <>
              <Link
                href={`/categoria/${slugFromCategory(item.category)}`}
                className="transition hover:text-white"
              >
                {item.category}
              </Link>
              <span>/</span>
            </>
          )}
          <span className="truncate text-slate-200">{item.title}</span>
        </div>

        <div className="grid gap-6 lg:grid-cols-12">
          {/* Coluna Esquerda: Galeria interativa */}
          <div className="space-y-4 lg:col-span-7">
            <ProductGallery
              images={images}
              title={item.title}
              category={item.category}
              specialKind={specialAction?.kind ?? null}
              placeholderLabel={
                specialAction
                  ? "Conteúdo multimédia disponível no aplicativo"
                  : item.category || "Sem imagem"
              }
            />

            {specialAction && (
              <APKActionButton
                context="publish"
                className="flex w-full items-center justify-center gap-2 rounded-2xl border border-konexao-primary/50 bg-konexao-primary/20 px-5 py-3.5 text-sm font-bold text-white transition hover:bg-konexao-primary/35"
              >
                {specialAction.label}
              </APKActionButton>
            )}
          </div>

          {/* Coluna Direita: Detalhes + Anunciante */}
          <div className="space-y-5 lg:col-span-5">
            <div className="rounded-2xl border border-white/10 bg-konexao-surface p-5 sm:p-6">
              <div className="flex flex-wrap items-center gap-2">
                {item.category && (
                  <Link
                    href={`/categoria/${slugFromCategory(item.category)}`}
                    className="rounded-full border border-white/15 bg-white/5 px-3 py-1 text-xs font-semibold text-slate-200 transition hover:border-konexao-primary"
                  >
                    {item.category}
                  </Link>
                )}
                {isWanted && (
                  <span className="rounded-full bg-konexao-primary px-3 py-1 text-xs font-bold text-white">
                    Procura-se
                  </span>
                )}
                {item.is_negotiable && !item.price_on_request && priceValue > 0 && (
                  <span className="rounded-full border border-konexao-accent/40 bg-konexao-accent/15 px-3 py-1 text-xs font-bold text-konexao-accent">
                    Negociável
                  </span>
                )}
                {badgePills}
              </div>

              <h1 className="mt-4 text-2xl font-extrabold leading-tight text-white">
                {item.title}
              </h1>

              {item.price_on_request ? (
                <span className="mt-3 inline-flex rounded-full bg-amber-500/20 px-3 py-1 text-base font-extrabold text-amber-400">
                  Sob consulta
                </span>
              ) : (
                <p className="mt-3 text-2xl font-black text-konexao-accent sm:text-3xl">
                  {priceText}
                </p>
              )}

              {/* Botão Contactar grande abaixo do título/preço para STORE/COMPANY */}
              <div className="mt-5 flex flex-col gap-2.5 sm:flex-row">
                {isCommercial && whatsappUrl ? (
                  <a
                    href={whatsappUrl}
                    target="_blank"
                    rel="noopener noreferrer"
                    className="inline-flex min-h-[48px] flex-1 items-center justify-center gap-2 rounded-xl bg-orange-500 px-5 py-3 text-sm font-extrabold text-white shadow-lg shadow-orange-500/20 transition hover:bg-orange-400"
                  >
                    <Phone className="h-4 w-4" aria-hidden="true" />
                    <span>Contactar</span>
                  </a>
                ) : (
                  <APKActionButton
                    context="chat"
                    className="inline-flex min-h-[48px] flex-1 items-center justify-center gap-2 rounded-xl bg-konexao-accent px-5 py-3 text-sm font-extrabold text-slate-950 shadow-lg shadow-konexao-accent/20 transition hover:brightness-110"
                  >
                    <MessageCircle className="h-4 w-4" aria-hidden="true" />
                    <span>{isWanted ? "Responder no app" : "Conversar"}</span>
                  </APKActionButton>
                )}

                <ShareButton
                  title={`${item.title} — ${priceText}`}
                  text={cleanDesc.slice(0, 120)}
                  className="min-h-[48px]"
                />
              </div>

              <div className="mt-4 flex flex-wrap items-center gap-3 text-xs text-slate-300 sm:text-sm">
                <span className="inline-flex items-center gap-1">
                  <MapPin className="h-4 w-4 text-slate-400" aria-hidden="true" />
                  {locationText}
                </span>
                <span className="inline-flex items-center gap-1 text-slate-400">
                  <Eye className="h-4 w-4" aria-hidden="true" />
                  {item.views_count ?? 0}
                </span>
                <CommentsTriggerButton
                  itemId={item.id}
                  kind="product"
                  commentsCount={commentsCount}
                  className="inline-flex items-center gap-1 font-semibold text-slate-200 transition hover:text-konexao-primary"
                >
                  <MessageCircle className="h-4 w-4" aria-hidden="true" />
                  <span>Comentar ({commentsCount})</span>
                </CommentsTriggerButton>
              </div>

              <div className="mt-5 border-t border-white/10 pt-5">
                <h2 className="text-xs font-bold uppercase tracking-wider text-slate-400">
                  Descrição
                </h2>
                <p className="mt-2 whitespace-pre-line text-sm leading-relaxed text-slate-200">
                  {cleanDesc || "Sem descrição adicional fornecida pelo anunciante."}
                </p>
              </div>
            </div>

            {/* Info do Anunciante */}
            <div className="rounded-2xl border border-white/10 bg-konexao-surface p-5 sm:p-6">
              <h2 className="text-xs font-bold uppercase tracking-wider text-slate-400">
                Anunciante
              </h2>

              <div className="mt-4 flex items-center gap-3.5">
                <div className="relative flex h-14 w-14 shrink-0 items-center justify-center overflow-hidden rounded-full border border-konexao-primary/50 bg-konexao-primary/20 text-lg font-extrabold text-white">
                  <SmartAvatar src={authorAvatar} name={authorName} />
                </div>

                <div className="min-w-0 flex-1 space-y-1">
                  <div className="flex items-center justify-between gap-2">
                    <div className="flex min-w-0 items-center gap-1.5">
                      <p className="truncate text-base font-bold text-white">
                        {authorName}
                      </p>
                      {isVerified && (
                        <CheckCircle2
                          className="h-4 w-4 shrink-0 text-blue-400"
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
                    </div>
                  </div>

                  <div className="flex items-center justify-between gap-2 text-xs text-slate-400">
                    <span className="inline-flex min-w-0 items-center gap-1">
                      <MapPin className="h-3.5 w-3.5 shrink-0" aria-hidden="true" />
                      <span className="truncate">{locationText}</span>
                    </span>
                    {connectionsCount > 0 && (
                      <span className="inline-flex shrink-0 items-center gap-1">
                        <Users className="h-3.5 w-3.5 shrink-0" aria-hidden="true" />
                        {connectionsCount}{" "}
                        {connectionsCount === 1 ? "conexão" : "conexões"}
                      </span>
                    )}
                  </div>

                  {seller?.bio && (
                    <p className="mt-2 line-clamp-2 text-xs text-slate-300">
                      {seller.bio}
                    </p>
                  )}
                </div>
              </div>

              {authorProfileHref && (
                <Link
                  href={authorProfileHref}
                  className="mt-5 inline-flex min-h-[42px] w-full items-center justify-center rounded-xl border border-white/15 bg-white/5 px-4 py-2 text-sm font-semibold text-white transition hover:border-konexao-primary hover:bg-konexao-primary/15"
                >
                  Ver perfil e publicações
                </Link>
              )}
            </div>
          </div>
        </div>

        <div className="mt-8">{commentsPreview}</div>
      </div>
    );
  }

  // kind === "post"
  const authorBlock = (
    <div className="flex min-w-0 flex-1 items-center gap-3.5">
      <div className="relative flex h-12 w-12 shrink-0 items-center justify-center overflow-hidden rounded-full border-2 border-konexao-primary/50 bg-konexao-primary/20 text-lg font-black text-white">
        <SmartAvatar src={authorAvatar} name={authorName} />
      </div>
      <div className="min-w-0 flex-1 space-y-1">
        <div className="flex items-center justify-between gap-2">
          <div className="flex min-w-0 items-center gap-1.5">
            <h2 className="truncate text-base font-extrabold text-white sm:text-lg">
              {authorName}
            </h2>
            {isVerified && (
              <CheckCircle2
                className="h-4 w-4 shrink-0 text-blue-400"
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

          <div className="shrink-0">{badgePills}</div>
        </div>

        <div className="flex items-center justify-between gap-2 text-xs text-slate-400">
          <span className="inline-flex min-w-0 items-center gap-1">
            <MapPin className="h-3.5 w-3.5 shrink-0" aria-hidden="true" />
            <span className="truncate">{locationText}</span>
          </span>
          {connectionsCount > 0 && (
            <span className="inline-flex shrink-0 items-center gap-1">
              <Users className="h-3.5 w-3.5 shrink-0" aria-hidden="true" />
              {connectionsCount}{" "}
              {connectionsCount === 1 ? "conexão" : "conexões"}
            </span>
          )}
        </div>
      </div>
    </div>
  );

  return (
    <div className="mx-auto max-w-3xl px-3 py-6 sm:px-6 sm:py-8">
      <div className="mb-5 flex items-center gap-2 text-xs text-slate-400 sm:text-sm">
        <Link
          href="/"
          className="inline-flex items-center gap-1 transition hover:text-white"
        >
          <ArrowLeft className="h-3.5 w-3.5" aria-hidden="true" />
          <span>Voltar ao feed</span>
        </Link>
        {item.category && (
          <>
            <span>/</span>
            <Link
              href={`/categoria/${slugFromCategory(item.category)}`}
              className="transition hover:text-white"
            >
              {item.category}
            </Link>
          </>
        )}
      </div>

      <article className="overflow-hidden rounded-2xl border border-white/10 bg-konexao-surface p-5 shadow-xl sm:p-7">
        <div className="flex items-center border-b border-white/10 pb-5">
          {authorProfileHref ? (
            <Link
              href={authorProfileHref}
              className="flex min-w-0 flex-1 transition hover:opacity-85"
              title={`Ver perfil de ${authorName}`}
            >
              {authorBlock}
            </Link>
          ) : (
            authorBlock
          )}
        </div>

        {item.title && (
          <h1 className="mt-5 text-2xl font-extrabold tracking-tight text-white sm:text-3xl">
            {item.title}
          </h1>
        )}

        {images.length > 0 && (
          <div className="mt-5">
            <ProductGallery
              images={images}
              title={item.title || "Publicação"}
              category={item.category}
            />
          </div>
        )}

        <div className="mt-5 whitespace-pre-line text-sm leading-relaxed text-slate-200 sm:text-base">
          {cleanDesc}
        </div>

        <div className="mt-7 flex flex-wrap items-center justify-between gap-3 border-t border-white/10 pt-5 text-xs text-slate-400 sm:text-sm">
          <div className="flex flex-wrap items-center gap-3">
            <span className="inline-flex items-center gap-1 font-semibold text-white">
              <Eye className="h-4 w-4" aria-hidden="true" />
              {item.views_count ?? 0}
            </span>
            <CommentsTriggerButton
              itemId={item.id}
              kind="post"
              commentsCount={commentsCount}
              className="inline-flex min-h-[38px] items-center gap-1.5 rounded-full border border-white/20 px-3.5 text-xs font-semibold text-slate-100 transition hover:border-konexao-primary hover:bg-konexao-primary/15"
            >
              <MessageCircle className="h-3.5 w-3.5" aria-hidden="true" />
              <span>Comentar ({commentsCount})</span>
            </CommentsTriggerButton>
            <APKActionButton
              context="chat"
              className="inline-flex min-h-[38px] items-center gap-1 rounded-full px-3 text-xs font-semibold text-slate-200 transition hover:bg-white/10"
            >
              <Smile className="h-4 w-4 text-amber-400" aria-hidden="true" />
              <span>Reagir{reactionsCount > 0 ? ` ${reactionsCount}` : ""}</span>
            </APKActionButton>
          </div>

          <ShareButton
            title={item.title || `Publicação de ${authorName}`}
            text={cleanDesc.slice(0, 120)}
          />
        </div>
      </article>

      <div className="mt-6">{commentsPreview}</div>
    </div>
  );
}
