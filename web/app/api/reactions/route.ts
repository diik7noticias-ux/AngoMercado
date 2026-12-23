import { NextRequest, NextResponse } from "next/server";
import { sanitizeSingleLine } from "@/lib/limits";
import { supabase } from "@/lib/supabase";
import {
  enforceIpRateLimit,
  getHashedClientActorId,
  isSameOriginRequest,
} from "@/lib/webSecurity";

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
      { ok: false, error: "Serviço indisponível no momento." },
      { status: 503 }
    );
  }

  let body: {
    productId?: unknown;
    reactionType?: unknown;
  };
  try {
    body = (await req.json()) as typeof body;
  } catch {
    return NextResponse.json(
      { ok: false, error: "Dados inválidos." },
      { status: 400 }
    );
  }

  const productId = sanitizeSingleLine(body.productId, 120);
  const rawType =
    typeof body.reactionType === "string" ? body.reactionType.trim().toUpperCase() : "LIKE";
  const reactionType = rawType === "FIRE" ? "FIRE" : "LIKE";

  if (!productId) {
    return NextResponse.json(
      { ok: false, error: "Anúncio inválido." },
      { status: 400 }
    );
  }

  // Rate limit por endereço IP real no servidor (máx. 15 reações / 15 min)
  const rl = await enforceIpRateLimit(req, "react", 15, 900);
  if (!rl.allowed) {
    const waitMins = Math.max(1, Math.ceil((rl.retryAfterSeconds ?? 60) / 60));
    return NextResponse.json(
      {
        ok: false,
        error: `Muitas reações seguidas deste IP. Tente novamente em cerca de ${waitMins} min.`,
      },
      { status: 429 }
    );
  }

  // Ator derivado exclusivamente do IP real no servidor (impossível falsificar no browser)
  const actorId = getHashedClientActorId(req);

  try {
    const { data, error } = await supabase.rpc("react_to_product", {
      p_product_id: productId,
      p_actor_id: actorId,
      p_reaction_type: reactionType,
    });

    if (error || !data || typeof data !== "object") {
      return NextResponse.json(
        { ok: false, error: "Não foi possível registar a reação agora." },
        { status: 500 }
      );
    }

    const resObj = data as Record<string, unknown>;
    const likesCount = Number(resObj.likes_count ?? 0);
    const firesCount = Number(resObj.fires_count ?? 0);

    if (resObj.already_reacted === true) {
      return NextResponse.json(
        {
          ok: false,
          already_reacted: true,
          error:
            typeof resObj.error === "string"
              ? resObj.error
              : "Já reagiu a este anúncio.",
          likes_count: likesCount,
          fires_count: firesCount,
          total_reactions: likesCount + firesCount,
        },
        { status: 409 }
      );
    }

    if (resObj.ok !== true) {
      return NextResponse.json(
        {
          ok: false,
          error:
            typeof resObj.error === "string"
              ? resObj.error
              : "Não foi possível registar a reação.",
        },
        { status: 400 }
      );
    }

    return NextResponse.json({
      ok: true,
      reaction_type: reactionType,
      likes_count: likesCount,
      fires_count: firesCount,
      total_reactions: likesCount + firesCount,
    });
  } catch {
    return NextResponse.json(
      { ok: false, error: "Erro ao comunicar com o servidor." },
      { status: 500 }
    );
  }
}
