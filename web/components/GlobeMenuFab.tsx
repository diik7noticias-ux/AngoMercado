"use client";

import { useEffect, useState } from "react";
import { usePathname, useRouter } from "next/navigation";
import { useAuth } from "@/contexts/AuthContext";
import { useUIModals } from "./UIModalsContext";

export default function GlobeMenuFab() {
  const router = useRouter();
  const pathname = usePathname();
  const { user, logout } = useAuth();
  const {
    openApkModal,
    openLoginModal,
    canPromptInstall,
    isIos,
    isInstalled,
    promptPwaInstall,
    openIosInstallModal,
  } = useUIModals();
  const [open, setOpen] = useState(false);

  useEffect(() => {
    setOpen(false);
  }, [pathname]);

  useEffect(() => {
    if (!open) return;
    const onKeyDown = (e: KeyboardEvent) => {
      if (e.key === "Escape") setOpen(false);
    };
    window.addEventListener("keydown", onKeyDown);
    return () => window.removeEventListener("keydown", onKeyDown);
  }, [open]);

  const showInstall = !isInstalled && (canPromptInstall || isIos);

  return (
    <div className="fixed bottom-5 right-4 z-40 flex flex-col items-end gap-2.5 sm:bottom-6 sm:right-6">
      {open && (
        <div
          className="fixed inset-0 z-[-1] bg-black/35 backdrop-blur-[1px]"
          aria-hidden="true"
          onClick={() => setOpen(false)}
        />
      )}

      {open && (
        <div
          role="menu"
          aria-label="Menu rápido Konexão"
          className="flex min-w-[188px] flex-col gap-1 rounded-2xl border border-white/15 bg-konexao-surface/95 p-2 shadow-2xl backdrop-blur"
        >
          <button
            type="button"
            role="menuitem"
            onClick={() => {
              setOpen(false);
              if (pathname === "/") {
                window.scrollTo({ top: 0, behavior: "smooth" });
                router.refresh();
              } else {
                router.push("/");
              }
            }}
            className="flex min-h-[42px] items-center gap-2.5 rounded-xl px-3 py-2 text-left text-sm font-semibold text-slate-100 transition hover:bg-white/10"
          >
            <span aria-hidden="true">🏠</span>
            <span>{pathname === "/" ? "Atualizar feed" : "Início"}</span>
          </button>

          <button
            type="button"
            role="menuitem"
            onClick={() => {
              setOpen(false);
              openApkModal("publish");
            }}
            className="flex min-h-[42px] items-center gap-2.5 rounded-xl px-3 py-2 text-left text-sm font-semibold text-slate-100 transition hover:bg-white/10"
          >
            <span aria-hidden="true">➕</span>
            <span>Publicar</span>
          </button>

          {showInstall && (
            <button
              type="button"
              role="menuitem"
              onClick={async () => {
                setOpen(false);
                if (canPromptInstall) {
                  await promptPwaInstall();
                } else if (isIos) {
                  openIosInstallModal();
                }
              }}
              className="flex min-h-[42px] items-center gap-2.5 rounded-xl px-3 py-2 text-left text-sm font-semibold text-konexao-accent transition hover:bg-white/10"
            >
              <span aria-hidden="true">📲</span>
              <span>Instalar App</span>
            </button>
          )}

          {user ? (
            <>
              <button
                type="button"
                role="menuitem"
                onClick={() => {
                  setOpen(false);
                  router.push("/perfil/editar");
                }}
                className="flex min-h-[42px] items-center gap-2.5 rounded-xl px-3 py-2 text-left text-sm font-semibold text-slate-100 transition hover:bg-white/10"
              >
                <span aria-hidden="true">👤</span>
                <span>Editar perfil</span>
              </button>
              <button
                type="button"
                role="menuitem"
                onClick={() => {
                  setOpen(false);
                  void logout();
                }}
                className="flex min-h-[42px] items-center gap-2.5 rounded-xl px-3 py-2 text-left text-sm font-semibold text-red-300 transition hover:bg-red-500/15"
              >
                <span aria-hidden="true">↩️</span>
                <span>Sair</span>
              </button>
            </>
          ) : (
            <button
              type="button"
              role="menuitem"
              onClick={() => {
                setOpen(false);
                openLoginModal();
              }}
              className="flex min-h-[42px] items-center gap-2.5 rounded-xl px-3 py-2 text-left text-sm font-semibold text-indigo-200 transition hover:bg-konexao-primary/20"
            >
              <span aria-hidden="true">🔐</span>
              <span>Entrar</span>
            </button>
          )}
        </div>
      )}

      <button
        type="button"
        onClick={() => setOpen((prev) => !prev)}
        aria-expanded={open}
        aria-label={open ? "Fechar menu globo" : "Abrir menu globo Konexão"}
        className="inline-flex h-14 w-14 items-center justify-center rounded-full border border-white/15 bg-konexao-primary text-white shadow-2xl shadow-konexao-primary/45 transition hover:scale-105 hover:brightness-110 active:scale-95"
      >
        <svg
          className="h-7 w-7"
          viewBox="0 0 24 24"
          fill="none"
          stroke="currentColor"
          strokeWidth="1.9"
          strokeLinecap="round"
          strokeLinejoin="round"
          aria-hidden="true"
        >
          <circle cx="12" cy="12" r="9" />
          <path d="M3 12h18" />
          <path d="M12 3a14 14 0 0 1 0 18" />
          <path d="M12 3a14 14 0 0 0 0 18" />
        </svg>
      </button>
    </div>
  );
}
