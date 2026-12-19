import { cookies } from "next/headers";
import type { NextRequest } from "next/server";
import { supabase } from "./supabase";

export const SESSION_COOKIE_NAME = "konexao_session";
export const SESSION_MAX_AGE_SECONDS = 1800; // 30 minutos

export interface SessionUser {
  sellerId: string;
  name: string;
  contact: string;
  accountType: string;
  biStatus: string;
  sellerTier: string;
  bio: string;
  originProvince: string;
  originMunicipality: string;
  avatarPath: string;
}

export class UnauthorizedError extends Error {
  public readonly status = 401;

  constructor(message = "Não autenticado") {
    super(message);
    this.name = "UnauthorizedError";
  }
}

export function buildSessionCookieOptions() {
  return {
    httpOnly: true,
    secure: process.env.NODE_ENV === "production",
    sameSite: "strict" as const,
    maxAge: SESSION_MAX_AGE_SECONDS,
    path: "/",
  };
}

/**
 * Verificação de origem para rotas de escrita autenticadas por cookie.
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

export function mapRpcSessionToUser(data: Record<string, unknown>): SessionUser {
  return {
    sellerId: String(data.seller_device_id ?? ""),
    name: String(data.name ?? ""),
    contact: String(data.contact ?? ""),
    accountType: String(data.account_type ?? "PERSON"),
    biStatus: String(data.bi_status ?? ""),
    sellerTier: String(data.seller_tier ?? ""),
    bio: String(data.bio ?? ""),
    originProvince: String(data.origin_province ?? ""),
    originMunicipality: String(data.origin_municipality ?? ""),
    avatarPath: String(data.avatar_path ?? ""),
  };
}

export async function validateSessionToken(
  token?: string | null
): Promise<SessionUser | null> {
  if (!token || !token.trim() || !supabase) return null;

  try {
    const { data, error } = await supabase.rpc("web_validate_session", {
      p_token: token.trim(),
    });

    if (error || !data || typeof data !== "object") return null;
    const payload = data as Record<string, unknown>;
    if (payload.valid !== true) return null;

    const user = mapRpcSessionToUser(payload);
    if (!user.sellerId) return null;
    return user;
  } catch {
    return null;
  }
}

/**
 * Lê o cookie HttpOnly `konexao_session` em Server Components / Route Handlers
 * e valida a sessão no Supabase via RPC `web_validate_session`.
 */
export async function getSessionUser(): Promise<SessionUser | null> {
  try {
    const token = cookies().get(SESSION_COOKIE_NAME)?.value;
    return await validateSessionToken(token);
  } catch {
    return null;
  }
}

/**
 * Garante utilizador autenticado; lança UnauthorizedError (401) caso contrário.
 */
export async function requireSessionUser(): Promise<SessionUser> {
  const user = await getSessionUser();
  if (!user) {
    throw new UnauthorizedError("Sessão inválida ou expirada");
  }
  return user;
}
