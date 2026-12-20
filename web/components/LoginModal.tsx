"use client";

import React, { useEffect, useState } from "react";
import { Lock, X } from "lucide-react";
import type { AuthUser } from "@/contexts/AuthContext";

interface LoginModalProps {
  open: boolean;
  onClose: () => void;
  onLoginSuccess: (user: AuthUser) => void;
  onOpenSignup?: () => void;
}

export default function LoginModal({
  open,
  onClose,
  onLoginSuccess,
  onOpenSignup,
}: LoginModalProps) {
  const [phone, setPhone] = useState("");
  const [pin, setPin] = useState("");
  const [error, setError] = useState<string | null>(null);
  const [isSubmitting, setIsSubmitting] = useState(false);

  useEffect(() => {
    if (!open) return;
    setError(null);
    const onKeyDown = (e: KeyboardEvent) => {
      if (e.key === "Escape") onClose();
    };
    window.addEventListener("keydown", onKeyDown);
    return () => window.removeEventListener("keydown", onKeyDown);
  }, [open, onClose]);

  if (!open) return null;

  const handleSubmit = async (e: React.FormEvent) => {
    e.preventDefault();
    setError(null);

    const cleanPhone = phone.replace(/\D/g, "");
    const cleanPin = pin.trim();

    if (!/^\d{9}$/.test(cleanPhone)) {
      setError("Informe um número de telefone válido com 9 dígitos.");
      return;
    }
    if (!/^\d{6}$/.test(cleanPin)) {
      setError("O PIN deve ter exatamente 6 dígitos.");
      return;
    }

    setIsSubmitting(true);
    try {
      const res = await fetch("/api/auth/login", {
        method: "POST",
        headers: { "Content-Type": "application/json" },
        credentials: "same-origin",
        body: JSON.stringify({ phone: cleanPhone, pin: cleanPin }),
      });

      const data = (await res.json()) as Record<string, unknown>;

      if (!res.ok || data.ok !== true) {
        setError(
          typeof data.error === "string" && data.error.trim().length > 0
            ? data.error.trim()
            : "PIN incorreto"
        );
        return;
      }

      const loggedUser: AuthUser = {
        sellerId: String(data.seller_device_id ?? ""),
        name: String(data.name ?? ""),
        contact: cleanPhone,
        accountType: String(data.account_type ?? "PERSON"),
        biStatus: "",
        sellerTier: "",
        bio: "",
        originProvince: "",
        originMunicipality: "",
        avatarPath: "",
      };

      setPhone("");
      setPin("");
      onLoginSuccess(loggedUser);
      onClose();
    } catch {
      setError("Erro ao comunicar com o servidor. Tente novamente.");
    } finally {
      setIsSubmitting(false);
    }
  };

  return (
    <div
      className="fixed inset-0 z-50 flex items-center justify-center bg-black/75 p-4 backdrop-blur-sm"
      role="dialog"
      aria-modal="true"
      aria-labelledby="login-modal-title"
      onClick={onClose}
    >
      <div
        className="w-full max-w-md rounded-3xl border border-white/15 bg-konexao-surface p-6 shadow-2xl"
        onClick={(e) => e.stopPropagation()}
      >
        <div className="mb-5 flex items-center justify-between gap-3">
          <div className="flex items-center gap-2.5">
            <span className="inline-flex h-9 w-9 items-center justify-center rounded-xl bg-konexao-primary/20 text-konexao-primary">
              <Lock className="h-4 w-4" aria-hidden="true" />
            </span>
            <h2 id="login-modal-title" className="text-xl font-extrabold text-white">
              Entrar na Konexão
            </h2>
          </div>
          <button
            type="button"
            onClick={onClose}
            aria-label="Fechar"
            className="inline-flex h-10 w-10 items-center justify-center rounded-xl text-slate-400 transition hover:bg-white/10 hover:text-white"
          >
            <X className="h-5 w-5" aria-hidden="true" />
          </button>
        </div>

        <form onSubmit={handleSubmit} className="space-y-4">
          <div>
            <label
              htmlFor="login-phone"
              className="mb-1.5 block text-xs font-semibold uppercase tracking-wide text-slate-300"
            >
              Número de telefone
            </label>
            <input
              id="login-phone"
              type="tel"
              inputMode="numeric"
              autoComplete="tel-national"
              maxLength={9}
              placeholder="9XXXXXXXX"
              value={phone}
              onChange={(e) => setPhone(e.target.value.replace(/\D/g, "").slice(0, 9))}
              disabled={isSubmitting}
              required
              className="w-full rounded-xl border border-white/15 bg-black/35 px-4 py-3 text-sm text-white placeholder-slate-500 outline-none transition focus:border-konexao-primary"
            />
          </div>

          <div>
            <label
              htmlFor="login-pin"
              className="mb-1.5 block text-xs font-semibold uppercase tracking-wide text-slate-300"
            >
              PIN (6 dígitos)
            </label>
            <input
              id="login-pin"
              type="password"
              inputMode="numeric"
              autoComplete="current-password"
              maxLength={6}
              placeholder="••••••"
              value={pin}
              onChange={(e) => setPin(e.target.value.replace(/\D/g, "").slice(0, 6))}
              disabled={isSubmitting}
              required
              className="w-full rounded-xl border border-white/15 bg-black/35 px-4 py-3 text-sm tracking-[0.35em] text-white placeholder-slate-500 outline-none transition focus:border-konexao-primary"
            />
          </div>

          {error && (
            <p
              role="alert"
              className="rounded-xl border border-red-500/35 bg-red-500/10 px-3.5 py-2.5 text-xs font-semibold text-red-300"
            >
              {error}
            </p>
          )}

          <button
            type="submit"
            disabled={isSubmitting}
            className="inline-flex min-h-[46px] w-full items-center justify-center rounded-xl bg-konexao-accent px-5 py-3 text-sm font-extrabold text-slate-950 shadow-lg shadow-konexao-accent/20 transition hover:brightness-110 disabled:cursor-not-allowed disabled:opacity-60"
          >
            {isSubmitting ? "A entrar..." : "Entrar"}
          </button>

          <div className="flex items-center justify-between pt-1 text-xs">
            <button
              type="button"
              onClick={() => {
                onClose();
                onOpenSignup?.();
              }}
              className="font-semibold text-konexao-primary transition hover:underline"
            >
              Criar Conta
            </button>

            <button
              type="button"
              onClick={onClose}
              className="font-semibold text-slate-400 transition hover:text-white"
            >
              Cancelar
            </button>
          </div>
        </form>
      </div>
    </div>
  );
}
