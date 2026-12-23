"use client";

import Link from "next/link";
import { Lightbulb } from "lucide-react";
import { useUIModals } from "./UIModalsContext";

export default function Footer() {
  const { openSuggestionModal } = useUIModals();

  return (
    <footer className="border-t border-white/10 bg-konexao-surface/70">
      <div className="mx-auto flex max-w-6xl flex-col items-center justify-between gap-4 px-4 py-7 text-sm text-slate-400 sm:flex-row sm:px-6">
        <div className="flex flex-col items-center gap-1 sm:items-start">
          <span className="font-bold text-white">Konexão — onde tudo é mais fácil</span>
          <span className="text-xs text-slate-400">
            Copyright © 2026 Konexão. Todos os direitos reservados.
          </span>
        </div>

        <nav
          aria-label="Rodapé"
          className="flex flex-wrap items-center justify-center gap-5 text-sm font-medium"
        >
          <button
            type="button"
            onClick={openSuggestionModal}
            className="inline-flex items-center gap-1.5 text-amber-300 transition hover:text-amber-200"
          >
            <Lightbulb className="h-4 w-4" aria-hidden="true" />
            <span>Sugestão de melhoria</span>
          </button>
          <Link href="/sobre" className="transition hover:text-white">
            Sobre
          </Link>
          <Link href="/termos" className="transition hover:text-white">
            Termos
          </Link>
          <Link href="/privacidade" className="transition hover:text-white">
            Privacidade
          </Link>
        </nav>
      </div>
    </footer>
  );
}
