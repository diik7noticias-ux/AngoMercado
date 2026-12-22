// Supabase Edge Function: translate-post
// Tradutor gratuito dedicado com cache persistente em public.translation_cache:
//   1. Verifica cache (SHA-256) — traduções repetidas têm custo 0 e resposta imediata.
//   2. Motor principal gratuito: LibreTranslate (se LIBRETRANSLATE_URL estiver definido)
//      ou MyMemory (gratuito, sem chave de API).
//   3. Fallback opcional de IA (Groq/Gemini) apenas se os motores gratuitos falharem.
//   4. Proteção: rate limit duplo (IP + dispositivo), limites de tamanho e Allowlist de idiomas.

const corsHeaders = {
  "Access-Control-Allow-Origin": "*",
  "Access-Control-Allow-Headers": "authorization, x-client-info, apikey, content-type, x-konexao-device-id",
  "Access-Control-Allow-Methods": "POST, OPTIONS",
  "X-Content-Type-Options": "nosniff",
};

const LANG_MAP: Record<string, { code: string; name: string }> = {
  pt: { code: "pt", name: "Português" },
  "pt-pt": { code: "pt", name: "Português" },
  "pt-br": { code: "pt", name: "Português" },
  "português": { code: "pt", name: "Português" },
  portugues: { code: "pt", name: "Português" },
  portuguese: { code: "pt", name: "Português" },
  en: { code: "en", name: "English" },
  "en-us": { code: "en", name: "English" },
  "en-gb": { code: "en", name: "English" },
  "inglês": { code: "en", name: "English" },
  ingles: { code: "en", name: "English" },
  english: { code: "en", name: "English" },
  fr: { code: "fr", name: "Français" },
  "francês": { code: "fr", name: "Français" },
  frances: { code: "fr", name: "Français" },
  french: { code: "fr", name: "Français" },
  es: { code: "es", name: "Español" },
  espanhol: { code: "es", name: "Español" },
  spanish: { code: "es", name: "Español" },
  de: { code: "de", name: "Deutsch" },
  "alemão": { code: "de", name: "Deutsch" },
  alemao: { code: "de", name: "Deutsch" },
  german: { code: "de", name: "Deutsch" },
  it: { code: "it", name: "Italiano" },
  italiano: { code: "it", name: "Italiano" },
  italian: { code: "it", name: "Italiano" },
  ar: { code: "ar", name: "العربية" },
  "árabe": { code: "ar", name: "العربية" },
  arabe: { code: "ar", name: "العربية" },
  arabic: { code: "ar", name: "العربية" },
  zh: { code: "zh", name: "中文" },
  "chinês": { code: "zh", name: "中文" },
  chines: { code: "zh", name: "中文" },
  chinese: { code: "zh", name: "中文" },
  ru: { code: "ru", name: "Русский" },
  russo: { code: "ru", name: "Русский" },
  russian: { code: "ru", name: "Русский" },
  ja: { code: "ja", name: "日本語" },
  "japonês": { code: "ja", name: "日本語" },
  japones: { code: "ja", name: "日本語" },
  japanese: { code: "ja", name: "日本語" },
};

function getSecret(name: string): string {
  return (Deno.env.get(name) ?? "").trim().replace(/^['"]|['"]$/g, "");
}

function jsonResponse(payload: unknown, status = 200): Response {
  return new Response(JSON.stringify(payload), {
    status,
    headers: { ...corsHeaders, "Content-Type": "application/json" },
  });
}

function resolveLang(raw: string): { code: string; name: string } {
  const key = raw.trim().toLowerCase();
  return LANG_MAP[key] ?? { code: "pt", name: "Português" };
}

function getClientIp(req: Request): string {
  return (req.headers.get("x-forwarded-for") ?? req.headers.get("cf-connecting-ip") ?? "")
    .split(",")[0]
    .trim()
    .replace(/[^0-9A-Fa-f:.]/g, "")
    .slice(0, 45) || "unknown_ip";
}

function getDeviceKey(req: Request): string {
  const raw = (req.headers.get("x-konexao-device-id") ?? "")
    .trim()
    .replace(/[^A-Za-z0-9_.:-]/g, "");
  return raw.length >= 4 && raw.length <= 80 ? `dev:${raw}` : `ip:${getClientIp(req)}`;
}

async function sha256Hex(input: string): Promise<string> {
  const bytes = new TextEncoder().encode(input);
  const hash = await crypto.subtle.digest("SHA-256", bytes);
  return Array.from(new Uint8Array(hash))
    .map((b) => b.toString(16).padStart(2, "0"))
    .join("");
}

async function checkRateLimit(url: string, serviceKey: string, bucket: string, max: number, windowSeconds: number): Promise<boolean> {
  if (!url || !serviceKey) return true;
  try {
    const resp = await fetch(`${url}/rest/v1/rpc/check_edge_rate_limit`, {
      method: "POST",
      headers: {
        "Content-Type": "application/json",
        apikey: serviceKey,
        Authorization: `Bearer ${serviceKey}`,
      },
      body: JSON.stringify({ p_bucket_key: bucket, p_max: max, p_window_seconds: windowSeconds }),
    });
    if (!resp.ok) return true;
    const data = await resp.json().catch(() => null);
    if (data && typeof data === "object" && "ok" in data) return Boolean(data.ok);
    return true;
  } catch {
    return true;
  }
}

function splitChunks(text: string, maxLen = 450): string[] {
  const clean = text.trim();
  if (!clean) return [];
  if (clean.length <= maxLen) return [clean];
  const chunks: string[] = [];
  let rest = clean;
  while (rest.length > 0) {
    if (rest.length <= maxLen) {
      chunks.push(rest);
      break;
    }
    let idx = rest.lastIndexOf("\n", maxLen);
    if (idx < 120) idx = rest.lastIndexOf(". ", maxLen);
    if (idx < 120) idx = rest.lastIndexOf(" ", maxLen);
    if (idx < 120) idx = maxLen;
    chunks.push(rest.slice(0, idx).trim());
    rest = rest.slice(idx).trim();
  }
  return chunks.filter(Boolean);
}

async function translateViaLibre(text: string, targetCode: string): Promise<string | null> {
  const baseUrl = getSecret("LIBRETRANSLATE_URL").replace(/\/+$/, "");
  if (!baseUrl || !baseUrl.startsWith("https://")) return null;
  const apiKey = getSecret("LIBRETRANSLATE_API_KEY");
  try {
    const body: Record<string, string> = { q: text, source: "auto", target: targetCode, format: "text" };
    if (apiKey) body.api_key = apiKey;
    const resp = await fetch(`${baseUrl}/translate`, {
      method: "POST",
      headers: { "Content-Type": "application/json" },
      body: JSON.stringify(body),
    });
    if (!resp.ok) return null;
    const data = await resp.json().catch(() => null);
    const out = String(data?.translatedText ?? "").trim();
    return out || null;
  } catch {
    return null;
  }
}

async function translateViaMyMemoryChunk(chunk: string, targetCode: string): Promise<string | null> {
  const contactEmail = getSecret("TRANSLATE_CONTACT_EMAIL");
  const guessSource = targetCode === "en" ? "pt" : "en";
  const params = new URLSearchParams({
    q: chunk,
    langpair: `Autodetect|${targetCode}`,
  });
  if (contactEmail) params.set("de", contactEmail);
  try {
    const resp = await fetch(`https://api.mymemory.translated.net/get?${params.toString()}`);
    if (!resp.ok) return null;
    const data = await resp.json().catch(() => null);
    let out = String(data?.responseData?.translatedText ?? "").trim();
    const status = Number(data?.responseStatus ?? 0);
    if (status === 429 || !out || out.toUpperCase().includes("MYMEMORY WARNING")) return null;
    if (out.toLowerCase() === chunk.toLowerCase() && guessSource !== targetCode) {
      const retryParams = new URLSearchParams({ q: chunk, langpair: `${guessSource}|${targetCode}` });
      if (contactEmail) retryParams.set("de", contactEmail);
      const retry = await fetch(`https://api.mymemory.translated.net/get?${retryParams.toString()}`);
      if (retry.ok) {
        const retryData = await retry.json().catch(() => null);
        const retryOut = String(retryData?.responseData?.translatedText ?? "").trim();
        if (retryOut && !retryOut.toUpperCase().includes("MYMEMORY WARNING")) out = retryOut;
      }
    }
    return out || null;
  } catch {
    return null;
  }
}

async function translateViaMyMemory(text: string, targetCode: string): Promise<string | null> {
  const chunks = splitChunks(text, 450);
  if (chunks.length === 0) return "";
  const results: string[] = [];
  for (const chunk of chunks) {
    const translated = await translateViaMyMemoryChunk(chunk, targetCode);
    if (!translated) return null;
    results.push(translated);
  }
  return results.join(" ").trim();
}

async function translateViaAiFallback(
  title: string,
  text: string,
  targetName: string,
): Promise<{ title: string; text: string; provider: string } | null> {
  const groqKey = getSecret("GROQ_API_KEY");
  const geminiKey = getSecret("GEMINI_API_KEY");
  const prompt =
    `Traduza o título e o texto abaixo para ${targetName}. ` +
    `Responda APENAS JSON válido: {"translatedTitle":"...","translatedText":"..."}.\n` +
    `Título: ${title}\nTexto: ${text}`;

  if (groqKey) {
    try {
      const resp = await fetch("https://api.groq.com/openai/v1/chat/completions", {
        method: "POST",
        headers: { "Content-Type": "application/json", Authorization: `Bearer ${groqKey}` },
        body: JSON.stringify({
          model: "llama-3.1-8b-instant",
          temperature: 0.1,
          response_format: { type: "json_object" },
          messages: [{ role: "user", content: prompt }],
        }),
      });
      if (resp.ok) {
        const data = await resp.json().catch(() => null);
        const parsed = JSON.parse(String(data?.choices?.[0]?.message?.content ?? "{}"));
        const t = String(parsed?.translatedTitle ?? "").trim();
        const b = String(parsed?.translatedText ?? "").trim();
        if (t || b) return { title: t, text: b, provider: "groq_fallback" };
      }
    } catch { /* tenta próximo */ }
  }

  if (geminiKey) {
    try {
      const resp = await fetch(
        `https://generativelanguage.googleapis.com/v1beta/models/gemini-2.0-flash:generateContent?key=${encodeURIComponent(geminiKey)}`,
        {
          method: "POST",
          headers: { "Content-Type": "application/json" },
          body: JSON.stringify({
            contents: [{ parts: [{ text: prompt }] }],
            generationConfig: { temperature: 0.1, responseMimeType: "application/json" },
          }),
        },
      );
      if (resp.ok) {
        const data = await resp.json().catch(() => null);
        const raw = String(data?.candidates?.[0]?.content?.parts?.[0]?.text ?? "{}");
        const parsed = JSON.parse(raw);
        const t = String(parsed?.translatedTitle ?? "").trim();
        const b = String(parsed?.translatedText ?? "").trim();
        if (t || b) return { title: t, text: b, provider: "gemini_fallback" };
      }
    } catch { /* sem fallback */ }
  }
  return null;
}

Deno.serve(async (req: Request) => {
  if (req.method === "OPTIONS") return new Response("ok", { headers: corsHeaders });
  if (req.method !== "POST") return jsonResponse({ ok: false, error: "Método não permitido." }, 405);

  try {
    const supabaseUrl = getSecret("SUPABASE_URL").replace(/\/+$/, "");
    const serviceKey = getSecret("SUPABASE_SERVICE_ROLE_KEY");
    const dbHeaders = {
      apikey: serviceKey,
      Authorization: `Bearer ${serviceKey}`,
      "Content-Type": "application/json",
    };

    const ipOk = await checkRateLimit(supabaseUrl, serviceKey, `tr_ip:${getClientIp(req)}`, 60, 600);
    const devOk = ipOk && await checkRateLimit(supabaseUrl, serviceKey, `tr:${getDeviceKey(req)}`, 35, 600);
    if (!ipOk || !devOk) {
      return jsonResponse({ ok: false, error: "Muitas traduções seguidas. Aguarde alguns minutos." }, 429);
    }

    const body = await req.json().catch(() => ({})) as Record<string, unknown>;
    const rawTitle = String(body?.title ?? "").trim();
    const rawText = String(body?.text ?? "").trim();
    const target = resolveLang(String(body?.targetLanguage ?? "pt"));

    if (!rawTitle && !rawText) {
      return jsonResponse({ ok: false, error: "Nenhum texto fornecido para tradução." }, 400);
    }
    if (rawTitle.length > 200 || rawText.length > 2500) {
      return jsonResponse({ ok: false, error: "Texto demasiado longo para tradução." }, 400);
    }

    const cacheKey = await sha256Hex(`${target.code}|${rawTitle}|${rawText}`);

    // 1. Verificar cache persistente no Supabase (0 chamadas externas!)
    if (supabaseUrl && serviceKey) {
      try {
        const cacheResp = await fetch(
          `${supabaseUrl}/rest/v1/translation_cache?select=translated_title,translated_text,provider,hits&cache_key=eq.${cacheKey}&limit=1`,
          { headers: dbHeaders },
        );
        if (cacheResp.ok) {
          const rows = await cacheResp.json().catch(() => []);
          if (Array.isArray(rows) && rows.length > 0) {
            const hit = rows[0];
            fetch(`${supabaseUrl}/rest/v1/translation_cache?cache_key=eq.${cacheKey}`, {
              method: "PATCH",
              headers: dbHeaders,
              body: JSON.stringify({ hits: Number(hit.hits ?? 1) + 1, updated_at: Date.now() }),
            }).catch(() => {});
            return jsonResponse({
              ok: true,
              translatedTitle: String(hit.translated_title ?? ""),
              translatedText: String(hit.translated_text ?? ""),
              provider: `${String(hit.provider ?? "cache")}_cached`,
              cached: true,
            });
          }
        }
      } catch { /* segue para tradutor gratuito */ }
    }

    // 2. Motores gratuitos (LibreTranslate se configurado, depois MyMemory sem chave)
    let translatedTitle = rawTitle ? await translateViaLibre(rawTitle, target.code) : "";
    let translatedText = rawText ? await translateViaLibre(rawText, target.code) : "";
    let provider = "libretranslate";

    if ((rawTitle && !translatedTitle) || (rawText && !translatedText)) {
      translatedTitle = rawTitle ? await translateViaMyMemory(rawTitle, target.code) : "";
      translatedText = rawText ? await translateViaMyMemory(rawText, target.code) : "";
      provider = "mymemory";
    }

    // 3. Fallback opcional de IA apenas se os motores gratuitos falharem
    if ((rawTitle && !translatedTitle) || (rawText && !translatedText)) {
      const ai = await translateViaAiFallback(rawTitle, rawText, target.name);
      if (!ai) {
        return jsonResponse({ ok: false, error: "Serviço de tradução temporariamente indisponível. Tente novamente." }, 502);
      }
      translatedTitle = ai.title;
      translatedText = ai.text;
      provider = ai.provider;
    }

    // 4. Guardar no cache para os próximos utilizadores
    if (supabaseUrl && serviceKey) {
      fetch(`${supabaseUrl}/rest/v1/translation_cache`, {
        method: "POST",
        headers: { ...dbHeaders, Prefer: "resolution=merge-duplicates" },
        body: JSON.stringify({
          cache_key: cacheKey,
          target_lang: target.code,
          translated_title: translatedTitle ?? "",
          translated_text: translatedText ?? "",
          provider,
          hits: 1,
          created_at: Date.now(),
          updated_at: Date.now(),
        }),
      }).catch(() => {});
    }

    return jsonResponse({
      ok: true,
      translatedTitle: translatedTitle ?? "",
      translatedText: translatedText ?? "",
      provider,
      cached: false,
    });
  } catch (err) {
    console.error("[translate-post] erro:", err);
    return jsonResponse({ ok: false, error: "Erro interno ao traduzir texto." }, 500);
  }
});
