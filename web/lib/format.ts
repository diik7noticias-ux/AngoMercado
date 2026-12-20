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

export type UnifiedItemKind = "product" | "post";

export interface UnifiedFeedItem {
  id: string;
  kind: UnifiedItemKind | string;
  title: string;
  description: string;
  price?: number | null;
  price_kwanza?: number | null;
  price_on_request?: boolean | null;
  is_negotiable?: boolean | null;
  category?: string | null;
  location?: string | null;
  author_id?: string | null;
  author_name?: string | null;
  author_avatar?: string | null;
  author_verified?: boolean | null;
  author_badge?: string | null;
  seller_contact?: string | null;
  alternative_contact?: string | null;
  seller_avatar_path?: string | null;
  seller_verified?: boolean | null;
  origin_province?: string | null;
  origin_municipality?: string | null;
  media_type?: string | null;
  media_paths_json?: string | null;
  thumbnail_path?: string | null;
  created_at: number;
  expires_at?: number | null;
  likes_count?: number | null;
  dislikes_count?: number | null;
  fires_count?: number | null;
  comments_count?: number | null;
  views_count?: number | null;
  post_mode?: string | null;
  account_type?: string | null;
  is_featured?: boolean | null;
  sponsored_until?: number | null;
  is_seed?: boolean | null;
  feed_type?: string | null;
  author_connections_count?: number | null;
}

export interface PublicComment {
  id: string;
  author_name: string;
  author_location: string;
  text: string;
  parent_comment_id?: string | null;
  is_reply?: boolean;
  created_at: number;
}

export const APP_DOWNLOAD_URL =
  process.env.NEXT_PUBLIC_APP_DOWNLOAD_URL?.trim() || "https://bit.ly/KonexaoOficial";

export const UNIFIED_CATEGORY_OPTIONS: ReadonlyArray<{
  label: string;
  slug: string;
  group: "all" | "commercial" | "emotional";
}> = [
  { label: "Tudo", slug: "tudo", group: "all" },
  { label: "Eletrónica", slug: "eletronica", group: "commercial" },
  { label: "Moda", slug: "moda", group: "commercial" },
  { label: "Casa", slug: "casa", group: "commercial" },
  { label: "Negócios", slug: "negocios", group: "commercial" },
  { label: "Veículos", slug: "veiculos", group: "commercial" },
  { label: "Serviços", slug: "servicos", group: "commercial" },
  { label: "Humor", slug: "humor", group: "emotional" },
  { label: "Debate", slug: "debate", group: "emotional" },
  { label: "Alerta", slug: "alerta", group: "emotional" },
  { label: "Notícias", slug: "noticias", group: "emotional" },
  { label: "Motivações", slug: "motivacoes", group: "emotional" },
  { label: "Relacionamentos", slug: "relacionamentos", group: "emotional" },
];

export const CATEGORY_OPTIONS = UNIFIED_CATEGORY_OPTIONS;

export const PROVINCE_OPTIONS: ReadonlyArray<string> = [
  "Todas",
  "Luanda",
  "Benguela",
  "Huambo",
  "Huíla",
  "Icolo e Bengo",
  "Cabinda",
  "Cuanza Sul",
  "Cuanza Norte",
  "Bengo",
  "Bié",
  "Cuando",
  "Cubango",
  "Cunene",
  "Lunda Norte",
  "Lunda Sul",
  "Malanje",
  "Moxico",
  "Moxico Leste",
  "Namibe",
  "Uíge",
  "Zaire",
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
 *
 * Aceita:
 * - resolveMediaUrl(path, 'product', itemId)
 * - resolveMediaUrl(path, 'post', itemId)
 * - resolveMediaUrl(path, 'avatars') / resolveMediaUrl(path, 'avatar')
 * - resolveMediaUrl(path, 'products/{id}') (compatibilidade)
 */
export function resolveMediaUrl(
  path?: string | null,
  kind: string = "",
  itemId?: string | null
): string | null {
  if (!path || typeof path !== "string") return null;
  const trimmed = path.trim();
  if (!trimmed || trimmed === "null" || trimmed === "undefined") {
    return null;
  }

  const lower = trimmed.toLowerCase();

  // Bloqueia esquemas perigosos e caminhos locais de dispositivos Android
  if (
    lower.startsWith("javascript:") ||
    lower.startsWith("vbscript:") ||
    lower.startsWith("content:") ||
    lower.startsWith("file:") ||
    lower.startsWith("/data/") ||
    lower.startsWith("/storage/")
  ) {
    return null;
  }

  // Permite apenas imagens raster seguras em data URL (bloqueia text/html e svg+xml)
  if (lower.startsWith("data:")) {
    return /^data:image\/(png|jpe?g|webp|gif);base64,/i.test(trimmed)
      ? trimmed
      : null;
  }

  // Placeholders de seed agents não existem no Storage — devolver null para renderizar placeholder visual
  if (
    lower.startsWith("seed_") ||
    lower.includes("seed_slot") ||
    lower.includes("/seed_")
  ) {
    return null;
  }

  if (trimmed.startsWith("https://") || trimmed.startsWith("http://")) {
    return trimmed;
  }

  const supabaseBaseUrl = (
    process.env.NEXT_PUBLIC_SUPABASE_URL ||
    process.env.SUPABASE_URL ||
    ""
  )
    .trim()
    .replace(/\/+$/, "");

  if (
    !supabaseBaseUrl ||
    (!supabaseBaseUrl.startsWith("https://") &&
      !supabaseBaseUrl.startsWith("http://"))
  ) {
    return null;
  }

  const cleanPath = trimmed.replace(/^\/+/, "");
  if (!cleanPath || cleanPath.includes("..")) return null;

  const encodedFile = encodeStoragePath(cleanPath);
  if (!encodedFile) return null;

  const storageBase = `${supabaseBaseUrl}/storage/v1/object/public/product-media`;

  if (cleanPath.startsWith("product-media/")) {
    return `${supabaseBaseUrl}/storage/v1/object/public/${encodedFile}`;
  }

  const cleanKind = kind.trim().replace(/^\/+|\/+$/g, "").toLowerCase();
  const cleanItemId = itemId?.trim().replace(/^\/+|\/+$/g, "") || "";
  const encodedItemId = cleanItemId ? encodeStoragePath(cleanItemId) : "";

  if (cleanKind === "product") {
    if (encodedItemId) {
      return `${storageBase}/products/${encodedItemId}/${encodedFile}`;
    }
    return `${storageBase}/products/${encodedFile}`;
  }

  if (cleanKind === "post" || cleanKind === "social") {
    if (encodedItemId) {
      return `${storageBase}/social/${encodedItemId}/${encodedFile}`;
    }
    return `${storageBase}/social/${encodedFile}`;
  }

  if (cleanKind === "avatar" || cleanKind === "avatars") {
    if (cleanPath.startsWith("avatars/")) {
      return `${storageBase}/${encodedFile}`;
    }
    return `${storageBase}/avatars/${encodedFile}`;
  }

  if (cleanKind && cleanPath.startsWith(`${cleanKind}/`)) {
    return `${storageBase}/${encodedFile}`;
  }
  if (cleanKind) {
    return `${storageBase}/${encodeStoragePath(cleanKind)}/${encodedFile}`;
  }
  return `${storageBase}/${encodedFile}`;
}

export function isCommercialAccount(accountType?: string | null): boolean {
  const normalized = (accountType || "").trim().toUpperCase();
  return normalized === "STORE" || normalized === "COMPANY";
}

export function isProductItem(item: Pick<UnifiedFeedItem, "kind">): boolean {
  return (item.kind || "").trim().toLowerCase() === "product";
}

export function getUnifiedItemPrice(item: Pick<UnifiedFeedItem, "price" | "price_kwanza">): number {
  const raw = item.price ?? item.price_kwanza ?? 0;
  return Number.isFinite(Number(raw)) ? Number(raw) : 0;
}

export function getUnifiedItemLocation(
  item: Pick<UnifiedFeedItem, "origin_municipality" | "origin_province" | "location">
): string {
  return formatLocation(item.origin_municipality, item.origin_province, item.location);
}

export function getUnifiedItemAuthorAvatar(
  item: Pick<UnifiedFeedItem, "author_avatar" | "seller_avatar_path">
): string | null {
  return (
    resolveMediaUrl(item.author_avatar, "avatars") ||
    resolveMediaUrl(item.seller_avatar_path, "avatars")
  );
}

export function getUnifiedItemVerified(
  item: Pick<UnifiedFeedItem, "author_verified" | "seller_verified">
): boolean {
  return Boolean(item.author_verified ?? item.seller_verified);
}

export function isItemSponsoredOrFeatured(
  item: Pick<UnifiedFeedItem, "is_featured" | "sponsored_until">,
  now: number = Date.now()
): boolean {
  return Boolean(item.is_featured) || Boolean(item.sponsored_until && item.sponsored_until > now);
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

export function extractUnifiedItemMedia(
  item: Pick<
    UnifiedFeedItem,
    "id" | "kind" | "media_type" | "media_paths_json" | "thumbnail_path" | "description"
  >
): ExtractedProductMedia {
  const isProduct = isProductItem(item);
  const mediaKind = isProduct ? "product" : "post";
  const urls: string[] = [];
  const seen = new Set<string>();

  const pushUrl = (candidate?: string | null) => {
    const resolved = resolveMediaUrl(candidate, mediaKind, item.id);
    if (resolved && !seen.has(resolved)) {
      seen.add(resolved);
      urls.push(resolved);
    }
  };

  if (item.media_paths_json) {
    try {
      const parsed = JSON.parse(item.media_paths_json);
      if (Array.isArray(parsed)) {
        for (const entry of parsed) {
          if (typeof entry === "string") pushUrl(entry);
        }
      }
    } catch {
      // Ignora JSON inválido de media_paths_json
    }
  }

  const resolvedThumbnail = resolveMediaUrl(item.thumbnail_path, mediaKind, item.id);
  if (resolvedThumbnail && !seen.has(resolvedThumbnail)) {
    seen.add(resolvedThumbnail);
    urls.push(resolvedThumbnail);
  }

  if (item.description) {
    const tokenRe = /\[\[KNX_PUB_FILE\|([^\]]+)\]\]/g;
    let match: RegExpExecArray | null;
    while ((match = tokenRe.exec(item.description)) !== null) {
      const parts = match[1].split("|");
      const thumbPart = parts.find((part: string) => part.trim().startsWith("thumb="));
      if (thumbPart) {
        pushUrl(thumbPart.trim().slice("thumb=".length));
      }
    }
  }

  const normalizedType = (item.media_type || "PHOTOS").trim().toUpperCase();
  let specialAction: MediaSpecialAction | null = null;
  if (normalizedType === "VIDEO") {
    specialAction = { kind: "VIDEO", label: "Ver vídeo no app" };
  } else if (normalizedType === "AUDIO" || normalizedType === "MUSIC") {
    specialAction = { kind: "AUDIO", label: "Ouvir no app" };
  } else if (normalizedType === "FILE" || normalizedType === "DOCUMENT") {
    specialAction = { kind: "FILE", label: "Baixar no app" };
  }

  const imageCandidates =
    normalizedType === "PHOTOS" || !isProduct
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

export function extractProductMedia(
  product: Pick<
    PublicProduct,
    "id" | "media_type" | "media_paths_json" | "thumbnail_path" | "description"
  >
): ExtractedProductMedia {
  return extractUnifiedItemMedia({ ...product, kind: "product" });
}

export interface ExtractedFeedPostMedia {
  images: string[];
  primaryImage: string | null;
}

export function extractFeedPostMedia(
  post: Pick<PublicFeedPost, "id" | "media_paths_json" | "description">
): ExtractedFeedPostMedia {
  const { images, primaryImage } = extractUnifiedItemMedia({
    ...post,
    kind: "post",
    media_type: "PHOTOS",
    thumbnail_path: null,
  });
  return { images, primaryImage };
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

export function formatDateLabel(timestampMs?: number | null): string {
  if (!timestampMs || timestampMs <= 0) return "";
  try {
    return new Intl.DateTimeFormat("pt-AO", {
      day: "2-digit",
      month: "short",
      year: "numeric",
    }).format(new Date(timestampMs));
  } catch {
    return "";
  }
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
  if (!norm || norm === "tudo" || norm === "todas" || norm === "all") return null;
  const match = UNIFIED_CATEGORY_OPTIONS.find(
    (c) => normalizeSlug(c.slug) === norm || normalizeSlug(c.label) === norm
  );
  return match ? match.label : decoded.trim();
}

export function slugFromCategory(category: string): string {
  const norm = normalizeSlug(category);
  const match = UNIFIED_CATEGORY_OPTIONS.find(
    (c) => normalizeSlug(c.label) === norm || normalizeSlug(c.slug) === norm
  );
  return match ? match.slug : encodeURIComponent(norm);
}

/**
 * Formata timestamp (ms ou segundos) em texto curto estilo app Android:
 * "agora", "há 5m", "há 2h", "ontem 19:01", "05/12 10:00".
 */
export function formatRelativeTime(timestamp?: number | null): string {
  if (!timestamp || !Number.isFinite(timestamp) || timestamp <= 0) return "";
  const ms = timestamp < 1_000_000_000_000 ? timestamp * 1000 : timestamp;
  const date = new Date(ms);
  if (Number.isNaN(date.getTime())) return "";

  const now = new Date();
  const diffMs = now.getTime() - ms;
  const diffMin = Math.floor(diffMs / 60_000);
  const diffHours = Math.floor(diffMs / 3_600_000);

  const hh = String(date.getHours()).padStart(2, "0");
  const mm = String(date.getMinutes()).padStart(2, "0");
  const timeStr = `${hh}:${mm}`;

  const isSameDay =
    date.getFullYear() === now.getFullYear() &&
    date.getMonth() === now.getMonth() &&
    date.getDate() === now.getDate();

  if (diffMs >= 0 && diffMin < 2) return "agora";
  if (diffMs >= 0 && diffMin < 60) return `há ${diffMin}m`;
  if (isSameDay) {
    if (diffHours >= 1 && diffHours <= 5) return `há ${diffHours}h`;
    return `hoje ${timeStr}`;
  }

  const yesterday = new Date(now);
  yesterday.setDate(now.getDate() - 1);
  const isYesterday =
    date.getFullYear() === yesterday.getFullYear() &&
    date.getMonth() === yesterday.getMonth() &&
    date.getDate() === yesterday.getDate();

  if (isYesterday) return `ontem ${timeStr}`;

  const dd = String(date.getDate()).padStart(2, "0");
  const mo = String(date.getMonth() + 1).padStart(2, "0");
  return `${dd}/${mo} ${timeStr}`;
}

/**
 * Faz parse seguro de media_paths_json devolvendo apenas strings não vazias.
 */
export function parseMediaPaths(rawJson?: string | null): string[] {
  if (!rawJson || typeof rawJson !== "string") return [];
  try {
    const parsed = JSON.parse(rawJson);
    if (!Array.isArray(parsed)) return [];
    return parsed.filter((entry): entry is string => typeof entry === "string" && entry.trim().length > 0);
  } catch {
    return [];
  }
}

