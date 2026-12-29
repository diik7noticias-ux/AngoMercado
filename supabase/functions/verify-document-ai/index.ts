// Supabase Edge Function: verify-document-ai
// 1. Verificação resiliente de documentos com IA (Gemini → OpenRouter → Mistral Pixtral):
//    - Compara Selfie vs Foto do BI (frente/verso) + valida dados (BI Pessoal, Loja + NIF, Empresa >= 4 docs).
//    - A IA APENAS RECOMENDA ('APPROVE' | 'REJECT' | 'MANUAL_REVIEW') — o estado guardado é SEMPRE 'PENDING'
//      para decisão final de um Administrador no painel Admin.
//    - Os ficheiros no bucket privado `verification-docs` NÃO são apagados após aprovação/rejeição (auditoria).
// 2. action = "ADMIN_PENDING": valida admin via RPC `get_pending_verifications` e devolve
//    URLs assinadas temporárias (600s / 10 min) para todos os pedidos pendentes de qualquer dispositivo.
// 3. action = "DELETE_MY_DOCS": permite ao próprio utilizador apagar os seus ficheiros do Storage (opcional).

import { createClient } from "https://esm.sh/@supabase/supabase-js@2";

const corsHeaders = {
  "Access-Control-Allow-Origin": "*",
  "Access-Control-Allow-Headers": "authorization, x-client-info, apikey, content-type, x-konexao-device-id",
  "Access-Control-Allow-Methods": "POST, OPTIONS",
};

const MAX_IMAGES = 12;
const MAX_BASE64_LEN_PER_IMAGE = 6_000_000; // ~4.5 MB raw
const APPROVAL_CONFIDENCE_THRESHOLD = 80;
const FIVE_YEARS_MS = 5 * 365 * 24 * 60 * 60 * 1000;
const SIGNED_URL_TTL_SECONDS = 600; // 10 minutos

interface IncomingImage {
  role: string;
  base64: string;
  mimeType?: string;
}

const SAFE_DEVICE_ID_RE = /^[A-Za-z0-9_-]{4,120}$/;
const MAX_VERIFICATIONS_PER_DAY = 6;

function getSecret(name: string): string {
  return (Deno.env.get(name) ?? "").trim().replace(/^['"]|['"]$/g, "");
}

function sanitizePromptField(raw: string, maxLen = 80): string {
  return String(raw || "")
    .replace(/[\r\n\t\x00-\x1F\x7F]+/g, " ")
    .replace(/[<>`]/g, "")
    .trim()
    .slice(0, maxLen);
}

function isOwnedStoragePath(deviceId: string, path: string): boolean {
  const clean = String(path || "").trim().replace(/^\/+/, "");
  if (!clean || clean.includes("..") || clean.includes("\\")) return false;
  return clean.startsWith(`${deviceId}/`);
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

function parseExpiryToEpochMs(rawDate: string): number {
  const clean = (rawDate || "").trim();
  const isoMatch = clean.match(/^(\d{4})-(\d{2})-(\d{2})$/);
  if (isoMatch) {
    const ts = Date.parse(`${isoMatch[1]}-${isoMatch[2]}-${isoMatch[3]}T23:59:59Z`);
    if (!Number.isNaN(ts) && ts > 0) return ts;
  }
  const brMatch = clean.match(/^(\d{2})\/(\d{2})\/(\d{4})$/);
  if (brMatch) {
    const ts = Date.parse(`${brMatch[3]}-${brMatch[2]}-${brMatch[1]}T23:59:59Z`);
    if (!Number.isNaN(ts) && ts > 0) return ts;
  }
  return Date.now() + FIVE_YEARS_MS;
}

const MANDATORY_COMPANY_ROLES = [
  "nif_doc",
  "certidao_comercial",
  "ficha_matricula",
  "diario_republica",
  "estatuto",
  "certificado_admissibilidade",
  "alvara_comercial",
];

function validateRequiredRoles(verificationType: string, roles: Set<string>): string | null {
  if (verificationType === "BI_PERSONAL") {
    if (!roles.has("bi_front")) return "Falta a foto da frente do BI.";
    if (!roles.has("bi_back")) return "Falta a foto do verso do BI.";
    if (!roles.has("selfie")) return "Falta a selfie em tempo real.";
    return null;
  }
  if (verificationType === "STORE_NIF") {
    if (!roles.has("bi_front")) return "Falta a foto da frente do BI do proprietário.";
    if (!roles.has("bi_back")) return "Falta a foto do verso do BI do proprietário.";
    if (!roles.has("selfie")) return "Falta a selfie do proprietário.";
    return null;
  }
  if (verificationType === "COMPANY_DOCS") {
    const missing = MANDATORY_COMPANY_ROLES.filter((r) => !roles.has(r));
    if (missing.length > 0) {
      const present = MANDATORY_COMPANY_ROLES.length - missing.length;
      return `Para conta Empresa são necessários os 7 documentos obrigatórios (${present}/7). Em falta destes documentos, aconselha-se registar como Loja.`;
    }
    return null;
  }
  return "Tipo de verificação inválido.";
}

function sanitizeExtractedDocuments(raw: unknown): Array<Record<string, unknown>> {
  if (!Array.isArray(raw)) return [];
  return raw.slice(0, MAX_IMAGES).map((entry) => {
    const o = (entry && typeof entry === "object" ? entry : {}) as Record<string, unknown>;
    return {
      role: sanitizePromptField(String(o.role ?? ""), 36).toLowerCase().replace(/[^a-z0-9_]/g, ""),
      doc_type: sanitizePromptField(String(o.doc_type ?? ""), 80),
      document_number: sanitizePromptField(String(o.document_number ?? ""), 80),
      holder_or_company_name: sanitizePromptField(String(o.holder_or_company_name ?? ""), 140),
      issue_date: sanitizePromptField(String(o.issue_date ?? ""), 24),
      expiry_date: sanitizePromptField(String(o.expiry_date ?? ""), 24),
      is_expired: Boolean(o.is_expired),
      summary: sanitizePromptField(String(o.summary ?? ""), 260),
    };
  }).filter((item) => item.role.length > 0 || item.doc_type.length > 0);
}

async function callGeminiVision(prompt: string, images: IncomingImage[], apiKey: string): Promise<string> {
  const parts: Array<Record<string, unknown>> = [{ text: prompt }];
  for (const img of images) {
    parts.push({ text: `Documento/Foto: ${img.role}` });
    parts.push({
      inline_data: {
        mime_type: img.mimeType || "image/jpeg",
        data: img.base64,
      },
    });
  }
  const resp = await fetch(
    `https://generativelanguage.googleapis.com/v1beta/models/gemini-2.5-flash:generateContent?key=${encodeURIComponent(apiKey)}`,
    {
      method: "POST",
      headers: { "Content-Type": "application/json" },
      body: JSON.stringify({
        contents: [{ parts }],
        generationConfig: {
          temperature: 0.1,
          response_mime_type: "application/json",
        },
      }),
    },
  );
  if (!resp.ok) {
    const errBody = await resp.text();
    throw new Error(`Gemini HTTP ${resp.status}: ${errBody.slice(0, 140)}`);
  }
  const data = await resp.json();
  const text = data?.candidates?.[0]?.content?.parts?.[0]?.text ?? "";
  if (!text.trim()) throw new Error("Gemini devolveu resposta vazia.");
  return text;
}

async function callOpenRouterVision(prompt: string, images: IncomingImage[], apiKey: string): Promise<string> {
  const content: Array<Record<string, unknown>> = [{ type: "text", text: prompt }];
  for (const img of images) {
    content.push({ type: "text", text: `Documento/Foto: ${img.role}` });
    content.push({
      type: "image_url",
      image_url: { url: `data:${img.mimeType || "image/jpeg"};base64,${img.base64}` },
    });
  }
  const resp = await fetch("https://openrouter.ai/api/v1/chat/completions", {
    method: "POST",
    headers: {
      "Content-Type": "application/json",
      Authorization: `Bearer ${apiKey}`,
      "HTTP-Referer": "https://konexao.ao",
      "X-Title": "Konexao Angola",
    },
    body: JSON.stringify({
      model: "google/gemini-2.0-flash-001",
      messages: [{ role: "user", content }],
      temperature: 0.1,
    }),
  });
  if (!resp.ok) {
    const errBody = await resp.text();
    throw new Error(`OpenRouter HTTP ${resp.status}: ${errBody.slice(0, 140)}`);
  }
  const data = await resp.json();
  const text = data?.choices?.[0]?.message?.content ?? "";
  if (!text.trim()) throw new Error("OpenRouter devolveu resposta vazia.");
  return text;
}

async function callMistralVision(prompt: string, images: IncomingImage[], apiKey: string): Promise<string> {
  const content: Array<Record<string, unknown>> = [{ type: "text", text: prompt }];
  for (const img of images) {
    content.push({ type: "text", text: `Documento/Foto: ${img.role}` });
    content.push({
      type: "image_url",
      image_url: { url: `data:${img.mimeType || "image/jpeg"};base64,${img.base64}` },
    });
  }
  const resp = await fetch("https://api.mistral.ai/v1/chat/completions", {
    method: "POST",
    headers: {
      "Content-Type": "application/json",
      Authorization: `Bearer ${apiKey}`,
    },
    body: JSON.stringify({
      model: "pixtral-12b-2409",
      messages: [{ role: "user", content }],
      temperature: 0.1,
      response_format: { type: "json_object" },
    }),
  });
  if (!resp.ok) {
    const errBody = await resp.text();
    throw new Error(`Mistral HTTP ${resp.status}: ${errBody.slice(0, 140)}`);
  }
  const data = await resp.json();
  const text = data?.choices?.[0]?.message?.content ?? "";
  if (!text.trim()) throw new Error("Mistral devolveu resposta vazia.");
  return text;
}

function jsonResponse(payload: unknown, status = 200): Response {
  return new Response(JSON.stringify(payload), {
    status,
    headers: { ...corsHeaders, "Content-Type": "application/json", "X-Content-Type-Options": "nosniff" },
  });
}

function getAdminClient() {
  const supabaseUrl = getSecret("SUPABASE_URL");
  const serviceRoleKey = getSecret("SUPABASE_SERVICE_ROLE_KEY");
  if (!supabaseUrl || !serviceRoleKey) return null;
  return createClient(supabaseUrl, serviceRoleKey);
}

async function createSignedDocUrl(
  adminClient: ReturnType<typeof createClient>,
  objectPath: string,
): Promise<string> {
  const clean = String(objectPath || "").trim().replace(/^\/+/, "");
  if (!clean) return "";
  const { data, error } = await adminClient.storage
    .from("verification-docs")
    .createSignedUrl(clean, SIGNED_URL_TTL_SECONDS);
  if (error || !data?.signedUrl) {
    console.warn(`[verify-document-ai] Erro ao assinar ${clean}: ${error?.message ?? "sem URL"}`);
    return "";
  }
  return data.signedUrl;
}

function getClientIp(req: Request): string {
  return (req.headers.get("x-forwarded-for") ?? req.headers.get("cf-connecting-ip") ?? "")
    .split(",")[0]
    .trim()
    .replace(/[^0-9A-Fa-f:.]/g, "")
    .slice(0, 45) || "unknown_ip";
}

function getBearerJwt(req: Request): string {
  const auth = (req.headers.get("authorization") ?? "").trim();
  const bearer = auth.toLowerCase().startsWith("bearer ") ? auth.slice(7).trim() : "";
  const anonKey = getSecret("SUPABASE_ANON_KEY");
  if (!bearer || bearer === anonKey || bearer.split(".").length !== 3) return "";
  return bearer;
}

async function verifyCallerDevice(
  adminClient: ReturnType<typeof createClient>,
  deviceId: string,
  pinHash: string,
  deviceSecret: string,
): Promise<{ ok: boolean; error?: string }> {
  const { data, error } = await adminClient.rpc("verify_device_or_pin_for_edge", {
    p_device_id: deviceId,
    p_pin_hash: pinHash,
    p_device_secret: deviceSecret,
  });
  if (error) {
    return { ok: false, error: "Não foi possível validar a autenticação da conta." };
  }
  if (!data?.ok) {
    return { ok: false, error: String(data?.error ?? "Autenticação da conta necessária.") };
  }
  return { ok: true };
}

function hasValidImageMagicBytes(base64: string): boolean {
  try {
    const sample = atob(base64.slice(0, 32));
    if (sample.length < 4) return false;
    const b0 = sample.charCodeAt(0);
    const b1 = sample.charCodeAt(1);
    const b2 = sample.charCodeAt(2);
    const b3 = sample.charCodeAt(3);
    const isJpeg = b0 === 0xFF && b1 === 0xD8 && b2 === 0xFF;
    const isPng = b0 === 0x89 && b1 === 0x50 && b2 === 0x4E && b3 === 0x47;
    const isWebp = b0 === 0x52 && b1 === 0x49 && b2 === 0x46 && b3 === 0x46;
    return isJpeg || isPng || isWebp;
  } catch {
    return false;
  }
}

async function handleCreateUploadUrl(body: Record<string, unknown>, req: Request): Promise<Response> {
  const deviceId = String(body?.deviceId ?? req.headers.get("x-konexao-device-id") ?? "").trim();
  const pinHash = String(body?.pinHash ?? "").trim().toLowerCase();
  const deviceSecret = String(body?.deviceSecret ?? "").trim();
  const rawRole = String(body?.role ?? "doc").trim().toLowerCase().replace(/[^a-z0-9_]/g, "").slice(0, 32) || "doc";
  const adminClient = getAdminClient();
  if (!adminClient) {
    return jsonResponse({ ok: false, error: "Configuração de servidor Supabase em falta." }, 500);
  }
  if (!deviceId || !SAFE_DEVICE_ID_RE.test(deviceId)) {
    return jsonResponse({ ok: false, error: "Identificador de conta inválido." }, 400);
  }
  const auth = await verifyCallerDevice(adminClient, deviceId, pinHash, deviceSecret);
  if (!auth.ok) {
    return jsonResponse({ ok: false, error: auth.error || "Autenticação necessária." }, 401);
  }
  const ip = getClientIp(req);
  const [{ data: rlIp }, { data: rlDev }] = await Promise.all([
    adminClient.rpc("check_edge_rate_limit", { p_bucket_key: `upload_doc_ip:${ip}`, p_max: 25, p_window_seconds: 3600 }),
    adminClient.rpc("check_edge_rate_limit", { p_bucket_key: `upload_doc:${deviceId}`, p_max: 15, p_window_seconds: 3600 }),
  ]);
  if ((rlIp && rlIp.ok === false) || (rlDev && rlDev.ok === false)) {
    return jsonResponse({ ok: false, error: "Muitos uploads seguidos. Aguarde antes de tentar novamente." }, 429);
  }
  const safePath = `${deviceId}/${rawRole}_${Date.now()}_${crypto.randomUUID().slice(0, 8)}.jpg`;
  const { data, error } = await adminClient.storage
    .from("verification-docs")
    .createSignedUploadUrl(safePath);
  if (error || !data?.signedUrl) {
    return jsonResponse({ ok: false, error: "Não foi possível preparar o upload seguro." }, 500);
  }
  return jsonResponse({ ok: true, path: safePath, signedUrl: data.signedUrl, token: data.token });
}

async function handleAdminPending(req: Request): Promise<Response> {
  const jwt = getBearerJwt(req);
  const supabaseUrl = getSecret("SUPABASE_URL");
  const anonKey = getSecret("SUPABASE_ANON_KEY");
  const adminClient = getAdminClient();
  if (!adminClient || !supabaseUrl || !anonKey) {
    return jsonResponse({ ok: false, error: "Credenciais de servidor Supabase em falta." }, 500);
  }
  if (!jwt) {
    return jsonResponse({ ok: false, error: "Sessão Supabase Auth do Administrador necessária." }, 401);
  }

  const jwtClient = createClient(supabaseUrl, anonKey, {
    global: { headers: { Authorization: `Bearer ${jwt}` } },
  });
  const { data: rpcData, error: rpcErr } = await jwtClient.rpc("get_pending_verifications", {
    p_admin_email: "",
    p_admin_hash: "",
  });

  if (rpcErr) {
    return jsonResponse({ ok: false, error: "Erro ao validar permissão administrativa." }, 500);
  }
  if (!rpcData?.ok) {
    return jsonResponse({ ok: false, error: rpcData?.error || "Sem permissão administrativa." }, 403);
  }

  const rawItems: Array<Record<string, unknown>> = Array.isArray(rpcData.items) ? rpcData.items : [];
  const enrichedItems = await Promise.all(
    rawItems.map(async (item) => {
      const ownerDeviceId = String(item?.device_id ?? "").trim();
      const safePath = (p: unknown) => {
        const s = String(p ?? "").trim();
        return ownerDeviceId && isOwnedStoragePath(ownerDeviceId, s) ? s : "";
      };
      const biFrontPath = safePath(item?.bi_photo_path);
      const biBackPath = safePath(item?.bi_back_photo_path);
      const selfiePath = safePath(item?.selfie_photo_path);

      const [signedBiFront, signedBiBack, signedSelfie] = await Promise.all([
        createSignedDocUrl(adminClient, biFrontPath),
        createSignedDocUrl(adminClient, biBackPath),
        createSignedDocUrl(adminClient, selfiePath),
      ]);

      // Assina também documentos adicionais (NIF de Loja ou 4+ documentos de Empresa)
      let docPathsMap: Record<string, string> = {};
      try {
        const rawJson = item?.document_paths_json;
        const parsed = typeof rawJson === "string" ? JSON.parse(rawJson || "{}") : rawJson;
        if (parsed && typeof parsed === "object" && !Array.isArray(parsed)) {
          docPathsMap = parsed as Record<string, string>;
        }
      } catch (_) {
        docPathsMap = {};
      }

      const signedDocuments = await Promise.all(
        Object.entries(docPathsMap)
          .filter(([, p]) => typeof p === "string" && safePath(p).length > 0)
          .map(async ([role, path]) => ({
            role,
            path: safePath(path),
            signedUrl: await createSignedDocUrl(adminClient, safePath(path)),
          })),
      );

      return {
        ...item,
        signed_bi_front: signedBiFront,
        signed_bi_back: signedBiBack,
        signed_selfie: signedSelfie,
        signed_documents: signedDocuments.filter((d) => d.signedUrl.length > 0),
      };
    }),
  );

  return jsonResponse({ ok: true, items: enrichedItems });
}

async function handleDeleteMyDocs(body: Record<string, unknown>, req: Request): Promise<Response> {
  const deviceId = String(body?.deviceId ?? req.headers.get("x-konexao-device-id") ?? "").trim();
  const pinHash = String(body?.pinHash ?? "").trim().toLowerCase();
  const adminClient = getAdminClient();
  if (!adminClient) {
    return jsonResponse({ ok: false, error: "Credenciais de servidor Supabase em falta." }, 500);
  }
  if (!deviceId || !SAFE_DEVICE_ID_RE.test(deviceId) || !pinHash) {
    return jsonResponse({ ok: false, error: "Autenticação do utilizador necessária para apagar documentos." }, 401);
  }

  const { data: rpcData, error: rpcErr } = await adminClient.rpc("clear_my_verification_docs_meta", {
    p_device_id: deviceId,
    p_pin_hash: pinHash,
  });
  if (rpcErr) {
    return jsonResponse({ ok: false, error: `Erro ao validar pedido: ${rpcErr.message}` }, 500);
  }
  if (!rpcData?.ok) {
    return jsonResponse({ ok: false, error: rpcData?.error || "Não autorizado a apagar estes documentos." }, 403);
  }

  const toDelete = new Set<string>(
    Array.isArray(rpcData.removed_paths)
      ? rpcData.removed_paths.map((p: unknown) => String(p ?? "").trim()).filter(Boolean)
      : [],
  );
  const { data: listed } = await adminClient.storage.from("verification-docs").list(deviceId);
  if (Array.isArray(listed)) {
    for (const obj of listed) {
      if (obj?.name) toDelete.add(`${deviceId}/${obj.name}`);
    }
  }

  if (toDelete.size > 0) {
    const { error: rmErr } = await adminClient.storage
      .from("verification-docs")
      .remove(Array.from(toDelete));
    if (rmErr) {
      return jsonResponse({ ok: false, error: `Erro ao apagar ficheiros no Storage: ${rmErr.message}` }, 500);
    }
  }

  return jsonResponse({ ok: true, deletedCount: toDelete.size });
}

Deno.serve(async (req: Request) => {
  if (req.method === "OPTIONS") return new Response("ok", { headers: corsHeaders });
  if (req.method !== "POST") return jsonResponse({ ok: false, error: "Método não suportado." }, 405);

  try {
    const body = await req.json();
    const action = String(body?.action ?? "VERIFY").trim().toUpperCase();

    if (action === "ADMIN_PENDING") {
      return await handleAdminPending(req);
    }
    if (action === "CREATE_UPLOAD_URL") {
      return await handleCreateUploadUrl(body, req);
    }
    if (action === "DELETE_MY_DOCS") {
      return await handleDeleteMyDocs(body, req);
    }

    const deviceId = String(body?.deviceId ?? req.headers.get("x-konexao-device-id") ?? "").trim();
    const pinHash = String(body?.pinHash ?? "").trim().toLowerCase();
    const deviceSecret = String(body?.deviceSecret ?? "").trim();
    const verificationType = String(body?.verificationType ?? "BI_PERSONAL").trim().toUpperCase();
    const documentNumber = sanitizePromptField(String(body?.documentNumber ?? "").toUpperCase(), 32);
    const companyNif = String(body?.companyNif ?? "").replace(/\D/g, "").trim().slice(0, 20);
    const expectedName = sanitizePromptField(String(body?.expectedName ?? ""), 80);
    const expectedBirthDate = sanitizePromptField(String(body?.expectedBirthDate ?? ""), 20);

    if (!deviceId || !SAFE_DEVICE_ID_RE.test(deviceId)) {
      return jsonResponse({ ok: false, error: "Identificador de conta inválido." }, 400);
    }

    const preAdminClient = getAdminClient();
    if (!preAdminClient) {
      return jsonResponse({ ok: false, error: "Configuração de servidor em falta." }, 500);
    }
    const callerAuth = await verifyCallerDevice(preAdminClient, deviceId, pinHash, deviceSecret);
    if (!callerAuth.ok) {
      return jsonResponse({ ok: false, error: callerAuth.error || "Autenticação da conta necessária." }, 401);
    }

    const rawRolePaths = body?.rolePaths;
    const rolePaths: Record<string, string> = {};
    if (rawRolePaths && typeof rawRolePaths === "object" && !Array.isArray(rawRolePaths)) {
      for (const [k, v] of Object.entries(rawRolePaths)) {
        const rk = sanitizePromptField(String(k ?? "").toLowerCase(), 32).replace(/[^a-z0-9_]/g, "");
        const rv = String(v ?? "").trim();
        if (rk && rv && isOwnedStoragePath(deviceId, rv)) {
          rolePaths[rk] = rv;
        }
      }
    }
    const storagePaths: string[] = Array.isArray(body?.storagePaths)
      ? body.storagePaths
          .map((p: unknown) => String(p ?? "").trim())
          .filter((p) => p.length > 0 && isOwnedStoragePath(deviceId, p))
      : Object.values(rolePaths);

    const rawImages: IncomingImage[] = Array.isArray(body?.images) ? body.images : [];
    const images = rawImages
      .slice(0, MAX_IMAGES)
      .map((item) => ({
        role: sanitizePromptField(String(item?.role ?? "").toLowerCase(), 32).replace(/[^a-z0-9_]/g, ""),
        base64: String(item?.base64 ?? "").trim(),
        mimeType: ["image/jpeg", "image/png", "image/webp"].includes(String(item?.mimeType ?? "").trim())
          ? String(item.mimeType).trim()
          : "image/jpeg",
      }))
      .filter((item) => item.role.length > 0 && item.base64.length > 0);

    for (const img of images) {
      if (img.base64.length > MAX_BASE64_LEN_PER_IMAGE) {
        return jsonResponse({ ok: false, error: "Uma das fotos excede o tamanho máximo permitido." }, 413);
      }
      if (!hasValidImageMagicBytes(img.base64)) {
        return jsonResponse({ ok: false, error: "Uma das imagens enviadas está corrompida ou não é JPEG/PNG/WEBP." }, 400);
      }
    }

    const roles = new Set(images.map((i) => i.role));
    const roleError = validateRequiredRoles(verificationType, roles);
    if (roleError) {
      return jsonResponse({ ok: false, error: roleError }, 400);
    }

    // Rate limit duplo (IP + dispositivo) para evitar abuso de créditos de IA
    const clientIp = getClientIp(req);
    const [{ data: rlIp }, { data: rlDev }] = await Promise.all([
      preAdminClient.rpc("check_edge_rate_limit", {
        p_bucket_key: `verify_doc_ip:${clientIp}`,
        p_max: 12,
        p_window_seconds: 86400,
      }),
      preAdminClient.rpc("check_edge_rate_limit", {
        p_bucket_key: `verify_doc:${deviceId}`,
        p_max: MAX_VERIFICATIONS_PER_DAY,
        p_window_seconds: 86400,
      }),
    ]);
    if ((rlIp && rlIp.ok === false) || (rlDev && rlDev.ok === false)) {
      return jsonResponse(
        { ok: false, error: "Limite diário de tentativas de verificação atingido. Aguarde análise do administrador." },
        429,
      );
    }

    const targetTier = verificationType === "COMPANY_DOCS"
      ? "COMPANY"
      : verificationType === "STORE_NIF"
      ? "STORE"
      : "VERIFIED";

    const biFrontPath = rolePaths["bi_front"] || storagePaths[0] || "";
    const biBackPath = rolePaths["bi_back"] || storagePaths[1] || "";
    const selfiePath = rolePaths["selfie"] || storagePaths[2] || "";
    const documentPathsJson = JSON.stringify(rolePaths);

    const geminiKey = getSecret("GEMINI_API_KEY");
    const openRouterKey = getSecret("OPENROUTER_API_KEY");
    const mistralKey = getSecret("MISTRAL_API_KEY");

    const prompt = `És um perito em verificação de identidade e documentos oficiais de Angola.
Tipo de verificação solicitada: ${verificationType} (nível alvo: ${targetTier}).
Dados declarados pelo utilizador:
- Nome / Denominação: ${expectedName || "Não informado"}
- Nº BI: ${documentNumber || "Não informado"}
- NIF: ${companyNif || "Não informado"}
- Data de Nascimento: ${expectedBirthDate || "Não informada"}
- Fotos enviadas (roles): ${Array.from(roles).join(", ")}

Regras de análise rigorosas:
1. Confirma se cada imagem é uma captura real e legível do documento/rosto indicado (rejeita capturas de ecrã em branco, memes, objetos aleatórios ou fotos extremamente tremidas).
2. Se houver BI (frente/verso) + selfie, compara cuidadosamente o rosto da selfie com a fotografia impressa no BI e confirma se é a mesma pessoa e se o nº de BI confere.
3. Para STORE_NIF, confirma o BI + selfie do proprietário (mesma pessoa). O comprovativo de NIF é opcional para Loja — se enviado, valida-o também.
4. Para COMPANY_DOCS, confirma os 7 documentos obrigatórios da empresa (NIF da Empresa, Certidão Comercial, Ficha de Matrícula, Diário da República, Estatuto, Certificado de Admissibilidade e Alvará Comercial) mais eventuais documentos extras.
5. Extrai a data de validade do documento principal se visível (formato YYYY-MM-DD) E devolve os dados estruturados de CADA imagem em "extracted_documents".

Responde EXCLUSIVAMENTE em JSON válido (sem markdown) com estas chaves exatas:
{
  "documents_authentic": true/false,
  "face_matches_document": true/false,
  "data_matches": true/false,
  "confidence": número inteiro de 0 a 100,
  "extracted_document_number": "nº BI ou NIF extraído ou vazio",
  "extracted_expiry_date": "YYYY-MM-DD ou vazio",
  "extracted_name": "nome/razão social lido ou vazio",
  "rejection_reason": "motivo claro em português caso recomende recusar ou revisão manual, ou vazio",
  "summary": "resumo objetivo em português (2 frases) para o Administrador explicando documentos, correspondência facial e dados.",
  "extracted_documents": [
    {
      "role": "chave exata da foto (ex: nif_doc, certidao_comercial, alvara_comercial, bi_front)",
      "doc_type": "nome legível do tipo de documento",
      "document_number": "número do documento se visível",
      "holder_or_company_name": "nome/razão social lido no documento",
      "issue_date": "YYYY-MM-DD ou vazio",
      "expiry_date": "YYYY-MM-DD ou vazio",
      "is_expired": false,
      "summary": "resumo curto em português com pontos relevantes deste documento"
    }
  ]
}`;

    const providers: Array<{ name: string; run: () => Promise<string> }> = [];
    if (geminiKey) providers.push({ name: "gemini", run: () => callGeminiVision(prompt, images, geminiKey) });
    if (openRouterKey) providers.push({ name: "openrouter", run: () => callOpenRouterVision(prompt, images, openRouterKey) });
    if (mistralKey) providers.push({ name: "mistral", run: () => callMistralVision(prompt, images, mistralKey) });

    let modelText = "";
    let providerUsed = "";
    for (const provider of providers) {
      try {
        const candidate = await provider.run();
        if (candidate.trim()) {
          modelText = candidate;
          providerUsed = provider.name;
          break;
        }
      } catch (err) {
        console.warn(`[verify-document-ai] fallback de ${provider.name}: ${err instanceof Error ? err.message : err}`);
      }
    }

    const adminClient = getAdminClient();

    if (!modelText.trim()) {
      const expiresAtMs = Date.now() + FIVE_YEARS_MS;
      const aiRecommendation = "MANUAL_REVIEW";
      const aiConfidence = 0.0;
      const aiReason = "Análise automática temporariamente indisponível — revisão manual necessária.";
      const summary = aiReason;

      if (adminClient) {
        await adminClient.rpc("finalize_ai_document_verification", {
          p_device_id: deviceId,
          p_target_tier: targetTier,
          p_status: "PENDING",
          p_bi_number: documentNumber,
          p_company_nif: companyNif,
          p_ai_summary: summary,
          p_ai_recommendation: aiRecommendation,
          p_ai_confidence: aiConfidence,
          p_ai_reason: aiReason,
          p_document_paths_json: documentPathsJson,
          p_bi_photo_path: biFrontPath,
          p_bi_back_photo_path: biBackPath,
          p_selfie_photo_path: selfiePath,
          p_document_expires_at: expiresAtMs,
        });
      }

      return jsonResponse({
        ok: true,
        aiAvailable: false,
        status: "PENDING",
        approved: false,
        targetTier,
        ai_recommendation: aiRecommendation,
        ai_confidence: aiConfidence,
        ai_reason: aiReason,
        confidence: 0,
        expiresAtMs,
        summary,
        rejectionReason: "",
        deletedCloudFiles: false,
      });
    }

    const cleaned = stripCodeFences(modelText);
    const startIdx = cleaned.indexOf("{");
    const endIdx = cleaned.lastIndexOf("}");
    if (startIdx < 0 || endIdx <= startIdx) {
      const expiresAtMs = Date.now() + FIVE_YEARS_MS;
      const aiRecommendation = "MANUAL_REVIEW";
      const aiConfidence = 0.0;
      const aiReason = "Não foi possível estruturar a leitura automática — revisão manual necessária.";

      if (adminClient) {
        await adminClient.rpc("finalize_ai_document_verification", {
          p_device_id: deviceId,
          p_target_tier: targetTier,
          p_status: "PENDING",
          p_bi_number: documentNumber,
          p_company_nif: companyNif,
          p_ai_summary: aiReason,
          p_ai_recommendation: aiRecommendation,
          p_ai_confidence: aiConfidence,
          p_ai_reason: aiReason,
          p_document_paths_json: documentPathsJson,
          p_bi_photo_path: biFrontPath,
          p_bi_back_photo_path: biBackPath,
          p_selfie_photo_path: selfiePath,
          p_document_expires_at: expiresAtMs,
        });
      }

      return jsonResponse({
        ok: true,
        aiAvailable: false,
        status: "PENDING",
        approved: false,
        targetTier,
        ai_recommendation: aiRecommendation,
        ai_confidence: aiConfidence,
        ai_reason: aiReason,
        confidence: 0,
        expiresAtMs,
        summary: aiReason,
        rejectionReason: "",
        deletedCloudFiles: false,
      });
    }

    const parsed = JSON.parse(cleaned.slice(startIdx, endIdx + 1));
    const docsAuthentic = Boolean(parsed?.documents_authentic);
    const faceMatches = verificationType === "COMPANY_DOCS" && !roles.has("selfie")
      ? true
      : Boolean(parsed?.face_matches_document);
    const dataMatches = Boolean(parsed?.data_matches);
    const confidencePct = Math.max(0, Math.min(100, Number(parsed?.confidence ?? 0) || 0));
    const aiConfidence = Math.round(confidencePct) / 100;
    const extractedExpiry = String(parsed?.extracted_expiry_date ?? "").trim();
    const extractedDocNumber = String(parsed?.extracted_document_number ?? "").trim().toUpperCase();
    const expiresAtMs = parseExpiryToEpochMs(extractedExpiry);
    const isExpired = expiresAtMs <= Date.now();

    // A IA APENAS RECOMENDA — o Admin decide sempre! Estado final guardado é SEMPRE 'PENDING'.
    let aiRecommendation: "APPROVE" | "REJECT" | "MANUAL_REVIEW" = "MANUAL_REVIEW";
    if (!isExpired && docsAuthentic && faceMatches && dataMatches && confidencePct >= APPROVAL_CONFIDENCE_THRESHOLD) {
      aiRecommendation = "APPROVE";
    } else if (isExpired || ((!docsAuthentic || !faceMatches) && confidencePct >= 70)) {
      aiRecommendation = "REJECT";
    } else {
      aiRecommendation = "MANUAL_REVIEW";
    }

    const rawRejectionReason = String(parsed?.rejection_reason ?? "").trim();
    const aiReason = isExpired
      ? "O documento apresentado parece estar fora do prazo de validade."
      : aiRecommendation === "APPROVE"
      ? (String(parsed?.summary ?? "").trim() || "Documentos autênticos, dados conferem e rosto da selfie corresponde ao BI.")
      : (rawRejectionReason || String(parsed?.summary ?? "").trim() || "Requer conferência manual do Administrador.");

    const summary = String(parsed?.summary ?? "").trim() ||
      `Recomendação IA (${aiRecommendation}, ${confidencePct}%): ${aiReason}`;
    const extractedDocuments = sanitizeExtractedDocuments(parsed?.extracted_documents);

    if (adminClient) {
      // Guarda caminho dos ficheiros no Storage SEM apagar (auditoria) e marca bi_status = 'PENDING'.
      const baseRpcParams = {
        p_device_id: deviceId,
        p_target_tier: targetTier,
        p_status: "PENDING",
        p_bi_number: documentNumber || extractedDocNumber,
        p_company_nif: companyNif,
        p_ai_summary: summary,
        p_ai_recommendation: aiRecommendation,
        p_ai_confidence: aiConfidence,
        p_ai_reason: aiReason,
        p_document_paths_json: documentPathsJson,
        p_bi_photo_path: biFrontPath,
        p_bi_back_photo_path: biBackPath,
        p_selfie_photo_path: selfiePath,
        p_document_expires_at: expiresAtMs,
      };
      let rpcRes = await adminClient.rpc("finalize_ai_document_verification", {
        ...baseRpcParams,
        p_extracted_documents_json: extractedDocuments,
      });
      if (rpcRes.error && /p_extracted_documents_json|schema cache|function .* does not exist/i.test(rpcRes.error.message || "")) {
        rpcRes = await adminClient.rpc("finalize_ai_document_verification", baseRpcParams);
      }
      if (rpcRes.error) {
        console.warn("[verify-document-ai] finalize_ai_document_verification falhou:", rpcRes.error.message);
      }
    }

    return jsonResponse({
      ok: true,
      aiAvailable: true,
      approved: false,
      status: "PENDING",
      targetTier,
      ai_recommendation: aiRecommendation,
      ai_confidence: aiConfidence,
      ai_reason: aiReason,
      confidence: confidencePct,
      extractedDocNumber,
      expiresAtMs,
      extractedExpiry,
      summary,
      extracted_documents: extractedDocuments,
      rejectionReason: "",
      deletedCloudFiles: false,
      providerUsed,
    });
  } catch (err) {
    console.error("[verify-document-ai] erro interno:", err);
    return jsonResponse(
      { ok: false, error: "Erro interno ao processar verificação documental." },
      500,
    );
  }
});
