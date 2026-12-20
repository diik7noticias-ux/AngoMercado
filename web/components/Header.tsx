"use client";

import Link from "next/link";
import { useRouter } from "next/navigation";
import { useEffect, useRef, useState } from "react";
import {
  ChevronRight,
  LogOut,
  MapPin,
  Menu,
  Search,
  User,
  X,
} from "lucide-react";
import { useAuth } from "@/contexts/AuthContext";
import {
  PROVINCE_OPTIONS,
  UNIFIED_CATEGORY_OPTIONS,
  isCommercialAccount,
} from "@/lib/format";
import PWAInstallButton from "./PWAInstallButton";
import { useUIModals } from "./UIModalsContext";

export default function Header() {
  const router = useRouter();
  const { user, isLoading, logout } = useAuth();
  const { openLoginModal } = useUIModals();

  const [searchOpen, setSearchOpen] = useState(false);
  const [searchQuery, setSearchQuery] = useState("");
  const [drawerOpen, setDrawerOpen] = useState(false);
  const searchInputRef = useRef<HTMLInputElement>(null);

  useEffect(() => {
    if (searchOpen) {
      searchInputRef.current?.focus();
    }
  }, [searchOpen]);

  useEffect(() => {
    if (!drawerOpen) return;
    const onKeyDown = (e: KeyboardEvent) => {
      if (e.key === "Escape") setDrawerOpen(false);
    };
    window.addEventListener("keydown", onKeyDown);
    return () => window.removeEventListener("keydown", onKeyDown);
  }, [drawerOpen]);

  const handleSearchSubmit = (e: React.FormEvent) => {
    e.preventDefault();
    const term = searchQuery.trim();
    if (!term) {
      router.push("/");
      return;
    }
    setSearchOpen(false);
    setDrawerOpen(false);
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
    <>
      <header className="sticky top-0 z-40 border-b border-white/10 bg-konexao-surface/95 backdrop-blur-md">
        <div className="mx-auto flex h-16 max-w-6xl items-center justify-between gap-2 px-3 sm:gap-4 sm:px-6">
          {/* Esquerda: Menu mobile + Logo */}
          <div className="flex min-w-0 shrink-0 items-center gap-1.5 sm:gap-2.5">
            <button
              type="button"
              onClick={() => setDrawerOpen(true)}
              aria-label="Abrir menu de navegação"
              className="inline-flex h-10 w-10 items-center justify-center rounded-xl text-slate-300 transition hover:bg-white/10 hover:text-white lg:hidden"
            >
              <Menu className="h-5 w-5" />
            </button>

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
          </div>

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

          {/* Direita: Botão lupa mobile + Auth + Instalar App (único CTA do header) */}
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
                    <span className="h-1.5 w-1.5 rounded-full bg-emerald-400" aria-hidden="true" />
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
              label="Instalar"
              className="hidden min-h-[40px] items-center justify-center gap-1.5 rounded-xl bg-konexao-accent px-3.5 py-2 text-xs font-bold text-slate-950 shadow-sm shadow-konexao-accent/20 transition hover:brightness-110 sm:inline-flex sm:px-4 sm:text-sm"
            />
          </div>
        </div>
      </header>

      {/* Drawer lateral mobile */}
      {drawerOpen && (
        <div
          className="fixed inset-0 z-50 flex lg:hidden"
          role="dialog"
          aria-modal="true"
          aria-label="Menu Konexão"
        >
          <div
            className="fixed inset-0 bg-black/70 backdrop-blur-sm"
            onClick={() => setDrawerOpen(false)}
          />
          <aside className="relative z-10 flex h-full w-80 max-w-[85vw] flex-col overflow-y-auto border-r border-white/10 bg-konexao-surface p-5 shadow-2xl">
            <div className="mb-5 flex items-center justify-between border-b border-white/10 pb-4">
              <div className="flex items-center gap-2.5">
                {/* eslint-disable-next-line @next/next/no-img-element */}
                <img
                  src="/icons/icon-192.png"
                  alt="Konexão"
                  className="h-8 w-8 rounded-xl border border-white/15 object-cover"
                />
                <span className="text-lg font-extrabold text-white">Konexão</span>
              </div>
              <button
                type="button"
                onClick={() => setDrawerOpen(false)}
                aria-label="Fechar menu"
                className="inline-flex h-9 w-9 items-center justify-center rounded-xl text-slate-400 hover:bg-white/10 hover:text-white"
              >
                <X className="h-5 w-5" />
              </button>
            </div>

            <div className="mb-5 space-y-2">
              <PWAInstallButton
                label="Instalar App"
                className="inline-flex min-h-[44px] w-full items-center justify-center gap-2 rounded-xl bg-konexao-accent px-4 py-2.5 text-sm font-extrabold text-slate-950 transition hover:brightness-110"
              />
              {user && (
                <button
                  type="button"
                  onClick={() => {
                    setDrawerOpen(false);
                    void logout();
                  }}
                  className="inline-flex min-h-[42px] w-full items-center justify-center gap-2 rounded-xl border border-white/15 bg-white/5 px-4 py-2 text-sm font-semibold text-red-300 transition hover:bg-red-500/10"
                >
                  <LogOut className="h-4 w-4" />
                  <span>Sair da conta</span>
                </button>
              )}
            </div>

            <div className="mb-5">
              <h3 className="mb-2 text-[11px] font-bold uppercase tracking-wider text-slate-400">
                Categorias
              </h3>
              <ul className="space-y-1">
                {UNIFIED_CATEGORY_OPTIONS.map((cat) => (
                  <li key={cat.slug}>
                    <Link
                      href={cat.slug === "tudo" ? "/" : `/categoria/${cat.slug}`}
                      onClick={() => setDrawerOpen(false)}
                      className="flex items-center justify-between rounded-xl px-3 py-2 text-sm font-medium text-slate-200 transition hover:bg-white/10 hover:text-white"
                    >
                      <span>{cat.label}</span>
                      <ChevronRight className="h-4 w-4 text-slate-500" />
                    </Link>
                  </li>
                ))}
              </ul>
            </div>

            <div className="mb-5">
              <h3 className="mb-2 flex items-center gap-1.5 text-[11px] font-bold uppercase tracking-wider text-slate-400">
                <MapPin className="h-3.5 w-3.5" />
                Províncias
              </h3>
              <div className="flex flex-wrap gap-1.5">
                {PROVINCE_OPTIONS.map((prov) => (
                  <Link
                    key={prov}
                    href={
                      prov === "Todas"
                        ? "/"
                        : `/?provincia=${encodeURIComponent(prov)}`
                    }
                    onClick={() => setDrawerOpen(false)}
                    className="rounded-lg border border-white/10 bg-white/5 px-2.5 py-1.5 text-xs font-medium text-slate-200 transition hover:border-konexao-primary hover:text-white"
                  >
                    {prov}
                  </Link>
                ))}
              </div>
            </div>

            <div className="mt-auto border-t border-white/10 pt-4">
              <nav className="flex flex-col gap-1 text-sm font-medium text-slate-300">
                <Link
                  href="/sobre"
                  onClick={() => setDrawerOpen(false)}
                  className="rounded-xl px-3 py-2 transition hover:bg-white/10 hover:text-white"
                >
                  Sobre
                </Link>
                <Link
                  href="/termos"
                  onClick={() => setDrawerOpen(false)}
                  className="rounded-xl px-3 py-2 transition hover:bg-white/10 hover:text-white"
                >
                  Termos
                </Link>
                <Link
                  href="/privacidade"
                  onClick={() => setDrawerOpen(false)}
                  className="rounded-xl px-3 py-2 transition hover:bg-white/10 hover:text-white"
                >
                  Privacidade
                </Link>
              </nav>
            </div>
          </aside>
        </div>
      )}
    </>
  );
}
