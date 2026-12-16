export interface PublicProduct {
  id: string;
  title: string;
  description: string;
  price_kwanza: number;
  price_on_request: boolean;
  is_negotiable: boolean;
  category: string;
  location: string;
  seller_name: string;
  seller_contact: string;
  alternative_contact: string;
  seller_avatar_path: string;
  seller_verified: boolean;
  origin_province: string;
  origin_municipality: string;
  target_province: string;
  target_municipality: string;
  is_featured: boolean;
  sponsored_until: number;
  media_type: string;
  media_paths_json: string;
  thumbnail_path: string;
  created_at: number;
  expires_at: number;
  likes_count: number;
  fires_count: number;
  comments_count: number;
  views_count: number;
  account_type?: string;
}

export interface PublicSeller {
  device_id: string;
  name: string;
  bio: string;
  contact: string;
  origin_province: string;
  origin_municipality: string;
  avatar_path: string;
  bi_status: string;
  seller_tier: string;
  account_type: string;
  connections_count: number;
  updated_at: number;
}

export interface PublicFeedPost {
  id: string;
  feed_type: string;
  emotional_category: string;
  title: string;
  description: string;
  author_id: string;
  author_name: string;
  author_avatar: string;
  author_location: string;
  author_badge: string;
  is_seed: boolean;
  likes_count: number;
  dislikes_count: number;
  comments_count: number;
  views_count: number;
  author_connections_count: number;
  media_paths_json: string;
  created_at: number;
  is_featured?: boolean;
  sponsored_until?: number;
  sponsor_scope?: string;
  account_type?: string;
  expires_at?: number;
}

export const APP_DOWNLOAD_URL =
  process.env.NEXT_PUBLIC_APP_DOWNLOAD_URL?.trim() || "https://bit.ly/KonexaoOficial";

export const CATEGORY_OPTIONS: ReadonlyArray<{ label: string; slug: string }> = [
  { label: "Todas", slug: "todas" },
  { label: "Eletrónica", slug: "eletronica" },
  { label: "Moda", slug: "moda" },
  { label: "Casa", slug: "casa" },
  { label: "Veículos", slug: "veiculos" },
  { label: "Serviços", slug: "servicos" },
  { label: "Alimentação", slug: "alimentacao" },
  { label: "Outros", slug: "outros" },
];

export function formatKwanza(
  priceKwanza?: number | null,
  priceOnRequest?: boolean | null
): string {
  if (priceOnRequest || !priceKwanza || priceKwanza <= 0) {
    return "Sob consulta";
  }
  const rounded = Math.round(Number(priceKwanza));
  const formatted = rounded.toString().replace(/\B(?=(\d{3})+(?!\d))/g, " ");
  return `${formatted} Kz`;
}

export function isHttpUrl(value?: string | null): value is string {
  if (!value) return false;
  const trimmed = value.trim();
  return trimmed.startsWith("https://") || trimmed.startsWith("http://");
}

function encodeStoragePath(path: string): string {
  return path
    .split("/")
    .filter((segment) => segment.length > 0 && segment !== "." && segment !== "..")
    .map((segment) => encodeURIComponent(segment))
    .join("/");
}

const NON_IMAGE_EXT_REGEX = /\.(mp4|mov|avi|mkv|webm|mp3|wav|m4a|ogg|aac|pdf|docx?|xlsx?|pptx?|zip|rar|txt|apk)(\?.*)?$/i;

export function isLikelyImageUrl(url?: string | null): url is string {
  if (!isHttpUrl(url)) return false;
  return !NON_IMAGE_EXT_REGEX.test(url.trim());
}

/**
 * Resolve URLs completas ou nomes de ficheiros gravados pelo app Android
 * no bucket público `product-media` do Supabase Storage.
 */
export function resolveMediaUrl(
  path?: string | null,
  context: string = ""
): string | null {
  if (!path || typeof path !== "string") return null;
  const trimmed = path.trim();
  if (
    !trimmed ||
    trimmed === "null" ||
    trimmed === "undefined"
  ) {
    return null;
  }

  const lower = trimmed.toLowerCase();
  if (
    lower.startsWith("javascript:") ||
    lower.startsWith("vbscript:") ||
    lower.startsWith("data:") ||
    lower.startsWith("content:") ||
    lower.startsWith("file:") ||
    lower.startsWith("/data/") ||
    lower.startsWith("/storage/")
  ) {
    return null;
  }

  if (trimmed.startsWith("https://") || trimmed.startsWith("http://")) {
    return trimmed;
  }

  const baseUrl = (
    process.env.SUPABASE_URL ||
    process.env.NEXT_PUBLIC_SUPABASE_URL ||
    ""
  )
    .trim()
    .replace(/\/+$/, "");

  if (!baseUrl || (!baseUrl.startsWith("https://") && !baseUrl.startsWith("http://"))) {
    return null;
  }

  const cleanPath = trimmed.replace(/^\/+/, "");
  if (!cleanPath || cleanPath.includes("..")) return null;

  const cleanContext = context.trim().replace(/^\/+|\/+$/g, "");
  const encodedFile = encodeStoragePath(cleanPath);
  if (!encodedFile) return null;

  if (cleanPath.startsWith("product-media/")) {
    return `${baseUrl}/storage/v1/object/public/${encodedFile}`;
  }
  if (cleanContext && cleanPath.startsWith(`${cleanContext}/`)) {
    return `${baseUrl}/storage/v1/object/public/product-media/${encodedFile}`;
  }
  if (cleanContext) {
    return `${baseUrl}/storage/v1/object/public/product-media/${encodeStoragePath(cleanContext)}/${encodedFile}`;
  }
  return `${baseUrl}/storage/v1/object/public/product-media/${encodedFile}`;
}

export function isCommercialAccount(accountType?: string | null): boolean {
  const normalized = (accountType || "").trim().toUpperCase();
  return normalized === "STORE" || normalized === "COMPANY";
}

export function buildTelHref(phone?: string | null): string | null {
  if (!phone) return null;
  const cleaned = phone.trim().replace(/[^\d+]/g, "");
  const digitsOnly = cleaned.replace(/\D/g, "");
  if (digitsOnly.length < 7) return null;
  return `tel:${cleaned}`;
}

export function buildWhatsAppUrl(
  phone?: string | null,
  message?: string
): string | null {
  if (!phone) return null;
  let digits = phone.replace(/\D/g, "");
  if (digits.length < 9) return null;
  if (digits.length === 9 && digits.startsWith("9")) {
    digits = `244${digits}`;
  }
  const query = message ? `?text=${encodeURIComponent(message)}` : "";
  return `https://wa.me/${digits}${query}`;
}

const KNX_TOKEN_REGEX = /\[\[KNX_PUB_FILE\|([^\]]+)\]\]/g;
const LEGACY_ATTACH_REGEX = /^(?:🎬\s*Vídeo|🎵\s*Áudio|📄\s*Documento):.+https?:\/\/\S+$/gm;

export function cleanProductDescription(raw?: string | null): string {
  if (!raw) return "";
  return raw
    .replace(KNX_TOKEN_REGEX, "")
    .replace(LEGACY_ATTACH_REGEX, "")
    .replace(/\n{3,}/g, "\n\n")
    .trim();
}

export type MediaSpecialAction = {
  kind: "VIDEO" | "AUDIO" | "FILE";
  label: string;
};

export interface ExtractedProductMedia {
  images: string[];
  primaryImage: string | null;
  specialAction: MediaSpecialAction | null;
}

export function extractProductMedia(
  product: Pick<
    PublicProduct,
    "id" | "media_type" | "media_paths_json" | "thumbnail_path" | "description"
  >
): ExtractedProductMedia {
  const urls: string[] = [];
  const seen = new Set<string>();
  const context = `products/${product.id}`;

  const pushUrl = (candidate?: string | null) => {
    const resolved = resolveMediaUrl(candidate, context);
    if (resolved && !seen.has(resolved)) {
      seen.add(resolved);
      urls.push(resolved);
    }
  };

  if (product.media_paths_json) {
    try {
      const parsed = JSON.parse(product.media_paths_json);
      if (Array.isArray(parsed)) {
        for (const item of parsed) {
          if (typeof item === "string") pushUrl(item);
        }
      }
    } catch {
      // Ignora JSON inválido de media_paths_json
    }
  }

  const resolvedThumbnail = resolveMediaUrl(product.thumbnail_path, context);
  if (resolvedThumbnail && !seen.has(resolvedThumbnail)) {
    seen.add(resolvedThumbnail);
    urls.push(resolvedThumbnail);
  }

  if (product.description) {
    const tokenRe = /\[\[KNX_PUB_FILE\|([^\]]+)\]\]/g;
    let match: RegExpExecArray | null;
    while ((match = tokenRe.exec(product.description)) !== null) {
      const parts = match[1].split("|");
      const thumbPart = parts.find((part: string) => part.trim().startsWith("thumb="));
      if (thumbPart) {
        pushUrl(thumbPart.trim().slice("thumb=".length));
      }
    }
  }

  const normalizedType = (product.media_type || "PHOTOS").trim().toUpperCase();
  let specialAction: MediaSpecialAction | null = null;
  if (normalizedType === "VIDEO") {
    specialAction = { kind: "VIDEO", label: "Ver vídeo no app" };
  } else if (normalizedType === "AUDIO" || normalizedType === "MUSIC") {
    specialAction = { kind: "AUDIO", label: "Ouvir no app" };
  } else if (normalizedType === "FILE" || normalizedType === "DOCUMENT") {
    specialAction = { kind: "FILE", label: "Baixar no app" };
  }

  // Para vídeos/áudios/ficheiros, usar apenas thumbnails ou URLs de imagem reconhecidas no gallery preview
  const imageCandidates =
    normalizedType === "PHOTOS"
      ? urls.filter((u) => isLikelyImageUrl(u))
      : [
          resolvedThumbnail,
          ...urls.filter((u) => /\.(png|jpe?g|webp|gif)(\?.*)?$/i.test(u)),
        ].filter(
          (v, idx, arr): v is string => isHttpUrl(v) && arr.indexOf(v) === idx
        );

  return {
    images: imageCandidates,
    primaryImage: imageCandidates[0] ?? null,
    specialAction,
  };
}

export interface ExtractedFeedPostMedia {
  images: string[];
  primaryImage: string | null;
}

export function extractFeedPostMedia(
  post: Pick<PublicFeedPost, "id" | "media_paths_json" | "description">
): ExtractedFeedPostMedia {
  const images: string[] = [];
  const seen = new Set<string>();
  const context = `social/${post.id}`;

  const pushImage = (candidate?: string | null) => {
    const resolved = resolveMediaUrl(candidate, context);
    if (resolved && isLikelyImageUrl(resolved) && !seen.has(resolved)) {
      seen.add(resolved);
      images.push(resolved);
    }
  };

  if (post.media_paths_json) {
    try {
      const parsed = JSON.parse(post.media_paths_json);
      if (Array.isArray(parsed)) {
        for (const item of parsed) {
          if (typeof item === "string") pushImage(item);
        }
      }
    } catch {
      // Ignora JSON inválido de media_paths_json
    }
  }

  if (post.description) {
    const tokenRe = /\[\[KNX_PUB_FILE\|([^\]]+)\]\]/g;
    let match: RegExpExecArray | null;
    while ((match = tokenRe.exec(post.description)) !== null) {
      const parts = match[1].split("|");
      const thumbPart = parts.find((part: string) => part.trim().startsWith("thumb="));
      if (thumbPart) {
        pushImage(thumbPart.trim().slice("thumb=".length));
      }
    }
  }

  return {
    images,
    primaryImage: images[0] ?? null,
  };
}

export function formatLocation(
  municipality?: string | null,
  province?: string | null,
  fallback?: string | null
): string {
  const parts = [municipality?.trim(), province?.trim()].filter(
    (part): part is string => Boolean(part && part.length > 0)
  );
  if (parts.length > 0) {
    return Array.from(new Set(parts)).join(", ");
  }
  return fallback?.trim() || "Angola";
}

export function normalizeSlug(value: string): string {
  return value
    .normalize("NFD")
    .replace(/[\u0300-\u036f]/g, "")
    .toLowerCase()
    .trim();
}

export function categoryFromSlug(slug?: string | null): string | null {
  if (!slug) return null;
  const decoded = decodeURIComponent(slug);
  const norm = normalizeSlug(decoded);
  if (!norm || norm === "todas" || norm === "all") return null;
  const match = CATEGORY_OPTIONS.find(
    (c) => normalizeSlug(c.slug) === norm || normalizeSlug(c.label) === norm
  );
  return match ? match.label : decoded.trim();
}

export function slugFromCategory(category: string): string {
  const norm = normalizeSlug(category);
  const match = CATEGORY_OPTIONS.find(
    (c) => normalizeSlug(c.label) === norm || normalizeSlug(c.slug) === norm
  );
  return match ? match.slug : encodeURIComponent(norm);
}
