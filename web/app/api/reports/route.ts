import crypto from "crypto";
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
    targetId?: unknown;
    targetAuthor?: unknown;
    reason?: unknown;
    details?: unknown;
    kind?: unknown;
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

  const targetId = typeof body.targetId === "string" ? body.targetId.trim().slice(0, 120) : "";
  const targetAuthor =
    typeof body.targetAuthor === "string" ? body.targetAuthor.trim().slice(0, 100) : "";
  const reason = typeof body.reason === "string" ? body.reason.trim() : "";
  const details = typeof body.details === "string" ? body.details.trim().slice(0, 600) : "";
  const itemKind =
    typeof body.kind === "string" && body.kind.trim().toLowerCase() === "product"
      ? "product"
      : "post";
  const rawGuestId = typeof body.guestId === "string" ? body.guestId.trim() : "";

  if (!targetId) {
    return NextResponse.json(
      { ok: false, error: "Publicação inválida." },
      { status: 400 }
    );
  }
  if (reason.length < 2 || reason.length > 400) {
    return NextResponse.json(
      { ok: false, error: "Indique o motivo da denúncia (entre 2 e 400 caracteres)." },
      { status: 400 }
    );
  }

  const user = await getSessionUser();
  const validGuestId = GUEST_ID_REGEX.test(rawGuestId) ? rawGuestId : "";
  const actorKey = user?.sellerId || validGuestId || "anon_web";

  try {
    const { data: rlData } = await supabase.rpc("check_rate_limit", {
      p_key: `web_report:${actorKey}`,
      p_max: 5,
      p_window_seconds: 900,
    });
    if (
      rlData &&
      typeof rlData === "object" &&
      (rlData as Record<string, unknown>).ok === false
    ) {
      return NextResponse.json(
        { ok: false, error: "Muitas denúncias enviadas. Tente novamente mais tarde." },
        { status: 429 }
      );
    }

    const reportId = `rep_${crypto.randomUUID().replace(/-/g, "").slice(0, 16)}`;
    const fullDetails = details ? `[${itemKind}] ${details}` : `[${itemKind}] Enviado via Web`;

    const { error } = await supabase.from("feedback_reports").insert({
      id: reportId,
      kind: "REPORT",
      target_id: targetId,
      target_author: targetAuthor,
      reason,
      details: fullDetails,
      reporter_name: user?.name?.trim() || "Visitante Web",
      reporter_contact: user?.contact?.trim() || "",
      status: "OPEN",
      created_at: Date.now(),
    });

    if (error) {
      return NextResponse.json(
        { ok: false, error: "Não foi possível registar a denúncia agora." },
        { status: 500 }
      );
    }

    return NextResponse.json({ ok: true, id: reportId });
  } catch {
    return NextResponse.json(
      { ok: false, error: "Erro ao comunicar com o servidor." },
      { status: 500 }
    );
  }
}
