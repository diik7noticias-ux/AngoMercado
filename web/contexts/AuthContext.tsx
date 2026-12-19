"use client";

import React, { createContext, useCallback, useContext, useEffect, useState } from "react";
import { useRouter } from "next/navigation";
import { useUIModals } from "@/components/UIModalsContext";

export interface AuthUser {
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

interface AuthContextValue {
  user: AuthUser | null;
  isLoading: boolean;
  login: (phone: string, pin: string) => Promise<{ ok: boolean; error?: string; user?: AuthUser }>;
  logout: () => Promise<void>;
  refreshSession: () => Promise<AuthUser | null>;
}

const AuthContext = createContext<AuthContextValue | null>(null);

function mapMeResponseToUser(data: Record<string, unknown>): AuthUser {
  return {
    sellerId: String(data.seller_device_id ?? ""),
    name: String(data.name ?? ""),
    contact: String(data.contact ?? ""),
    accountType: String(data.account_type ?? "PERSON"),
    biStatus: String(data.bi_status ?? ""),
    sellerTier: String(data.seller_tier ?? ""),
    bio: String(data.bio ?? ""),
    originProvince: String(data.origin_province ?? ""),
    originMunicipality: String(data.origin_municipality ?? ""),
    avatarPath: String(data.avatar_path ?? ""),
  };
}

export function AuthProvider({ children }: { children: React.ReactNode }) {
  const router = useRouter();
  const { setLoginSuccessHandler, openLoginModal } = useUIModals();
  const [user, setUser] = useState<AuthUser | null>(null);
  const [isLoading, setIsLoading] = useState(true);

  const refreshSession = useCallback(async (): Promise<AuthUser | null> => {
    try {
      const res = await fetch("/api/auth/me", {
        method: "GET",
        cache: "no-store",
        credentials: "same-origin",
      });
      if (!res.ok) {
        setUser(null);
        return null;
      }
      const data = (await res.json()) as Record<string, unknown>;
      if (data.valid === true && data.seller_device_id) {
        const mapped = mapMeResponseToUser(data);
        setUser(mapped);
        return mapped;
      }
      setUser(null);
      return null;
    } catch {
      setUser(null);
      return null;
    }
  }, []);

  useEffect(() => {
    let active = true;
    (async () => {
      await refreshSession();
      if (active) {
        setIsLoading(false);
        if (typeof window !== "undefined") {
          const params = new URLSearchParams(window.location.search);
          if (params.get("login") === "1") {
            openLoginModal();
            params.delete("login");
            const qs = params.toString();
            const nextUrl = qs ? `${window.location.pathname}?${qs}` : window.location.pathname;
            window.history.replaceState({}, "", nextUrl);
          }
        }
      }
    })();
    return () => {
      active = false;
    };
  }, [refreshSession, openLoginModal]);

  useEffect(() => {
    setLoginSuccessHandler((loggedUser) => {
      setUser(loggedUser);
      void refreshSession();
      router.refresh();
    });
    return () => setLoginSuccessHandler(null);
  }, [setLoginSuccessHandler, refreshSession, router]);

  const login = useCallback(
    async (phone: string, pin: string) => {
      try {
        const res = await fetch("/api/auth/login", {
          method: "POST",
          headers: { "Content-Type": "application/json" },
          credentials: "same-origin",
          body: JSON.stringify({ phone, pin }),
        });
        const data = (await res.json()) as Record<string, unknown>;
        if (!res.ok || data.ok !== true) {
          return {
            ok: false,
            error:
              typeof data.error === "string" && data.error.trim().length > 0
                ? data.error.trim()
                : "PIN incorreto",
          };
        }
        const loadedUser = await refreshSession();
        router.refresh();
        return {
          ok: true,
          user: loadedUser ?? {
            sellerId: String(data.seller_device_id ?? ""),
            name: String(data.name ?? ""),
            contact: phone,
            accountType: String(data.account_type ?? "PERSON"),
            biStatus: "",
            sellerTier: "",
            bio: "",
            originProvince: "",
            originMunicipality: "",
            avatarPath: "",
          },
        };
      } catch {
        return { ok: false, error: "Erro de ligação. Tente novamente." };
      }
    },
    [refreshSession, router]
  );

  const logout = useCallback(async () => {
    try {
      await fetch("/api/auth/logout", {
        method: "POST",
        credentials: "same-origin",
      });
    } finally {
      setUser(null);
      router.refresh();
    }
  }, [router]);

  return (
    <AuthContext.Provider value={{ user, isLoading, login, logout, refreshSession }}>
      {children}
    </AuthContext.Provider>
  );
}

export function useAuth() {
  const ctx = useContext(AuthContext);
  if (!ctx) {
    throw new Error("useAuth deve ser usado dentro de AuthProvider");
  }
  return ctx;
}
