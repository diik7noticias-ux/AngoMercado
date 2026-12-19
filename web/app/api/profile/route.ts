import { cookies } from "next/headers";
import { NextRequest, NextResponse } from "next/server";
import { PROVINCE_OPTIONS } from "@/lib/format";
import {
  SESSION_COOKIE_NAME,
  isSameOriginRequest,
  validateSessionToken,
} from "@/lib/session";
import { supabase } from "@/lib/supabase";

export const dynamic = "force-dynamic";

const ALLOWED_PROVINCES = new Set(
  PROVINCE_OPTIONS.filter((p) => p !== "Todas")
);

export async function PATCH(req: NextRequest) {
  if (!isSameOriginRequest(req)) {
    return NextResponse.json(
      { ok: false, error: "Origem do pedido inválida." },
      { status: 403 }
    );
  }

  const token = cookies().get(SESSION_COOKIE_NAME)?.value;
  const user = await validateSessionToken(token);
  if (!token || !user) {
    return NextResponse.json(
      { ok: false, error: "Sessão inválida ou expirada." },
      { status: 401 }
    );
  }

  if (!supabase) {
    return NextResponse.json(
      { ok: false, error: "Serviço indisponível no momento." },
      { status: 503 }
    );
  }

  let body: {
    name?: unknown;
    bio?: unknown;
    origin_province?: unknown;
    origin_municipality?: unknown;
  };
  try {
    body = (await req.json()) as typeof body;
  } catch {
    return NextResponse.json(
      { ok: false, error: "Dados inválidos." },
      { status: 400 }
    );
  }

  const name = typeof body.name === "string" ? body.name.trim() : "";
  const bio = typeof body.bio === "string" ? body.bio.trim() : "";
  const originProvince =
    typeof body.origin_province === "string" ? body.origin_province.trim() : "";
  const originMunicipality =
    typeof body.origin_municipality === "string"
      ? body.origin_municipality.trim()
      : "";

  if (!name || name.length < 2) {
    return NextResponse.json(
      { ok: false, error: "O nome deve ter pelo menos 2 caracteres." },
      { status: 400 }
    );
  }
  if (name.length > 80) {
    return NextResponse.json(
      { ok: false, error: "O nome não pode ultrapassar 80 caracteres." },
      { status: 400 }
    );
  }
  if (bio.length > 500) {
    return NextResponse.json(
      { ok: false, error: "A bio não pode ultrapassar 500 caracteres." },
      { status: 400 }
    );
  }
  if (originProvince && !ALLOWED_PROVINCES.has(originProvince)) {
    return NextResponse.json(
      { ok: false, error: "Selecione uma província válida." },
      { status: 400 }
    );
  }
  if (originMunicipality.length > 80) {
    return NextResponse.json(
      { ok: false, error: "O município não pode ultrapassar 80 caracteres." },
      { status: 400 }
    );
  }

  try {
    const { data, error } = await supabase.rpc("web_update_profile", {
      p_token: token,
      p_name: name,
      p_bio: bio,
      p_origin_province: originProvince || user.originProvince || "Luanda",
      p_origin_municipality: originMunicipality,
    });

    if (error || !data || typeof data !== "object") {
      return NextResponse.json(
        { ok: false, error: "Não foi possível atualizar o perfil." },
        { status: 500 }
      );
    }

    const result = data as Record<string, unknown>;
    if (result.ok !== true) {
      return NextResponse.json(
        {
          ok: false,
          error:
            typeof result.error === "string" && result.error.trim().length > 0
              ? result.error.trim()
              : "Não foi possível atualizar o perfil.",
        },
        { status: 400 }
      );
    }

    return NextResponse.json({ ok: true });
  } catch {
    return NextResponse.json(
      { ok: false, error: "Erro ao comunicar com o servidor." },
      { status: 500 }
    );
  }
}
