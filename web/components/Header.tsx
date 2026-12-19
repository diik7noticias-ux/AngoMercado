"use client";

import Link from "next/link";
import { useAuth } from "@/contexts/AuthContext";
import { isCommercialAccount } from "@/lib/format";
import PWAInstallButton from "./PWAInstallButton";
import { useUIModals } from "./UIModalsContext";

export default function Header() {
  const { user, isLoading, logout } = useAuth();
  const { openLoginModal } = useUIModals();

  const profileIdentifier = user
    ? isCommercialAccount(user.accountType)
      ? user.contact || user.sellerId
      : user.sellerId
    : "";

  const profileHref = profileIdentifier
    ? `/perfil/${encodeURIComponent(profileIdentifier)}`
    : "/perfil/editar";

  const firstName = user?.name?.trim().split(/\s+/)[0] || "Utilizador";

  return (
    <header className="sticky top-0 z-40 border-b border-white/10 bg-konexao-surface/95 backdrop-blur">
      <div className="mx-auto flex max-w-7xl items-center justify-between gap-3 px-4 py-3 sm:px-6">
        <Link
          href="/"
          className="flex shrink-0 items-center gap-2.5 text-lg font-extrabold tracking-tight text-white transition hover:opacity-90 sm:text-xl"
        >
          <span className="inline-flex h-9 w-9 items-center justify-center rounded-xl bg-konexao-primary text-base font-black text-white shadow-md shadow-konexao-primary/30">
            K
          </span>
          <span>Konexão</span>
        </Link>

        <div className="flex items-center gap-2 sm:gap-3">
          {!isLoading && user ? (
            <>
              <Link
                href={profileHref}
                className="inline-flex min-h-[40px] max-w-[160px] items-center justify-center truncate rounded-xl border border-white/15 bg-white/5 px-3 py-2 text-xs font-semibold text-white transition hover:border-konexao-primary sm:max-w-none sm:px-3.5 sm:text-sm"
                title={`Olá, ${user.name}`}
              >
                <span className="truncate">Olá, {firstName}</span>
              </Link>
              <button
                type="button"
                onClick={() => void logout()}
                className="inline-flex min-h-[40px] items-center justify-center rounded-xl border border-white/20 px-3 py-2 text-xs font-semibold text-slate-200 transition hover:border-red-400/60 hover:text-red-200 sm:px-3.5 sm:text-sm"
              >
                Sair
              </button>
            </>
          ) : (
            <button
              type="button"
              onClick={openLoginModal}
              className="inline-flex min-h-[40px] items-center justify-center rounded-xl border border-white/20 px-3.5 py-2 text-xs font-semibold text-slate-100 transition hover:border-konexao-primary hover:bg-konexao-primary/15 sm:px-4 sm:text-sm"
            >
              Entrar
            </button>
          )}

          <PWAInstallButton />
        </div>
      </div>
    </header>
  );
}
