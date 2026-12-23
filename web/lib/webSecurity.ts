import crypto from "crypto";
import type { NextRequest } from "next/server";
import { supabase } from "./supabase";

/**
 * Verificação de origem para rotas de escrita via browser.
 * Bloqueia pedidos cross-site caso o cabeçalho Origin esteja presente.
 */
export function isSameOriginRequest(req: NextRequest): boolean {
  const origin = req.headers.get("origin");
  if (!origin) return true;

  try {
    const originHost = new URL(origin).host.toLowerCase();
    const expectedHost = (
      req.headers.get("x-forwarded-host") ||
      req.headers.get("host") ||
      ""
    )
      .split(",")[0]
      .trim()
      .toLowerCase();

    if (!expectedHost) return false;
    return originHost === expectedHost;
  } catch {
    return false;
  }
}

/**
 * Extrai o IP real do visitante em Vercel/proxies confiáveis.
 */
export function extractClientIp(req: NextRequest): string {
  const candidates = [
    req.headers.get("x-vercel-forwarded-for"),
    req.headers.get("cf-connecting-ip"),
    req.headers.get("x-forwarded-for"),
    req.headers.get("x-real-ip"),
  ];

  for (const header of candidates) {
    if (!header) continue;
    const firstIp = header.split(",")[0]?.trim();
    if (firstIp && firstIp.length >= 3 && firstIp.length <= 64) {
      return firstIp;
    }
  }

  // Fallback determinístico quando executado sem proxy externo (ex.: localhost)
  const ua = (req.headers.get("user-agent") || "ua").slice(0, 160);
  const lang = (req.headers.get("accept-language") || "pt").slice(0, 40);
  return `local:${ua}:${lang}`;
}

/**
 * Gera um identificador anónimo determinístico por IP (SHA-256 com salt)
 * sem armazenar o IP em texto simples na base de dados.
 */
export function getHashedClientActorId(req: NextRequest): string {
  const ip = extractClientIp(req);
  const salt = process.env.RATE_LIMIT_SALT?.trim() || "konexao_web_ip_guard_v1";
  const digest = crypto
    .createHash("sha256")
    .update(`${salt}:${ip}`)
    .digest("hex")
    .slice(0, 28);
  return `web_ip_${digest}`;
}

export interface RateLimitCheckResult {
  allowed: boolean;
  retryAfterSeconds?: number;
}

/**
 * Aplica rate limit no Supabase por endereço IP real via RPC `check_rate_limit`.
 */
export async function enforceIpRateLimit(
  req: NextRequest,
  scope: "cmt" | "react" | "fb",
  maxRequests: number,
  windowSeconds: number
): Promise<RateLimitCheckResult> {
  if (!supabase) return { allowed: false };

  const actorKey = getHashedClientActorId(req);
  const rateKey = `w_${scope}:${actorKey}`;

  try {
    const { data, error } = await supabase.rpc("check_rate_limit", {
      p_key: rateKey,
      p_max: maxRequests,
      p_window_seconds: windowSeconds,
    });

    if (error || !data || typeof data !== "object") {
      // Fail-open apenas em erro de infraestrutura para não bloquear utilizadores reais se a RPC faltar,
      // mas mantendo validação estrita e limites no endpoint.
      return { allowed: true };
    }

    const payload = data as Record<string, unknown>;
    if (payload.ok === false) {
      const retry = Number(payload.retry_after_seconds ?? 60);
      return {
        allowed: false,
        retryAfterSeconds: Number.isFinite(retry) && retry > 0 ? retry : 60,
      };
    }

    return { allowed: true };
  } catch {
    return { allowed: true };
  }
}
