"use client";

import { useEffect, useState } from "react";
import { MessageCircle, Smartphone, X } from "lucide-react";
import { useAuth } from "@/contexts/AuthContext";
import { PublicComment, UnifiedItemKind, formatRelativeTime } from "@/lib/format";
import { SmartAvatar } from "./SmartImage";

interface CommentsBottomSheetProps {
  open: boolean;
  itemId: string;
  kind: UnifiedItemKind;
  commentsCount: number;
  onClose: () => void;
  onOpenLogin: () => void;
  onOpenApkChat: () => void;
}

export default function CommentsBottomSheet({
  open,
  itemId,
  kind,
  commentsCount,
  onClose,
  onOpenLogin,
  onOpenApkChat,
}: CommentsBottomSheetProps) {
  const { user } = useAuth();
  const [comments, setComments] = useState<PublicComment[]>([]);
  const [loading, setLoading] = useState(false);
  const [error, setError] = useState<string | null>(null);
  const [visible, setVisible] = useState(false);

  // Trigger CSS slide-up transition after mount/open
  useEffect(() => {
    if (open) {
      const raf = requestAnimationFrame(() => setVisible(true));
      return () => cancelAnimationFrame(raf);
    }
    setVisible(false);
  }, [open]);

  useEffect(() => {
    if (!open || !itemId) return;

    let cancelled = false;
    setLoading(true);
    setError(null);
    setComments([]);

    fetch(
      `/api/comments?itemId=${encodeURIComponent(itemId)}&kind=${encodeURIComponent(kind)}`,
      { cache: "no-store" }
    )
      .then(async (res) => {
        if (!res.ok) throw new Error("fetch_error");
        return (await res.json()) as { ok?: boolean; comments?: PublicComment[] };
      })
      .then((data) => {
        if (cancelled) return;
        setComments(Array.isArray(data.comments) ? data.comments : []);
      })
      .catch(() => {
        if (cancelled) return;
        setError("Não foi possível carregar os comentários agora.");
      })
      .finally(() => {
        if (!cancelled) setLoading(false);
      });

    return () => {
      cancelled = true;
    };
  }, [open, itemId, kind]);

  useEffect(() => {
    if (!open) return;
    const onKeyDown = (e: KeyboardEvent) => {
      if (e.key === "Escape") onClose();
    };
    const prevOverflow = document.body.style.overflow;
    document.body.style.overflow = "hidden";
    window.addEventListener("keydown", onKeyDown);
    return () => {
      document.body.style.overflow = prevOverflow;
      window.removeEventListener("keydown", onKeyDown);
    };
  }, [open, onClose]);

  if (!open) return null;

  const totalLabel = comments.length > 0 ? comments.length : commentsCount;

  return (
    <div
      className="fixed inset-0 z-50 flex items-end justify-center bg-black/75 backdrop-blur-sm"
      role="dialog"
      aria-modal="true"
      aria-labelledby="comments-sheet-title"
      onClick={onClose}
    >
      <div
        className={`flex h-[85vh] w-full max-w-2xl flex-col rounded-t-3xl border-x border-t border-white/15 bg-konexao-surface shadow-2xl transition-transform duration-300 ease-out ${
          visible ? "translate-y-0" : "translate-y-full"
        }`}
        onClick={(e) => e.stopPropagation()}
      >
        {/* Drag handle visual */}
        <div className="flex justify-center pt-2.5">
          <span className="h-1 w-10 rounded-full bg-white/20" aria-hidden="true" />
        </div>

        {/* Header */}
        <div className="flex items-center justify-between border-b border-white/10 px-5 py-3.5">
          <div className="flex items-center gap-2">
            <MessageCircle className="h-5 w-5 text-konexao-primary" aria-hidden="true" />
            <h2 id="comments-sheet-title" className="text-base font-extrabold text-white">
              Comentários ({totalLabel})
            </h2>
          </div>
          <button
            type="button"
            onClick={onClose}
            aria-label="Fechar comentários"
            className="inline-flex h-9 w-9 items-center justify-center rounded-xl text-slate-400 transition hover:bg-white/10 hover:text-white"
          >
            <X className="h-5 w-5" aria-hidden="true" />
          </button>
        </div>

        {/* Lista scrollável */}
        <div className="flex-1 overflow-y-auto px-5 py-4">
          {loading ? (
            <div className="space-y-3">
              {[1, 2, 3].map((idx) => (
                <div key={idx} className="flex animate-pulse gap-3 rounded-2xl bg-black/25 p-3.5">
                  <div className="h-9 w-9 shrink-0 rounded-full bg-white/10" />
                  <div className="flex-1 space-y-2">
                    <div className="h-3 w-28 rounded bg-white/10" />
                    <div className="h-3 w-full rounded bg-white/5" />
                    <div className="h-3 w-2/3 rounded bg-white/5" />
                  </div>
                </div>
              ))}
            </div>
          ) : error ? (
            <div className="rounded-2xl border border-red-500/30 bg-red-500/10 p-4 text-center text-sm text-red-200">
              {error}
            </div>
          ) : comments.length === 0 ? (
            <div className="flex h-full flex-col items-center justify-center py-12 text-center">
              <div className="mb-3 flex h-12 w-12 items-center justify-center rounded-2xl border border-white/10 bg-white/5 text-slate-400">
                <MessageCircle className="h-6 w-6" aria-hidden="true" />
              </div>
              <p className="text-sm font-semibold text-slate-200">
                Ainda não há comentários
              </p>
              <p className="mt-1 text-xs text-slate-400">
                Seja o primeiro a comentar no app Konexão.
              </p>
            </div>
          ) : (
            <ul className="space-y-3">
              {comments.map((c) => {
                const relTime = formatRelativeTime(c.created_at);
                return (
                  <li
                    key={c.id}
                    className={`flex gap-3 rounded-2xl border border-white/10 bg-black/25 p-3.5 ${
                      c.parent_comment_id ? "ml-5 border-konexao-primary/30 sm:ml-8" : ""
                    }`}
                  >
                    <div className="flex h-9 w-9 shrink-0 items-center justify-center overflow-hidden rounded-full border border-white/10 bg-konexao-primary/25 text-xs font-bold text-white">
                      <SmartAvatar name={c.author_name || "U"} />
                    </div>
                    <div className="min-w-0 flex-1">
                      <div className="flex flex-wrap items-center justify-between gap-2">
                        <div className="flex items-center gap-1.5">
                          <span className="truncate text-xs font-bold text-white sm:text-sm">
                            {c.author_name}
                          </span>
                          {c.is_reply && (
                            <span className="rounded-full bg-indigo-500/20 px-2 py-0.5 text-[10px] font-bold text-indigo-300">
                              Resposta
                            </span>
                          )}
                        </div>
                        {relTime && (
                          <span className="shrink-0 text-[11px] text-slate-400">
                            {relTime}
                          </span>
                        )}
                      </div>
                      <p className="mt-1 whitespace-pre-line text-sm leading-relaxed text-slate-200">
                        {c.text}
                      </p>
                    </div>
                  </li>
                );
              })}
            </ul>
          )}
        </div>

        {/* Rodapé */}
        <div className="border-t border-white/10 bg-konexao-bg/80 p-4">
          {user ? (
            <div className="space-y-2.5">
              <input
                type="text"
                disabled
                placeholder="Escreva um comentário..."
                aria-label="Campo de comentário desabilitado no web"
                className="w-full cursor-not-allowed rounded-xl border border-white/10 bg-black/40 px-4 py-2.5 text-sm text-slate-400 placeholder-slate-500 opacity-70"
              />
              <button
                type="button"
                onClick={onOpenApkChat}
                className="inline-flex min-h-[44px] w-full items-center justify-center gap-2 rounded-xl bg-konexao-accent px-4 py-2.5 text-sm font-extrabold text-slate-950 transition hover:brightness-110"
              >
                <Smartphone className="h-4 w-4" aria-hidden="true" />
                <span>Comentar no app Konexão</span>
              </button>
            </div>
          ) : (
            <div className="flex flex-col gap-2 sm:flex-row">
              <button
                type="button"
                onClick={() => {
                  onClose();
                  onOpenLogin();
                }}
                className="inline-flex min-h-[44px] flex-1 items-center justify-center rounded-xl border border-white/20 bg-white/5 px-4 py-2.5 text-sm font-semibold text-white transition hover:border-konexao-primary hover:bg-konexao-primary/15"
              >
                Entrar para comentar
              </button>
              <button
                type="button"
                onClick={onOpenApkChat}
                className="inline-flex min-h-[44px] flex-1 items-center justify-center gap-2 rounded-xl bg-konexao-accent px-4 py-2.5 text-sm font-extrabold text-slate-950 transition hover:brightness-110"
              >
                <Smartphone className="h-4 w-4" aria-hidden="true" />
                <span>Comentar no app Konexão</span>
              </button>
            </div>
          )}
        </div>
      </div>
    </div>
  );
}
