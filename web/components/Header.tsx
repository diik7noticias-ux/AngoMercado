"use client";

import Link from "next/link";
import { useRouter } from "next/navigation";
import { useEffect, useRef, useState } from "react";
import { LogOut, Search, User, X } from "lucide-react";
import { useAuth } from "@/contexts/AuthContext";
import { isCommercialAccount } from "@/lib/format";
import PWAInstallButton from "./PWAInstallButton";
import { useUIModals } from "./UIModalsContext";

export default function Header() {
  const router = useRouter();
  const { user, isLoading, logout } = useAuth();
  const { openLoginModal } = useUIModals();

  const [searchOpen, setSearchOpen] = useState(false);
  const [searchQuery, setSearchQuery] = useState("");
  const searchInputRef = useRef<HTMLInputElement>(null);

  useEffect(() => {
    if (searchOpen) {
      searchInputRef.current?.focus();
    }
  }, [searchOpen]);

  const handleSearchSubmit = (e: React.FormEvent) => {
    e.preventDefault();
    const term = searchQuery.trim();
    if (!term) {
      router.push("/");
      return;
    }
    setSearchOpen(false);
    router.push(`/?q=${encodeURIComponent(term)}`);
  };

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
    <header className="sticky top-0 z-40 border-b border-white/10 bg-konexao-surface/95 backdrop-blur-md">
      <div className="mx-auto flex h-16 max-w-6xl items-center justify-between gap-2 px-3 sm:gap-4 sm:px-6">
        {/* Esquerda: Logo + Nome */}
        <Link
          href="/"
          className="flex shrink-0 items-center gap-2 text-base font-extrabold tracking-tight text-white transition hover:opacity-90 sm:text-lg"
        >
          {/* eslint-disable-next-line @next/next/no-img-element */}
          <img
            src="/icons/icon-192.png"
            alt="Konexão"
            className="h-8 w-8 rounded-xl border border-white/15 object-cover shadow-sm"
          />
          <span className={searchOpen ? "hidden sm:inline" : "inline"}>
            Konexão
          </span>
        </Link>

        {/* Centro: Pesquisa desktop sempre visível / mobile expansível */}
        <form
          onSubmit={handleSearchSubmit}
          role="search"
          className={`${
            searchOpen ? "flex flex-1" : "hidden md:flex md:max-w-md md:flex-1"
          } items-center gap-2 rounded-xl border border-white/10 bg-black/35 px-3 py-1.5 transition focus-within:border-konexao-primary`}
        >
          <Search className="h-4 w-4 shrink-0 text-slate-400" aria-hidden="true" />
          <input
            ref={searchInputRef}
            type="search"
            value={searchQuery}
            onChange={(e) => setSearchQuery(e.target.value)}
            placeholder="Pesquisar produtos, negócios ou temas..."
            aria-label="Pesquisar no feed Konexão"
            className="w-full bg-transparent text-sm text-white placeholder-slate-400 outline-none"
          />
          {searchOpen && (
            <button
              type="button"
              onClick={() => setSearchOpen(false)}
              aria-label="Fechar pesquisa"
              className="inline-flex h-7 w-7 shrink-0 items-center justify-center rounded-lg text-slate-400 hover:bg-white/10 hover:text-white md:hidden"
            >
              <X className="h-4 w-4" />
            </button>
          )}
        </form>

        {/* Direita: Lupa mobile + Entrar/Avatar + Online + Instalar App */}
        <div className="flex shrink-0 items-center gap-1.5 sm:gap-2.5">
          {!searchOpen && (
            <button
              type="button"
              onClick={() => setSearchOpen(true)}
              aria-label="Abrir pesquisa"
              className="inline-flex h-10 w-10 items-center justify-center rounded-xl text-slate-300 transition hover:bg-white/10 hover:text-white md:hidden"
            >
              <Search className="h-5 w-5" />
            </button>
          )}

          {!isLoading && user ? (
            <>
              <div className="flex items-center gap-1.5">
                <Link
                  href={profileHref}
                  className="inline-flex min-h-[40px] max-w-[120px] items-center justify-center gap-1.5 truncate rounded-xl border border-white/15 bg-white/5 px-3 py-2 text-xs font-semibold text-white transition hover:border-konexao-primary sm:max-w-[170px] sm:text-sm"
                  title={`Olá, ${user.name}`}
                >
                  <User className="h-4 w-4 shrink-0 text-konexao-primary" />
                  <span className="truncate">{firstName}</span>
                </Link>
                <span
                  className="hidden items-center gap-1.5 rounded-full border border-emerald-500/35 bg-emerald-500/15 px-2.5 py-1 text-[11px] font-bold text-emerald-400 sm:inline-flex"
                  title="Sessão ativa"
                >
                  <span
                    className="h-1.5 w-1.5 rounded-full bg-emerald-400"
                    aria-hidden="true"
                  />
                  Online
                </span>
              </div>
              <button
                type="button"
                onClick={() => void logout()}
                aria-label="Sair da conta"
                title="Sair"
                className="hidden min-h-[40px] items-center justify-center gap-1.5 rounded-xl border border-white/15 px-3 py-2 text-xs font-semibold text-slate-200 transition hover:border-red-400/60 hover:text-red-200 sm:inline-flex sm:text-sm"
              >
                <LogOut className="h-4 w-4" />
                <span>Sair</span>
              </button>
            </>
          ) : (
            <button
              type="button"
              onClick={openLoginModal}
              className="inline-flex min-h-[40px] items-center justify-center rounded-xl border border-white/15 bg-white/5 px-3.5 py-2 text-xs font-semibold text-slate-100 transition hover:border-konexao-primary hover:bg-konexao-primary/15 sm:px-4 sm:text-sm"
            >
              Entrar
            </button>
          )}

          <PWAInstallButton
            label="Instalar App"
            className="hidden min-h-[40px] items-center justify-center gap-1.5 rounded-xl bg-konexao-accent px-3.5 py-2 text-xs font-bold text-slate-950 shadow-sm shadow-konexao-accent/20 transition hover:brightness-110 sm:inline-flex sm:px-4 sm:text-sm"
          />
        </div>
      </div>
    </header>
  );
}
