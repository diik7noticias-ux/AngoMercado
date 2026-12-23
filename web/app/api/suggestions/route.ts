import crypto from "crypto";
import { NextRequest, NextResponse } from "next/server";
import {
  TEXT_LIMITS,
  sanitizeMultiLine,
  sanitizeSingleLine,
} from "@/lib/limits";
import { supabase } from "@/lib/supabase";
import { enforceIpRateLimit, isSameOriginRequest } from "@/lib/webSecurity";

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
    subject?: unknown;
    details?: unknown;
    anonymous?: unknown;
    authorName?: unknown;
  };
  try {
    body = (await req.json()) as typeof body;
  } catch {
    return NextResponse.json(
      { ok: false, error: "Dados inválidos." },
      { status: 400 }
    );
  }

  const rawSubject = typeof body.subject === "string" ? body.subject.trim() : "";
  const rawDetails = typeof body.details === "string" ? body.details.trim() : "";
  const isAnonymous = body.anonymous === true;
  const rawAuthorName = typeof body.authorName === "string" ? body.authorName.trim() : "";

  if (rawSubject.length < TEXT_LIMITS.SUGGESTION_SUBJECT_MIN) {
    return NextResponse.json(
      {
        ok: false,
        error: `O assunto deve ter pelo menos ${TEXT_LIMITS.SUGGESTION_SUBJECT_MIN} caracteres.`,
      },
      { status: 400 }
    );
  }
  if (rawSubject.length > TEXT_LIMITS.SUGGESTION_SUBJECT_MAX) {
    return NextResponse.json(
      {
        ok: false,
        error: `O assunto não pode ultrapassar ${TEXT_LIMITS.SUGGESTION_SUBJECT_MAX} caracteres.`,
      },
      { status: 400 }
    );
  }

  if (rawDetails.length < TEXT_LIMITS.SUGGESTION_DETAILS_MIN) {
    return NextResponse.json(
      {
        ok: false,
        error: `Descreva a sua sugestão com pelo menos ${TEXT_LIMITS.SUGGESTION_DETAILS_MIN} caracteres.`,
      },
      { status: 400 }
    );
  }
  if (rawDetails.length > TEXT_LIMITS.SUGGESTION_DETAILS_MAX) {
    return NextResponse.json(
      {
        ok: false,
        error: `A sugestão não pode ultrapassar ${TEXT_LIMITS.SUGGESTION_DETAILS_MAX} caracteres.`,
      },
      { status: 400 }
    );
  }

  const cleanSubject = sanitizeSingleLine(rawSubject, TEXT_LIMITS.SUGGESTION_SUBJECT_MAX);
  const cleanDetails = sanitizeMultiLine(rawDetails, TEXT_LIMITS.SUGGESTION_DETAILS_MAX);

  if (
    cleanSubject.length < TEXT_LIMITS.SUGGESTION_SUBJECT_MIN ||
    cleanDetails.length < TEXT_LIMITS.SUGGESTION_DETAILS_MIN
  ) {
    return NextResponse.json(
      { ok: false, error: "Escreva um assunto e sugestão válidos." },
      { status: 400 }
    );
  }

  let reporterName = "Anónimo";
  if (!isAnonymous) {
    const cleanName = sanitizeSingleLine(rawAuthorName, TEXT_LIMITS.SUGGESTION_NAME_MAX + 1);
    if (cleanName.length < TEXT_LIMITS.SUGGESTION_NAME_MIN) {
      return NextResponse.json(
        {
          ok: false,
          error: `Indique o seu nome (mínimo ${TEXT_LIMITS.SUGGESTION_NAME_MIN} caracteres) ou envie como Anónimo.`,
        },
        { status: 400 }
      );
    }
    if (cleanName.length > TEXT_LIMITS.SUGGESTION_NAME_MAX) {
      return NextResponse.json(
        {
          ok: false,
          error: `O nome não pode ultrapassar ${TEXT_LIMITS.SUGGESTION_NAME_MAX} caracteres.`,
        },
        { status: 400 }
      );
    }
    reporterName =
      cleanName.toLowerCase() === "anonimo" || cleanName.toLowerCase() === "anónimo"
        ? "Anónimo"
        : cleanName;
  }

  // Rate limit por endereço IP real no servidor (máx. 4 denúncias/sugestões / 15 min)
  const rl = await enforceIpRateLimit(req, "fb", 4, 900);
  if (!rl.allowed) {
    const waitMins = Math.max(1, Math.ceil((rl.retryAfterSeconds ?? 60) / 60));
    return NextResponse.json(
      {
        ok: false,
        error: `Limite de envios atingido para este IP. Tente novamente em cerca de ${waitMins} min.`,
      },
      { status: 429 }
    );
  }

  try {
    const suggestionId = `sug_${crypto.randomUUID().replace(/-/g, "").slice(0, 16)}`;
    const now = Date.now();
    const formattedDetails = `[Web] ${cleanDetails}`;

    const { data: rpcData, error: rpcError } = await supabase.rpc(
      "submit_public_feedback_rpc",
      {
        p_id: suggestionId,
        p_kind: "SUGGESTION",
        p_target_id: "",
        p_target_author: "",
        p_reason: cleanSubject,
        p_details: formattedDetails,
        p_reporter_name: reporterName,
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
                : "Não foi possível enviar a sugestão.",
          },
          { status: 400 }
        );
      }
      return NextResponse.json({ ok: true, id: suggestionId });
    }

    const rpcCode = (rpcError as { code?: string } | null)?.code || "";
    const rpcMsg = (rpcError as { message?: string } | null)?.message || "";
    const missingRpc =
      rpcCode === "PGRST202" || rpcMsg.toLowerCase().includes("could not find the function");
    if (!missingRpc) {
      return NextResponse.json(
        { ok: false, error: "Não foi possível enviar a sugestão agora." },
        { status: 500 }
      );
    }

    const { error } = await supabase.from("feedback_reports").insert({
      id: suggestionId,
      kind: "SUGGESTION",
      target_id: "",
      target_author: "",
      reason: cleanSubject,
      details: formattedDetails,
      reporter_name: reporterName,
      reporter_contact: "",
      status: "OPEN",
      created_at: now,
    });

    if (error) {
      return NextResponse.json(
        { ok: false, error: "Não foi possível enviar a sugestão agora." },
        { status: 500 }
      );
    }

    return NextResponse.json({ ok: true, id: suggestionId });
  } catch {
    return NextResponse.json(
      { ok: false, error: "Erro ao comunicar com o servidor." },
      { status: 500 }
    );
  }
}
