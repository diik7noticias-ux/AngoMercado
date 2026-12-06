// Supabase Edge Function: seed-agents-ai
// Automação editorial multi-IA (Gemini, Groq, Mistral e OpenRouter) com fallback automático
// entre as 4 chaves, técnicas reais de psicologia social e expiração exata de 24 horas.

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
  badge: "Verificado" | "Empresa" | "Loja Oficial";
  accountType: "PERSON" | "STORE";
  biography: string;
  voiceStyle: string;
  preferredProvider: ProviderKey;
  locations: [string, string, string];
  images: string[];
}

const DEFAULT_AGENTS: AgentSpec[] = [
  {
    id: "seed_carlos",
    shortKey: "carlos",
    fullName: "Carlos Mendes",
    feedScope: "COMUNIDADE",
    targetFeedType: "COMUNIDADE",
    defaultCategory: "debate",
    badge: "Verificado",
    accountType: "PERSON",
    biography: "Observador do dia-a-dia em Luanda, humor urbano angolano, trânsito, vizinhança e dilemas cotidianos.",
    voiceStyle: "Irónico leve, próximo da rua em Luanda, frases curtas com identificação imediata e escolha A/B no fim.",
    preferredProvider: "groq",
    locations: ["Maianga, Luanda", "Talatona, Luanda", "Kilamba, Luanda"],
    images: [
      "https://images.unsplash.com/photo-1517649763962-0c623266ddc0?w=800&auto=format&fit=crop&q=80",
      "https://images.unsplash.com/photo-1543269865-cbf427effbad?w=800&auto=format&fit=crop&q=80",
    ],
  },
  {
    id: "seed_teresa",
    shortKey: "teresa",
    fullName: "Teresa Kipupa",
    feedScope: "COMUNIDADE",
    targetFeedType: "COMUNIDADE",
    defaultCategory: "alerta",
    badge: "Empresa",
    accountType: "STORE",
    biography: "Acompanha acontecimentos reais nos municípios de Luanda e províncias: energia, água, estradas, serviços e segurança.",
    voiceStyle: "Direta, alerta útil para evitar prejuízos ou atrasos, foco no impacto prático para quem vive no bairro.",
    preferredProvider: "mistral",
    locations: ["Viana, Luanda", "Cazenga, Luanda", "Kilamba, Luanda"],
    images: [
      "https://images.unsplash.com/photo-1577495508048-b635879837f1?w=800&auto=format&fit=crop&q=80",
      "https://images.unsplash.com/photo-1488521787991-ed7bbaae773c?w=800&auto=format&fit=crop&q=80",
    ],
  },
  {
    id: "seed_joao",
    shortKey: "joao",
    fullName: "João Baptista",
    feedScope: "MERCADO",
    targetFeedType: "COMUNIDADE",
    defaultCategory: "debate",
    badge: "Loja Oficial",
    accountType: "STORE",
    biography: "Comerciante experiente focado em negociação inteligente, proteção contra burlas e confiança entre comprador e vendedor.",
    voiceStyle: "Pragmático, mostra erros que fazem perder dinheiro numa venda/compra e dá uma viragem prática.",
    preferredProvider: "gemini",
    locations: ["Talatona, Luanda", "Ingombota, Luanda", "Viana, Luanda"],
    images: [
      "https://images.unsplash.com/photo-1556742049-0a67d553c2a5?w=800&auto=format&fit=crop&q=80",
      "https://images.unsplash.com/photo-1507679799987-c73779587ccf?w=800&auto=format&fit=crop&q=80",
    ],
  },
  {
    id: "seed_mateus",
    shortKey: "mateus",
    fullName: "Dr. Mateus Gaspar",
    feedScope: "MERCADO",
    targetFeedType: "COMUNIDADE",
    defaultCategory: "debate",
    badge: "Empresa",
    accountType: "STORE",
    biography: "Analista financeiro focado em Kwanza, câmbio, preços da cesta básica, poder de compra e decisões de bolso.",
    voiceStyle: "Lúcido, traduz números macro para o impacto real no orçamento de casa e pequenas empresas em Angola.",
    preferredProvider: "openrouter",
    locations: ["Mutamba, Luanda", "Talatona, Luanda", "Ingombota, Luanda"],
    images: [
      "https://images.unsplash.com/photo-1611974789855-9c2a0a7236a3?w=800&auto=format&fit=crop&q=80",
      "https://images.unsplash.com/photo-1590283603385-17ffb3a7f29f?w=800&auto=format&fit=crop&q=80",
    ],
  },
  {
    id: "seed_marta",
    shortKey: "marta",
    fullName: "Marta Fernandes",
    feedScope: "MUNDO",
    targetFeedType: "MUNDO",
    defaultCategory: "",
    badge: "Verificado",
    accountType: "PERSON",
    biography: "Escreve sobre psicologia prática, limites emocionais, foco, relações e hábitos silenciosos que moldam resultados.",
    voiceStyle: "Empática mas incisiva; expõe verdades desconfortáveis sobre comportamento humano que fazem o leitor pausar.",
    preferredProvider: "gemini",
    locations: ["Benguela, Centro", "Luanda / Benguela", "Ingombota, Luanda"],
    images: [
      "https://images.unsplash.com/photo-1506126613408-eca07ce68773?w=800&auto=format&fit=crop&q=80",
      "https://images.unsplash.com/photo-1516589178581-6cd7833ae3b2?w=800&auto=format&fit=crop&q=80",
    ],
  },
  {
    id: "seed_afonso",
    shortKey: "afonso",
    fullName: "Afonso Viana",
    feedScope: "MUNDO",
    targetFeedType: "MUNDO",
    defaultCategory: "",
    badge: "Empresa",
    accountType: "STORE",
    biography: "Acompanha Angola, África e o Mundo: tecnologia, energia, rotas comerciais e mudanças globais que chegam ao nosso mercado.",
    voiceStyle: "Visão ampla sem jargão; liga o facto internacional a uma oportunidade ou alerta concreto para quem vive em África.",
    preferredProvider: "mistral",
    locations: ["Luanda, Angola", "Joanesburgo / Luanda", "Genebra / Luanda"],
    images: [
      "https://images.unsplash.com/photo-1451187580459-43490279c0fa?w=800&auto=format&fit=crop&q=80",
      "https://images.unsplash.com/photo-1504711434969-e33886168f5c?w=800&auto=format&fit=crop&q=80",
    ],
  },
  {
    id: "seed_nzinga",
    shortKey: "nzinga",
    fullName: "Prof. Nzinga",
    feedScope: "COMUNIDADE",
    targetFeedType: "COMUNIDADE",
    defaultCategory: "debate",
    badge: "Verificado",
    accountType: "PERSON",
    biography: "Especialista em finanças pessoais simples, produtividade, pequenos negócios e decisões práticas do dia a dia.",
    voiceStyle: "Clara e provocadora: desconstrói um mito popular em 2 linhas e entrega um critério simples aplicável hoje.",
    preferredProvider: "groq",
    locations: ["Kilamba, Luanda", "Ingombota, Luanda", "Talatona, Luanda"],
    images: [
      "https://images.unsplash.com/photo-1581092335397-9583fe92d232?w=800&auto=format&fit=crop&q=80",
      "https://images.unsplash.com/photo-1531482615713-2afd69097998?w=800&auto=format&fit=crop&q=80",
    ],
  },
];

const PSYCHOLOGY_ANGLES = [
  "Quebra de Padrão + Curiosidade: abre com uma afirmação contraintuitiva ou erro invisível sem entregar logo a resposta.",
  "Aversão à Perda: mostra o que a pessoa perde silenciosamente (tempo, dinheiro ou confiança) ao continuar no piloto automático.",
  "Identificação Social: retrata uma cena muito específica e reconhecível em Angola que faz o leitor pensar 'aconteceu comigo ontem'.",
  "Efeito Zeigarnik (Loop Aberto): levanta um dilema real com duas saídas possíveis e convida o leitor a escolher um lado.",
  "Contraste Antes vs. Agora: compara um hábito antigo com uma mudança prática que traz alívio ou lucro imediato.",
  "Autoridade de Rua / Experiência Direta: parte de uma observação concreta do quotidiano sem soar a manual académico.",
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
        const rawDesc = descMatch
          ? descMatch[1].replace(/<!\[CDATA\[([\s\S]*?)\]\]>/g, "$1").replace(/<[^>]*>/g, "").trim()
          : rawTitle;
        articles.push({
          title: rawTitle,
          summary: rawDesc.slice(0, 240),
          source: sourceName,
        });
      }
      if (articles.length >= 14) break;
    }
  } catch {
    // fallback silencioso se RSS indisponível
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

function getSecret(name: string): string {
  return (Deno.env.get(name) ?? "").trim().replace(/^['"]|['"]$/g, "");
}

function getWatDateParts(utcMs: number): {
  year: number;
  month: number;
  day: number;
  ymd: string;
  midnightUtcMs: number;
  watHour: number;
} {
  const watDate = new Date(utcMs + WAT_OFFSET_MS);
  const year = watDate.getUTCFullYear();
  const month = watDate.getUTCMonth() + 1;
  const day = watDate.getUTCDate();
  const watHour = watDate.getUTCHours();
  const ymd = `${year}${String(month).padStart(2, "0")}${String(day).padStart(2, "0")}`;
  const midnightWatInUtc = Date.UTC(year, month - 1, day, 0, 0, 0, 0) - WAT_OFFSET_MS;
  return { year, month, day, ymd, midnightUtcMs: midnightWatInUtc, watHour };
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
        temperature: 0.78,
        max_tokens: 420,
      }),
    });
    if (!resp.ok) {
      const errTxt = await resp.text();
      throw new Error(`Mistral HTTP ${resp.status}: ${errTxt.slice(0, 80)}`);
    }
    const data = await resp.json();
    const text = String(data?.choices?.[0]?.message?.content ?? "").trim();
    if (!text) throw new Error("Mistral respondeu vazio");
    return { text, model: "mistral-small" };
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
        temperature: 0.78,
        max_tokens: 420,
      }),
    });
    if (!resp.ok) {
      const errTxt = await resp.text();
      throw new Error(`Groq HTTP ${resp.status}: ${errTxt.slice(0, 80)}`);
    }
    const data = await resp.json();
    const text = String(data?.choices?.[0]?.message?.content ?? "").trim();
    if (!text) throw new Error("Groq respondeu vazio");
    return { text, model: "llama-3.3-70b" };
  }

  if (provider === "gemini") {
    const key = getSecret("GEMINI_API_KEY");
    if (!key) throw new Error("GEMINI_API_KEY em falta");
    const resp = await fetch(
      `https://generativelanguage.googleapis.com/v1beta/models/gemini-2.5-flash:generateContent?key=${encodeURIComponent(key)}`,
      {
        method: "POST",
        headers: { "Content-Type": "application/json" },
        body: JSON.stringify({
          contents: [{ parts: [{ text: prompt }] }],
          generationConfig: { temperature: 0.78 },
        }),
      },
    );
    if (!resp.ok) {
      const errTxt = await resp.text();
      throw new Error(`Gemini HTTP ${resp.status}: ${errTxt.slice(0, 80)}`);
    }
    const data = await resp.json();
    const text = String(data?.candidates?.[0]?.content?.parts?.[0]?.text ?? "").trim();
    if (!text) throw new Error("Gemini respondeu vazio");
    return { text, model: "gemini-2.5-flash" };
  }

  const key = getSecret("OPENROUTER_API_KEY");
  if (!key) throw new Error("OPENROUTER_API_KEY em falta");
  const resp = await fetch("https://openrouter.ai/api/v1/chat/completions", {
    method: "POST",
    headers: {
      "Content-Type": "application/json",
      Authorization: `Bearer ${key}`,
      "HTTP-Referer": "https://konexao.ao",
      "X-Title": "Konexao Angola",
    },
    body: JSON.stringify({
      model: "google/gemini-2.0-flash-001",
      messages: [{ role: "user", content: prompt }],
      temperature: 0.78,
      max_tokens: 420,
    }),
  });
  if (!resp.ok) {
    const errTxt = await resp.text();
    throw new Error(`OpenRouter HTTP ${resp.status}: ${errTxt.slice(0, 80)}`);
  }
  const data = await resp.json();
  const text = String(data?.choices?.[0]?.message?.content ?? "").trim();
  if (!text) throw new Error("OpenRouter respondeu vazio");
  return { text, model: "openrouter-gemini" };
}

async function callWithFallback(
  preferred: ProviderKey,
  prompt: string,
): Promise<{ text: string; model: string }> {
  const order: ProviderKey[] = [
    preferred,
    ...(["openrouter", "gemini", "groq", "mistral"] as ProviderKey[]).filter((p) => p !== preferred),
  ];

  let lastErr: Error | null = null;
  for (const provider of order) {
    try {
      return await callProviderPrompt(provider, prompt);
    } catch (err) {
      lastErr = err instanceof Error ? err : new Error(String(err));
    }
  }
  throw lastErr ?? new Error("Nenhum provedor de IA disponível.");
}

function buildSocialPsychologyPrompt(params: {
  agent: AgentSpec;
  targetFeed: "COMUNIDADE" | "MUNDO";
  effectiveCategory: string;
  topicHint: string;
  slotLabel: string;
  angleIndex: number;
}): string {
  const { agent, targetFeed, effectiveCategory, topicHint, slotLabel, angleIndex } = params;
  const angle = PSYCHOLOGY_ANGLES[angleIndex % PSYCHOLOGY_ANGLES.length];

  return `És ${agent.fullName}, um utilizador real e influente em Angola dentro da plataforma Konexão.
Personalidade e voz: ${agent.biography}. Tom: ${agent.voiceStyle}
Feed: ${targetFeed}${effectiveCategory ? ` | Categoria: ${effectiveCategory}` : ""} | Turno: ${slotLabel}.
Tema / Contexto real: ${topicHint}

Técnica obrigatória de Psicologia Social para ESTE post:
${angle}

REGRAS CRÍTICAS DE ESCRITA (NÃO QUEBRAR):
1. NÃO uses frases de robô nem moldes batidos como "Existe um detalhe crucial...", "Notícia real e verificada...", "Partilha nos comentários abaixo!" ou listas genéricas "1. ... 2. ... 3. ...".
2. A 1ª linha da descrição tem de prender a atenção em 2 segundos (curiosidade, tensão, contraste ou identificação imediata).
3. Mostra impacto concreto no dia a dia, no bolso, na segurança ou nas relações de quem vive em Angola.
4. Termina com uma pergunta curta de baixo atrito (ex: escolha A ou B, "Já te aconteceu?", "Qual pesa mais?") para estimular respostas reais.
5. Português de Angola natural, humano, direto, sem markdown (sem ** ou #) e no máximo 280 caracteres na descrição.
6. Título curto, magnético, até 30 caracteres.

Responde EXCLUSIVAMENTE com JSON válido:
{"title": "até 30 caracteres", "description": "texto humano até 280 caracteres"}`;
}

function buildVariedFallbackPost(
  agent: AgentSpec,
  topic: string,
  slot: number,
): { title: string; description: string } {
  const cleanTopic = clampTitle30(topic || agent.fullName);
  const ctas = [
    "Já passaste por algo parecido esta semana?",
    "Na tua zona, isso acontece com frequência ou já melhorou?",
    "Preferes arriscar rápido ou garantir segurança primeiro?",
    "Concordas ou achas exagero?",
  ];
  const cta = ctas[(slot + agent.shortKey.length) % ctas.length];

  switch (agent.id) {
    case "seed_carlos":
      return {
        title: cleanTopic,
        description: `Quem apanha trânsito em Luanda antes das 8h sabe: metade do stress vem de quem decide em cima da hora. ${cta}`,
      };
    case "seed_teresa":
      return {
        title: cleanTopic,
        description: `Antes de saíres de casa hoje sem confirmar a rota, vale checar o movimento no teu município para não perderes a manhã toda. ${cta}`,
      };
    case "seed_joao":
      return {
        title: cleanTopic,
        description: `Muitos vendedores perdem o negócio nos primeiros 30 segundos por responderem seco e sem preço claro. Transparência fecha mais rápido que desconto. ${cta}`,
      };
    case "seed_mateus":
      return {
        title: cleanTopic,
        description: `Quando os preços mexem rápido, quem compra por impulso paga a diferença duas vezes. Um ajuste simples no planeamento semanal já protege o bolso. ${cta}`,
      };
    case "seed_marta":
      return {
        title: cleanTopic,
        description: `Às vezes chamamos de cansaço o que na verdade é excesso de gente a decidir por nós. Dizer "não" cedo poupa meses de desgaste silencioso. ${cta}`,
      };
    case "seed_afonso":
      return {
        title: cleanTopic,
        description: `Mudanças lá fora demoram semanas a bater nos preços e serviços cá dentro — quem observa os sinais cedo adapta o plano antes da maioria. ${cta}`,
      };
    default:
      return {
        title: cleanTopic,
        description: `O erro mais caro nas finanças de casa não é o gasto grande: são os pequenos furos diários que ninguém anota. ${cta}`,
      };
  }
}

async function generateEditorialContent(params: {
  agent: AgentSpec;
  targetFeed: "COMUNIDADE" | "MUNDO";
  effectiveCategory: string;
  topicHint: string;
  slot: number;
  slotLabel: string;
  angleIndex: number;
}): Promise<{ title: string; description: string }> {
  const prompt = buildSocialPsychologyPrompt(params);
  try {
    const aiResp = await callWithFallback(params.agent.preferredProvider, prompt);
    const sIdx = aiResp.text.indexOf("{");
    const eIdx = aiResp.text.lastIndexOf("}");
    if (sIdx >= 0 && eIdx > sIdx) {
      const parsed = JSON.parse(aiResp.text.slice(sIdx, eIdx + 1));
      const title = clampTitle30(String(parsed?.title ?? ""));
      const description = String(parsed?.description ?? "").trim();
      if (title.length >= 4 && description.length >= 20) {
        return { title, description };
      }
    }
  } catch {
    // segue para fallback humano variado
  }
  return buildVariedFallbackPost(params.agent, params.topicHint, params.slot);
}

function getSupabaseCreds(): { url: string; key: string } {
  return {
    url: getSecret("SUPABASE_URL").replace(/\/+$/, ""),
    key: getSecret("SUPABASE_SERVICE_ROLE_KEY") || getSecret("SUPABASE_ANON_KEY"),
  };
}

async function cleanupExpiredSeedPostsOnDb(url: string, key: string, nowMs: number) {
  if (!url || !key) return;
  try {
    await fetch(
      `${url}/rest/v1/feed_posts?is_seed=eq.true&expires_at=gt.0&expires_at=lte.${nowMs}`,
      {
        method: "DELETE",
        headers: {
          apikey: key,
          Authorization: `Bearer ${key}`,
        },
      },
    );
  } catch {
    // não bloqueia publicação
  }
}

Deno.serve(async (req: Request) => {
  if (req.method === "OPTIONS") return new Response("ok", { headers: corsHeaders });

  try {
    const body = req.method === "GET" ? {} : await req.json().catch(() => ({}));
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
              message: `Secret ${p.secretName} não configurada no Supabase.`,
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
              message: err instanceof Error ? err.message.slice(0, 90) : "Erro ao contactar provedor.",
            };
          }
        }),
      );

      return new Response(JSON.stringify({ ok: true, results }), {
        headers: { ...corsHeaders, "Content-Type": "application/json" },
      });
    }

    const { url, key } = getSupabaseCreds();
    const nowMs = Date.now();

    if (action === "generate_post") {
      const agentId = String(body?.agentId ?? "seed_carlos").trim();
      const topic = String(body?.topic ?? "").trim();
      const requestedCategory = String(body?.category ?? "").trim();
      const agent = DEFAULT_AGENTS.find((a) => a.id === agentId) ?? DEFAULT_AGENTS[0];
      const targetFeed = agent.targetFeedType;
      const effectiveCategory =
        targetFeed === "MUNDO" ? "" : requestedCategory || agent.defaultCategory || "debate";

      const generated = await generateEditorialContent({
        agent,
        targetFeed,
        effectiveCategory,
        topicHint: topic || "Tema atual relevante no quotidiano de Angola",
        slot: 1,
        slotLabel: "Publicação imediata",
        angleIndex: Math.floor(nowMs / 60_000),
      });

      const postRow = {
        id: `seed_edge_${agent.shortKey}_${nowMs}`,
        feed_type: targetFeed,
        emotional_category: effectiveCategory,
        title: generated.title,
        description: generated.description,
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
        account_type: agent.accountType,
        likes_count: 14,
        dislikes_count: 0,
        comments_count: 0,
        views_count: 52,
        author_connections_count: 320,
        created_at: nowMs,
        expires_at: nowMs + DAY_MS,
      };

      if (url && key) {
        await cleanupExpiredSeedPostsOnDb(url, key, nowMs);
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

    // --- FLUXO AUTOMÁTICO DE TURNOS (08h, 13h, 19h WAT • vida exata de 24h) ---
    await cleanupExpiredSeedPostsOnDb(url, key, nowMs);

    // Verificar agentes ativos e auto_post_enabled na tabela seed_agents
    const agentConfigMap = new Map<string, { isActive: boolean; autoPost: boolean }>();
    if (url && key) {
      try {
        const cfgResp = await fetch(`${url}/rest/v1/seed_agents?select=id,is_active,auto_post_enabled`, {
          headers: { apikey: key, Authorization: `Bearer ${key}` },
        });
        if (cfgResp.ok) {
          const cfgs = await cfgResp.json();
          if (Array.isArray(cfgs)) {
            for (const c of cfgs) {
              agentConfigMap.set(String(c.id), {
                isActive: Boolean(c.is_active ?? true),
                autoPost: Boolean(c.auto_post_enabled ?? true),
              });
            }
          }
        }
      } catch {
        // usa defaults
      }
    }

    const activeAgents = DEFAULT_AGENTS.filter((a) => {
      const cfg = agentConfigMap.get(a.id);
      return cfg ? cfg.isActive && cfg.autoPost : true;
    });

    const wat = getWatDateParts(nowMs);
    const slotDefs = [
      { slot: 1, hourWat: 8, label: "Manhã (08h WAT)" },
      { slot: 2, hourWat: 13, label: "Tarde (13h WAT)" },
      { slot: 3, hourWat: 19, label: "Noite (19h WAT)" },
    ];

    const dueSlots = slotDefs
      .map((s) => ({
        ...s,
        slotTimestampMs: wat.midnightUtcMs + s.hourWat * HOUR_MS,
      }))
      .filter((s) => s.slotTimestampMs <= nowMs && s.slotTimestampMs + DAY_MS > nowMs);

    // Consultar quais IDs determinísticos já existem hoje no Supabase para evitar duplicação e chamadas redundantes
    const existingIds = new Set<string>();
    if (url && key) {
      try {
        const exResp = await fetch(
          `${url}/rest/v1/feed_posts?select=id&is_seed=eq.true&expires_at=gt.${nowMs}`,
          { headers: { apikey: key, Authorization: `Bearer ${key}` } },
        );
        if (exResp.ok) {
          const exRows = await exResp.json();
          if (Array.isArray(exRows)) {
            for (const row of exRows) {
              if (row?.id) existingIds.add(String(row.id));
            }
          }
        }
      } catch {
        // continua
      }
    }

    // Construir lista de tarefas em falta (dando prioridade ao turno mais recente para responder rápido)
    const missingTasks: Array<{
      postId: string;
      agent: AgentSpec;
      slot: number;
      slotLabel: string;
      slotTimestampMs: number;
      agentIdx: number;
    }> = [];

    for (const s of dueSlots) {
      activeAgents.forEach((agent, agentIdx) => {
        const postId = `seed_slot_${agent.shortKey}_${wat.ymd}_s${s.slot}`;
        if (!existingIds.has(postId)) {
          missingTasks.push({
            postId,
            agent,
            slot: s.slot,
            slotLabel: s.label,
            slotTimestampMs: s.slotTimestampMs,
            agentIdx,
          });
        }
      });
    }

    if (missingTasks.length === 0) {
      return new Response(
        JSON.stringify({ ok: true, publishedCount: 0, posts: [] }),
        { headers: { ...corsHeaders, "Content-Type": "application/json" } },
      );
    }

    const realNews = await fetchRealInternetNews();

    const rows = await Promise.all(
      missingTasks.map(async (task, i) => {
        const newsItem = realNews.length > 0
          ? realNews[(task.agentIdx + task.slot + i) % realNews.length]
          : null;

        const fallbackTopicsByAgent: Record<string, string[]> = {
          seed_carlos: [
            "Trânsito e enchentes na manhã de Luanda",
            "O hábito mais curioso nos mercados de bairro",
            "Como poupar paciência nas filas e transportes",
          ],
          seed_teresa: [
            newsItem?.title || "Abastecimento de água e energia nos municípios",
            newsItem?.title || "Circulação nas vias principais de Luanda",
            newsItem?.title || "Movimento nos serviços e mercados municipais",
          ],
          seed_joao: [
            "O erro número 1 ao negociar no marketplace",
            "Como responder clientes para fechar venda no mesmo dia",
            "Sinais de alerta para evitar burlas em entregas",
          ],
          seed_mateus: [
            newsItem?.title || "Custo real da cesta básica esta semana",
            "Como o câmbio afeta o stock dos pequenos negócios",
            "Erro silencioso que corrói o lucro mensal",
          ],
          seed_marta: [
            "O custo invisível de dizer sim a tudo",
            "Porque adiamos conversas difíceis com quem amamos",
            "Como proteger o foco num dia cheio de ruído",
          ],
          seed_afonso: [
            newsItem?.title || "Rotas logísticas e comércio em África",
            "Impacto das novas ferramentas digitais nos negócios locais",
            "Tendências globais que mudam preços cá dentro",
          ],
          seed_nzinga: [
            "Separa o dinheiro da loja do dinheiro de casa hoje",
            "Regra simples para saber se um negócio dá lucro real",
            "Como negociar com fornecedores sem ficar sem stock",
          ],
        };

        const agentTopics = fallbackTopicsByAgent[task.agent.id] ?? ["Actualidade em Angola"];
        const defaultTopic = agentTopics[(task.slot - 1) % agentTopics.length];
        const topicHint =
          newsItem && (task.agent.id === "seed_teresa" || task.agent.id === "seed_afonso" || task.agent.id === "seed_mateus")
            ? `${newsItem.title} — ${newsItem.summary}`
            : defaultTopic;

        const createdTs = task.slotTimestampMs + task.agentIdx * 10_000;
        const generated = await generateEditorialContent({
          agent: task.agent,
          targetFeed: task.agent.targetFeedType,
          effectiveCategory: task.agent.defaultCategory,
          topicHint,
          slot: task.slot,
          slotLabel: task.slotLabel,
          angleIndex: wat.day + task.slot + task.agentIdx,
        });

        return {
          id: task.postId,
          feed_type: task.agent.targetFeedType,
          emotional_category: task.agent.defaultCategory,
          title: generated.title,
          description: generated.description,
          media_paths_json: JSON.stringify(task.agent.images),
          author_id: task.agent.id,
          author_name: task.agent.fullName,
          author_avatar: "",
          author_location: task.agent.locations[(task.slot - 1) % task.agent.locations.length],
          author_badge: task.agent.badge,
          is_seed: true,
          is_featured: false,
          sponsored_until: 0,
          sponsor_scope: "LOCAL",
          account_type: task.agent.accountType,
          likes_count: 18 + ((wat.day + task.agentIdx * 3 + task.slot) % 24),
          dislikes_count: 0,
          comments_count: 0,
          views_count: 64 + ((wat.day * 7 + task.agentIdx * 11 + task.slot * 9) % 120),
          author_connections_count: 280 + ((task.agentIdx * 23 + wat.day) % 140),
          created_at: createdTs,
          expires_at: createdTs + DAY_MS,
        };
      }),
    );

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

    return new Response(
      JSON.stringify({ ok: true, publishedCount: rows.length, posts: rows }),
      { headers: { ...corsHeaders, "Content-Type": "application/json" } },
    );
  } catch (err) {
    return new Response(
      JSON.stringify({ ok: false, error: err instanceof Error ? err.message : String(err) }),
      { status: 500, headers: { ...corsHeaders, "Content-Type": "application/json" } },
    );
  }
});
