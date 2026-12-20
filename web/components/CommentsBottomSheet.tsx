"use client";

import { FormEvent, useEffect, useState } from "react";
import { MessageCircle, Send, X } from "lucide-react";
import { useAuth } from "@/contexts/AuthContext";
import { PublicComment, UnifiedItemKind, formatRelativeTime } from "@/lib/format";
import { getOrCreateGuestId } from "@/lib/guest";
import { SmartAvatar } from "./SmartImage";
import { useUIModals } from "./UIModalsContext";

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
}: CommentsBottomSheetProps) {
  const { user } = useAuth();
  const { showToast } = useUIModals();
  const [comments, setComments] = useState<PublicComment[]>([]);
  const [serverCount, setServerCount] = useState<number | null>(null);
  const [loading, setLoading] = useState(false);
  const [error, setError] = useState<string | null>(null);
  const [commentText, setCommentText] = useState("");
  const [submitting, setSubmitting] = useState(false);
  const [submitError, setSubmitError] = useState<string | null>(null);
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
    setSubmitError(null);
    setCommentText("");
    setServerCount(null);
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

  const handleSubmit = async (e: FormEvent) => {
    e.preventDefault();
    const trimmed = commentText.trim();
    if (!trimmed || submitting) return;

    setSubmitting(true);
    setSubmitError(null);

    try {
      const res = await fetch("/api/comments", {
        method: "POST",
        headers: { "Content-Type": "application/json" },
        body: JSON.stringify({
          itemId,
          kind,
          text: trimmed,
          guestId: user ? "" : getOrCreateGuestId(),
        }),
      });
      const data = (await res.json()) as {
        ok?: boolean;
        error?: string;
        comment?: PublicComment;
        comments_count?: number;
      };

      if (!res.ok || !data.ok || !data.comment) {
        if (typeof data.comments_count === "number" && data.comments_count > 0) {
          setServerCount(data.comments_count);
        }
        setSubmitError(data.error || "Não foi possível enviar o comentário.");
        return;
      }

      setComments((prev) => [...prev, data.comment!]);
      if (typeof data.comments_count === "number" && data.comments_count > 0) {
        setServerCount(data.comments_count);
      }
      setCommentText("");
      showToast("Comentário publicado!");
    } catch {
      setSubmitError("Erro de ligação. Tente novamente.");
    } finally {
      setSubmitting(false);
    }
  };

  if (!open) return null;

  const totalLabel =
    serverCount !== null
      ? Math.max(serverCount, comments.length)
      : comments.length > 0
        ? comments.length
        : commentsCount;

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
                Seja o primeiro a deixar um comentário abaixo.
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

        {/* Rodapé com envio ativo para utilizadores logados e visitantes */}
        <form
          onSubmit={(e) => void handleSubmit(e)}
          className="border-t border-white/10 bg-konexao-bg/90 p-4"
        >
          <div className="flex items-center gap-2">
            <input
              type="text"
              value={commentText}
              onChange={(e) => {
                setCommentText(e.target.value);
                if (submitError) setSubmitError(null);
              }}
              maxLength={400}
              disabled={submitting}
              placeholder={
                user
                  ? "Escreva um comentário..."
                  : "Escreva um comentário como visitante"
              }
              aria-label="Escreva um comentário"
              className="min-h-[44px] min-w-0 flex-1 rounded-xl border border-white/15 bg-black/40 px-4 py-2.5 text-sm text-white placeholder-slate-400 outline-none transition focus:border-konexao-primary disabled:opacity-60"
            />
            <button
              type="submit"
              disabled={submitting || commentText.trim().length === 0}
              className="inline-flex min-h-[44px] shrink-0 items-center justify-center gap-1.5 rounded-xl bg-konexao-accent px-4 py-2.5 text-sm font-extrabold text-slate-950 transition hover:brightness-110 disabled:cursor-not-allowed disabled:opacity-50"
            >
              <Send className="h-4 w-4" aria-hidden="true" />
              <span>{submitting ? "..." : "Enviar"}</span>
            </button>
          </div>

          {submitError && (
            <p className="mt-2 rounded-lg border border-red-500/30 bg-red-500/10 px-3 py-1.5 text-xs text-red-200">
              {submitError}
            </p>
          )}

          {!user && (
            <p className="mt-2 text-center text-[11px] text-slate-400">
              A comentar como <span className="font-semibold text-slate-200">Visitante</span>.{" "}
              <button
                type="button"
                onClick={() => {
                  onClose();
                  onOpenLogin();
                }}
                className="font-semibold text-indigo-400 underline underline-offset-2 transition hover:text-indigo-300"
              >
                Entrar com a sua conta
              </button>
            </p>
          )}
        </form>
      </div>
    </div>
  );
}
