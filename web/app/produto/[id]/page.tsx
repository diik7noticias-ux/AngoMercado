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
  extractProductMedia,
  formatKwanza,
  formatLocation,
  isCommercialAccount,
  resolveMediaUrl,
  slugFromCategory,
} from "@/lib/format";
import { fetchProductById, fetchSellerByContact } from "@/lib/supabase";

export const dynamic = "force-dynamic";
export const revalidate = 0;

interface ProductPageProps {
  params: {
    id: string;
  };
}

export async function generateMetadata({
  params,
}: ProductPageProps): Promise<Metadata> {
  const product = await fetchProductById(decodeURIComponent(params.id));
  if (!product) {
    return {
      title: "Produto não encontrado",
      description: "Este anúncio já não está disponível na Konexão.",
    };
  }

  const priceText = formatKwanza(product.price_kwanza, product.price_on_request);
  const cleanDesc =
    cleanProductDescription(product.description).slice(0, 155) ||
    `${product.title} disponível por ${priceText} em ${formatLocation(
      product.origin_municipality,
      product.origin_province,
      product.location
    )}.`;
  const { primaryImage } = extractProductMedia(product);

  return {
    title: `${product.title} — ${priceText}`,
    description: cleanDesc,
    openGraph: {
      title: `${product.title} — ${priceText} | Konexão`,
      description: cleanDesc,
      type: "website",
      images: primaryImage ? [{ url: primaryImage, alt: product.title }] : undefined,
    },
  };
}

export default async function ProductDetailPage({ params }: ProductPageProps) {
  const product = await fetchProductById(decodeURIComponent(params.id));
  if (!product) {
    notFound();
  }

  const seller = product.seller_contact
    ? await fetchSellerByContact(product.seller_contact)
    : null;

  const { images, primaryImage, specialAction } = extractProductMedia(product);
  const priceText = formatKwanza(product.price_kwanza, product.price_on_request);
  const locationText = formatLocation(
    product.origin_municipality,
    product.origin_province,
    product.location
  );
  const cleanDesc = cleanProductDescription(product.description);
  const sellerDisplayName =
    seller?.name?.trim() || product.seller_name?.trim() || "Vendedor Konexão";

  // Privacidade: apenas contas comerciais (STORE/COMPANY) expõem contacto direto e rota por contacto
  const isCommercial = isCommercialAccount(seller?.account_type || product.account_type);
  const commercialContact = isCommercial
    ? seller?.contact?.trim() || product.seller_contact?.trim() || ""
    : "";
  const telHref = isCommercial ? buildTelHref(commercialContact) : null;
  const whatsappUrl = isCommercial
    ? buildWhatsAppUrl(
        commercialContact,
        `Olá! Vi "${product.title}" (${priceText}) na Konexão.`
      )
    : null;
  const profileIdentifier = isCommercial
    ? commercialContact || seller?.device_id?.trim() || ""
    : seller?.device_id?.trim() || "";

  const isSellerVerified =
    seller?.bi_status === "VERIFIED" || Boolean(product.seller_verified);
  const sellerAvatar =
    resolveMediaUrl(seller?.avatar_path, "avatars") ||
    resolveMediaUrl(product.seller_avatar_path, "avatars");

  return (
    <div className="mx-auto max-w-6xl px-4 py-8 sm:px-6 sm:py-10">
      <div className="mb-6 flex items-center gap-2 text-xs text-slate-400 sm:text-sm">
        <Link href="/" className="transition hover:text-white">
          Início
        </Link>
        <span>/</span>
        {product.category && (
          <>
            <Link
              href={`/categoria/${slugFromCategory(product.category)}`}
              className="transition hover:text-white"
            >
              {product.category}
            </Link>
            <span>/</span>
          </>
        )}
        <span className="truncate text-slate-200">{product.title}</span>
      </div>

      <div className="grid gap-8 lg:grid-cols-12">
        {/* Coluna Esquerda: Imagem principal + Galeria */}
        <div className="space-y-4 lg:col-span-7">
          <div className="relative aspect-[4/3] w-full overflow-hidden rounded-3xl border border-white/10 bg-konexao-surface/70">
            {primaryImage ? (
              <Image
                src={primaryImage}
                alt={product.title}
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
                    alt={`${product.title} — foto ${index + 1}`}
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

        {/* Coluna Direita: Detalhes + Vendedor */}
        <div className="space-y-6 lg:col-span-5">
          <div className="rounded-3xl border border-white/10 bg-konexao-surface/70 p-6">
            <div className="flex flex-wrap items-center gap-2">
              {product.category && (
                <span className="rounded-full border border-white/15 bg-white/5 px-3 py-1 text-xs font-semibold text-slate-200">
                  {product.category}
                </span>
              )}
              {product.is_negotiable && !product.price_on_request && product.price_kwanza > 0 && (
                <span className="rounded-full border border-konexao-accent/40 bg-konexao-accent/15 px-3 py-1 text-xs font-bold text-konexao-accent">
                  Negociável
                </span>
              )}
            </div>

            <h1 className="mt-4 text-2xl font-extrabold leading-tight text-white sm:text-3xl">
              {product.title}
            </h1>

            <p className="mt-3 text-2xl font-black text-konexao-accent sm:text-3xl">
              {priceText}
            </p>

            <div className="mt-4 flex flex-wrap items-center gap-3 text-sm text-slate-300">
              <span>📍 {locationText}</span>
              {product.views_count > 0 && (
                <span className="text-slate-400">• 👁️ {product.views_count} visualizações</span>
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
                  Contactar via app
                </a>
                <ShareButton
                  title={`${product.title} — ${priceText}`}
                  text={cleanDesc.slice(0, 120)}
                  className="min-h-[48px] rounded-2xl px-5"
                />
              </div>

              <p className="text-center text-xs text-slate-400">
                Converse com o anunciante diretamente no aplicativo Konexão Android.
              </p>
            </div>
          </div>

          {/* Info do Vendedor */}
          <div className="rounded-3xl border border-white/10 bg-konexao-surface/70 p-6">
            <h2 className="text-xs font-bold uppercase tracking-wider text-slate-400">
              Anunciante
            </h2>

            <div className="mt-4 flex items-center gap-4">
              <div className="relative flex h-14 w-14 shrink-0 items-center justify-center overflow-hidden rounded-full border border-konexao-primary/50 bg-konexao-primary/20 text-lg font-extrabold text-white">
                {sellerAvatar ? (
                  <Image
                    src={sellerAvatar}
                    alt={sellerDisplayName}
                    fill
                    unoptimized
                    sizes="56px"
                    className="object-cover"
                  />
                ) : (
                  <span>{sellerDisplayName.charAt(0).toUpperCase()}</span>
                )}
              </div>

              <div className="min-w-0 flex-1">
                <div className="flex flex-wrap items-center gap-2">
                  <p className="truncate text-base font-bold text-white">
                    {sellerDisplayName}
                  </p>
                  {isSellerVerified && (
                    <span className="inline-flex items-center rounded-full border border-sky-400/40 bg-sky-500/15 px-2.5 py-0.5 text-[11px] font-bold text-sky-300">
                      ✓ Verificado
                    </span>
                  )}
                </div>

                <p className="mt-0.5 text-xs text-slate-400">
                  📍{" "}
                  {formatLocation(
                    seller?.origin_municipality ?? product.origin_municipality,
                    seller?.origin_province ?? product.origin_province,
                    locationText
                  )}
                </p>

                {seller?.bio && (
                  <p className="mt-2 line-clamp-2 text-xs text-slate-300">
                    {seller.bio}
                  </p>
                )}
              </div>
            </div>

            {profileIdentifier && (
              <Link
                href={`/perfil/${encodeURIComponent(profileIdentifier)}`}
                className="mt-5 inline-flex min-h-[42px] w-full items-center justify-center rounded-xl border border-white/15 bg-white/5 px-4 py-2 text-sm font-semibold text-white transition hover:border-konexao-primary hover:bg-konexao-primary/15"
              >
                Ver perfil e publicações
              </Link>
            )}
          </div>
        </div>
      </div>
    </div>
  );
}
