// Supabase Edge Function: analyze-receipt-ai
// Auditoria resiliente de comprovativos bancários angolanos com fallback em 3 servidores
// (Gemini → OpenRouter → Mistral Pixtral), mantendo todas as chaves exclusivamente nos Secrets do Supabase.

const corsHeaders = {
  "Access-Control-Allow-Origin": "*",
  "Access-Control-Allow-Headers": "authorization, x-client-info, apikey, content-type, x-konexao-device-id",
  "Access-Control-Allow-Methods": "POST, OPTIONS",
};

const MAX_BASE64_LEN = 6_500_000;

function getSecret(name: string): string {
  return (Deno.env.get(name) ?? "").trim().replace(/^['"]|['"]$/g, "");
}

function stripCodeFences(raw: string): string {
  let s = (raw || "").trim();
  if (s.startsWith("```")) {
    const firstNewline = s.indexOf("\n");
    if (firstNewline >= 0) s = s.substring(firstNewline + 1);
    if (s.endsWith("```")) s = s.slice(0, -3);
  }
  return s.trim();
}

function jsonResponse(payload: unknown, status = 200): Response {
  return new Response(JSON.stringify(payload), {
    status,
    headers: { ...corsHeaders, "Content-Type": "application/json" },
  });
}

Deno.serve(async (req: Request) => {
  if (req.method === "OPTIONS") return new Response("ok", { headers: corsHeaders });
  if (req.method !== "POST") return jsonResponse({ ok: false, error: "Método não suportado." }, 405);

  try {
    const body = await req.json();
    const imageBase64 = String(body?.imageBase64 ?? "").trim();
    const planType = String(body?.planType ?? "WALLET_TOPUP").trim();
    const expectedExpress = String(body?.expectedExpress ?? "").trim();
    const expectedIban = String(body?.expectedIban ?? "").trim();
    const expectedBeneficiary = String(body?.expectedBeneficiary ?? "").trim();

    if (!imageBase64) {
      return jsonResponse({ ok: false, error: "Imagem do comprovativo em falta." }, 400);
    }
    if (imageBase64.length > MAX_BASE64_LEN) {
      return jsonResponse({ ok: false, error: "Imagem do comprovativo excede o limite permitido." }, 413);
    }

    const geminiKey = getSecret("GEMINI_API_KEY");
    const openRouterKey = getSecret("OPENROUTER_API_KEY");
    const mistralKey = getSecret("MISTRAL_API_KEY");

    if (!geminiKey && !openRouterKey && !mistralKey) {
      return jsonResponse({
        ok: true,
        aiAvailable: false,
        result: {
          is_valid_receipt: false,
          amount_dt: 0,
          payer_name: "",
          tx_date_time: "",
          extracted_op_ref: "",
          bank_channel: "",
          destination_matches: false,
          tamper_risk: "PENDING",
          tamper_reason: "Leitura automática indisponível no momento.",
          dossier_summary: "Chaves de IA não configuradas no servidor — aguarda conferência manual do Administrador.",
        },
      });
    }

    const expectedGoal =
      planType === "MONTHLY"
        ? "Plano Mensal (450 DT / 450 Kz)"
        : planType === "WEEKLY"
        ? "Plano Semanal (150 DT / 150 Kz)"
        : planType === "DAILY"
        ? "Plano Diário (50 DT / 50 Kz)"
        : "Carregamento de Carteira (mínimo 100 DT / 100 Kz, 1 DT = 1 Kwanza)";

    const prompt = `És um auditor financeiro especializado em comprovativos bancários e carteiras digitais de Angola
(Multicaixa Express, BAI Directo, BFA Net, Banco Atlântico, BIC, Millennium Atlântico, Sol, Unitel Money, Afrimoney).

Analisa a imagem submetida para: ${expectedGoal}.
Dados esperados do destinatário Konexão:
- Express / Carteira: ${expectedExpress || "Não informado"}
- IBAN: ${expectedIban || "Não informado"}
- Titular: ${expectedBeneficiary || "Não informado"}

Responde EXCLUSIVAMENTE com um objeto JSON válido (sem markdown) com estas chaves exatas:
{
  "is_valid_receipt": true/false,
  "amount_dt": número inteiro em Kwanzas/DT (ex: 1000, ou 0 se não legível),
  "payer_name": "nome completo do pagador/ordenante ou vazio",
  "tx_date_time": "data e hora da operação (ex: 24/11/2026 14:20) ou vazio",
  "extracted_op_ref": "código/referência/Nº transação da operação ou vazio",
  "bank_channel": "banco ou canal (ex: Multicaixa Express, BAI Directo, Unitel Money)",
  "destination_matches": true/false,
  "tamper_risk": "LOW" | "MEDIUM" | "HIGH",
  "tamper_reason": "motivo de alerta caso haja risco de edição, corte suspeito, baixa nitidez ou divergência (vazio se tudo normal)",
  "dossier_summary": "resumo objetivo em português (2 a 3 frases) para o Administrador com valor lido, ordenante, canal, validação de destino e parecer de autenticidade."
}`;

    const providers: Array<{ name: string; run: () => Promise<string> }> = [];
    if (geminiKey) {
      providers.push({
        name: "gemini",
        run: async () => {
          const resp = await fetch(
            `https://generativelanguage.googleapis.com/v1beta/models/gemini-2.5-flash:generateContent?key=${encodeURIComponent(geminiKey)}`,
            {
              method: "POST",
              headers: { "Content-Type": "application/json" },
              body: JSON.stringify({
                contents: [
                  {
                    parts: [
                      { text: prompt },
                      { inline_data: { mime_type: "image/jpeg", data: imageBase64 } },
                    ],
                  },
                ],
                generationConfig: {
                  temperature: 0.1,
                  response_mime_type: "application/json",
                },
              }),
            },
          );
          if (!resp.ok) throw new Error(`Gemini HTTP ${resp.status}`);
          const data = await resp.json();
          return data?.candidates?.[0]?.content?.parts?.[0]?.text ?? "";
        },
      });
    }
    if (openRouterKey) {
      providers.push({
        name: "openrouter",
        run: async () => {
          const resp = await fetch("https://openrouter.ai/api/v1/chat/completions", {
            method: "POST",
            headers: {
              "Content-Type": "application/json",
              Authorization: `Bearer ${openRouterKey}`,
              "HTTP-Referer": "https://konexao.ao",
              "X-Title": "Konexao Angola",
            },
            body: JSON.stringify({
              model: "google/gemini-2.0-flash-001",
              messages: [
                {
                  role: "user",
                  content: [
                    { type: "text", text: prompt },
                    { type: "image_url", image_url: { url: `data:image/jpeg;base64,${imageBase64}` } },
                  ],
                },
              ],
              temperature: 0.1,
            }),
          });
          if (!resp.ok) throw new Error(`OpenRouter HTTP ${resp.status}`);
          const data = await resp.json();
          return data?.choices?.[0]?.message?.content ?? "";
        },
      });
    }
    if (mistralKey) {
      providers.push({
        name: "mistral",
        run: async () => {
          const resp = await fetch("https://api.mistral.ai/v1/chat/completions", {
            method: "POST",
            headers: {
              "Content-Type": "application/json",
              Authorization: `Bearer ${mistralKey}`,
            },
            body: JSON.stringify({
              model: "pixtral-12b-2409",
              messages: [
                {
                  role: "user",
                  content: [
                    { type: "text", text: prompt },
                    { type: "image_url", image_url: { url: `data:image/jpeg;base64,${imageBase64}` } },
                  ],
                },
              ],
              temperature: 0.1,
              response_format: { type: "json_object" },
            }),
          });
          if (!resp.ok) throw new Error(`Mistral HTTP ${resp.status}`);
          const data = await resp.json();
          return data?.choices?.[0]?.message?.content ?? "";
        },
      });
    }

    let modelText = "";
    let lastError: Error | null = null;
    for (const provider of providers) {
      try {
        const candidate = await provider.run();
        if (candidate.trim()) {
          modelText = candidate;
          break;
        }
      } catch (err) {
        lastError = err instanceof Error ? err : new Error(String(err));
      }
    }

    if (!modelText.trim()) {
      return jsonResponse({
        ok: true,
        aiAvailable: false,
        result: {
          is_valid_receipt: false,
          amount_dt: 0,
          payer_name: "",
          tx_date_time: "",
          extracted_op_ref: "",
          bank_channel: "",
          destination_matches: false,
          tamper_risk: "PENDING",
          tamper_reason: lastError?.message ? "Falha temporária na leitura automática." : "",
          dossier_summary: "Não foi possível analisar o comprovativo automaticamente — aguarda conferência manual do Administrador.",
        },
      });
    }

    const cleaned = stripCodeFences(modelText);
    const startIdx = cleaned.indexOf("{");
    const endIdx = cleaned.lastIndexOf("}");
    if (startIdx < 0 || endIdx <= startIdx) {
      return jsonResponse({ ok: false, error: "Resposta sem JSON estruturado." }, 502);
    }

    const parsedJson = JSON.parse(cleaned.slice(startIdx, endIdx + 1));
    return jsonResponse({ ok: true, aiAvailable: true, result: parsedJson });
  } catch (err) {
    return jsonResponse(
      { ok: false, error: err instanceof Error ? err.message : String(err) },
      500,
    );
  }
});
