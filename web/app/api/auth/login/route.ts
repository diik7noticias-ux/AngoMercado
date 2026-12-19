import crypto from "crypto";
import { NextRequest, NextResponse } from "next/server";
import {
  SESSION_COOKIE_NAME,
  buildSessionCookieOptions,
  isSameOriginRequest,
} from "@/lib/session";
import { supabase } from "@/lib/supabase";

export const dynamic = "force-dynamic";

export async function POST(req: NextRequest) {
  if (!isSameOriginRequest(req)) {
    return NextResponse.json(
      { ok: false, error: "Origem do pedido inválida." },
      { status: 403 }
    );
  }

  if (!supabase) {
    return NextResponse.json(
      { ok: false, error: "Serviço de autenticação indisponível." },
      { status: 503 }
    );
  }

  let body: { phone?: unknown; pin?: unknown };
  try {
    body = (await req.json()) as { phone?: unknown; pin?: unknown };
  } catch {
    return NextResponse.json(
      { ok: false, error: "Dados de login inválidos." },
      { status: 400 }
    );
  }

  const phone = typeof body.phone === "string" ? body.phone.replace(/\D/g, "") : "";
  const pin = typeof body.pin === "string" ? body.pin.trim() : "";

  if (!/^\d{9}$/.test(phone)) {
    return NextResponse.json(
      { ok: false, error: "Informe um número de telefone válido com 9 dígitos." },
      { status: 400 }
    );
  }

  if (!/^\d{6}$/.test(pin)) {
    return NextResponse.json(
      { ok: false, error: "O PIN deve conter exatamente 6 dígitos." },
      { status: 400 }
    );
  }

  const clientHash = crypto.createHash("sha256").update(pin).digest("hex");
  const userAgent = (req.headers.get("user-agent") || "").slice(0, 512);
  const ip = (
    req.headers.get("x-forwarded-for")?.split(",")[0]?.trim() ||
    req.headers.get("x-real-ip") ||
    ""
  ).slice(0, 128);

  try {
    const { data, error } = await supabase.rpc("web_login", {
      p_contact: phone,
      p_client_hash: clientHash,
      p_user_agent: userAgent,
      p_ip: ip,
    });

    if (error || !data || typeof data !== "object") {
      const code = (error as { code?: string } | null)?.code || "";
      const message = (error as { message?: string } | null)?.message || "";
      if (code === "PGRST202" || message.toLowerCase().includes("could not find the function")) {
        return NextResponse.json(
          { ok: false, error: "A função de login (web_login) ainda não está configurada no Supabase." },
          { status: 503 }
        );
      }
      return NextResponse.json(
        { ok: false, error: "Não foi possível validar o login. Verifique o telefone/PIN e tente novamente." },
        { status: 401 }
      );
    }

    const result = data as Record<string, unknown>;

    if (result.ok === true && typeof result.session_token === "string" && result.session_token.length > 0) {
      const response = NextResponse.json({
        ok: true,
        name: String(result.name ?? ""),
        account_type: String(result.account_type ?? "PERSON"),
        seller_device_id: String(result.seller_device_id ?? ""),
      });
      response.cookies.set(
        SESSION_COOKIE_NAME,
        result.session_token,
        buildSessionCookieOptions()
      );
      return response;
    }

    const locked = result.locked === true;
    const errorMessage = locked
      ? "Conta bloqueada. Tente em 15 minutos."
      : typeof result.error === "string" && result.error.trim().length > 0
        ? result.error.trim()
        : "PIN incorreto";

    return NextResponse.json(
      {
        ok: false,
        error: errorMessage,
        locked,
        requires_pin: Boolean(result.requires_pin),
      },
      { status: 401 }
    );
  } catch {
    return NextResponse.json(
      { ok: false, error: "Erro ao comunicar com o servidor. Tente novamente." },
      { status: 500 }
    );
  }
}
