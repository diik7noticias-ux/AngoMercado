import type { Metadata } from "next";
import { redirect } from "next/navigation";
import EditProfileForm from "@/components/EditProfileForm";
import { resolveMediaUrl } from "@/lib/format";
import { requireSessionUser } from "@/lib/session";

export const dynamic = "force-dynamic";
export const revalidate = 0;

export const metadata: Metadata = {
  title: "Editar Perfil — Konexão",
  description: "Atualize os dados públicos do seu perfil na Konexão.",
};

export default async function EditProfilePage() {
  let user;
  try {
    user = await requireSessionUser();
  } catch {
    redirect("/?login=1");
  }

  const initialAvatarUrl = resolveMediaUrl(user.avatarPath, "avatars");

  return <EditProfileForm user={user} initialAvatarUrl={initialAvatarUrl} />;
}
