import type { MetadataRoute } from "next";
import { UNIFIED_CATEGORY_OPTIONS } from "@/lib/format";
import { fetchSitemapUnifiedItems } from "@/lib/supabase";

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
    ...UNIFIED_CATEGORY_OPTIONS.filter((c) => c.slug !== "tudo").map((cat) => ({
      url: `${baseUrl}/categoria/${cat.slug}`,
      lastModified: new Date(),
      changeFrequency: "daily" as const,
      priority: 0.7,
    })),
  ];

  const unifiedItems = await fetchSitemapUnifiedItems();

  const itemRoutes: MetadataRoute.Sitemap = unifiedItems.map((item) => ({
    url: `${baseUrl}/item/${encodeURIComponent(item.id)}`,
    lastModified: item.created_at ? new Date(item.created_at) : new Date(),
    changeFrequency: "daily",
    priority: 0.8,
  }));

  return [...staticRoutes, ...itemRoutes];
}
