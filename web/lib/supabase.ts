import { createClient, SupabaseClient } from "@supabase/supabase-js";
import {
  PublicProduct,
  PublicSeller,
  PublicFeedPost,
  isCommercialAccount,
} from "./format";

// Leituras executadas exclusivamente no servidor (Server Components).
// Suporta fallback temporário para NEXT_PUBLIC_* até as variáveis serem renomeadas na Vercel.
const supabaseUrl = (
  process.env.SUPABASE_URL ||
  process.env.NEXT_PUBLIC_SUPABASE_URL ||
  ""
).trim();
const supabaseAnonKey = (
  process.env.SUPABASE_ANON_KEY ||
  process.env.NEXT_PUBLIC_SUPABASE_ANON_KEY ||
  ""
).trim();

const hasValidConfig =
  supabaseUrl.startsWith("https://") &&
  supabaseAnonKey.length > 0 &&
  supabaseAnonKey !== "SUA_ANON_KEY_AQUI";

export const supabase: SupabaseClient | null = hasValidConfig
  ? createClient(supabaseUrl, supabaseAnonKey, {
      auth: {
        persistSession: false,
        autoRefreshToken: false,
      },
      global: {
        fetch: (url, options) => fetch(url, { ...options, cache: "no-store" }),
      },
    })
  : null;

const PUBLIC_PRODUCT_COLUMNS =
  "id,title,description,price_kwanza,price_on_request,is_negotiable,category,location,seller_name,seller_contact,alternative_contact,seller_avatar_path,seller_verified,origin_province,origin_municipality,target_province,target_municipality,is_featured,sponsored_until,media_type,media_paths_json,thumbnail_path,created_at,expires_at,likes_count,fires_count,comments_count,views_count,account_type";

const PUBLIC_SELLER_COLUMNS =
  "device_id,name,bio,contact,origin_province,origin_municipality,avatar_path,bi_status,seller_tier,account_type,connections_count,updated_at";

function activeExpirationFilter(now: number): string {
  return `expires_at.is.null,expires_at.eq.0,expires_at.gt.${now}`;
}

export async function fetchLatestProducts(options?: {
  category?: string | null;
  limit?: number;
}): Promise<PublicProduct[]> {
  if (!supabase) return [];

  const limit = options?.limit ?? 20;
  const category = options?.category?.trim();
  const now = Date.now();

  try {
    let query = supabase
      .from("public_products")
      .select(PUBLIC_PRODUCT_COLUMNS)
      .or(activeExpirationFilter(now))
      .order("created_at", { ascending: false })
      .limit(limit);

    if (category && category.toLowerCase() !== "todas") {
      query = query.ilike("category", category);
    }

    const { data, error } = await query;
    if (error || !data) return [];
    return data as PublicProduct[];
  } catch {
    return [];
  }
}

export async function fetchProductById(id: string): Promise<PublicProduct | null> {
  if (!supabase || !id.trim()) return null;

  try {
    const { data, error } = await supabase
      .from("public_products")
      .select(PUBLIC_PRODUCT_COLUMNS)
      .eq("id", id.trim())
      .maybeSingle();

    if (error || !data) return null;
    return data as PublicProduct;
  } catch {
    return null;
  }
}

export async function fetchSellerByContact(contact: string): Promise<PublicSeller | null> {
  if (!supabase || !contact.trim()) return null;
  const cleanContact = decodeURIComponent(contact).trim();

  try {
    const { data: exactData, error: exactErr } = await supabase
      .from("public_sellers")
      .select(PUBLIC_SELLER_COLUMNS)
      .eq("contact", cleanContact)
      .limit(1)
      .maybeSingle();

    if (!exactErr && exactData) {
      return exactData as PublicSeller;
    }

    const digits = cleanContact.replace(/\D/g, "");
    if (digits.length >= 9) {
      const lastNine = digits.slice(-9);
      const { data: fuzzyData, error: fuzzyErr } = await supabase
        .from("public_sellers")
        .select(PUBLIC_SELLER_COLUMNS)
        .ilike("contact", `%${lastNine}%`)
        .limit(1)
        .maybeSingle();

      if (!fuzzyErr && fuzzyData) {
        return fuzzyData as PublicSeller;
      }
    }

    return null;
  } catch {
    return null;
  }
}

export interface SellerLookupResult {
  seller: PublicSeller | null;
  matchedBy: "device_id" | "contact" | null;
}

/**
 * Resolve perfis públicos por device_id (para qualquer conta, especialmente PERSON)
 * ou por contact (exclusivamente para contas comerciais STORE/COMPANY).
 */
export async function fetchSellerByIdentifier(
  identifier: string
): Promise<SellerLookupResult> {
  if (!supabase || !identifier.trim()) {
    return { seller: null, matchedBy: null };
  }

  const cleanId = decodeURIComponent(identifier).trim();

  try {
    // 1. Procurar primeiro por device_id (identificador público não sensível)
    const { data: byDevice, error: deviceErr } = await supabase
      .from("public_sellers")
      .select(PUBLIC_SELLER_COLUMNS)
      .eq("device_id", cleanId)
      .limit(1)
      .maybeSingle();

    if (!deviceErr && byDevice) {
      return {
        seller: byDevice as PublicSeller,
        matchedBy: "device_id",
      };
    }

    // 2. Procurar por contacto APENAS para contas comerciais (STORE / COMPANY)
    const { data: exactCommercial, error: exactErr } = await supabase
      .from("public_sellers")
      .select(PUBLIC_SELLER_COLUMNS)
      .eq("contact", cleanId)
      .in("account_type", ["STORE", "COMPANY"])
      .limit(1)
      .maybeSingle();

    if (!exactErr && exactCommercial && isCommercialAccount(exactCommercial.account_type)) {
      return {
        seller: exactCommercial as PublicSeller,
        matchedBy: "contact",
      };
    }

    const digits = cleanId.replace(/\D/g, "");
    if (digits.length >= 9) {
      const lastNine = digits.slice(-9);
      const { data: fuzzyCommercial, error: fuzzyErr } = await supabase
        .from("public_sellers")
        .select(PUBLIC_SELLER_COLUMNS)
        .ilike("contact", `%${lastNine}%`)
        .in("account_type", ["STORE", "COMPANY"])
        .limit(1)
        .maybeSingle();

      if (!fuzzyErr && fuzzyCommercial && isCommercialAccount(fuzzyCommercial.account_type)) {
        return {
          seller: fuzzyCommercial as PublicSeller,
          matchedBy: "contact",
        };
      }
    }

    return { seller: null, matchedBy: null };
  } catch {
    return { seller: null, matchedBy: null };
  }
}

export async function fetchProductsBySellerContact(
  contact: string,
  limit = 40
): Promise<PublicProduct[]> {
  if (!supabase || !contact.trim()) return [];
  const cleanContact = decodeURIComponent(contact).trim();
  const now = Date.now();

  try {
    const { data, error } = await supabase
      .from("public_products")
      .select(PUBLIC_PRODUCT_COLUMNS)
      .eq("seller_contact", cleanContact)
      .or(activeExpirationFilter(now))
      .order("created_at", { ascending: false })
      .limit(limit);

    if (error || !data) return [];
    return data as PublicProduct[];
  } catch {
    return [];
  }
}

export async function fetchSitemapProducts(): Promise<Array<{ id: string; created_at: number }>> {
  if (!supabase) return [];
  const now = Date.now();

  try {
    const { data, error } = await supabase
      .from("public_products")
      .select("id,created_at")
      .or(activeExpirationFilter(now))
      .order("created_at", { ascending: false })
      .limit(500);

    if (error || !data) return [];
    return data as Array<{ id: string; created_at: number }>;
  } catch {
    return [];
  }
}

export async function fetchLatestFeedPosts(limit = 20): Promise<PublicFeedPost[]> {
  if (!supabase) return [];
  const now = Date.now();

  try {
    const { data, error } = await supabase
      .from("public_feed_posts")
      .select("*")
      .or(activeExpirationFilter(now))
      .order("created_at", { ascending: false })
      .limit(limit);

    if (error || !data) return [];
    return data as PublicFeedPost[];
  } catch {
    return [];
  }
}

export async function fetchFeedPostById(id: string): Promise<PublicFeedPost | null> {
  if (!supabase || !id.trim()) return null;

  try {
    const { data, error } = await supabase
      .from("public_feed_posts")
      .select("*")
      .eq("id", id.trim())
      .maybeSingle();

    if (error || !data) return null;
    return data as PublicFeedPost;
  } catch {
    return null;
  }
}

export async function fetchFeedPostsByAuthor(
  authorDeviceId: string,
  limit = 40
): Promise<PublicFeedPost[]> {
  if (!supabase || !authorDeviceId.trim()) return [];
  const cleanId = decodeURIComponent(authorDeviceId).trim();
  const now = Date.now();

  try {
    const { data, error } = await supabase
      .from("public_feed_posts")
      .select("*")
      .eq("author_id", cleanId)
      .or(activeExpirationFilter(now))
      .order("created_at", { ascending: false })
      .limit(limit);

    if (error || !data) return [];
    return data as PublicFeedPost[];
  } catch {
    return [];
  }
}

export async function fetchSitemapFeedPosts(): Promise<Array<{ id: string; created_at: number }>> {
  if (!supabase) return [];
  const now = Date.now();

  try {
    const { data, error } = await supabase
      .from("public_feed_posts")
      .select("id,created_at")
      .or(activeExpirationFilter(now))
      .order("created_at", { ascending: false })
      .limit(500);

    if (error || !data) return [];
    return data as Array<{ id: string; created_at: number }>;
  } catch {
    return [];
  }
}
