import crypto from "crypto";
import { NextRequest, NextResponse } from "next/server";
import { PROVINCE_OPTIONS } from "@/lib/format";
import { TEXT_LIMITS, sanitizeMultiLine, sanitizeSingleLine } from "@/lib/limits";
import { fetchCommentsForItem, supabase } from "@/lib/supabase";
import {
  enforceIpRateLimit,
  getHashedClientActorId,
  isSameOriginRequest,
} from "@/lib/webSecurity";

export const dynamic = "force-dynamic";

const ALLOWED_PROVINCES = new Set(PROVINCE_OPTIONS.filter((p) => p !== "Todas"));

export async function GET(req: NextRequest) {
  const itemId = req.nextUrl.searchParams.get("itemId")?.trim().slice(0, 120) || "";
  const rawKind = req.nextUrl.searchParams.get("kind")?.trim().toLowerCase() || "post";
  const kind = rawKind === "product" ? "product" : "post";

  if (!itemId) {
    return NextResponse.json(
      { ok: false, error: "itemId obrigatório.", comments: [] },
      { status: 400 }
    );
  }

  try {
    const comments = await fetchCommentsForItem(itemId, kind, 60);
    return NextResponse.json({ ok: true, comments });
  } catch {
    return NextResponse.json(
      { ok: false, error: "Erro ao carregar comentários.", comments: [] },
      { status: 500 }
    );
  }
}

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
    itemId?: unknown;
    kind?: unknown;
    text?: unknown;
    anonymous?: unknown;
    authorName?: unknown;
    province?: unknown;
    parentCommentId?: unknown;
  };
  try {
    body = (await req.json()) as typeof body;
  } catch {
    return NextResponse.json(
      { ok: false, error: "Dados inválidos." },
      { status: 400 }
    );
  }

  const itemId = sanitizeSingleLine(body.itemId, 120);
  const rawKind = typeof body.kind === "string" ? body.kind.trim().toLowerCase() : "post";
  const kind = rawKind === "product" ? "product" : "post";
  const rawText = typeof body.text === "string" ? body.text.trim() : "";
  const isAnonymous = body.anonymous === true;
  const rawAuthorName = typeof body.authorName === "string" ? body.authorName.trim() : "";
  const rawProvince = sanitizeSingleLine(body.province, 40);
  const parentCommentId = sanitizeSingleLine(body.parentCommentId, 120) || null;

  if (!itemId) {
    return NextResponse.json(
      { ok: false, error: "Publicação inválida." },
      { status: 400 }
    );
  }

  if (rawText.length < TEXT_LIMITS.COMMENT_TEXT_MIN) {
    return NextResponse.json(
      {
        ok: false,
        error: `O comentário deve ter pelo menos ${TEXT_LIMITS.COMMENT_TEXT_MIN} caracteres.`,
      },
      { status: 400 }
    );
  }
  if (rawText.length > TEXT_LIMITS.COMMENT_TEXT_MAX) {
    return NextResponse.json(
      {
        ok: false,
        error: `O comentário não pode ultrapassar ${TEXT_LIMITS.COMMENT_TEXT_MAX} caracteres.`,
      },
      { status: 400 }
    );
  }

  const cleanText = sanitizeMultiLine(rawText, TEXT_LIMITS.COMMENT_TEXT_MAX);
  if (cleanText.length < TEXT_LIMITS.COMMENT_TEXT_MIN) {
    return NextResponse.json(
      {
        ok: false,
        error: `O comentário deve ter pelo menos ${TEXT_LIMITS.COMMENT_TEXT_MIN} caracteres.`,
      },
      { status: 400 }
    );
  }

  let authorName = "Anónimo";
  if (!isAnonymous) {
    const cleanName = sanitizeSingleLine(rawAuthorName, TEXT_LIMITS.COMMENT_NAME_MAX + 1);
    if (cleanName.length < TEXT_LIMITS.COMMENT_NAME_MIN) {
      return NextResponse.json(
        {
          ok: false,
          error: `Digite o seu nome (mínimo ${TEXT_LIMITS.COMMENT_NAME_MIN} caracteres) ou escolha comentar como Anónimo.`,
        },
        { status: 400 }
      );
    }
    if (cleanName.length > TEXT_LIMITS.COMMENT_NAME_MAX) {
      return NextResponse.json(
        {
          ok: false,
          error: `O nome não pode ultrapassar ${TEXT_LIMITS.COMMENT_NAME_MAX} caracteres.`,
        },
        { status: 400 }
      );
    }
    authorName =
      cleanName.toLowerCase() === "anonimo" || cleanName.toLowerCase() === "anónimo"
        ? "Anónimo"
        : cleanName;
  }

  const authorLocation = ALLOWED_PROVINCES.has(rawProvince) ? rawProvince : "Luanda";

  // Rate limit por endereço IP real no servidor (máx. 6 comentários / 15 min)
  const rl = await enforceIpRateLimit(req, "cmt", 6, 900);
  if (!rl.allowed) {
    const waitMins = Math.max(1, Math.ceil((rl.retryAfterSeconds ?? 60) / 60));
    return NextResponse.json(
      {
        ok: false,
        error: `Limite de comentários atingido para este IP. Tente novamente em cerca de ${waitMins} min.`,
      },
      { status: 429 }
    );
  }

  const actorId = getHashedClientActorId(req);

  try {
    const commentId = `cmt_${crypto.randomUUID().replace(/-/g, "").slice(0, 16)}`;
    const now = Date.now();

    if (kind === "product") {
      const { data, error } = await supabase.rpc("add_product_comment", {
        p_id: commentId,
        p_product_id: itemId,
        p_author_name: authorName,
        p_author_location: authorLocation,
        p_text: cleanText,
        p_parent_comment_id: parentCommentId,
        p_is_seller_reply: false,
        p_author_actor_id: actorId,
        p_created_at: now,
      });

      if (error || !data || typeof data !== "object") {
        return NextResponse.json(
          { ok: false, error: "Não foi possível publicar o comentário agora." },
          { status: 500 }
        );
      }

      const result = data as Record<string, unknown>;
      if (result.already_commented === true) {
        return NextResponse.json(
          {
            ok: false,
            already_commented: true,
            comments_count: Number(result.comments_count ?? 0),
            error:
              typeof result.error === "string"
                ? result.error
                : "Só pode comentar uma vez neste anúncio.",
          },
          { status: 409 }
        );
      }

      if (result.ok !== true) {
        return NextResponse.json(
          {
            ok: false,
            error:
              typeof result.error === "string"
                ? result.error
                : "Não foi possível publicar o comentário.",
          },
          { status: 400 }
        );
      }

      return NextResponse.json({
        ok: true,
        comment: {
          id: commentId,
          author_name: authorName,
          author_location: authorLocation,
          text: cleanText,
          parent_comment_id: parentCommentId,
          is_reply: false,
          created_at: now,
        },
        comments_count: Number(result.comments_count ?? 0),
      });
    }

    // kind === "post": tenta RPC segura add_feed_comment (atualiza contador atomicamente)
    const { data: rpcData, error: rpcError } = await supabase.rpc("add_feed_comment", {
      p_id: commentId,
      p_post_id: itemId,
      p_author_name: authorName,
      p_author_location: authorLocation,
      p_text: cleanText,
      p_parent_comment_id: parentCommentId,
      p_actor_id: actorId,
      p_created_at: now,
    });

    if (!rpcError && rpcData && typeof rpcData === "object") {
      const result = rpcData as Record<string, unknown>;
      if (result.ok !== true) {
        return NextResponse.json(
          {
            ok: false,
            error:
              typeof result.error === "string"
                ? result.error
                : "Não foi possível publicar o comentário.",
          },
          { status: 400 }
        );
      }

      return NextResponse.json({
        ok: true,
        comment: {
          id: commentId,
          author_name: authorName,
          author_location: authorLocation,
          text: cleanText,
          parent_comment_id: parentCommentId,
          is_reply: false,
          created_at: now,
        },
        comments_count: Number(result.comments_count ?? 0),
      });
    }

    // Fallback temporário caso add_feed_comment ainda não tenha sido executada no SQL Editor
    const rpcCode = (rpcError as { code?: string } | null)?.code || "";
    const rpcMsg = (rpcError as { message?: string } | null)?.message || "";
    const missingRpc =
      rpcCode === "PGRST202" || rpcMsg.toLowerCase().includes("could not find the function");
    if (!missingRpc) {
      return NextResponse.json(
        { ok: false, error: "Não foi possível publicar o comentário agora." },
        { status: 500 }
      );
    }

    const { error: insertErr } = await supabase.from("feed_comments").insert({
      id: commentId,
      post_id: itemId,
      author_name: authorName,
      author_location: authorLocation,
      text: cleanText,
      parent_comment_id: parentCommentId,
      is_seed_reply: false,
      created_at: now,
    });

    if (insertErr) {
      return NextResponse.json(
        { ok: false, error: "Não foi possível publicar o comentário agora." },
        { status: 500 }
      );
    }

    const { count } = await supabase
      .from("feed_comments")
      .select("id", { count: "exact", head: true })
      .eq("post_id", itemId);

    return NextResponse.json({
      ok: true,
      comment: {
        id: commentId,
        author_name: authorName,
        author_location: authorLocation,
        text: cleanText,
        parent_comment_id: parentCommentId,
        is_reply: false,
        created_at: now,
      },
      comments_count: typeof count === "number" ? count : 0,
    });
  } catch {
    return NextResponse.json(
      { ok: false, error: "Erro ao comunicar com o servidor." },
      { status: 500 }
    );
  }
}
