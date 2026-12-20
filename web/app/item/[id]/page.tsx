import type { Metadata } from "next";
import Link from "next/link";
import { notFound } from "next/navigation";
import {
  ArrowLeft,
  Bot,
  CheckCircle2,
  Eye,
  Flame,
  MapPin,
  MessageCircle,
  Zap,
} from "lucide-react";
import APKActionButton from "@/components/APKActionButton";
import ProductGallery from "@/components/ProductGallery";
import ShareButton from "@/components/ShareButton";
import { SmartAvatar } from "@/components/SmartImage";
import {
  buildWhatsAppUrl,
  cleanProductDescription,
  extractUnifiedItemMedia,
  formatDateLabel,
  formatKwanza,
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
  const sellerLookupIdentifier =
    item.author_id?.trim() ||
    (isCommercialAccount(item.account_type) ? item.seller_contact?.trim() || "" : "");

  const [sellerLookup, comments] = await Promise.all([
    sellerLookupIdentifier
      ? fetchSellerByIdentifier(sellerLookupIdentifier)
      : Promise.resolve({ seller: null, matchedBy: null }),
    fetchCommentsForItem(item.id, isProduct ? "product" : "post", 60),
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

  const commentsSection = (
    <section
      id="comentarios"
      className="scroll-mt-24 rounded-2xl border border-white/10 bg-konexao-surface p-5 sm:p-6"
    >
      <div className="flex flex-wrap items-center justify-between gap-3 border-b border-white/10 pb-4">
        <h2 className="text-lg font-extrabold text-white">
          Comentários ({comments.length})
        </h2>
        <APKActionButton
          context="chat"
          className="inline-flex items-center gap-1 text-xs font-semibold text-konexao-primary transition hover:underline"
        >
          <span>Comentar no app Konexão</span>
        </APKActionButton>
      </div>

      {comments.length === 0 ? (
        <p className="mt-4 text-sm text-slate-400">
          {isProduct
            ? "Ainda não há comentários neste anúncio."
            : "Ainda não há comentários nesta publicação."}
        </p>
      ) : (
        <ul className="mt-4 space-y-3">
          {comments.map((c) => {
            const dateText = formatDateLabel(c.created_at);
            return (
              <li
                key={c.id}
                className={`rounded-2xl border border-white/10 bg-black/25 p-4 ${
                  c.parent_comment_id ? "ml-4 border-konexao-primary/30 sm:ml-8" : ""
                }`}
              >
                <div className="flex flex-wrap items-center justify-between gap-2">
                  <div className="flex items-center gap-2">
                    <span className="text-xs font-bold text-white sm:text-sm">
                      {c.author_name}
                    </span>
                    {c.is_reply && (
                      <span className="rounded-full bg-konexao-primary/20 px-2 py-0.5 text-[10px] font-bold text-indigo-300">
                        Resposta
                      </span>
                    )}
                  </div>
                  <span className="text-[11px] text-slate-400">
                    {[c.author_location, dateText].filter(Boolean).join(" · ")}
                  </span>
                </div>
                <p className="mt-1.5 text-sm leading-relaxed text-slate-200">{c.text}</p>
              </li>
            );
          })}
        </ul>
      )}
    </section>
  );

  if (isProduct) {
    const priceValue = getUnifiedItemPrice(item);
    const priceText = formatKwanza(priceValue, item.price_on_request);
    const isWanted = (item.post_mode || "").trim().toUpperCase() === "WANTED";
    const whatsappUrl = isCommercial
      ? buildWhatsAppUrl(
          commercialContact,
          `Olá! Vi "${item.title}" (${priceText}) na Konexão.`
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
                {isHighlighted && (
                  <span className="inline-flex items-center gap-1 rounded-full bg-amber-500/90 px-3 py-1 text-xs font-extrabold text-slate-950">
                    <Zap className="h-3 w-3" aria-hidden="true" />
                    Destaque
                  </span>
                )}
                {item.is_negotiable && !item.price_on_request && priceValue > 0 && (
                  <span className="rounded-full border border-konexao-accent/40 bg-konexao-accent/15 px-3 py-1 text-xs font-bold text-konexao-accent">
                    Negociável
                  </span>
                )}
              </div>

              <h1 className="mt-4 text-2xl font-extrabold leading-tight text-white">
                {item.title}
              </h1>

              <p className="mt-3 text-2xl font-black text-konexao-accent sm:text-3xl">
                {priceText}
              </p>

              <div className="mt-4 flex flex-wrap items-center gap-3 text-xs text-slate-300 sm:text-sm">
                <span className="inline-flex items-center gap-1">
                  <MapPin className="h-4 w-4 text-slate-400" aria-hidden="true" />
                  {locationText}
                </span>
                <span className="inline-flex items-center gap-1 text-slate-400">
                  <Eye className="h-4 w-4" aria-hidden="true" />
                  {item.views_count ?? 0} visualizações
                </span>
              </div>

              <div className="mt-5 border-t border-white/10 pt-5">
                <h2 className="text-xs font-bold uppercase tracking-wider text-slate-400">
                  Descrição
                </h2>
                <p className="mt-2 whitespace-pre-line text-sm leading-relaxed text-slate-200">
                  {cleanDesc || "Sem descrição adicional fornecida pelo anunciante."}
                </p>
              </div>

              <div className="mt-6 space-y-2.5">
                <div className="flex flex-col gap-2.5 sm:flex-row">
                  {isCommercial && whatsappUrl ? (
                    <a
                      href={whatsappUrl}
                      target="_blank"
                      rel="noopener noreferrer"
                      className="inline-flex min-h-[48px] flex-1 items-center justify-center gap-2 rounded-xl bg-konexao-accent px-5 py-3 text-sm font-extrabold text-slate-950 shadow-lg shadow-konexao-accent/20 transition hover:brightness-110"
                    >
                      <MessageCircle className="h-4 w-4" aria-hidden="true" />
                      <span>WhatsApp</span>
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

                {!isCommercial && (
                  <p className="text-center text-xs text-slate-400">
                    Para proteger a privacidade, o contacto direto ocorre no app Konexão.
                  </p>
                )}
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

                <div className="min-w-0 flex-1">
                  <div className="flex flex-wrap items-center gap-1.5">
                    <p className="truncate text-base font-bold text-white">
                      {authorName}
                    </p>
                    {isVerified && (
                      <span className="inline-flex items-center gap-1 rounded-full border border-sky-400/40 bg-sky-500/15 px-2 py-0.5 text-[11px] font-bold text-sky-300">
                        <CheckCircle2 className="h-3 w-3" aria-hidden="true" />
                        Verificado
                      </span>
                    )}
                  </div>

                  <p className="mt-0.5 inline-flex items-center gap-1 text-xs text-slate-400">
                    <MapPin className="h-3.5 w-3.5" aria-hidden="true" />
                    {locationText}
                  </p>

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

        <div className="mt-8">{commentsSection}</div>
      </div>
    );
  }

  // kind === "post"
  const authorBlock = (
    <div className="flex items-center gap-3.5">
      <div className="relative flex h-12 w-12 shrink-0 items-center justify-center overflow-hidden rounded-full border-2 border-konexao-primary/50 bg-konexao-primary/20 text-lg font-black text-white">
        <SmartAvatar src={authorAvatar} name={authorName} />
      </div>
      <div>
        <div className="flex items-center gap-1.5">
          <h2 className="text-base font-extrabold text-white sm:text-lg">{authorName}</h2>
          {isVerified && (
            <CheckCircle2
              className="h-4 w-4 text-sky-400"
              aria-label="Conta Verificada"
            />
          )}
        </div>
        <p className="inline-flex items-center gap-1 text-xs text-slate-400">
          <MapPin className="h-3.5 w-3.5" aria-hidden="true" />
          {locationText}
        </p>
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
        <div className="flex flex-wrap items-center justify-between gap-4 border-b border-white/10 pb-5">
          {authorProfileHref ? (
            <Link
              href={authorProfileHref}
              className="transition hover:opacity-85"
              title={`Ver perfil de ${authorName}`}
            >
              {authorBlock}
            </Link>
          ) : (
            authorBlock
          )}

          <div className="flex flex-wrap items-center gap-2">
            {isHighlighted && (
              <span className="inline-flex items-center gap-1 rounded-full bg-amber-500/90 px-3 py-1 text-xs font-extrabold text-slate-950">
                <Zap className="h-3 w-3" aria-hidden="true" />
                Destaque
              </span>
            )}
            {(item.is_seed || item.author_badge || item.category) && (
              <span className="inline-flex items-center gap-1 rounded-full border border-indigo-500/40 bg-indigo-500/15 px-3 py-1 text-xs font-semibold text-indigo-300">
                {item.is_seed && <Bot className="h-3.5 w-3.5" aria-hidden="true" />}
                {item.is_seed ? "Agente IA" : item.author_badge || item.category}
              </span>
            )}
          </div>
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

        <div className="mt-7 flex flex-wrap items-center justify-between gap-4 border-t border-white/10 pt-5 text-xs text-slate-400 sm:text-sm">
          <div className="flex flex-wrap items-center gap-4">
            <span className="inline-flex items-center gap-1 font-semibold text-white">
              <Flame className="h-4 w-4 text-amber-400" aria-hidden="true" />
              {(item.likes_count ?? 0) + (item.fires_count ?? 0)} reações
            </span>
            <a
              href="#comentarios"
              className="inline-flex items-center gap-1 font-semibold text-white transition hover:text-konexao-primary"
            >
              <MessageCircle className="h-4 w-4" aria-hidden="true" />
              {item.comments_count ?? comments.length} comentários
            </a>
            <span className="inline-flex items-center gap-1 font-semibold text-white">
              <Eye className="h-4 w-4" aria-hidden="true" />
              {item.views_count ?? 0} visualizações
            </span>
          </div>

          <div className="flex flex-wrap items-center gap-2.5">
            <ShareButton
              title={item.title || `Publicação de ${authorName}`}
              text={cleanDesc.slice(0, 120)}
            />
            <APKActionButton
              context="chat"
              className="inline-flex min-h-[44px] items-center justify-center rounded-xl bg-konexao-primary px-5 py-2.5 text-xs font-extrabold text-white shadow-lg shadow-konexao-primary/25 transition hover:brightness-110 sm:text-sm"
            >
              Ver no app
            </APKActionButton>
          </div>
        </div>
      </article>

      <div className="mt-6">{commentsSection}</div>
    </div>
  );
}
