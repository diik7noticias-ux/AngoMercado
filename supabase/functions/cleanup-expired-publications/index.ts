// Supabase Edge Function: cleanup-expired-publications
// Executa a limpeza automática horária de publicações expiradas e das suas imagens
// armazenadas no bucket "product-media" do Supabase Storage:
// - Agentes IA (is_seed = true): eliminados imediatamente ao expirar (24h).
// - Publicações de utilizadores (products e feed_posts is_seed = false): ficam ocultas
//   ao expirar (48h ou prazo patrocinado pago) e permanecem 24h na conta do dono para
//   republicar; após 24h de carência, são eliminadas da BD e do Storage (apenas imagens
//   em products/<id>/ e social/<id>/, preservando avatars/, verification-docs e links externos).
// - Patrocínios vencidos: desativa is_featured quando sponsored_until <= agora.
// - Notificações antigas (+48h): removidas automaticamente.

const corsHeaders = {
  "Access-Control-Allow-Origin": "*",
  "Access-Control-Allow-Headers": "authorization, x-client-info, apikey, content-type, x-cron-secret",
  "Access-Control-Allow-Methods": "POST, GET, OPTIONS",
  "X-Content-Type-Options": "nosniff",
};

const HOUR_MS = 3_600_000;
const GRACE_24H_MS = 24 * HOUR_MS;
const NOTIF_48H_MS = 48 * HOUR_MS;
const BUCKET_MEDIA = "product-media";

function getSecret(name: string): string {
  return (Deno.env.get(name) ?? "").trim().replace(/^['"]|['"]$/g, "");
}

function getSupabaseAdmin() {
  const url = getSecret("SUPABASE_URL").replace(/\/+$/, "");
  const key = getSecret("SUPABASE_SERVICE_ROLE_KEY");
  return { url, key };
}

function constantTimeEquals(a: string, b: string): boolean {
  if (!a || !b || a.length !== b.length) return false;
  let diff = 0;
  for (let i = 0; i < a.length; i++) {
    diff |= a.charCodeAt(i) ^ b.charCodeAt(i);
  }
  return diff === 0;
}

function isAuthorizedCronRequest(req: Request, serviceRoleKey: string): boolean {
  const cronSecret = getSecret("CRON_SECRET");
  const authHeader = (req.headers.get("authorization") ?? "").trim();
  const bearer = authHeader.toLowerCase().startsWith("bearer ") ? authHeader.slice(7).trim() : "";
  const headerSecret = (req.headers.get("x-cron-secret") ?? "").trim();

  if (serviceRoleKey && constantTimeEquals(bearer, serviceRoleKey)) return true;
  if (cronSecret && (constantTimeEquals(headerSecret, cronSecret) || constantTimeEquals(bearer, cronSecret))) return true;
  return false;
}

function adminHeaders(key: string): Record<string, string> {
  return {
    apikey: key,
    Authorization: `Bearer ${key}`,
    "Content-Type": "application/json",
  };
}

function parseMediaPaths(rawJson: unknown): string[] {
  if (typeof rawJson !== "string" || !rawJson.trim()) return [];
  try {
    const parsed = JSON.parse(rawJson);
    if (!Array.isArray(parsed)) return [];
    return parsed
      .map((item) => String(item ?? "").trim())
      .filter((item) => item.length > 0 && !item.startsWith("http://") && !item.startsWith("https://"));
  } catch {
    return [];
  }
}

async function listFolderObjects(
  url: string,
  key: string,
  prefix: string,
): Promise<string[]> {
  try {
    const resp = await fetch(`${url}/storage/v1/object/list/${BUCKET_MEDIA}`, {
      method: "POST",
      headers: adminHeaders(key),
      body: JSON.stringify({
        prefix,
        limit: 100,
        offset: 0,
      }),
    });
    if (!resp.ok) return [];
    const items = await resp.json().catch(() => []);
    if (!Array.isArray(items)) return [];
    const cleanPrefix = prefix.replace(/\/+$/, "");
    return items
      .map((obj: { name?: unknown; id?: unknown }) => String(obj?.name ?? "").trim())
      .filter((name) => name.length > 0 && !name.endsWith("/"))
      .map((name) => `${cleanPrefix}/${name}`);
  } catch {
    return [];
  }
}

async function deleteStoragePaths(
  url: string,
  key: string,
  paths: string[],
): Promise<number> {
  const unique = Array.from(new Set(paths.map((p) => p.replace(/^\/+/, "")).filter((p) => p.length > 0)));
  if (unique.length === 0) return 0;

  let removed = 0;
  for (let i = 0; i < unique.length; i += 100) {
    const chunk = unique.slice(i, i + 100);
    try {
      const resp = await fetch(`${url}/storage/v1/object/${BUCKET_MEDIA}`, {
        method: "DELETE",
        headers: adminHeaders(key),
        body: JSON.stringify({ prefixes: chunk }),
      });
      if (resp.ok) {
        removed += chunk.length;
      }
    } catch {
      // continua limpeza dos restantes lotes
    }
  }
  return removed;
}

function encodeInFilter(ids: string[]): string {
  return `(${ids.map((id) => `"${id.replace(/"/g, '\\"')}"`).join(",")})`;
}

async function cleanupAuxTablesForIds(
  url: string,
  key: string,
  ids: string[],
  isProduct: boolean,
) {
  if (ids.length === 0) return;
  const headers = adminHeaders(key);
  for (let i = 0; i < ids.length; i += 50) {
    const chunk = ids.slice(i, i + 50);
    const inExpr = encodeURIComponent(encodeInFilter(chunk));

    // Ignorar erros caso post_views_by_region ainda não exista em algum ambiente
    await fetch(`${url}/rest/v1/post_views_by_region?post_id=in.${inExpr}`, {
      method: "DELETE",
      headers,
    }).catch(() => {});

    await fetch(`${url}/rest/v1/saved_posts?target_id=in.${inExpr}`, {
      method: "DELETE",
      headers,
    }).catch(() => {});

    if (isProduct) {
      await fetch(`${url}/rest/v1/app_notifications?or=(target_product_id.in.${inExpr},product_id.in.${inExpr})`, {
        method: "DELETE",
        headers,
      }).catch(() => {});
    } else {
      await fetch(`${url}/rest/v1/app_notifications?feed_post_id=in.${inExpr}`, {
        method: "DELETE",
        headers,
      }).catch(() => {});
    }
  }
}

Deno.serve(async (req: Request) => {
  if (req.method === "OPTIONS") return new Response("ok", { headers: corsHeaders });

  try {
    const { url, key } = getSupabaseAdmin();
    if (!url || !key) {
      return new Response(
        JSON.stringify({ ok: false, error: "Configuração de servidor em falta." }),
        { status: 500, headers: { ...corsHeaders, "Content-Type": "application/json" } },
      );
    }

    if (!isAuthorizedCronRequest(req, key)) {
      return new Response(
        JSON.stringify({ ok: false, error: "Não autorizado." }),
        { status: 401, headers: { ...corsHeaders, "Content-Type": "application/json" } },
      );
    }

    const nowMs = Date.now();
    const graceCutoffMs = nowMs - GRACE_24H_MS;
    const notifCutoffMs = nowMs - NOTIF_48H_MS;
    const headers = adminHeaders(key);

    // 1. Desativar destaques / patrocínios cujo prazo pago terminou
    await fetch(
      `${url}/rest/v1/products?is_featured=eq.true&sponsored_until=gt.0&sponsored_until=lte.${nowMs}`,
      {
        method: "PATCH",
        headers,
        body: JSON.stringify({ is_featured: false, sponsor_scope: "LOCAL" }),
      },
    ).catch(() => {});

    await fetch(
      `${url}/rest/v1/feed_posts?is_featured=eq.true&sponsored_until=gt.0&sponsored_until=lte.${nowMs}`,
      {
        method: "PATCH",
        headers,
        body: JSON.stringify({ is_featured: false, sponsor_scope: "LOCAL" }),
      },
    ).catch(() => {});

    // 2. Buscar publicações de Agentes IA expiradas (24h exatas -> eliminar já)
    const expiredAgentResp = await fetch(
      `${url}/rest/v1/feed_posts?select=id,media_paths_json&is_seed=eq.true&expires_at=gt.0&expires_at=lte.${nowMs}&limit=200`,
      { headers },
    );
    const expiredAgentPosts = expiredAgentResp.ok ? await expiredAgentResp.json().catch(() => []) : [];

    // 3. Buscar publicações de utilizadores na Comunidade/Mundo após 24h de carência (expires_at <= now - 24h)
    const staleUserPostResp = await fetch(
      `${url}/rest/v1/feed_posts?select=id,media_paths_json&is_seed=eq.false&expires_at=gt.0&expires_at=lte.${graceCutoffMs}&limit=200`,
      { headers },
    );
    const staleUserPosts = staleUserPostResp.ok ? await staleUserPostResp.json().catch(() => []) : [];

    const allSocialToDelete = [
      ...(Array.isArray(expiredAgentPosts) ? expiredAgentPosts : []),
      ...(Array.isArray(staleUserPosts) ? staleUserPosts : []),
    ];

    const socialStoragePaths: string[] = [];
    const socialIds: string[] = [];

    for (const post of allSocialToDelete) {
      const id = String(post?.id ?? "").trim();
      if (!id) continue;
      socialIds.push(id);

      const listed = await listFolderObjects(url, key, `social/${id}`);
      socialStoragePaths.push(...listed);

      const jsonFiles = parseMediaPaths(post?.media_paths_json);
      for (const fname of jsonFiles) {
        socialStoragePaths.push(`social/${id}/${fname}`);
      }
    }

    const removedSocialImages = await deleteStoragePaths(url, key, socialStoragePaths);

    if (socialIds.length > 0) {
      for (let i = 0; i < socialIds.length; i += 50) {
        const chunk = socialIds.slice(i, i + 50);
        const inExpr = encodeURIComponent(encodeInFilter(chunk));
        await fetch(`${url}/rest/v1/feed_posts?id=in.${inExpr}`, {
          method: "DELETE",
          headers,
        });
      }
      await cleanupAuxTablesForIds(url, key, socialIds, false);
    }

    // 4. Buscar anúncios do Mercado após 24h de carência privada (expires_at <= now - 24h)
    const staleProductsResp = await fetch(
      `${url}/rest/v1/products?select=id,media_paths_json,thumbnail_path&expires_at=gt.0&expires_at=lte.${graceCutoffMs}&limit=200`,
      { headers },
    );
    const staleProducts = staleProductsResp.ok ? await staleProductsResp.json().catch(() => []) : [];

    const productStoragePaths: string[] = [];
    const productIds: string[] = [];

    if (Array.isArray(staleProducts)) {
      for (const prod of staleProducts) {
        const id = String(prod?.id ?? "").trim();
        if (!id) continue;
        productIds.push(id);

        const listed = await listFolderObjects(url, key, `products/${id}`);
        productStoragePaths.push(...listed);

        const jsonFiles = parseMediaPaths(prod?.media_paths_json);
        for (const fname of jsonFiles) {
          productStoragePaths.push(`products/${id}/${fname}`);
        }
        const thumb = String(prod?.thumbnail_path ?? "").trim();
        if (thumb && !thumb.startsWith("http://") && !thumb.startsWith("https://")) {
          productStoragePaths.push(`products/${id}/${thumb}`);
        }
      }
    }

    const removedProductImages = await deleteStoragePaths(url, key, productStoragePaths);

    if (productIds.length > 0) {
      for (let i = 0; i < productIds.length; i += 50) {
        const chunk = productIds.slice(i, i + 50);
        const inExpr = encodeURIComponent(encodeInFilter(chunk));
        await fetch(`${url}/rest/v1/products?id=in.${inExpr}`, {
          method: "DELETE",
          headers,
        });
      }
      await cleanupAuxTablesForIds(url, key, productIds, true);
    }

    // 5. Limpar notificações antigas (+48h)
    await fetch(
      `${url}/rest/v1/app_notifications?created_at=gt.0&created_at=lt.${notifCutoffMs}`,
      {
        method: "DELETE",
        headers,
      },
    ).catch(() => {});

    return new Response(
      JSON.stringify({
        ok: true,
        deleted_agent_posts: Array.isArray(expiredAgentPosts) ? expiredAgentPosts.length : 0,
        deleted_user_social_posts: Array.isArray(staleUserPosts) ? staleUserPosts.length : 0,
        deleted_market_products: productIds.length,
        deleted_storage_images: removedSocialImages + removedProductImages,
        ran_at: nowMs,
      }),
      { status: 200, headers: { ...corsHeaders, "Content-Type": "application/json" } },
    );
  } catch (err) {
    console.error("[cleanup-expired-publications] erro interno:", err);
    return new Response(
      JSON.stringify({ ok: false, error: "Erro interno ao executar limpeza." }),
      { status: 500, headers: { ...corsHeaders, "Content-Type": "application/json" } },
    );
  }
});
