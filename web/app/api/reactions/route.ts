import { NextRequest, NextResponse } from "next/server";
import { getSessionUser, isSameOriginRequest } from "@/lib/session";
import { supabase } from "@/lib/supabase";

export const dynamic = "force-dynamic";

const GUEST_ID_REGEX = /^web_[a-zA-Z0-9_-]{8,64}$/;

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
    guestId?: unknown;
  };
  try {
    body = (await req.json()) as typeof body;
  } catch {
    return NextResponse.json(
      { ok: false, error: "Dados inválidos." },
      { status: 400 }
    );
  }

  const productId =
    typeof body.productId === "string" ? body.productId.trim().slice(0, 120) : "";
  const rawType =
    typeof body.reactionType === "string" ? body.reactionType.trim().toUpperCase() : "LIKE";
  const reactionType = rawType === "FIRE" ? "FIRE" : "LIKE";
  const rawGuestId = typeof body.guestId === "string" ? body.guestId.trim() : "";

  if (!productId) {
    return NextResponse.json(
      { ok: false, error: "Anúncio inválido." },
      { status: 400 }
    );
  }

  const user = await getSessionUser();
  const validGuestId = GUEST_ID_REGEX.test(rawGuestId) ? rawGuestId : "";
  const actorId = user?.sellerId || validGuestId;

  if (!actorId) {
    return NextResponse.json(
      { ok: false, error: "Identificação de visitante inválida. Recarregue a página." },
      { status: 400 }
    );
  }

  try {
    const { data: rlData } = await supabase.rpc("check_rate_limit", {
      p_key: `web_guest:${actorId}`,
      p_max: 10,
      p_window_seconds: 900,
    });
    if (
      rlData &&
      typeof rlData === "object" &&
      (rlData as Record<string, unknown>).ok === false
    ) {
      return NextResponse.json(
        { ok: false, error: "Muitas reações seguidas. Tente novamente em alguns minutos." },
        { status: 429 }
      );
    }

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
