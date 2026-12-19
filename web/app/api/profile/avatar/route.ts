import { cookies } from "next/headers";
import { NextRequest, NextResponse } from "next/server";
import {
  SESSION_COOKIE_NAME,
  isSameOriginRequest,
  validateSessionToken,
} from "@/lib/session";
import { supabase } from "@/lib/supabase";

export const dynamic = "force-dynamic";

const MAX_AVATAR_BYTES = 5 * 1024 * 1024; // 5MB
const ALLOWED_MIME_TYPES = new Map<string, string>([
  ["image/jpeg", "jpg"],
  ["image/png", "png"],
  ["image/webp", "webp"],
]);

function detectImageExtensionFromBytes(bytes: Uint8Array): "jpg" | "png" | "webp" | null {
  if (bytes.length < 12) return null;

  // JPEG: FF D8 FF
  if (bytes[0] === 0xff && bytes[1] === 0xd8 && bytes[2] === 0xff) {
    return "jpg";
  }

  // PNG: 89 50 4E 47 0D 0A 1A 0A
  if (
    bytes[0] === 0x89 &&
    bytes[1] === 0x50 &&
    bytes[2] === 0x4e &&
    bytes[3] === 0x47 &&
    bytes[4] === 0x0d &&
    bytes[5] === 0x0a &&
    bytes[6] === 0x1a &&
    bytes[7] === 0x0a
  ) {
    return "png";
  }

  // WebP: RIFF....WEBP
  if (
    bytes[0] === 0x52 &&
    bytes[1] === 0x49 &&
    bytes[2] === 0x46 &&
    bytes[3] === 0x46 &&
    bytes[8] === 0x57 &&
    bytes[9] === 0x45 &&
    bytes[10] === 0x42 &&
    bytes[11] === 0x50
  ) {
    return "webp";
  }

  return null;
}

function sanitizeSegment(raw: string): string {
  return raw.replace(/[^a-zA-Z0-9_-]/g, "").slice(0, 64) || "user";
}

export async function POST(req: NextRequest) {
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
      {
        ok: false,
        error: "Serviço de armazenamento indisponível. Para alterar foto, use o app Konexão.",
        fallbackToApp: true,
      },
      { status: 503 }
    );
  }

  let formData: FormData;
  try {
    formData = await req.formData();
  } catch {
    return NextResponse.json(
      { ok: false, error: "Ficheiro inválido." },
      { status: 400 }
    );
  }

  const entry = formData.get("file") ?? formData.get("avatar");
  if (!(entry instanceof File)) {
    return NextResponse.json(
      { ok: false, error: "Selecione uma imagem válida." },
      { status: 400 }
    );
  }

  if (entry.size <= 0 || entry.size > MAX_AVATAR_BYTES) {
    return NextResponse.json(
      { ok: false, error: "A imagem deve ter no máximo 5 MB." },
      { status: 400 }
    );
  }

  const declaredExt = ALLOWED_MIME_TYPES.get(entry.type);
  if (!declaredExt) {
    return NextResponse.json(
      { ok: false, error: "Formato não suportado. Use JPG, PNG ou WebP." },
      { status: 400 }
    );
  }

  const arrayBuffer = await entry.arrayBuffer();
  const bytes = new Uint8Array(arrayBuffer);
  const detectedExt = detectImageExtensionFromBytes(bytes);

  if (!detectedExt || detectedExt !== declaredExt) {
    return NextResponse.json(
      { ok: false, error: "O conteúdo do ficheiro não corresponde a uma imagem válida." },
      { status: 400 }
    );
  }

  const safeDeviceId = sanitizeSegment(user.sellerId);
  const fileName = `${safeDeviceId}_${Date.now()}.${detectedExt}`;
  const storagePath = `avatars/${fileName}`;

  try {
    const { error: uploadError } = await supabase.storage
      .from("product-media")
      .upload(storagePath, bytes, {
        contentType: entry.type,
        upsert: false,
      });

    if (uploadError) {
      return NextResponse.json(
        {
          ok: false,
          error: "Para alterar foto, use o app Konexão.",
          fallbackToApp: true,
        },
        { status: 403 }
      );
    }

    const { data: publicUrlData } = supabase.storage
      .from("product-media")
      .getPublicUrl(storagePath);

    const avatarPath = publicUrlData?.publicUrl || fileName;

    // Tenta atualizar sellers.avatar_path via RPC dedicada ou UPDATE direto.
    // Se as políticas RLS bloquearem escrita direta com anon_key, devolve fallback amigável para o app.
    let updated = false;
    try {
      const { data: rpcData, error: rpcError } = await supabase.rpc(
        "web_update_avatar",
        {
          p_token: token,
          p_avatar_path: avatarPath,
        }
      );
      if (!rpcError && rpcData && typeof rpcData === "object") {
        updated = (rpcData as Record<string, unknown>).ok === true;
      }
    } catch {
      updated = false;
    }

    if (!updated) {
      const { error: updateErr } = await supabase
        .from("sellers")
        .update({ avatar_path: avatarPath })
        .eq("device_id", user.sellerId);

      if (!updateErr) {
        updated = true;
      }
    }

    if (!updated) {
      // Remove ficheiro órfão caso a base de dados não permita atualização via anon_key
      await supabase.storage.from("product-media").remove([storagePath]).catch(() => undefined);
      return NextResponse.json(
        {
          ok: false,
          error: "Para alterar foto, use o app Konexão.",
          fallbackToApp: true,
        },
        { status: 403 }
      );
    }

    return NextResponse.json({
      ok: true,
      avatar_path: avatarPath,
    });
  } catch {
    return NextResponse.json(
      {
        ok: false,
        error: "Para alterar foto, use o app Konexão.",
        fallbackToApp: true,
      },
      { status: 500 }
    );
  }
}
