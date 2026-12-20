import type { Metadata } from "next";
import Link from "next/link";
import { notFound } from "next/navigation";
import { CheckCircle2, MapPin, MessageCircle, Phone } from "lucide-react";
import APKActionButton from "@/components/APKActionButton";
import { SmartAvatar } from "@/components/SmartImage";
import UnifiedFeedList from "@/components/UnifiedFeedList";
import {
  buildWhatsAppUrl,
  formatLocation,
  getUnifiedItemAuthorAvatar,
  getUnifiedItemLocation,
  getUnifiedItemVerified,
  isCommercialAccount,
  resolveMediaUrl,
} from "@/lib/format";
import { getSessionUser } from "@/lib/session";
import {
  fetchSellerByIdentifier,
  fetchUnifiedFeedByAuthor,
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
  const [{ seller, matchedBy }, sessionUser] = await Promise.all([
    fetchSellerByIdentifier(rawIdentifier),
    getSessionUser(),
  ]);

  // Privacidade: apenas usamos seller_contact na consulta quando a conta é comercial (STORE/COMPANY).
  const targetDeviceId = seller?.device_id?.trim() || rawIdentifier;
  const isCommercial = isCommercialAccount(seller?.account_type);
  const commercialSellerContact =
    isCommercial && seller?.contact?.trim() ? seller.contact.trim() : "";

  const items = await fetchUnifiedFeedByAuthor({
    deviceId: targetDeviceId,
    contact: commercialSellerContact || null,
    limit: 40,
  });

  if (!seller && items.length === 0) {
    notFound();
  }

  const firstItem = items[0];
  const displayName =
    seller?.name?.trim() ||
    firstItem?.author_name?.trim() ||
    "Utilizador Konexão";
  const provinceText = formatLocation(
    seller?.origin_municipality ?? firstItem?.origin_municipality,
    seller?.origin_province ?? firstItem?.origin_province,
    firstItem ? getUnifiedItemLocation(firstItem) : null
  );
  const isVerified =
    seller?.bi_status === "VERIFIED" ||
    (firstItem ? getUnifiedItemVerified(firstItem) : false);
  const avatarUrl =
    resolveMediaUrl(seller?.avatar_path, "avatars") ||
    (firstItem ? getUnifiedItemAuthorAvatar(firstItem) : null);

  // Regra de privacidade:
  // - Quando identificado por device_id ou conta PERSON, ESCONDER telefone na UI
  // - Quando identificado por contact e for STORE/COMPANY, mostrar telefone + WhatsApp
  const canShowCommercialPhone =
    matchedBy === "contact" && isCommercial && Boolean(seller?.contact?.trim());
  const publicPhone = canShowCommercialPhone ? seller!.contact.trim() : "";
  const whatsappUrl = canShowCommercialPhone
    ? buildWhatsAppUrl(
        publicPhone,
        `Olá ${displayName}! Encontrei o seu perfil na Konexão.`
      )
    : null;

  const isOwner = Boolean(
    sessionUser &&
      ((seller?.device_id && sessionUser.sellerId === seller.device_id) ||
        (!seller && sessionUser.sellerId === rawIdentifier))
  );

  return (
    <div className="mx-auto max-w-[700px] px-0 py-6 pb-12 sm:px-6 sm:py-8">
      <div className="px-3 sm:px-0">
        <section className="rounded-2xl border border-white/10 bg-konexao-surface p-5 sm:p-6">
          <div className="flex flex-col items-start justify-between gap-5 sm:flex-row sm:items-center">
            <div className="flex items-center gap-4">
              <div className="relative flex h-[72px] w-[72px] shrink-0 items-center justify-center overflow-hidden rounded-full border-2 border-konexao-primary bg-konexao-primary/20 text-2xl font-black text-white">
                <SmartAvatar src={avatarUrl} name={displayName} />
              </div>

              <div className="min-w-0 space-y-1">
                <div className="flex flex-wrap items-center gap-2">
                  <h1 className="truncate text-xl font-extrabold text-white sm:text-2xl">
                    {displayName}
                  </h1>
                  {isVerified && (
                    <span className="inline-flex items-center gap-1 rounded-full border border-sky-400/40 bg-sky-500/15 px-2.5 py-0.5 text-[11px] font-bold text-sky-300">
                      <CheckCircle2 className="h-3 w-3" aria-hidden="true" />
                      Verificado
                    </span>
                  )}
                </div>

                <p className="inline-flex items-center gap-1 text-sm text-slate-300">
                  <MapPin className="h-4 w-4 text-slate-400" aria-hidden="true" />
                  {provinceText}
                </p>

                {canShowCommercialPhone && publicPhone && (
                  <p className="inline-flex items-center gap-1 text-sm font-semibold text-konexao-accent">
                    <Phone className="h-3.5 w-3.5" aria-hidden="true" />
                    {publicPhone}
                  </p>
                )}

                {seller?.bio && (
                  <p className="pt-1 text-sm leading-relaxed text-slate-300">
                    {seller.bio}
                  </p>
                )}
              </div>
            </div>

            <div className="flex flex-wrap items-center gap-2">
              {isOwner && (
                <Link
                  href="/perfil/editar"
                  className="inline-flex min-h-[42px] shrink-0 items-center justify-center rounded-xl border border-konexao-primary/50 bg-konexao-primary/20 px-4 py-2 text-xs font-bold text-white transition hover:bg-konexao-primary/35 sm:text-sm"
                >
                  Editar perfil
                </Link>
              )}
              {canShowCommercialPhone && whatsappUrl && (
                <a
                  href={whatsappUrl}
                  target="_blank"
                  rel="noopener noreferrer"
                  className="inline-flex min-h-[42px] shrink-0 items-center justify-center gap-1.5 rounded-xl bg-konexao-accent px-4 py-2 text-xs font-extrabold text-slate-950 transition hover:brightness-110 sm:text-sm"
                >
                  <MessageCircle className="h-4 w-4" aria-hidden="true" />
                  <span>WhatsApp</span>
                </a>
              )}
              {!isOwner && !canShowCommercialPhone && (
                <APKActionButton
                  context="chat"
                  className="inline-flex min-h-[42px] shrink-0 items-center justify-center gap-1.5 rounded-xl bg-konexao-accent px-4 py-2 text-xs font-extrabold text-slate-950 transition hover:brightness-110 sm:text-sm"
                >
                  <MessageCircle className="h-4 w-4" aria-hidden="true" />
                  <span>Conversar</span>
                </APKActionButton>
              )}
            </div>
          </div>
        </section>
      </div>

      <section className="mt-6">
        <div className="mb-3 px-3 sm:px-0">
          <h2 className="text-base font-extrabold text-white sm:text-lg">
            Publicações ({items.length})
          </h2>
        </div>

        <UnifiedFeedList
          items={items}
          emptyMessage="Este utilizador ainda não tem publicações ativas."
        />
      </section>
    </div>
  );
}
