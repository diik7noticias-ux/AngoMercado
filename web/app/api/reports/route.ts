import crypto from "crypto";
import { NextRequest, NextResponse } from "next/server";
import {
  ALLOWED_REPORT_REASONS,
  TEXT_LIMITS,
  sanitizeMultiLine,
  sanitizeSingleLine,
} from "@/lib/limits";
import { supabase } from "@/lib/supabase";
import { enforceIpRateLimit, isSameOriginRequest } from "@/lib/webSecurity";

export const dynamic = "force-dynamic";

const ALLOWED_REASONS_SET = new Set<string>(ALLOWED_REPORT_REASONS);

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
  };
  try {
    body = (await req.json()) as typeof body;
  } catch {
    return NextResponse.json(
      { ok: false, error: "Dados inválidos." },
      { status: 400 }
    );
  }

  const targetId = sanitizeSingleLine(body.targetId, 120);
  const targetAuthor = sanitizeSingleLine(body.targetAuthor, 80);
  const rawReason = sanitizeSingleLine(body.reason, TEXT_LIMITS.REPORT_REASON_MAX);
  const rawDetails = typeof body.details === "string" ? body.details.trim() : "";
  const itemKind =
    typeof body.kind === "string" && body.kind.trim().toLowerCase() === "product"
      ? "product"
      : "post";

  if (!targetId) {
    return NextResponse.json(
      { ok: false, error: "Publicação inválida." },
      { status: 400 }
    );
  }
  if (!ALLOWED_REASONS_SET.has(rawReason)) {
    return NextResponse.json(
      { ok: false, error: "Selecione um motivo de denúncia válido." },
      { status: 400 }
    );
  }
  if (rawDetails.length > TEXT_LIMITS.REPORT_DETAILS_MAX) {
    return NextResponse.json(
      {
        ok: false,
        error: `Os detalhes não podem ultrapassar ${TEXT_LIMITS.REPORT_DETAILS_MAX} caracteres.`,
      },
      { status: 400 }
    );
  }

  const cleanDetails = sanitizeMultiLine(rawDetails, TEXT_LIMITS.REPORT_DETAILS_MAX);

  // Rate limit por endereço IP real no servidor (máx. 4 denúncias/sugestões / 15 min)
  const rl = await enforceIpRateLimit(req, "fb", 4, 900);
  if (!rl.allowed) {
    const waitMins = Math.max(1, Math.ceil((rl.retryAfterSeconds ?? 60) / 60));
    return NextResponse.json(
      {
        ok: false,
        error: `Muitos envios deste endereço IP. Tente novamente em cerca de ${waitMins} min.`,
      },
      { status: 429 }
    );
  }

  try {
    const reportId = `rep_${crypto.randomUUID().replace(/-/g, "").slice(0, 16)}`;
    const fullDetails = cleanDetails
      ? `[${itemKind}] ${cleanDetails}`
      : `[${itemKind}] Enviado via Web`;
    const now = Date.now();

    const { data: rpcData, error: rpcError } = await supabase.rpc(
      "submit_public_feedback_rpc",
      {
        p_id: reportId,
        p_kind: "REPORT",
        p_target_id: targetId,
        p_target_author: targetAuthor,
        p_reason: rawReason,
        p_details: fullDetails,
        p_reporter_name: "Visitante Web",
        p_created_at: now,
      }
    );

    if (!rpcError && rpcData && typeof rpcData === "object") {
      const resObj = rpcData as Record<string, unknown>;
      if (resObj.ok !== true) {
        return NextResponse.json(
          {
            ok: false,
            error:
              typeof resObj.error === "string"
                ? resObj.error
                : "Não foi possível registar a denúncia.",
          },
          { status: 400 }
        );
      }
      return NextResponse.json({ ok: true, id: reportId });
    }

    const rpcCode = (rpcError as { code?: string } | null)?.code || "";
    const rpcMsg = (rpcError as { message?: string } | null)?.message || "";
    const missingRpc =
      rpcCode === "PGRST202" || rpcMsg.toLowerCase().includes("could not find the function");
    if (!missingRpc) {
      return NextResponse.json(
        { ok: false, error: "Não foi possível registar a denúncia agora." },
        { status: 500 }
      );
    }

    const { error } = await supabase.from("feedback_reports").insert({
      id: reportId,
      kind: "REPORT",
      target_id: targetId,
      target_author: targetAuthor,
      reason: rawReason,
      details: fullDetails,
      reporter_name: "Visitante Web",
      reporter_contact: "",
      status: "OPEN",
      created_at: now,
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
