"use client";

import Link from "next/link";
import { usePathname } from "next/navigation";
import { useEffect, useState } from "react";
import {
  Download,
  FileText,
  Globe,
  Info,
  Lightbulb,
  Shield,
  Smartphone,
  X,
} from "lucide-react";
import { APP_DOWNLOAD_URL } from "@/lib/format";
import { useUIModals } from "./UIModalsContext";

export default function GlobeFab() {
  const pathname = usePathname();
  const {
    openApkModal,
    openSuggestionModal,
    canPromptInstall,
    isIos,
    isInstalled,
    promptPwaInstall,
    openIosInstallModal,
    commentsSheet,
  } = useUIModals();

  const [open, setOpen] = useState(false);

  useEffect(() => {
    setOpen(false);
  }, [pathname]);

  useEffect(() => {
    if (!open) return;
    const onKeyDown = (e: KeyboardEvent) => {
      if (e.key === "Escape") {
        setOpen(false);
      }
    };
    window.addEventListener("keydown", onKeyDown);
    return () => window.removeEventListener("keydown", onKeyDown);
  }, [open]);

  if (commentsSheet.open) return null;

  const handleInstallClick = async () => {
    setOpen(false);
    if (canPromptInstall) {
      await promptPwaInstall();
      return;
    }
    if (isIos) {
      openIosInstallModal();
      return;
    }
    openApkModal("publish");
  };

  const itemClass =
    "flex min-h-[44px] w-full items-center gap-3 rounded-2xl px-3.5 py-2.5 text-left text-sm font-semibold text-slate-100 transition hover:bg-white/10";

  return (
    <>
      <div className="fixed bottom-6 right-6 z-50 flex flex-col items-end">
        <button
          type="button"
          onClick={() => setOpen(true)}
          aria-label="Abrir menu Konexão"
          aria-expanded={open}
          className="inline-flex h-14 w-14 items-center justify-center rounded-full bg-indigo-500 text-white shadow-2xl shadow-indigo-500/40 transition hover:scale-105 hover:bg-indigo-600 active:scale-95"
        >
          <Globe className="h-7 w-7" aria-hidden="true" />
        </button>
      </div>

      {open && (
        <div
          className="fixed inset-0 z-50 flex items-end justify-center bg-black/70 p-3 backdrop-blur-sm sm:items-center sm:p-4"
          role="dialog"
          aria-modal="true"
          aria-label="Menu Konexão"
          onClick={() => setOpen(false)}
        >
          <div
            className="w-full max-w-sm rounded-3xl border border-white/15 bg-konexao-surface p-4 shadow-2xl"
            onClick={(e) => e.stopPropagation()}
          >
            <div className="mb-3 flex items-center justify-between border-b border-white/10 px-2 pb-3">
              <div className="flex items-center gap-2.5">
                {/* eslint-disable-next-line @next/next/no-img-element */}
                <img
                  src="/icons/icon-192.png"
                  alt="Konexão"
                  className="h-9 w-9 rounded-xl border border-white/15 object-cover"
                />
                <div>
                  <p className="text-sm font-extrabold text-white">Konexão Web</p>
                  <p className="text-[11px] text-slate-400">
                    Modo visitante · Vitrine pública
                  </p>
                </div>
              </div>
              <button
                type="button"
                onClick={() => setOpen(false)}
                aria-label="Fechar menu"
                className="inline-flex h-9 w-9 items-center justify-center rounded-xl text-slate-400 transition hover:bg-white/10 hover:text-white"
              >
                <X className="h-5 w-5" aria-hidden="true" />
              </button>
            </div>

            <nav className="space-y-1">
              <a
                href={APP_DOWNLOAD_URL}
                target="_blank"
                rel="noopener noreferrer"
                onClick={() => setOpen(false)}
                className="flex min-h-[46px] w-full items-center gap-3 rounded-2xl bg-konexao-accent/15 px-3.5 py-2.5 text-left text-sm font-bold text-konexao-accent transition hover:bg-konexao-accent/25"
              >
                <Smartphone className="h-5 w-5 shrink-0" aria-hidden="true" />
                <div className="min-w-0 flex-1">
                  <span className="block">Baixar App Konexão</span>
                  <span className="block text-[11px] font-medium text-slate-300">
                    Criar conta, publicar, chat e carteira
                  </span>
                </div>
              </a>

              {!isInstalled && (
                <button
                  type="button"
                  onClick={() => void handleInstallClick()}
                  className={itemClass}
                >
                  <Download className="h-5 w-5 text-indigo-400" aria-hidden="true" />
                  <span>Instalar atalho no telemóvel</span>
                </button>
              )}

              <button
                type="button"
                onClick={() => {
                  setOpen(false);
                  openSuggestionModal();
                }}
                className={itemClass}
              >
                <Lightbulb className="h-5 w-5 text-amber-400" aria-hidden="true" />
                <span>Sugestão de melhoria</span>
              </button>

              <div className="my-1 border-t border-white/10" />

              <Link
                href="/sobre"
                onClick={() => setOpen(false)}
                className={itemClass}
              >
                <Info className="h-5 w-5 text-slate-300" aria-hidden="true" />
                <span>Sobre</span>
              </Link>
              <Link
                href="/termos"
                onClick={() => setOpen(false)}
                className={itemClass}
              >
                <FileText className="h-5 w-5 text-slate-300" aria-hidden="true" />
                <span>Termos</span>
              </Link>
              <Link
                href="/privacidade"
                onClick={() => setOpen(false)}
                className={itemClass}
              >
                <Shield className="h-5 w-5 text-slate-300" aria-hidden="true" />
                <span>Privacidade</span>
              </Link>
            </nav>
          </div>
        </div>
      )}
    </>
  );
}
