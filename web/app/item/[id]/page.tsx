import type { Metadata } from "next";
import Image from "next/image";
import Link from "next/link";
import { notFound } from "next/navigation";
import ShareButton from "@/components/ShareButton";
import {
  APP_DOWNLOAD_URL,
  buildTelHref,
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
  const { images, primaryImage, specialAction } = extractUnifiedItemMedia(item);
  const locationText = getUnifiedItemLocation(item);
  const cleanDesc = cleanProductDescription(item.description);
  const authorName =
    seller?.name?.trim() ||
    item.author_name?.trim() ||
    (isProduct ? "Vendedor Konexão" : "Membro Konexão");
  const authorAvatar =
    (seller?.avatar_path ? getUnifiedItemAuthorAvatar({ author_avatar: seller.avatar_path, seller_avatar_path: null }) : null) ||
    getUnifiedItemAuthorAvatar(item);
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

  if (isProduct) {
    const priceValue = getUnifiedItemPrice(item);
    const priceText = formatKwanza(priceValue, item.price_on_request);
    const isWanted = (item.post_mode || "").trim().toUpperCase() === "WANTED";
    const telHref = isCommercial ? buildTelHref(commercialContact) : null;
    const whatsappUrl = isCommercial
      ? buildWhatsAppUrl(
          commercialContact,
          `Olá! Vi "${item.title}" (${priceText}) na Konexão.`
        )
      : null;

    return (
      <div className="mx-auto max-w-6xl px-4 py-8 sm:px-6 sm:py-10">
        <div className="mb-6 flex items-center gap-2 text-xs text-slate-400 sm:text-sm">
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

        <div className="grid gap-8 lg:grid-cols-12">
          {/* Coluna Esquerda: Imagem principal + Galeria */}
          <div className="space-y-4 lg:col-span-7">
            <div className="relative aspect-[4/3] w-full overflow-hidden rounded-3xl border border-white/10 bg-konexao-surface/70">
              {primaryImage ? (
                <Image
                  src={primaryImage}
                  alt={item.title}
                  fill
                  unoptimized
                  priority
                  sizes="(max-width: 1024px) 100vw, 60vw"
                  className="object-cover object-center"
                />
              ) : (
                <div className="flex h-full w-full flex-col items-center justify-center gap-3 bg-gradient-to-br from-konexao-surface via-slate-900 to-konexao-bg p-6 text-center">
                  <div className="flex h-16 w-16 items-center justify-center rounded-2xl border border-white/15 bg-white/5 text-konexao-primary">
                    <svg className="h-8 w-8" viewBox="0 0 24 24" fill="none" stroke="currentColor" strokeWidth="1.8" aria-hidden="true">
                      <rect x="3" y="5" width="18" height="14" rx="2" />
                      <circle cx="8.5" cy="10.5" r="1.5" />
                      <path d="M21 15l-5-5L5 19" />
                    </svg>
                  </div>
                  <p className="text-sm font-semibold text-slate-300">
                    {specialAction
                      ? "Conteúdo multimédia disponível no aplicativo"
                      : "Sem imagem pré-visualizável"}
                  </p>
                </div>
              )}
            </div>

            {specialAction && (
              <a
                href={APP_DOWNLOAD_URL}
                target="_blank"
                rel="noopener noreferrer"
                className="flex w-full items-center justify-center gap-2 rounded-2xl border border-konexao-primary/50 bg-konexao-primary/20 px-5 py-3.5 text-sm font-bold text-white transition hover:bg-konexao-primary/35"
              >
                {specialAction.label}
              </a>
            )}

            {images.length > 1 && (
              <div className="grid grid-cols-4 gap-3 sm:grid-cols-5">
                {images.map((imgUrl, index) => (
                  <a
                    key={`${imgUrl}-${index}`}
                    href={imgUrl}
                    target="_blank"
                    rel="noopener noreferrer"
                    className="relative aspect-square overflow-hidden rounded-xl border border-white/10 bg-konexao-surface/60 transition hover:border-konexao-primary"
                  >
                    <Image
                      src={imgUrl}
                      alt={`${item.title} — foto ${index + 1}`}
                      fill
                      unoptimized
                      sizes="120px"
                      className="object-cover"
                    />
                  </a>
                ))}
              </div>
            )}
          </div>

          {/* Coluna Direita: Detalhes + Anunciante */}
          <div className="space-y-6 lg:col-span-5">
            <div className="rounded-3xl border border-white/10 bg-konexao-surface/70 p-6">
              <div className="flex flex-wrap items-center gap-2">
                {item.category && (
                  <span className="rounded-full border border-white/15 bg-white/5 px-3 py-1 text-xs font-semibold text-slate-200">
                    {item.category}
                  </span>
                )}
                {isWanted && (
                  <span className="rounded-full bg-indigo-500/80 px-3 py-1 text-xs font-bold text-white">
                    O que procuras
                  </span>
                )}
                {isHighlighted && (
                  <span className="rounded-full bg-amber-500/90 px-3 py-1 text-xs font-extrabold text-slate-950">
                    Destaque
                  </span>
                )}
                {item.is_negotiable && !item.price_on_request && priceValue > 0 && (
                  <span className="rounded-full border border-konexao-accent/40 bg-konexao-accent/15 px-3 py-1 text-xs font-bold text-konexao-accent">
                    Negociável
                  </span>
                )}
              </div>

              <h1 className="mt-4 text-2xl font-extrabold leading-tight text-white sm:text-3xl">
                {item.title}
              </h1>

              <p className="mt-3 text-2xl font-black text-konexao-accent sm:text-3xl">
                {priceText}
              </p>

              <div className="mt-4 flex flex-wrap items-center gap-3 text-sm text-slate-300">
                <span>📍 {locationText}</span>
                {(item.views_count ?? 0) > 0 && (
                  <span className="text-slate-400">
                    • 👁️ {item.views_count} visualizações
                  </span>
                )}
              </div>

              <div className="mt-6 border-t border-white/10 pt-5">
                <h2 className="text-xs font-bold uppercase tracking-wider text-slate-400">
                  Descrição
                </h2>
                <p className="mt-2 whitespace-pre-line text-sm leading-relaxed text-slate-200">
                  {cleanDesc || "Sem descrição adicional fornecida pelo anunciante."}
                </p>
              </div>

              <div className="mt-6 space-y-3">
                {isCommercial && (telHref || whatsappUrl) && (
                  <div className="grid grid-cols-1 gap-2.5 sm:grid-cols-2">
                    {telHref && (
                      <a
                        href={telHref}
                        className="inline-flex min-h-[48px] items-center justify-center rounded-2xl border border-konexao-accent/50 bg-konexao-accent/15 px-4 py-3 text-sm font-extrabold text-konexao-accent transition hover:bg-konexao-accent/25"
                      >
                        📞 Ligar
                      </a>
                    )}
                    {whatsappUrl && (
                      <a
                        href={whatsappUrl}
                        target="_blank"
                        rel="noopener noreferrer"
                        className="inline-flex min-h-[48px] items-center justify-center rounded-2xl bg-emerald-500 px-4 py-3 text-sm font-extrabold text-slate-950 transition hover:brightness-110"
                      >
                        💬 WhatsApp
                      </a>
                    )}
                  </div>
                )}

                <div className="flex flex-col gap-2.5 sm:flex-row">
                  <a
                    href={APP_DOWNLOAD_URL}
                    target="_blank"
                    rel="noopener noreferrer"
                    className="inline-flex min-h-[48px] flex-1 items-center justify-center rounded-2xl bg-konexao-accent px-6 py-3.5 text-base font-extrabold text-slate-950 shadow-lg shadow-konexao-accent/25 transition hover:brightness-110"
                  >
                    {isWanted ? "Responder no app" : "Comprar / Contactar via app"}
                  </a>
                  <ShareButton
                    title={`${item.title} — ${priceText}`}
                    text={cleanDesc.slice(0, 120)}
                    className="min-h-[48px] rounded-2xl px-5"
                  />
                </div>

                <p className="text-center text-xs text-slate-400">
                  Converse com o anunciante diretamente no aplicativo Konexão Android.
                </p>
              </div>
            </div>

            {/* Info do Anunciante */}
            <div className="rounded-3xl border border-white/10 bg-konexao-surface/70 p-6">
              <h2 className="text-xs font-bold uppercase tracking-wider text-slate-400">
                Anunciante
              </h2>

              <div className="mt-4 flex items-center gap-4">
                <div className="relative flex h-14 w-14 shrink-0 items-center justify-center overflow-hidden rounded-full border border-konexao-primary/50 bg-konexao-primary/20 text-lg font-extrabold text-white">
                  {authorAvatar ? (
                    <Image
                      src={authorAvatar}
                      alt={authorName}
                      fill
                      unoptimized
                      sizes="56px"
                      className="object-cover"
                    />
                  ) : (
                    <span>{authorName.charAt(0).toUpperCase()}</span>
                  )}
                </div>

                <div className="min-w-0 flex-1">
                  <div className="flex flex-wrap items-center gap-2">
                    <p className="truncate text-base font-bold text-white">
                      {authorName}
                    </p>
                    {isVerified && (
                      <span className="inline-flex items-center rounded-full border border-sky-400/40 bg-sky-500/15 px-2.5 py-0.5 text-[11px] font-bold text-sky-300">
                        ✓ Verificado
                      </span>
                    )}
                  </div>

                  <p className="mt-0.5 text-xs text-slate-400">📍 {locationText}</p>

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

        {/* Comentários (somente leitura) */}
        <section className="mt-10 rounded-3xl border border-white/10 bg-konexao-surface/65 p-6">
          <div className="flex flex-wrap items-center justify-between gap-3 border-b border-white/10 pb-4">
            <h2 className="text-lg font-extrabold text-white">
              Comentários ({comments.length})
            </h2>
            <a
              href={APP_DOWNLOAD_URL}
              target="_blank"
              rel="noopener noreferrer"
              className="text-xs font-semibold text-konexao-primary transition hover:underline"
            >
              Comentar no app Konexão →
            </a>
          </div>

          {comments.length === 0 ? (
            <p className="mt-4 text-sm text-slate-400">
              Ainda não há comentários neste anúncio.
            </p>
          ) : (
            <ul className="mt-4 space-y-3">
              {comments.map((c) => {
                const dateText = formatDateLabel(c.created_at);
                return (
                  <li
                    key={c.id}
                    className={`rounded-2xl border border-white/10 bg-black/25 p-4 ${
                      c.parent_comment_id ? "ml-4 sm:ml-8 border-konexao-primary/30" : ""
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
                        {[c.author_location, dateText].filter(Boolean).join(" • ")}
                      </span>
                    </div>
                    <p className="mt-1.5 text-sm leading-relaxed text-slate-200">{c.text}</p>
                  </li>
                );
              })}
            </ul>
          )}
        </section>
      </div>
    );
  }

  // kind === "post"
  const authorBlock = (
    <div className="flex items-center gap-3.5">
      <div className="relative flex h-12 w-12 shrink-0 items-center justify-center overflow-hidden rounded-full border-2 border-konexao-primary/50 bg-konexao-primary/20 text-lg font-black text-white">
        {authorAvatar ? (
          <Image src={authorAvatar} alt={authorName} fill unoptimized sizes="48px" className="object-cover" />
        ) : (
          <span>{authorName.charAt(0).toUpperCase()}</span>
        )}
      </div>
      <div>
        <div className="flex items-center gap-1.5">
          <h2 className="text-base font-extrabold text-white sm:text-lg">{authorName}</h2>
          {isVerified && (
            <span className="text-xs font-bold text-sky-400" title="Conta Verificada">
              ✓
            </span>
          )}
        </div>
        <p className="text-xs text-slate-400">📍 {locationText}</p>
      </div>
    </div>
  );

  return (
    <div className="mx-auto max-w-4xl px-4 py-8 sm:px-6 sm:py-10">
      <div className="mb-6 flex items-center gap-2 text-xs text-slate-400 sm:text-sm">
        <Link href="/" className="transition hover:text-white">
          ← Voltar ao feed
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

      <article className="overflow-hidden rounded-3xl border border-white/10 bg-konexao-surface/75 p-6 shadow-2xl sm:p-8">
        <div className="flex flex-wrap items-center justify-between gap-4 border-b border-white/10 pb-6">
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
              <span className="rounded-full bg-amber-500/90 px-3 py-1 text-xs font-extrabold text-slate-950">
                Destaque
              </span>
            )}
            {(item.is_seed || item.author_badge || item.category) && (
              <span className="rounded-full border border-indigo-500/40 bg-indigo-500/15 px-3 py-1 text-xs font-semibold text-indigo-300">
                {item.is_seed ? "🤖 Agente IA" : item.author_badge || item.category}
              </span>
            )}
          </div>
        </div>

        {item.title && (
          <h1 className="mt-6 text-2xl font-extrabold tracking-tight text-white sm:text-3xl">
            {item.title}
          </h1>
        )}

        {images.length > 0 && (
          <div className="mt-6 grid grid-cols-1 gap-4 sm:grid-cols-2">
            {images.map((imgUrl, idx) => (
              <div
                key={`${imgUrl}-${idx}`}
                className="relative aspect-[4/3] w-full overflow-hidden rounded-2xl border border-white/10 bg-black/50"
              >
                <Image
                  src={imgUrl}
                  alt={`${item.title || "Publicação"} - Imagem ${idx + 1}`}
                  fill
                  unoptimized
                  sizes="(max-width: 768px) 100vw, 50vw"
                  className="object-cover"
                />
              </div>
            ))}
          </div>
        )}

        <div className="mt-6 whitespace-pre-line text-sm leading-relaxed text-slate-200 sm:text-base">
          {cleanDesc}
        </div>

        <div className="mt-8 flex flex-wrap items-center justify-between gap-4 border-t border-white/10 pt-6 text-xs text-slate-400 sm:text-sm">
          <div className="flex items-center gap-5">
            <span className="flex items-center gap-1 font-semibold text-white">
              👍 {item.likes_count ?? 0} reações
            </span>
            <span className="flex items-center gap-1 font-semibold text-white">
              💬 {item.comments_count ?? comments.length} comentários
            </span>
            <span className="flex items-center gap-1 font-semibold text-white">
              👁️ {item.views_count ?? 0} visualizações
            </span>
          </div>

          <div className="flex flex-wrap items-center gap-3">
            <ShareButton
              title={item.title || `Publicação de ${authorName}`}
              text={cleanDesc.slice(0, 120)}
            />
            <a
              href={APP_DOWNLOAD_URL}
              target="_blank"
              rel="noopener noreferrer"
              className="inline-flex min-h-[44px] items-center justify-center rounded-xl bg-konexao-primary px-5 py-2.5 text-xs font-extrabold text-white shadow-lg shadow-konexao-primary/25 transition hover:brightness-110 sm:text-sm"
            >
              Ver no app Konexão
            </a>
          </div>
        </div>
      </article>

      {/* Comentários (somente leitura) */}
      <section className="mt-8 rounded-3xl border border-white/10 bg-konexao-surface/65 p-6">
        <div className="flex flex-wrap items-center justify-between gap-3 border-b border-white/10 pb-4">
          <h2 className="text-lg font-extrabold text-white">
            Comentários ({comments.length})
          </h2>
          <a
            href={APP_DOWNLOAD_URL}
            target="_blank"
            rel="noopener noreferrer"
            className="text-xs font-semibold text-konexao-primary transition hover:underline"
          >
            Comentar no app Konexão →
          </a>
        </div>

        {comments.length === 0 ? (
          <p className="mt-4 text-sm text-slate-400">
            Ainda não há comentários nesta publicação.
          </p>
        ) : (
          <ul className="mt-4 space-y-3">
            {comments.map((c) => {
              const dateText = formatDateLabel(c.created_at);
              return (
                <li
                  key={c.id}
                  className={`rounded-2xl border border-white/10 bg-black/25 p-4 ${
                    c.parent_comment_id ? "ml-4 sm:ml-8 border-konexao-primary/30" : ""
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
                      {[c.author_location, dateText].filter(Boolean).join(" • ")}
                    </span>
                  </div>
                  <p className="mt-1.5 text-sm leading-relaxed text-slate-200">{c.text}</p>
                </li>
              );
            })}
          </ul>
        )}
      </section>
    </div>
  );
}
