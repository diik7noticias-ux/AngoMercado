// Supabase Edge Function: open-post
// Página web leve e segura para partilha de publicações e anúncios da Konexão.
// Mostra o conteúdo da publicação na web (com preview OpenGraph) e abre diretamente no app
// via konexao://open?type=...&id=...&ref=... — sem redirecionar para download de APK.

import { createClient } from "https://esm.sh/@supabase/supabase-js@2";

function escapeHtml(raw: string): string {
  return String(raw || "")
    .replace(/&/g, "&amp;")
    .replace(/</g, "&lt;")
    .replace(/>/g, "&gt;")
    .replace(/"/g, "&quot;")
    .replace(/'/g, "&#39;");
}

function getEnv(name: string): string {
  return (Deno.env.get(name) ?? "").trim();
}

Deno.serve(async (req: Request) => {
  const url = new URL(req.url);
  const typeParam = (url.searchParams.get("type") || "post").toLowerCase();
  const rawIdParam = (url.searchParams.get("id") || url.searchParams.get("post") || "").trim();
  const idParam = /^[A-Za-z0-9_.:-]{1,120}$/.test(rawIdParam) ? rawIdParam : "";
  const rawRefParam = (url.searchParams.get("ref") || "").trim().toUpperCase();
  const refParam = /^[A-Z0-9_-]{3,24}$/.test(rawRefParam) ? rawRefParam : "";
  const isProduct = typeParam === "product" || typeParam === "produto";

  let title = "Konexão • Publicação";
  let description = "Veja esta publicação e conecte-se com a comunidade Konexão.";
  let author = "Konexão";
  let location = "Angola";
  let priceText = "";
  let imageUrl = "";

  const supabaseUrl = getEnv("SUPABASE_URL");
  const supabaseKey = getEnv("SUPABASE_ANON_KEY");

  const parseFirstMedia = (mediaPathsJson: unknown, fallbackThumb = ""): string => {
    const thumb = String(fallbackThumb || "").trim();
    if (thumb) return thumb;
    try {
      const parsed = typeof mediaPathsJson === "string" ? JSON.parse(mediaPathsJson) : mediaPathsJson;
      if (Array.isArray(parsed)) {
        const first = parsed.map((s) => String(s || "").trim()).find(Boolean);
        if (first) return first;
      }
    } catch (_) {
      // ignora JSON inválido
    }
    return "";
  };

  if (idParam && supabaseUrl && supabaseKey) {
    try {
      const sb = createClient(supabaseUrl, supabaseKey);
      const nowMs = Date.now();
      if (isProduct) {
        const { data } = await sb
          .from("products")
          .select("id,title,description,price_kwanza,price_on_request,seller_name,origin_province,origin_municipality,media_paths_json,thumbnail_path,expires_at")
          .eq("id", idParam)
          .maybeSingle();
        if (data && (Number(data.expires_at || 0) === 0 || Number(data.expires_at) > nowMs)) {
          title = String(data.title || title);
          description = String(data.description || description).slice(0, 280);
          author = String(data.seller_name || author);
          location = [data.origin_municipality, data.origin_province].filter(Boolean).join(", ") || "Angola";
          priceText = data.price_on_request
            ? "Preço sob consulta"
            : `${Number(data.price_kwanza || 0).toLocaleString("pt-PT")} Kz`;
          const firstMedia = parseFirstMedia(data.media_paths_json, data.thumbnail_path);
          if (firstMedia.startsWith("https://")) {
            imageUrl = firstMedia;
          } else if (firstMedia && !firstMedia.startsWith("http://")) {
            imageUrl = `${supabaseUrl}/storage/v1/object/public/product-media/products/${encodeURIComponent(idParam)}/${encodeURIComponent(firstMedia)}`;
          }
        }
      } else {
        const { data } = await sb
          .from("feed_posts")
          .select("id,title,description,author_name,author_location,media_paths_json,expires_at")
          .eq("id", idParam)
          .maybeSingle();
        if (data && (Number(data.expires_at || 0) === 0 || Number(data.expires_at) > nowMs)) {
          title = String(data.title || "").trim() || String(data.description || "").slice(0, 70) || title;
          description = String(data.description || description).slice(0, 280);
          author = String(data.author_name || author);
          location = String(data.author_location || "").trim() || "Angola";
          const firstMedia = parseFirstMedia(data.media_paths_json);
          if (firstMedia.startsWith("https://")) {
            imageUrl = firstMedia;
          } else if (firstMedia && !firstMedia.startsWith("http://")) {
            imageUrl = `${supabaseUrl}/storage/v1/object/public/product-media/social/${encodeURIComponent(idParam)}/${encodeURIComponent(firstMedia)}`;
          }
        }
      }
    } catch (_) {
      // fallback gracioso para texto genérico
    }
  }

  const deepLinkQuery = new URLSearchParams();
  deepLinkQuery.set("type", isProduct ? "product" : "post");
  if (idParam) deepLinkQuery.set("id", idParam);
  if (refParam) deepLinkQuery.set("ref", refParam);
  const deepLinkUrl = `konexao://open?${deepLinkQuery.toString()}`;

  const safeTitle = escapeHtml(title);
  const safeDesc = escapeHtml(description);
  const safeAuthor = escapeHtml(author);
  const safeLoc = escapeHtml(location);
  const safePrice = escapeHtml(priceText);
  const safeImg = imageUrl.startsWith("https://") ? escapeHtml(imageUrl) : "";
  const safeRef = escapeHtml(refParam);
  const safeDeepLink = escapeHtml(deepLinkUrl);

  const html = `<!doctype html>
<html lang="pt">
<head>
  <meta charset="utf-8" />
  <meta name="viewport" content="width=device-width,initial-scale=1" />
  <title>${safeTitle}</title>
  <meta property="og:title" content="${safeTitle}" />
  <meta property="og:description" content="${safeDesc}" />
  ${safeImg ? `<meta property="og:image" content="${safeImg}" />` : ""}
  <meta property="og:type" content="article" />
  <style>
    body{margin:0;font-family:-apple-system,BlinkMacSystemFont,"Segoe UI",Roboto,sans-serif;background:#f4f6fb;color:#111827;display:flex;justify-content:center;padding:24px 16px;}
    .card{max-width:460px;width:100%;background:#fff;border-radius:20px;box-shadow:0 12px 32px rgba(17,24,39,.08);overflow:hidden;}
    .hero{width:100%;max-height:280px;object-fit:cover;display:block;background:#e5e7eb;}
    .body{padding:20px;}
    .badge{display:inline-block;background:#e0e7ff;color:#1d4ed8;font-weight:700;font-size:12px;padding:4px 10px;border-radius:999px;margin-bottom:10px;}
    h1{font-size:20px;line-height:1.3;margin:0 0 8px;}
    .meta{font-size:13px;color:#6b7280;margin-bottom:12px;}
    .price{font-size:18px;font-weight:800;color:#047857;margin:8px 0 12px;}
    p{font-size:15px;line-height:1.5;color:#374151;margin:0 0 18px;white-space:pre-line;}
    .btn{display:block;text-align:center;background:#1d4ed8;color:#fff;text-decoration:none;font-weight:700;padding:14px 16px;border-radius:14px;font-size:15px;}
    .ref{margin-top:14px;padding:10px 12px;background:#ecfdf5;border:1px solid #a7f3d0;color:#065f46;border-radius:12px;font-size:13px;text-align:center;}
  </style>
</head>
<body>
  <div class="card">
    ${safeImg ? `<img class="hero" src="${safeImg}" alt="${safeTitle}" />` : ""}
    <div class="body">
      <div class="badge">${isProduct ? "Mercado Konexão" : "Comunidade Konexão"}</div>
      <h1>${safeTitle}</h1>
      <div class="meta">${safeAuthor} • ${safeLoc}</div>
      ${safePrice ? `<div class="price">${safePrice}</div>` : ""}
      <p>${safeDesc}</p>
      <a class="btn" href="${safeDeepLink}">Abrir na Konexão</a>
      ${safeRef ? `<div class="ref">Código de convite: <strong>${safeRef}</strong></div>` : ""}
    </div>
  </div>
</body>
</html>`;

  return new Response(html, {
    headers: {
      "Content-Type": "text/html; charset=utf-8",
      "Cache-Control": "public, max-age=120",
      "X-Content-Type-Options": "nosniff",
      "X-Frame-Options": "DENY",
      "Referrer-Policy": "no-referrer",
      "Content-Security-Policy": "default-src 'none'; img-src https:; style-src 'unsafe-inline'; base-uri 'none'; form-action 'none';",
    },
  });
});
