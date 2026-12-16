import { createClient, SupabaseClient } from "@supabase/supabase-js";
import { PublicProduct, PublicSeller, PublicFeedPost } from "./format";

const supabaseUrl = process.env.NEXT_PUBLIC_SUPABASE_URL?.trim() || "";
const supabaseAnonKey = process.env.NEXT_PUBLIC_SUPABASE_ANON_KEY?.trim() || "";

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
        fetch: (url, options) => fetch(url, { ...options, cache: 'no-store' }),
      },
    })
  : null;

const PUBLIC_PRODUCT_COLUMNS =
  "id,title,description,price_kwanza,price_on_request,is_negotiable,category,location,seller_name,seller_contact,alternative_contact,seller_avatar_path,seller_verified,origin_province,origin_municipality,target_province,target_municipality,is_featured,sponsored_until,media_type,media_paths_json,thumbnail_path,created_at,expires_at,likes_count,fires_count,comments_count,views_count,account_type";

const PUBLIC_SELLER_COLUMNS =
  "device_id,name,bio,contact,origin_province,origin_municipality,avatar_path,bi_status,seller_tier,account_type,connections_count,updated_at";

export async function fetchLatestProducts(options?: {
  category?: string | null;
  limit?: number;
}): Promise<PublicProduct[]> {
  if (!supabase) return [];

  const limit = options?.limit ?? 20;
  const category = options?.category?.trim();

  try {
    let query = supabase
      .from("products")
      .select(PUBLIC_PRODUCT_COLUMNS)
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
      .from("products")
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
      .from("sellers")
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
        .from("sellers")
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

export async function fetchProductsBySellerContact(
  contact: string,
  limit = 40
): Promise<PublicProduct[]> {
  if (!supabase || !contact.trim()) return [];
  const cleanContact = decodeURIComponent(contact).trim();
  const now = Date.now();

  try {
    const { data, error } = await supabase
      .from("products")
      .select(PUBLIC_PRODUCT_COLUMNS)
      .eq("seller_contact", cleanContact)
      .order("created_at", { ascending: false })
      .limit(limit);

    if (error || !data) return [];
    const products = data as PublicProduct[];
    const active = products.filter((p) => !p.expires_at || p.expires_at > now);
    return active.length > 0 ? active : products;
  } catch {
    return [];
  }
}

export async function fetchSitemapProducts(): Promise<Array<{ id: string; created_at: number }>> {
  if (!supabase) return [];

  try {
    const { data, error } = await supabase
      .from("products")
      .select("id,created_at")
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
  try {
    const { data, error } = await supabase
      .from("feed_posts")
      .select("*")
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
      .from("feed_posts")
      .select("*")
      .eq("id", id.trim())
      .maybeSingle();

    if (error || !data) return null;
    return data as PublicFeedPost;
  } catch {
    return null;
  }
}

export async function fetchFeedPostsByAuthor(contact: string, limit = 40): Promise<PublicFeedPost[]> {
  if (!supabase || !contact.trim()) return [];
  const cleanContact = decodeURIComponent(contact).trim();
  try {
    const { data, error } = await supabase
      .from("feed_posts")
      .select("*")
      .or(`author_id.eq.${cleanContact},author_name.ilike.%${cleanContact}%`)
      .order("created_at", { ascending: false })
      .limit(limit);

    if (error || !data) return [];
    return data as PublicFeedPost[];
  } catch {
    return [];
  }
}
