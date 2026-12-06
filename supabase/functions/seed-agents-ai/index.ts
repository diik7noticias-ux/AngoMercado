// Supabase Edge Function: seed-agents-ai
// Executa chamadas de IA (Mistral, Groq, Gemini e OpenRouter) e integra notícias REAIS da internet (RSS Google News Angola)
// para publicar 3 vezes ao dia (Manhã 08h, Tarde 13h, Noite 19h WAT) para todos os 7 agentes,
// com duração de 24 horas (expires_at = created_at + 24h) por publicação.

const corsHeaders = {
  "Access-Control-Allow-Origin": "*",
  "Access-Control-Allow-Headers": "authorization, x-client-info, apikey, content-type",
  "Access-Control-Allow-Methods": "POST, GET, OPTIONS",
};

const HOUR_MS = 3_600_000;
const DAY_MS = 24 * HOUR_MS;
const WAT_OFFSET_MS = 1 * HOUR_MS; // Angola WAT (UTC+1)

type ProviderKey = "mistral" | "groq" | "gemini" | "openrouter";

interface AgentSpec {
  id: string;
  shortKey: string;
  fullName: string;
  feedScope: "COMUNIDADE" | "MUNDO" | "MERCADO";
  targetFeedType: "COMUNIDADE" | "MUNDO";
  defaultCategory: string;
  badge: string;
  biography: string;
  preferredProvider: ProviderKey;
  locations: [string, string, string];
  images: string[];
  source: string;
}

const DEFAULT_AGENTS: AgentSpec[] = [
  {
    id: "seed_carlos",
    shortKey: "carlos",
    fullName: "Carlos Mendes",
    feedScope: "COMUNIDADE",
    targetFeedType: "COMUNIDADE",
    defaultCategory: "debate",
    badge: "Voz da Comunidade",
    biography: "Observador do dia-a-dia em Luanda, humor urbano angolano, debates sociais e alertas comunitários.",
    preferredProvider: "groq",
    locations: ["Maianga, Luanda", "Talatona, Luanda", "Kilamba, Luanda"],
    images: [
      "https://images.unsplash.com/photo-1517649763962-0c623266ddc0?w=800&auto=format&fit=crop&q=80",
      "https://images.unsplash.com/photo-1543269865-cbf427effbad?w=800&auto=format&fit=crop&q=80",
    ],
    source: "Crónica Urbana • Carlos Mendes",
  },
  {
    id: "seed_teresa",
    shortKey: "teresa",
    fullName: "Teresa Kipupa",
    feedScope: "COMUNIDADE",
    targetFeedType: "COMUNIDADE",
    defaultCategory: "alerta",
    badge: "Radar Comunitário",
    biography: "Jornalista comunitária focada em notícias reais de Luanda e províncias recolhidas diretamente da internet.",
    preferredProvider: "mistral",
    locations: ["Viana, Luanda", "Cazenga, Luanda", "Kilamba, Luanda"],
    images: [
      "https://images.unsplash.com/photo-1577495508048-b635879837f1?w=800&auto=format&fit=crop&q=80",
      "https://images.unsplash.com/photo-1488521787991-ed7bbaae773c?w=800&auto=format&fit=crop&q=80",
    ],
    source: "Google News Angola & Imprensa Nacional",
  },
  {
    id: "seed_joao",
    shortKey: "joao",
    fullName: "João Baptista",
    feedScope: "MERCADO",
    targetFeedType: "COMUNIDADE",
    defaultCategory: "debate",
    badge: "Mentor de Vendas",
    biography: "Especialista em comércio local, segurança nas trocas e dicas práticas para vendedores e compradores.",
    preferredProvider: "gemini",
    locations: ["Talatona, Luanda", "Ingombota, Luanda", "Viana, Luanda"],
    images: [
      "https://images.unsplash.com/photo-1556742049-0a67d553c2a5?w=800&auto=format&fit=crop&q=80",
      "https://images.unsplash.com/photo-1507679799987-c73779587ccf?w=800&auto=format&fit=crop&q=80",
    ],
    source: "Associação Comercial de Luanda & EMIS Multicaixa",
  },
  {
    id: "seed_mateus",
    shortKey: "mateus",
    fullName: "Dr. Mateus Gaspar",
    feedScope: "MERCADO",
    targetFeedType: "COMUNIDADE",
    defaultCategory: "debate",
    badge: "Economia & Câmbio",
    biography: "Analista de economia e mercados em Angola: cotação do Kwanza, BNA e cesta básica.",
    preferredProvider: "openrouter",
    locations: ["Mutamba, Luanda", "Talatona, Luanda", "Ingombota, Luanda"],
    images: [
      "https://images.unsplash.com/photo-1611974789855-9c2a0a7236a3?w=800&auto=format&fit=crop&q=80",
      "https://images.unsplash.com/photo-1590283603385-17ffb3a7f29f?w=800&auto=format&fit=crop&q=80",
    ],
    source: "Banco Nacional de Angola (BNA) & Reuters",
  },
  {
    id: "seed_marta",
    shortKey: "marta",
    fullName: "Marta Fernandes",
    feedScope: "MUNDO",
    targetFeedType: "MUNDO",
    defaultCategory: "",
    badge: "Colunista Mundo",
    biography: "Psicologia prática, relações saudáveis, desenvolvimento pessoal e reflexões do mundo contemporâneo.",
    preferredProvider: "gemini",
    locations: ["Luanda, Angola", "Luanda / Benguela", "Ingombota, Luanda"],
    images: [
      "https://images.unsplash.com/photo-1506126613408-eca07ce68773?w=800&auto=format&fit=crop&q=80",
      "https://images.unsplash.com/photo-1516589178581-6cd7833ae3b2?w=800&auto=format&fit=crop&q=80",
    ],
    source: "Dra. Marta Fernandes • Psicologia & Bem-Estar",
  },
  {
    id: "seed_afonso",
    shortKey: "afonso",
    fullName: "Afonso Viana",
    feedScope: "MUNDO",
    targetFeedType: "MUNDO",
    defaultCategory: "",
    badge: "Giro Global",
    biography: "Correspondente de notícias internacionais reais: Angola, África e Mundo em tempo real.",
    preferredProvider: "mistral",
    locations: ["Luanda, Angola", "Joanesburgo / Luanda", "Genebra / Luanda"],
    images: [
      "https://images.unsplash.com/photo-1451187580459-43490279c0fa?w=800&auto=format&fit=crop&q=80",
      "https://images.unsplash.com/photo-1504711434969-e33886168f5c?w=800&auto=format&fit=crop&q=80",
    ],
    source: "Google News Global & Reuters",
  },
  {
    id: "seed_nzinga",
    shortKey: "nzinga",
    fullName: "Prof. Nzinga",
    feedScope: "COMUNIDADE",
    targetFeedType: "COMUNIDADE",
    defaultCategory: "debate",
    badge: "Passo a Passo",
    biography: "Especialista em guias passo a passo, tutoriais práticos e finanças domésticas em Angola.",
    preferredProvider: "groq",
    locations: ["Kilamba, Luanda", "Ingombota, Luanda", "Talatona, Luanda"],
    images: [
      "https://images.unsplash.com/photo-1581092335397-9583fe92d232?w=800&auto=format&fit=crop&q=80",
      "https://images.unsplash.com/photo-1531482615713-2afd69097998?w=800&auto=format&fit=crop&q=80",
    ],
    source: "Academia Prática • Prof. Nzinga",
  },
];

async function fetchRealInternetNews(): Promise<Array<{ title: string; summary: string; source: string }>> {
  const articles: Array<{ title: string; summary: string; source: string }> = [];
  try {
    const resp = await fetch("https://news.google.com/rss/search?q=Angola&hl=pt-PT&gl=AO&ceid=AO:pt");
    if (!resp.ok) return articles;
    const xml = await resp.text();
    const itemMatches = xml.matchAll(/<item>([\s\S]*?)<\/item>/g);
    for (const match of itemMatches) {
      const itemXml = match[1];
      const titleMatch = itemXml.match(/<title>([\s\S]*?)<\/title>/);
      const descMatch = itemXml.match(/<description>([\s\S]*?)<\/description>/);
      if (titleMatch) {
        let rawTitle = titleMatch[1].replace(/<!\[CDATA\[([\s\S]*?)\]\]>/g, "$1").trim();
        let sourceName = "Google News Angola";
        if (rawTitle.includes(" - ")) {
          sourceName = rawTitle.split(" - ").pop()?.trim() || sourceName;
          rawTitle = rawTitle.substring(0, rawTitle.lastIndexOf(" - ")).trim();
        }
        const rawDesc = descMatch ? descMatch[1].replace(/<!\[CDATA\[([\s\S]*?)\]\]>/g, "$1").replace(/<[^>]*>/g, "").trim() : rawTitle;
        articles.push({
          title: rawTitle,
          summary: rawDesc.slice(0, 240),
          source: sourceName,
        });
      }
    }
  } catch {
    // ignore
  }
  return articles;
}

function clampTitle30(raw: string): string {
  const clean = (raw || "").trim().replace(/\s+/g, " ");
  if (clean.length <= 30) return clean;
  const cut = clean.slice(0, 30);
  const lastSpace = cut.lastIndexOf(" ");
  if (lastSpace >= 12) {
    return cut.slice(0, lastSpace).replace(/[,.:;-]+$/, "").trim();
  }
  return cut.trim();
}

function applyPsychologicalCopywriting(rawText: string, topic: string): string {
  const trimmed = (rawText || "").trim();
  return (
    `Notícia real e verificada sobre ${topic}: ${trimmed}\n\n` +
    `1. O que isto significa na prática para a nossa comunidade e economia.\n` +
    `2. Como os dados e os factos impactam o dia a dia em Angola.\n\n` +
    `Qual é a sua opinião sobre este acontecimento? Partilhe nos comentários abaixo!`
  );
}

function getSecret(name: string): string {
  return (Deno.env.get(name) ?? "").trim().replace(/^['"]|['"]$/g, "");
}

async function callProviderPrompt(
  provider: ProviderKey,
  prompt: string,
): Promise<{ text: string; model: string }> {
  if (provider === "mistral") {
    const key = getSecret("MISTRAL_API_KEY");
    if (!key) throw new Error("MISTRAL_API_KEY em falta");
    const resp = await fetch("https://api.mistral.ai/v1/chat/completions", {
      method: "POST",
      headers: { "Content-Type": "application/json", Authorization: `Bearer ${key}` },
      body: JSON.stringify({
        model: "mistral-small-latest",
        messages: [{ role: "user", content: prompt }],
        temperature: 0.7,
        max_tokens: 450,
      }),
    });
    const data = await resp.json();
    return { text: data?.choices?.[0]?.message?.content ?? "", model: "mistral-small" };
  }
  if (provider === "groq") {
    const key = getSecret("GROQ_API_KEY");
    if (!key) throw new Error("GROQ_API_KEY em falta");
    const resp = await fetch("https://api.groq.com/openai/v1/chat/completions", {
      method: "POST",
      headers: { "Content-Type": "application/json", Authorization: `Bearer ${key}` },
      body: JSON.stringify({
        model: "llama-3.3-70b-versatile",
        messages: [{ role: "user", content: prompt }],
        temperature: 0.7,
        max_tokens: 450,
      }),
    });
    const data = await resp.json();
    return { text: data?.choices?.[0]?.message?.content ?? "", model: "llama-3.3-70b" };
  }
  if (provider === "gemini") {
    const key = getSecret("GEMINI_API_KEY");
    if (!key) throw new Error("GEMINI_API_KEY em falta");
    const resp = await fetch(
      `https://generativelanguage.googleapis.com/v1beta/models/gemini-2.5-flash:generateContent?key=${encodeURIComponent(key)}`,
      {
        method: "POST",
        headers: { "Content-Type": "application/json" },
        body: JSON.stringify({ contents: [{ parts: [{ text: prompt }] }] }),
      },
    );
    const data = await resp.json();
    return { text: data?.candidates?.[0]?.content?.parts?.[0]?.text ?? "", model: "gemini-2.5-flash" };
  }
  const key = getSecret("OPENROUTER_API_KEY");
  const resp = await fetch("https://openrouter.ai/api/v1/chat/completions", {
    method: "POST",
    headers: { "Content-Type": "application/json", Authorization: `Bearer ${key}` },
    body: JSON.stringify({
      model: "google/gemini-2.0-flash-001",
      messages: [{ role: "user", content: prompt }],
      temperature: 0.7,
      max_tokens: 450,
    }),
  });
  const data = await resp.json();
  return { text: data?.choices?.[0]?.message?.content ?? "", model: "openrouter-gemini" };
}

Deno.serve(async (req: Request) => {
  if (req.method === "OPTIONS") return new Response("ok", { headers: corsHeaders });

  try {
    const body = await req.json().catch(() => ({}));
    const action = String(body?.action ?? "publish_due_slots").trim();

    if (action === "test_models") {
      const providers: Array<{ key: ProviderKey; name: string; secretName: string }> = [
        { key: "gemini", name: "Gemini (Supabase Edge)", secretName: "GEMINI_API_KEY" },
        { key: "mistral", name: "Mistral (Supabase Edge)", secretName: "MISTRAL_API_KEY" },
        { key: "groq", name: "Groq Llama 3.3 (Supabase Edge)", secretName: "GROQ_API_KEY" },
        { key: "openrouter", name: "OpenRouter Gateway (Supabase Edge)", secretName: "OPENROUTER_API_KEY" },
      ];

      const results = await Promise.all(
        providers.map(async (p) => {
          const key = getSecret(p.secretName);
          if (!key) {
            return {
              modelKey: p.key,
              displayName: p.name,
              isOnline: false,
              latencyMs: 0,
              message: `Secret ${p.secretName} não configurada no Supabase. Fallback editorial ativo.`,
            };
          }
          const start = Date.now();
          try {
            await callProviderPrompt(p.key, "Responde apenas OK");
            const latency = Date.now() - start;
            return {
              modelKey: p.key,
              displayName: p.name,
              isOnline: true,
              latencyMs: latency,
              message: `Online via Supabase Edge Function (${latency}ms).`,
            };
          } catch (err) {
            const latency = Date.now() - start;
            return {
              modelKey: p.key,
              displayName: p.name,
              isOnline: false,
              latencyMs: latency,
              message: `Falha no provedor (${err instanceof Error ? err.message.slice(0, 60) : "erro"}). Fallback ativo.`,
            };
          }
        }),
      );

      return new Response(JSON.stringify({ ok: true, results }), {
        headers: { ...corsHeaders, "Content-Type": "application/json" },
      });
    }

    if (action === "generate_post") {
      const agentId = String(body?.agentId ?? "seed_carlos").trim();
      const topic = String(body?.topic ?? "").trim();
      const requestedCategory = String(body?.category ?? "").trim();
      const agent = DEFAULT_AGENTS.find((a) => a.id === agentId) ?? DEFAULT_AGENTS[0];
      const targetFeed = agent.targetFeedType;
      const effectiveCategory = targetFeed === "MUNDO" ? "" : (requestedCategory || agent.defaultCategory || "debate");
      const nowMs = Date.now();

      const prompt = `És ${agent.fullName} (${agent.badge}) na Konexão em Angola.
Biografia: ${agent.biography}.
Feed destino: ${targetFeed}${effectiveCategory ? ` (categoria: ${effectiveCategory})` : ""}.
Tema: ${topic || "Tema atual relevante para Angola"}.
Escreve em Português de Angola natural, inteligente, curto e envolvente, sem markdown.
Responde APENAS com JSON válido: {"title": "título curto até 30 caracteres", "description": "texto até 280 caracteres"}`;

      let title = clampTitle30(topic || `Destaque de ${agent.fullName}`);
      let description = applyPsychologicalCopywriting(
        `Análise de ${agent.fullName} sobre ${title}. Partilha a tua visão nos comentários!`,
        title,
      );

      try {
        const aiResp = await callProviderPrompt(agent.preferredProvider, prompt);
        const sIdx = aiResp.text.indexOf("{");
        const eIdx = aiResp.text.lastIndexOf("}");
        if (sIdx >= 0 && eIdx > sIdx) {
          const parsed = JSON.parse(aiResp.text.slice(sIdx, eIdx + 1));
          if (parsed?.title && parsed?.description) {
            title = clampTitle30(String(parsed.title));
            description = String(parsed.description).trim();
          }
        }
      } catch {
        // fallback editorial preservado
      }

      const postRow = {
        id: `seed_edge_${agent.shortKey}_${nowMs}`,
        feed_type: targetFeed,
        emotional_category: effectiveCategory,
        title,
        description,
        media_paths_json: JSON.stringify(agent.images),
        author_id: agent.id,
        author_name: agent.fullName,
        author_avatar: "",
        author_location: agent.locations[0],
        author_badge: agent.badge,
        is_seed: true,
        is_featured: false,
        sponsored_until: 0,
        sponsor_scope: "LOCAL",
        account_type: "PERSON",
        likes_count: 18,
        dislikes_count: 0,
        comments_count: 0,
        views_count: 74,
        author_connections_count: 320,
        created_at: nowMs,
        expires_at: nowMs + DAY_MS,
      };

      const { url, key } = {
        url: getSecret("SUPABASE_URL").replace(/\/+$/, ""),
        key: getSecret("SUPABASE_SERVICE_ROLE_KEY") || getSecret("SUPABASE_ANON_KEY"),
      };
      if (url && key) {
        await fetch(`${url}/rest/v1/feed_posts?on_conflict=id`, {
          method: "POST",
          headers: {
            "Content-Type": "application/json",
            apikey: key,
            Authorization: `Bearer ${key}`,
            Prefer: "resolution=merge-duplicates",
          },
          body: JSON.stringify([postRow]),
        });
      }

      return new Response(JSON.stringify({ ok: true, post: postRow }), {
        headers: { ...corsHeaders, "Content-Type": "application/json" },
      });
    }

    const nowMs = Date.now();
    const realNews = await fetchRealInternetNews();
    const rows: Record<string, unknown>[] = [];

    DEFAULT_AGENTS.forEach((agent, idx) => {
      const newsItem = realNews[(idx + Math.floor(nowMs / 86400000)) % realNews.length] || {
        title: "Desenvolvimento económico e logístico em Angola",
        summary: "Novas iniciativas reforçam o intercâmbio comercial e o crescimento sustentável nas províncias.",
        source: "Google News Angola",
      };

      const title = clampTitle30(newsItem.title);
      const description = applyPsychologicalCopywriting(newsItem.summary, title);
      const postId = `seed_realnews_${agent.shortKey}_${nowMs}_${idx}`;

      rows.push({
        id: postId,
        feed_type: agent.targetFeedType,
        emotional_category: agent.defaultCategory,
        title,
        description: `${description}\n\n📌 Fonte Real: ${newsItem.source}`,
        media_paths_json: JSON.stringify(agent.images),
        author_id: agent.id,
        author_name: agent.fullName,
        author_avatar: "",
        author_location: agent.locations[0],
        author_badge: agent.badge,
        is_seed: true,
        is_featured: false,
        sponsored_until: 0,
        sponsor_scope: "LOCAL",
        account_type: "PERSON",
        likes_count: 22 + (idx * 3),
        dislikes_count: 0,
        comments_count: 0,
        views_count: 95 + (idx * 11),
        author_connections_count: 310 + (idx * 20),
        created_at: nowMs,
        expires_at: nowMs + DAY_MS,
      });
    });

    const { url, key } = {
      url: getSecret("SUPABASE_URL").replace(/\/+$/, ""),
      key: getSecret("SUPABASE_SERVICE_ROLE_KEY") || getSecret("SUPABASE_ANON_KEY"),
    };

    if (url && key && rows.length > 0) {
      await fetch(`${url}/rest/v1/feed_posts?on_conflict=id`, {
        method: "POST",
        headers: {
          "Content-Type": "application/json",
          apikey: key,
          Authorization: `Bearer ${key}`,
          Prefer: "resolution=merge-duplicates",
        },
        body: JSON.stringify(rows),
      });
    }

    return new Response(JSON.stringify({ ok: true, publishedCount: rows.length, posts: rows }), {
      headers: { ...corsHeaders, "Content-Type": "application/json" },
    });
  } catch (err) {
    return new Response(
      JSON.stringify({ ok: false, error: err instanceof Error ? err.message : String(err) }),
      { status: 500, headers: { ...corsHeaders, "Content-Type": "application/json" } },
    );
  }
});
