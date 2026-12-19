"use client";

import { useEffect } from "react";
import { APP_DOWNLOAD_URL } from "@/lib/format";
import { useUIModals } from "./UIModalsContext";

export type APKRequiredContext = "publish" | "signup" | "chat" | "wallet" | "bi";

const CONTEXT_COPY: Record<APKRequiredContext, string> = {
  publish: "Para publicar anúncios ou publicações, use o app Konexão.",
  signup: "Para criar conta, use o app Konexão (precisa de verificação de BI).",
  chat: "Para conversar em tempo real, use o app Konexão.",
  wallet: "Para gerir a carteira DT e fazer transferências, use o app Konexão.",
  bi: "Para verificar o seu BI, use o app Konexão.",
};

interface APKRequiredModalProps {
  open: boolean;
  context: APKRequiredContext;
  onClose: () => void;
}

export default function APKRequiredModal({
  open,
  context,
  onClose,
}: APKRequiredModalProps) {
  const { canPromptInstall, isIos, isInstalled, promptPwaInstall, openIosInstallModal } =
    useUIModals();

  useEffect(() => {
    if (!open) return;
    const onKeyDown = (e: KeyboardEvent) => {
      if (e.key === "Escape") onClose();
    };
    window.addEventListener("keydown", onKeyDown);
    return () => window.removeEventListener("keydown", onKeyDown);
  }, [open, onClose]);

  if (!open) return null;

  const handlePwaClick = async () => {
    if (canPromptInstall) {
      await promptPwaInstall();
      onClose();
      return;
    }
    if (isIos) {
      onClose();
      openIosInstallModal();
    }
  };

  const showPwaOption = !isInstalled && (canPromptInstall || isIos);

  return (
    <div
      className="fixed inset-0 z-50 flex items-center justify-center bg-black/75 p-4 backdrop-blur-sm"
      role="dialog"
      aria-modal="true"
      aria-labelledby="apk-required-title"
      onClick={onClose}
    >
      <div
        className="w-full max-w-md rounded-3xl border border-white/15 bg-konexao-surface p-6 shadow-2xl"
        onClick={(e) => e.stopPropagation()}
      >
        <div className="mx-auto mb-4 flex h-12 w-12 items-center justify-center rounded-2xl bg-konexao-accent/20 text-konexao-accent">
          <svg
            className="h-6 w-6"
            viewBox="0 0 24 24"
            fill="none"
            stroke="currentColor"
            strokeWidth="2"
            strokeLinecap="round"
            strokeLinejoin="round"
            aria-hidden="true"
          >
            <rect x="6" y="2" width="12" height="20" rx="2.5" />
            <line x1="12" y1="18" x2="12.01" y2="18" />
          </svg>
        </div>

        <h2
          id="apk-required-title"
          className="text-center text-xl font-extrabold text-white"
        >
          Disponível apenas no app Konexão
        </h2>

        <p className="mt-2.5 text-center text-sm leading-relaxed text-slate-300">
          {CONTEXT_COPY[context]}
        </p>

        <div className="mt-6 flex flex-col gap-2.5">
          <a
            href={APP_DOWNLOAD_URL}
            target="_blank"
            rel="noopener noreferrer"
            onClick={onClose}
            className="inline-flex min-h-[46px] w-full items-center justify-center rounded-xl bg-konexao-accent px-5 py-3 text-sm font-extrabold text-slate-950 shadow-lg shadow-konexao-accent/20 transition hover:brightness-110"
          >
            Baixar APK
          </a>

          {showPwaOption && (
            <button
              type="button"
              onClick={handlePwaClick}
              className="inline-flex min-h-[46px] w-full items-center justify-center rounded-xl border border-white/20 bg-white/5 px-5 py-3 text-sm font-semibold text-white transition hover:border-konexao-primary hover:bg-white/10"
            >
              Instalar App (PWA)
            </button>
          )}

          <button
            type="button"
            onClick={onClose}
            className="inline-flex min-h-[42px] w-full items-center justify-center rounded-xl px-4 py-2 text-sm font-semibold text-slate-400 transition hover:text-white"
          >
            Cancelar
          </button>
        </div>
      </div>
    </div>
  );
}
