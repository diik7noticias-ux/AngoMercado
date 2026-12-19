"use client";

import React, { useState } from "react";
import { useRouter } from "next/navigation";
import { PROVINCE_OPTIONS, isCommercialAccount, resolveMediaUrl } from "@/lib/format";
import type { SessionUser } from "@/lib/session";
import { useAuth } from "@/contexts/AuthContext";
import { SmartAvatar } from "./SmartImage";
import { useUIModals } from "./UIModalsContext";

const EDITABLE_PROVINCES = PROVINCE_OPTIONS.filter((p) => p !== "Todas");

interface EditProfileFormProps {
  user: SessionUser;
  initialAvatarUrl?: string | null;
}

export default function EditProfileForm({
  user,
  initialAvatarUrl = null,
}: EditProfileFormProps) {
  const router = useRouter();
  const { refreshSession } = useAuth();
  const { openApkModal } = useUIModals();

  const [name, setName] = useState(user.name);
  const [bio, setBio] = useState(user.bio);
  const [originProvince, setOriginProvince] = useState(
    EDITABLE_PROVINCES.includes(user.originProvince) ? user.originProvince : "Luanda"
  );
  const [originMunicipality, setOriginMunicipality] = useState(user.originMunicipality);

  const [avatarUrl, setAvatarUrl] = useState<string | null>(
    initialAvatarUrl ?? resolveMediaUrl(user.avatarPath, "avatars")
  );
  const [isUploadingAvatar, setIsUploadingAvatar] = useState(false);
  const [avatarMessage, setAvatarMessage] = useState<{
    type: "success" | "error";
    text: string;
    showAppButton?: boolean;
  } | null>(null);

  const [isSaving, setIsSaving] = useState(false);
  const [error, setError] = useState<string | null>(null);
  const [toast, setToast] = useState<string | null>(null);

  const resolvedAvatar = avatarUrl;
  const isCommercial = isCommercialAccount(user.accountType);
  const profileIdentifier = isCommercial
    ? user.contact || user.sellerId
    : user.sellerId;
  const backHref = profileIdentifier
    ? `/perfil/${encodeURIComponent(profileIdentifier)}`
    : "/";

  const handleAvatarChange = async (e: React.ChangeEvent<HTMLInputElement>) => {
    const file = e.target.files?.[0];
    e.target.value = "";
    if (!file) return;

    setAvatarMessage(null);

    if (file.size > 5 * 1024 * 1024) {
      setAvatarMessage({
        type: "error",
        text: "A imagem deve ter no máximo 5 MB.",
      });
      return;
    }

    if (!["image/jpeg", "image/png", "image/webp"].includes(file.type)) {
      setAvatarMessage({
        type: "error",
        text: "Formato não suportado. Use JPG, PNG ou WebP.",
      });
      return;
    }

    setIsUploadingAvatar(true);
    try {
      const formData = new FormData();
      formData.append("file", file);

      const res = await fetch("/api/profile/avatar", {
        method: "POST",
        credentials: "same-origin",
        body: formData,
      });

      const data = (await res.json()) as Record<string, unknown>;
      if (!res.ok || data.ok !== true) {
        setAvatarMessage({
          type: "error",
          text:
            typeof data.error === "string" && data.error.trim().length > 0
              ? data.error.trim()
              : "Para alterar foto, use o app Konexão.",
          showAppButton: true,
        });
        return;
      }

      if (typeof data.avatar_path === "string") {
        setAvatarUrl(resolveMediaUrl(data.avatar_path, "avatars") ?? data.avatar_path);
      }
      setAvatarMessage({
        type: "success",
        text: "Foto de perfil atualizada!",
      });
      await refreshSession();
      router.refresh();
    } catch {
      setAvatarMessage({
        type: "error",
        text: "Para alterar foto, use o app Konexão.",
        showAppButton: true,
      });
    } finally {
      setIsUploadingAvatar(false);
    }
  };

  const handleSubmit = async (e: React.FormEvent) => {
    e.preventDefault();
    setError(null);
    setToast(null);

    const trimmedName = name.trim();
    if (trimmedName.length < 2) {
      setError("O nome deve ter pelo menos 2 caracteres.");
      return;
    }

    setIsSaving(true);
    try {
      const res = await fetch("/api/profile", {
        method: "PATCH",
        headers: { "Content-Type": "application/json" },
        credentials: "same-origin",
        body: JSON.stringify({
          name: trimmedName,
          bio: bio.trim(),
          origin_province: originProvince,
          origin_municipality: originMunicipality.trim(),
        }),
      });

      const data = (await res.json()) as Record<string, unknown>;
      if (res.status === 401) {
        router.push("/?login=1");
        return;
      }
      if (!res.ok || data.ok !== true) {
        setError(
          typeof data.error === "string" && data.error.trim().length > 0
            ? data.error.trim()
            : "Não foi possível guardar as alterações."
        );
        return;
      }

      setToast("Perfil atualizado com sucesso!");
      await refreshSession();
      router.refresh();
      window.setTimeout(() => setToast(null), 3500);
    } catch {
      setError("Erro de ligação. Tente novamente.");
    } finally {
      setIsSaving(false);
    }
  };

  return (
    <div className="mx-auto max-w-2xl px-4 py-8 sm:px-6 sm:py-10">
      {toast && (
        <div
          role="status"
          className="mb-4 rounded-2xl border border-emerald-500/40 bg-emerald-500/15 px-4 py-3 text-sm font-semibold text-emerald-200"
        >
          ✓ {toast}
        </div>
      )}

      <div className="rounded-3xl border border-white/10 bg-konexao-surface/80 p-6 shadow-2xl sm:p-8">
        <h1 className="text-2xl font-extrabold text-white sm:text-3xl">
          Editar perfil
        </h1>
        <p className="mt-1 text-sm text-slate-400">
          Atualize as suas informações públicas na Konexão.
        </p>

        {/* Avatar */}
        <div className="mt-6 flex flex-col items-start gap-4 rounded-2xl border border-white/10 bg-black/25 p-4 sm:flex-row sm:items-center">
          <div className="relative flex h-20 w-20 shrink-0 items-center justify-center overflow-hidden rounded-full border-2 border-konexao-primary bg-konexao-primary/20 text-2xl font-black text-white">
            <SmartAvatar src={resolvedAvatar} name={name || user.name} />
          </div>

          <div className="min-w-0 flex-1 space-y-2">
            <p className="text-sm font-bold text-white">Foto de perfil</p>
            <div className="flex flex-wrap items-center gap-2.5">
              <label className="inline-flex min-h-[40px] cursor-pointer items-center justify-center rounded-xl border border-white/20 bg-white/5 px-4 py-2 text-xs font-semibold text-white transition hover:border-konexao-primary hover:bg-konexao-primary/15">
                <input
                  type="file"
                  accept="image/jpeg,image/png,image/webp"
                  onChange={handleAvatarChange}
                  disabled={isUploadingAvatar}
                  className="sr-only"
                />
                {isUploadingAvatar ? "A carregar..." : "Carregar nova foto"}
              </label>

              <button
                type="button"
                onClick={() => openApkModal("publish")}
                className="inline-flex min-h-[40px] items-center justify-center rounded-xl px-3 py-2 text-xs font-semibold text-konexao-primary transition hover:underline"
              >
                Usar app Konexão
              </button>
            </div>
            <p className="text-[11px] text-slate-400">
              JPG, PNG ou WebP até 5 MB. Em caso de falha, pode alterar diretamente no app Konexão.
            </p>

            {avatarMessage && (
              <div className="flex flex-wrap items-center gap-2 pt-1">
                <p
                  className={`text-xs font-semibold ${
                    avatarMessage.type === "success" ? "text-emerald-300" : "text-amber-300"
                  }`}
                >
                  {avatarMessage.text}
                </p>
                {avatarMessage.showAppButton && (
                  <button
                    type="button"
                    onClick={() => openApkModal("publish")}
                    className="rounded-lg border border-konexao-accent/40 bg-konexao-accent/15 px-2.5 py-1 text-[11px] font-bold text-konexao-accent transition hover:bg-konexao-accent/25"
                  >
                    Abrir app
                  </button>
                )}
              </div>
            )}
          </div>
        </div>

        <form onSubmit={handleSubmit} className="mt-6 space-y-5">
          <div>
            <label
              htmlFor="edit-name"
              className="mb-1.5 block text-xs font-semibold uppercase tracking-wide text-slate-300"
            >
              Nome *
            </label>
            <input
              id="edit-name"
              type="text"
              required
              minLength={2}
              maxLength={80}
              value={name}
              onChange={(e) => setName(e.target.value)}
              disabled={isSaving}
              className="w-full rounded-xl border border-white/15 bg-black/35 px-4 py-3 text-sm text-white placeholder-slate-500 outline-none transition focus:border-konexao-primary"
            />
          </div>

          <div>
            <label
              htmlFor="edit-bio"
              className="mb-1.5 block text-xs font-semibold uppercase tracking-wide text-slate-300"
            >
              Bio (opcional)
            </label>
            <textarea
              id="edit-bio"
              rows={4}
              maxLength={500}
              value={bio}
              onChange={(e) => setBio(e.target.value)}
              disabled={isSaving}
              placeholder="Fale um pouco sobre si ou sobre o seu negócio..."
              className="w-full resize-y rounded-xl border border-white/15 bg-black/35 px-4 py-3 text-sm text-white placeholder-slate-500 outline-none transition focus:border-konexao-primary"
            />
            <p className="mt-1 text-right text-[11px] text-slate-400">
              {bio.length}/500
            </p>
          </div>

          <div className="grid gap-4 sm:grid-cols-2">
            <div>
              <label
                htmlFor="edit-province"
                className="mb-1.5 block text-xs font-semibold uppercase tracking-wide text-slate-300"
              >
                Província
              </label>
              <select
                id="edit-province"
                value={originProvince}
                onChange={(e) => setOriginProvince(e.target.value)}
                disabled={isSaving}
                className="w-full rounded-xl border border-white/15 bg-[#121223] px-4 py-3 text-sm text-white outline-none transition focus:border-konexao-primary"
              >
                {EDITABLE_PROVINCES.map((prov) => (
                  <option key={prov} value={prov}>
                    {prov}
                  </option>
                ))}
              </select>
            </div>

            <div>
              <label
                htmlFor="edit-municipality"
                className="mb-1.5 block text-xs font-semibold uppercase tracking-wide text-slate-300"
              >
                Município (opcional)
              </label>
              <input
                id="edit-municipality"
                type="text"
                maxLength={80}
                value={originMunicipality}
                onChange={(e) => setOriginMunicipality(e.target.value)}
                disabled={isSaving}
                placeholder="Ex.: Talatona"
                className="w-full rounded-xl border border-white/15 bg-black/35 px-4 py-3 text-sm text-white placeholder-slate-500 outline-none transition focus:border-konexao-primary"
              />
            </div>
          </div>

          {error && (
            <p
              role="alert"
              className="rounded-xl border border-red-500/35 bg-red-500/10 px-3.5 py-2.5 text-xs font-semibold text-red-300"
            >
              {error}
            </p>
          )}

          <div className="flex flex-wrap items-center gap-3 pt-2">
            <button
              type="submit"
              disabled={isSaving}
              className="inline-flex min-h-[46px] flex-1 items-center justify-center rounded-xl bg-konexao-accent px-6 py-3 text-sm font-extrabold text-slate-950 shadow-lg shadow-konexao-accent/20 transition hover:brightness-110 disabled:cursor-not-allowed disabled:opacity-60 sm:flex-none"
            >
              {isSaving ? "A guardar..." : "Guardar"}
            </button>

            <button
              type="button"
              onClick={() => router.push(backHref)}
              disabled={isSaving}
              className="inline-flex min-h-[46px] items-center justify-center rounded-xl border border-white/20 bg-white/5 px-6 py-3 text-sm font-semibold text-slate-200 transition hover:border-white/35 hover:text-white"
            >
              Cancelar
            </button>
          </div>
        </form>
      </div>
    </div>
  );
}
