import { NextRequest, NextResponse } from "next/server";
import { fetchCommentsForItem } from "@/lib/supabase";

export const dynamic = "force-dynamic";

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
