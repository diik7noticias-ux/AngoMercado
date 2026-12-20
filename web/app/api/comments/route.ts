import crypto from "crypto";
import { NextRequest, NextResponse } from "next/server";
import { getSessionUser, isSameOriginRequest } from "@/lib/session";
import { fetchCommentsForItem, supabase } from "@/lib/supabase";

export const dynamic = "force-dynamic";

const GUEST_ID_REGEX = /^web_[a-zA-Z0-9_-]{8,64}$/;

export async function GET(req: NextRequest) {
  const itemId = req.nextUrl.searchParams.get("itemId")?.trim() || "";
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

  const itemId = typeof body.itemId === "string" ? body.itemId.trim().slice(0, 120) : "";
  const rawKind = typeof body.kind === "string" ? body.kind.trim().toLowerCase() : "post";
  const kind = rawKind === "product" ? "product" : "post";
  const cleanText = typeof body.text === "string" ? body.text.trim() : "";
  const rawGuestId = typeof body.guestId === "string" ? body.guestId.trim() : "";

  if (!itemId) {
    return NextResponse.json(
      { ok: false, error: "Publicação inválida." },
      { status: 400 }
    );
  }
  if (cleanText.length < 1 || cleanText.length > 400) {
    return NextResponse.json(
      { ok: false, error: "O comentário deve ter entre 1 e 400 caracteres." },
      { status: 400 }
    );
  }

  const user = await getSessionUser();
  let actorId = "";
  let authorName = "Visitante";
  let authorLocation = "Web";

  if (user?.sellerId) {
    actorId = user.sellerId;
    authorName = user.name?.trim() || "Utilizador Konexão";
    authorLocation =
      [user.originMunicipality, user.originProvince].filter(Boolean).join(", ") || "Angola";
  } else {
    if (!GUEST_ID_REGEX.test(rawGuestId)) {
      return NextResponse.json(
        { ok: false, error: "Identificação de visitante inválida. Recarregue a página." },
        { status: 400 }
      );
    }
    actorId = rawGuestId;
  }

  try {
    const { data: rlData } = await supabase.rpc("check_rate_limit", {
      p_key: `web_guest:${actorId}`,
      p_max: 5,
      p_window_seconds: 900,
    });
    if (
      rlData &&
      typeof rlData === "object" &&
      (rlData as Record<string, unknown>).ok === false
    ) {
      return NextResponse.json(
        { ok: false, error: "Muitos comentários. Tente novamente em alguns minutos." },
        { status: 429 }
      );
    }

    const commentId = `cmt_${crypto.randomUUID().replace(/-/g, "").slice(0, 16)}`;
    const now = Date.now();

    if (kind === "product") {
      const { data, error } = await supabase.rpc("add_product_comment", {
        p_id: commentId,
        p_product_id: itemId,
        p_author_name: authorName,
        p_author_location: authorLocation,
        p_text: cleanText,
        p_parent_comment_id: null,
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
          parent_comment_id: null,
          is_reply: false,
          created_at: now,
        },
        comments_count: Number(result.comments_count ?? 0),
      });
    }

    // kind === "post" (sem RPC dedicada no setup.sql: insere em feed_comments e atualiza contador)
    const { error: insertErr } = await supabase.from("feed_comments").insert({
      id: commentId,
      post_id: itemId,
      author_name: authorName,
      author_location: authorLocation,
      text: cleanText,
      parent_comment_id: null,
      is_seed_reply: false,
      created_at: now,
    });

    if (insertErr) {
      return NextResponse.json(
        { ok: false, error: "Não foi possível publicar o comentário agora." },
        { status: 500 }
      );
    }

    let totalCount = 0;
    const { count } = await supabase
      .from("feed_comments")
      .select("id", { count: "exact", head: true })
      .eq("post_id", itemId);
    if (typeof count === "number" && count >= 0) {
      totalCount = count;
      await supabase
        .from("feed_posts")
        .update({ comments_count: totalCount })
        .eq("id", itemId);
    }

    return NextResponse.json({
      ok: true,
      comment: {
        id: commentId,
        author_name: authorName,
        author_location: authorLocation,
        text: cleanText,
        parent_comment_id: null,
        is_reply: false,
        created_at: now,
      },
      comments_count: totalCount,
    });
  } catch {
    return NextResponse.json(
      { ok: false, error: "Erro ao comunicar com o servidor." },
      { status: 500 }
    );
  }
}
