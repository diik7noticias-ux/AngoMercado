import type { MetadataRoute } from "next";
import { CATEGORY_OPTIONS } from "@/lib/format";
import { fetchSitemapFeedPosts, fetchSitemapProducts } from "@/lib/supabase";

export const dynamic = "force-dynamic";

export default async function sitemap(): Promise<MetadataRoute.Sitemap> {
  const baseUrl =
    process.env.NEXT_PUBLIC_SITE_URL?.replace(/\/$/, "") || "https://konexao.ao";

  const staticRoutes: MetadataRoute.Sitemap = [
    {
      url: baseUrl,
      lastModified: new Date(),
      changeFrequency: "hourly",
      priority: 1,
    },
    {
      url: `${baseUrl}/sobre`,
      lastModified: new Date(),
      changeFrequency: "monthly",
      priority: 0.4,
    },
    {
      url: `${baseUrl}/termos`,
      lastModified: new Date(),
      changeFrequency: "monthly",
      priority: 0.3,
    },
    {
      url: `${baseUrl}/privacidade`,
      lastModified: new Date(),
      changeFrequency: "monthly",
      priority: 0.3,
    },
    ...CATEGORY_OPTIONS.filter((c) => c.slug !== "todas").map((cat) => ({
      url: `${baseUrl}/categoria/${cat.slug}`,
      lastModified: new Date(),
      changeFrequency: "daily" as const,
      priority: 0.7,
    })),
  ];

  const [products, feedPosts] = await Promise.all([
    fetchSitemapProducts(),
    fetchSitemapFeedPosts(),
  ]);

  const productRoutes: MetadataRoute.Sitemap = products.map((item) => ({
    url: `${baseUrl}/produto/${encodeURIComponent(item.id)}`,
    lastModified: item.created_at ? new Date(item.created_at) : new Date(),
    changeFrequency: "daily",
    priority: 0.8,
  }));

  const postRoutes: MetadataRoute.Sitemap = feedPosts.map((item) => ({
    url: `${baseUrl}/post/${encodeURIComponent(item.id)}`,
    lastModified: item.created_at ? new Date(item.created_at) : new Date(),
    changeFrequency: "daily",
    priority: 0.7,
  }));

  return [...staticRoutes, ...productRoutes, ...postRoutes];
}
