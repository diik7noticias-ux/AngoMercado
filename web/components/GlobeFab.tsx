"use client";

import Link from "next/link";
import { usePathname, useRouter } from "next/navigation";
import { useEffect, useState } from "react";
import {
  Bell,
  Download,
  FileText,
  Globe,
  Info,
  LogIn,
  LogOut,
  MessageCircle,
  PlusSquare,
  Settings,
  Shield,
  Smartphone,
  User,
  UserPlus,
  Wallet,
  X,
} from "lucide-react";
import { useAuth } from "@/contexts/AuthContext";
import { APP_DOWNLOAD_URL, isCommercialAccount } from "@/lib/format";
import { useUIModals } from "./UIModalsContext";

export default function GlobeFab() {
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
    commentsSheet,
  } = useUIModals();

  const [open, setOpen] = useState(false);
  const [notifModalOpen, setNotifModalOpen] = useState(false);

  useEffect(() => {
    setOpen(false);
  }, [pathname]);

  useEffect(() => {
    if (!open && !notifModalOpen) return;
    const onKeyDown = (e: KeyboardEvent) => {
      if (e.key === "Escape") {
        setOpen(false);
        setNotifModalOpen(false);
      }
    };
    window.addEventListener("keydown", onKeyDown);
    return () => window.removeEventListener("keydown", onKeyDown);
  }, [open, notifModalOpen]);

  // Esconde o FAB quando o bottom sheet de comentários está aberto
  if (commentsSheet.open) return null;

  const profileIdentifier = user
    ? isCommercialAccount(user.accountType)
      ? user.contact || user.sellerId
      : user.sellerId
    : "";
  const profileHref = profileIdentifier
    ? `/perfil/${encodeURIComponent(profileIdentifier)}`
    : "/perfil/editar";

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

      {/* Menu do Globo (drawer/modal escuro arredondado) */}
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
                <span className="inline-flex h-9 w-9 items-center justify-center rounded-xl bg-indigo-500/20 text-indigo-400">
                  <Globe className="h-5 w-5" aria-hidden="true" />
                </span>
                <div>
                  <p className="text-sm font-extrabold text-white">Menu Konexão</p>
                  <p className="text-[11px] text-slate-400">
                    {user ? user.name : "Acesso rápido"}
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

            {user ? (
              <nav className="space-y-1">
                <button
                  type="button"
                  onClick={() => {
                    setOpen(false);
                    openApkModal("wallet");
                  }}
                  className={itemClass}
                >
                  <Wallet className="h-5 w-5 text-emerald-400" aria-hidden="true" />
                  <span>Carteira</span>
                </button>
                <button
                  type="button"
                  onClick={() => {
                    setOpen(false);
                    openApkModal("publish");
                  }}
                  className={itemClass}
                >
                  <PlusSquare className="h-5 w-5 text-indigo-400" aria-hidden="true" />
                  <span>Publicações</span>
                </button>
                <button
                  type="button"
                  onClick={() => {
                    setOpen(false);
                    openApkModal("chat");
                  }}
                  className={itemClass}
                >
                  <MessageCircle className="h-5 w-5 text-sky-400" aria-hidden="true" />
                  <span>Conversas</span>
                </button>
                <button
                  type="button"
                  onClick={() => {
                    setOpen(false);
                    setNotifModalOpen(true);
                  }}
                  className={itemClass}
                >
                  <Bell className="h-5 w-5 text-amber-400" aria-hidden="true" />
                  <span>Notificações</span>
                </button>
                <Link
                  href="/perfil/editar"
                  onClick={() => setOpen(false)}
                  className={itemClass}
                >
                  <Settings className="h-5 w-5 text-slate-300" aria-hidden="true" />
                  <span>Configurações</span>
                </Link>
                <Link
                  href={profileHref}
                  onClick={() => setOpen(false)}
                  className={itemClass}
                >
                  <User className="h-5 w-5 text-slate-300" aria-hidden="true" />
                  <span>Ver perfil</span>
                </Link>
                <div className="my-1 border-t border-white/10" />
                <button
                  type="button"
                  onClick={() => {
                    setOpen(false);
                    void logout();
                    router.refresh();
                  }}
                  className="flex min-h-[44px] w-full items-center gap-3 rounded-2xl px-3.5 py-2.5 text-left text-sm font-semibold text-rose-300 transition hover:bg-rose-500/15"
                >
                  <LogOut className="h-5 w-5" aria-hidden="true" />
                  <span>Sair</span>
                </button>
              </nav>
            ) : (
              <nav className="space-y-1">
                <button
                  type="button"
                  onClick={() => {
                    setOpen(false);
                    openLoginModal();
                  }}
                  className={itemClass}
                >
                  <LogIn className="h-5 w-5 text-indigo-400" aria-hidden="true" />
                  <span>Entrar</span>
                </button>
                <button
                  type="button"
                  onClick={() => {
                    setOpen(false);
                    openApkModal("signup");
                  }}
                  className={itemClass}
                >
                  <UserPlus className="h-5 w-5 text-emerald-400" aria-hidden="true" />
                  <span>Criar Conta</span>
                </button>
                {!isInstalled && (
                  <button
                    type="button"
                    onClick={() => void handleInstallClick()}
                    className={itemClass}
                  >
                    <Download className="h-5 w-5 text-konexao-accent" aria-hidden="true" />
                    <span>Instalar App</span>
                  </button>
                )}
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
            )}
          </div>
        </div>
      )}

      {/* Modal "Notificações no app Konexão" */}
      {notifModalOpen && (
        <div
          className="fixed inset-0 z-50 flex items-center justify-center bg-black/75 p-4 backdrop-blur-sm"
          role="dialog"
          aria-modal="true"
          aria-labelledby="notif-app-title"
          onClick={() => setNotifModalOpen(false)}
        >
          <div
            className="w-full max-w-sm rounded-3xl border border-white/15 bg-konexao-surface p-6 text-center shadow-2xl"
            onClick={(e) => e.stopPropagation()}
          >
            <div className="mx-auto mb-3 flex h-12 w-12 items-center justify-center rounded-2xl bg-amber-500/20 text-amber-400">
              <Bell className="h-6 w-6" aria-hidden="true" />
            </div>
            <h2 id="notif-app-title" className="text-lg font-extrabold text-white">
              Notificações no app Konexão
            </h2>
            <p className="mt-2 text-sm leading-relaxed text-slate-300">
              Receba alertas instantâneos de mensagens, reações e novidades diretamente
              no aplicativo Konexão para Android.
            </p>
            <div className="mt-5 flex flex-col gap-2">
              <a
                href={APP_DOWNLOAD_URL}
                target="_blank"
                rel="noopener noreferrer"
                onClick={() => setNotifModalOpen(false)}
                className="inline-flex min-h-[44px] w-full items-center justify-center gap-2 rounded-xl bg-konexao-accent px-4 py-2.5 text-sm font-extrabold text-slate-950 transition hover:brightness-110"
              >
                <Smartphone className="h-4 w-4" aria-hidden="true" />
                <span>Baixar app Konexão</span>
              </a>
              <button
                type="button"
                onClick={() => setNotifModalOpen(false)}
                className="inline-flex min-h-[40px] w-full items-center justify-center rounded-xl text-sm font-semibold text-slate-400 transition hover:text-white"
              >
                Fechar
              </button>
            </div>
          </div>
        </div>
      )}
    </>
  );
}
