"use client";

import Link from "next/link";
import { useRouter } from "next/navigation";
import { useEffect, useRef, useState } from "react";
import { Download, Search, X } from "lucide-react";
import { APP_DOWNLOAD_URL } from "@/lib/format";
import { TEXT_LIMITS } from "@/lib/limits";
import PWAInstallButton from "./PWAInstallButton";

export default function Header() {
  const router = useRouter();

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
    const term = searchQuery.trim().slice(0, TEXT_LIMITS.SEARCH_MAX);
    if (!term) {
      router.push("/");
      return;
    }
    setSearchOpen(false);
    router.push(`/?q=${encodeURIComponent(term)}`);
  };

  return (
    <header className="sticky top-0 z-40 border-b border-white/10 bg-konexao-surface/95 backdrop-blur-md">
      <div className="mx-auto flex h-16 max-w-6xl items-center justify-between gap-2 px-3 sm:gap-4 sm:px-6">
        {/* Esquerda: Mesmo logo do aplicativo Android + Nome */}
        <Link
          href="/"
          className="flex shrink-0 items-center gap-2.5 text-base font-extrabold tracking-tight text-white transition hover:opacity-90 sm:text-lg"
        >
          {/* eslint-disable-next-line @next/next/no-img-element */}
          <img
            src="/icons/icon-192.png"
            alt="Konexão"
            className="h-9 w-9 rounded-xl border border-white/15 object-cover shadow-sm"
          />
          <span className={searchOpen ? "hidden sm:inline" : "inline"}>
            Konexão
          </span>
        </Link>

        {/* Centro: Pesquisa com limite estrito de caracteres */}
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
            onChange={(e) => setSearchQuery(e.target.value.slice(0, TEXT_LIMITS.SEARCH_MAX))}
            maxLength={TEXT_LIMITS.SEARCH_MAX}
            placeholder="Pesquisar produtos, negócios ou temas..."
            aria-label="Pesquisar no feed Konexão"
            className="w-full bg-transparent text-sm text-white placeholder-slate-400 outline-none"
          />
          {searchQuery.length > 0 && (
            <span className="shrink-0 text-[10px] font-medium text-slate-500">
              {searchQuery.length}/{TEXT_LIMITS.SEARCH_MAX}
            </span>
          )}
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

        {/* Direita: Lupa mobile + Botão direto do App Konexão */}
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

          <a
            href={APP_DOWNLOAD_URL}
            target="_blank"
            rel="noopener noreferrer"
            className="inline-flex min-h-[40px] items-center justify-center gap-1.5 rounded-xl bg-konexao-accent px-3.5 py-2 text-xs font-extrabold text-slate-950 shadow-sm shadow-konexao-accent/20 transition hover:brightness-110 sm:px-4 sm:text-sm"
          >
            <Download className="h-4 w-4 shrink-0" aria-hidden="true" />
            <span>Baixar App</span>
          </a>

          <PWAInstallButton
            label="Instalar PWA"
            className="hidden min-h-[40px] items-center justify-center gap-1.5 rounded-xl border border-white/15 bg-white/5 px-3.5 py-2 text-xs font-semibold text-slate-100 transition hover:border-konexao-primary hover:bg-konexao-primary/15 sm:inline-flex sm:text-sm"
          />
        </div>
      </div>
    </header>
  );
}
