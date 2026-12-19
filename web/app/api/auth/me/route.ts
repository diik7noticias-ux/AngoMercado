import { cookies } from "next/headers";
import { NextResponse } from "next/server";
import { SESSION_COOKIE_NAME, validateSessionToken } from "@/lib/session";

export const dynamic = "force-dynamic";

export async function GET() {
  const token = cookies().get(SESSION_COOKIE_NAME)?.value;
  if (!token) {
    return NextResponse.json({ valid: false });
  }

  const user = await validateSessionToken(token);
  if (!user) {
    return NextResponse.json({ valid: false });
  }

  return NextResponse.json({
    valid: true,
    seller_device_id: user.sellerId,
    name: user.name,
    bio: user.bio,
    contact: user.contact,
    account_type: user.accountType,
    bi_status: user.biStatus,
    seller_tier: user.sellerTier,
    origin_province: user.originProvince,
    origin_municipality: user.originMunicipality,
    avatar_path: user.avatarPath,
  });
}
