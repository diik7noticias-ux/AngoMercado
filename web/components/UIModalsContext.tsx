"use client";

import React, { createContext, useCallback, useContext, useEffect, useRef, useState } from "react";
import { CheckCircle2, Share } from "lucide-react";
import type { UnifiedItemKind } from "@/lib/format";
import APKRequiredModal, { APKRequiredContext } from "./APKRequiredModal";
import LoginModal from "./LoginModal";

export interface BeforeInstallPromptEvent extends Event {
  readonly platforms: string[];
  readonly userChoice: Promise<{
    outcome: "accepted" | "dismissed";
    platform: string;
  }>;
  prompt(): Promise<void>;
}

interface AuthUser {
  sellerId: string;
  name: string;
  contact: string;
  accountType: string;
  biStatus: string;
  sellerTier: string;
  bio: string;
  originProvince: string;
  originMunicipality: string;
  avatarPath: string;
}

export interface CommentsSheetState {
  open: boolean;
  itemId: string;
  kind: UnifiedItemKind;
  commentsCount: number;
}

interface UIModalsContextValue {
  // PWA
  isInstalled: boolean;
  isIos: boolean;
  canPromptInstall: boolean;
  promptPwaInstall: () => Promise<boolean>;
  openIosInstallModal: () => void;
  // APK modal
  openApkModal: (context: APKRequiredContext) => void;
  closeApkModal: () => void;
  // Login modal
  isLoginModalOpen: boolean;
  openLoginModal: () => void;
  closeLoginModal: () => void;
  onLoginSuccessHandler: ((user: AuthUser) => void) | null;
  setLoginSuccessHandler: (fn: ((user: AuthUser) => void) | null) => void;
  // Comments bottom sheet
  commentsSheet: CommentsSheetState;
  openCommentsSheet: (payload: {
    itemId: string;
    kind: UnifiedItemKind;
    commentsCount: number;
  }) => void;
  closeCommentsSheet: () => void;
  // Toast feedback
  showToast: (message: string) => void;
}

const UIModalsContext = createContext<UIModalsContextValue | null>(null);

export function UIModalsProvider({ children }: { children: React.ReactNode }) {
  const [deferredPrompt, setDeferredPrompt] = useState<BeforeInstallPromptEvent | null>(null);
  const [isInstalled, setIsInstalled] = useState(false);
  const [isIos, setIsIos] = useState(false);
  const [showIosModal, setShowIosModal] = useState(false);

  const [apkModalOpen, setApkModalOpen] = useState(false);
  const [apkModalContext, setApkModalContext] = useState<APKRequiredContext>("publish");

  const [loginModalOpen, setLoginModalOpen] = useState(false);
  const [loginHandler, setLoginHandler] = useState<((user: AuthUser) => void) | null>(null);

  const [commentsSheet, setCommentsSheet] = useState<CommentsSheetState>({
    open: false,
    itemId: "",
    kind: "post",
    commentsCount: 0,
  });

  const [toastMessage, setToastMessage] = useState<string | null>(null);
  const toastTimerRef = useRef<number | null>(null);

  useEffect(() => {
    if (typeof window === "undefined") return;

    const standalone =
      window.matchMedia?.("(display-mode: standalone)").matches ||
      (window.navigator as Navigator & { standalone?: boolean }).standalone === true;
    setIsInstalled(Boolean(standalone));
    setIsIos(/iPad|iPhone|iPod/.test(window.navigator.userAgent || ""));

    const handleBeforeInstall = (e: Event) => {
      e.preventDefault();
      setDeferredPrompt(e as BeforeInstallPromptEvent);
    };

    const handleAppInstalled = () => {
      setIsInstalled(true);
      setDeferredPrompt(null);
      setShowIosModal(false);
    };

    window.addEventListener("beforeinstallprompt", handleBeforeInstall);
    window.addEventListener("appinstalled", handleAppInstalled);

    return () => {
      window.removeEventListener("beforeinstallprompt", handleBeforeInstall);
      window.removeEventListener("appinstalled", handleAppInstalled);
      if (toastTimerRef.current) window.clearTimeout(toastTimerRef.current);
    };
  }, []);

  const promptPwaInstall = useCallback(async (): Promise<boolean> => {
    if (!deferredPrompt) return false;
    try {
      await deferredPrompt.prompt();
      const choice = await deferredPrompt.userChoice;
      setDeferredPrompt(null);
      if (choice.outcome === "accepted") {
        setIsInstalled(true);
        return true;
      }
      return false;
    } catch {
      return false;
    }
  }, [deferredPrompt]);

  const openIosInstallModal = useCallback(() => setShowIosModal(true), []);

  const openApkModal = useCallback((context: APKRequiredContext) => {
    setApkModalContext(context);
    setApkModalOpen(true);
  }, []);

  const closeApkModal = useCallback(() => setApkModalOpen(false), []);

  const openLoginModal = useCallback(() => setLoginModalOpen(true), []);
  const closeLoginModal = useCallback(() => setLoginModalOpen(false), []);

  const setLoginSuccessHandler = useCallback((fn: ((user: AuthUser) => void) | null) => {
    setLoginHandler(() => fn);
  }, []);

  const openCommentsSheet = useCallback(
    (payload: { itemId: string; kind: UnifiedItemKind; commentsCount: number }) => {
      setCommentsSheet({
        open: true,
        itemId: payload.itemId,
        kind: payload.kind,
        commentsCount: payload.commentsCount,
      });
    },
    []
  );

  const closeCommentsSheet = useCallback(() => {
    setCommentsSheet((prev) => ({ ...prev, open: false }));
  }, []);

  const showToast = useCallback((message: string) => {
    setToastMessage(message);
    if (toastTimerRef.current) {
      window.clearTimeout(toastTimerRef.current);
    }
    toastTimerRef.current = window.setTimeout(() => {
      setToastMessage(null);
    }, 2600);
  }, []);

  return (
    <UIModalsContext.Provider
      value={{
        isInstalled,
        isIos,
        canPromptInstall: Boolean(deferredPrompt),
        promptPwaInstall,
        openIosInstallModal,
        openApkModal,
        closeApkModal,
        isLoginModalOpen: loginModalOpen,
        openLoginModal,
        closeLoginModal,
        onLoginSuccessHandler: loginHandler,
        setLoginSuccessHandler,
        commentsSheet,
        openCommentsSheet,
        closeCommentsSheet,
        showToast,
      }}
    >
      {children}

      <LoginModal
        open={loginModalOpen}
        onClose={closeLoginModal}
        onLoginSuccess={(u) => {
          loginHandler?.(u);
          closeLoginModal();
        }}
        onOpenSignup={() => {
          closeLoginModal();
          openApkModal("signup");
        }}
      />

      <APKRequiredModal
        open={apkModalOpen}
        context={apkModalContext}
        onClose={closeApkModal}
      />

      {showIosModal && (
        <div
          className="fixed inset-0 z-50 flex items-center justify-center bg-black/75 p-4 backdrop-blur-sm"
          role="dialog"
          aria-modal="true"
          aria-labelledby="ios-install-title"
          onClick={() => setShowIosModal(false)}
        >
          <div
            className="w-full max-w-sm rounded-3xl border border-white/15 bg-konexao-surface p-6 text-center shadow-2xl"
            onClick={(e) => e.stopPropagation()}
          >
            <div className="mx-auto mb-3 flex h-12 w-12 items-center justify-center rounded-2xl bg-konexao-primary/20 text-konexao-primary">
              <Share className="h-6 w-6" aria-hidden="true" />
            </div>
            <h2 id="ios-install-title" className="text-lg font-extrabold text-white">
              Instalar no iPhone
            </h2>
            <p className="mt-2 text-sm leading-relaxed text-slate-300">
              Para instalar no iPhone: toque em{" "}
              <strong className="text-white">Partilhar</strong> →{" "}
              <strong className="text-white">Adicionar ao Ecrã Principal</strong>.
            </p>
            <button
              type="button"
              onClick={() => setShowIosModal(false)}
              className="mt-5 inline-flex min-h-[44px] w-full items-center justify-center rounded-xl bg-konexao-accent px-4 py-2.5 text-sm font-extrabold text-slate-950 transition hover:brightness-110"
            >
              Entendi
            </button>
          </div>
        </div>
      )}

      {toastMessage && (
        <div
          role="status"
          aria-live="polite"
          className="fixed bottom-24 left-1/2 z-[60] flex -translate-x-1/2 items-center gap-2 rounded-full border border-white/15 bg-slate-900/95 px-4 py-2.5 text-xs font-bold text-white shadow-2xl backdrop-blur-md"
        >
          <CheckCircle2 className="h-4 w-4 shrink-0 text-konexao-accent" aria-hidden="true" />
          <span>{toastMessage}</span>
        </div>
      )}
    </UIModalsContext.Provider>
  );
}

export function useUIModals() {
  const ctx = useContext(UIModalsContext);
  if (!ctx) {
    throw new Error("useUIModals deve ser usado dentro de UIModalsProvider");
  }
  return ctx;
}
