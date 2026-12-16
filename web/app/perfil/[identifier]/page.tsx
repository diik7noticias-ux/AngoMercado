import type { Metadata } from "next";
import Image from "next/image";
import { notFound } from "next/navigation";
import ProductGrid from "@/components/ProductGrid";
import FeedPostGrid from "@/components/FeedPostGrid";
import {
  APP_DOWNLOAD_URL,
  buildTelHref,
  buildWhatsAppUrl,
  formatLocation,
  isCommercialAccount,
  resolveMediaUrl,
} from "@/lib/format";
import {
  fetchFeedPostsByAuthor,
  fetchProductsBySellerContact,
  fetchSellerByIdentifier,
} from "@/lib/supabase";

export const dynamic = "force-dynamic";
export const revalidate = 0;

interface SellerProfilePageProps {
  params: {
    identifier: string;
  };
}

export async function generateMetadata({
  params,
}: SellerProfilePageProps): Promise<Metadata> {
  const identifier = decodeURIComponent(params.identifier);
  const { seller } = await fetchSellerByIdentifier(identifier);
  if (!seller) {
    return {
      title: "Perfil do Utilizador — Konexão",
      description: "Veja os anúncios e publicações deste utilizador na Konexão.",
    };
  }

  return {
    title: `${seller.name} — Perfil na Konexão`,
    description:
      seller.bio ||
      `Perfil e publicações de ${seller.name} em ${formatLocation(
        seller.origin_municipality,
        seller.origin_province
      )}.`,
  };
}

export default async function SellerProfilePage({
  params,
}: SellerProfilePageProps) {
  const rawIdentifier = decodeURIComponent(params.identifier);
  const { seller, matchedBy } = await fetchSellerByIdentifier(rawIdentifier);

  // Só pesquisamos publicações por device_id (nunca por telefone pessoal na URL)
  const targetDeviceId = seller?.device_id?.trim() || rawIdentifier;
  const commercialSellerContact =
    seller && isCommercialAccount(seller.account_type) && seller.contact?.trim()
      ? seller.contact.trim()
      : seller?.contact?.trim() || "";

  const [products, feedPosts] = await Promise.all([
    commercialSellerContact
      ? fetchProductsBySellerContact(commercialSellerContact)
      : Promise.resolve([]),
    fetchFeedPostsByAuthor(targetDeviceId),
  ]);

  if (!seller && feedPosts.length === 0) {
    notFound();
  }

  const displayName =
    seller?.name?.trim() ||
    products[0]?.seller_name?.trim() ||
    feedPosts[0]?.author_name?.trim() ||
    "Utilizador Konexão";
  const provinceText = formatLocation(
    seller?.origin_municipality ?? products[0]?.origin_municipality,
    seller?.origin_province ?? products[0]?.origin_province,
    feedPosts[0]?.author_location
  );
  const isVerified =
    seller?.bi_status === "VERIFIED" || Boolean(products[0]?.seller_verified);
  const avatarUrl =
    resolveMediaUrl(seller?.avatar_path, "avatars") ||
    resolveMediaUrl(products[0]?.seller_avatar_path, "avatars") ||
    resolveMediaUrl(feedPosts[0]?.author_avatar, "avatars");

  // Regra de privacidade:
  // - Quando identificado por device_id (ou conta PERSON), ESCONDER telefone na UI
  // - Quando identificado por contact e for STORE/COMPANY, mostrar telefone + WhatsApp
  const isCommercial = isCommercialAccount(seller?.account_type);
  const canShowCommercialPhone =
    matchedBy === "contact" && isCommercial && Boolean(seller?.contact?.trim());
  const publicPhone = canShowCommercialPhone ? seller!.contact.trim() : "";
  const telHref = canShowCommercialPhone ? buildTelHref(publicPhone) : null;
  const whatsappUrl = canShowCommercialPhone
    ? buildWhatsAppUrl(publicPhone, `Olá ${displayName}! Encontrei o seu perfil na Konexão.`)
    : null;

  return (
    <div className="mx-auto max-w-7xl px-4 py-8 sm:px-6 sm:py-10">
      <section className="rounded-3xl border border-white/10 bg-konexao-surface/75 p-6 sm:p-8">
        <div className="flex flex-col items-start justify-between gap-6 sm:flex-row sm:items-center">
          <div className="flex items-center gap-4 sm:gap-5">
            <div className="relative flex h-20 w-20 shrink-0 items-center justify-center overflow-hidden rounded-full border-2 border-konexao-primary bg-konexao-primary/20 text-2xl font-black text-white">
              {avatarUrl ? (
                <Image
                  src={avatarUrl}
                  alt={displayName}
                  fill
                  unoptimized
                  sizes="80px"
                  className="object-cover"
                />
              ) : (
                <span>{displayName.charAt(0).toUpperCase()}</span>
              )}
            </div>

            <div className="space-y-1.5">
              <div className="flex flex-wrap items-center gap-2.5">
                <h1 className="text-2xl font-extrabold text-white sm:text-3xl">
                  {displayName}
                </h1>
                {isVerified && (
                  <span className="inline-flex items-center rounded-full border border-sky-400/40 bg-sky-500/15 px-3 py-1 text-xs font-bold text-sky-300">
                    ✓ Conta Verificada
                  </span>
                )}
              </div>

              <p className="text-sm text-slate-300">📍 {provinceText}</p>

              {canShowCommercialPhone && publicPhone && (
                <p className="text-sm font-semibold text-konexao-accent">
                  📞 {publicPhone}
                </p>
              )}

              {seller?.bio && (
                <p className="max-w-2xl text-sm leading-relaxed text-slate-300">
                  {seller.bio}
                </p>
              )}
            </div>
          </div>

          <div className="flex flex-wrap items-center gap-2.5">
            {canShowCommercialPhone && telHref && (
              <a
                href={telHref}
                className="inline-flex min-h-[44px] shrink-0 items-center justify-center rounded-xl border border-konexao-accent/50 bg-konexao-accent/15 px-4 py-2.5 text-sm font-extrabold text-konexao-accent transition hover:bg-konexao-accent/25"
              >
                📞 Ligar
              </a>
            )}
            {canShowCommercialPhone && whatsappUrl && (
              <a
                href={whatsappUrl}
                target="_blank"
                rel="noopener noreferrer"
                className="inline-flex min-h-[44px] shrink-0 items-center justify-center rounded-xl bg-emerald-500 px-4 py-2.5 text-sm font-extrabold text-slate-950 transition hover:brightness-110"
              >
                💬 WhatsApp
              </a>
            )}
            <a
              href={APP_DOWNLOAD_URL}
              target="_blank"
              rel="noopener noreferrer"
              className="inline-flex min-h-[44px] shrink-0 items-center justify-center rounded-xl bg-konexao-accent px-5 py-2.5 text-sm font-extrabold text-slate-950 transition hover:brightness-110"
            >
              Contactar via app
            </a>
          </div>
        </div>
      </section>

      {/* Produtos e Anúncios */}
      {(isCommercial || products.length > 0) && (
        <section className="mt-8">
          <div className="mb-4 flex items-center justify-between">
            <h2 className="text-xl font-extrabold text-white">
              Produtos e Anúncios ({products.length})
            </h2>
          </div>

          <ProductGrid
            products={products}
            emptyMessage="Este utilizador não tem anúncios ativos neste momento."
          />
        </section>
      )}

      {/* Publicações da Comunidade */}
      <section className="mt-12">
        <div className="mb-4 flex items-center justify-between">
          <h2 className="text-xl font-extrabold text-white">
            Publicações na Comunidade ({feedPosts.length})
          </h2>
        </div>

        <FeedPostGrid
          posts={feedPosts}
          emptyMessage="Este utilizador ainda não fez publicações na comunidade."
        />
      </section>
    </div>
  );
}
