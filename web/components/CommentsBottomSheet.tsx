"use client";

import { FormEvent, useEffect, useState } from "react";
import { EyeOff, MessageCircle, Send, User, X } from "lucide-react";
import {
  PROVINCE_OPTIONS,
  PublicComment,
  UnifiedItemKind,
  formatRelativeTime,
} from "@/lib/format";
import { TEXT_LIMITS } from "@/lib/limits";
import { SmartAvatar } from "./SmartImage";
import { useUIModals } from "./UIModalsContext";

const GUEST_NAME_STORAGE_KEY = "konexao_visitor_comment_name";
const GUEST_PROVINCE_STORAGE_KEY = "konexao_visitor_comment_province";
const COMMENT_PROVINCES = PROVINCE_OPTIONS.filter((p) => p !== "Todas");

interface CommentsBottomSheetProps {
  open: boolean;
  itemId: string;
  kind: UnifiedItemKind;
  commentsCount: number;
  onClose: () => void;
}

export default function CommentsBottomSheet({
  open,
  itemId,
  kind,
  commentsCount,
  onClose,
}: CommentsBottomSheetProps) {
  const { showToast } = useUIModals();
  const [comments, setComments] = useState<PublicComment[]>([]);
  const [serverCount, setServerCount] = useState<number | null>(null);
  const [loading, setLoading] = useState(false);
  const [error, setError] = useState<string | null>(null);

  // Mesmas opções do aplicativo Android: Escrever nome ou Anónimo + província
  const [commentAsAnonymous, setCommentAsAnonymous] = useState(false);
  const [guestName, setGuestName] = useState("");
  const [province, setProvince] = useState("Luanda");
  const [commentText, setCommentText] = useState("");
  const [submitting, setSubmitting] = useState(false);
  const [submitError, setSubmitError] = useState<string | null>(null);
  const [visible, setVisible] = useState(false);

  useEffect(() => {
    if (typeof window === "undefined") return;
    try {
      const savedName = window.localStorage.getItem(GUEST_NAME_STORAGE_KEY)?.trim() || "";
      if (
        savedName &&
        savedName.toLowerCase() !== "anónimo" &&
        savedName.toLowerCase() !== "anonimo"
      ) {
        setGuestName(savedName.slice(0, TEXT_LIMITS.COMMENT_NAME_MAX));
      }
      const savedProvince = window.localStorage.getItem(GUEST_PROVINCE_STORAGE_KEY)?.trim() || "";
      if (savedProvince && COMMENT_PROVINCES.includes(savedProvince)) {
        setProvince(savedProvince);
      }
    } catch {
      // Ignora indisponibilidade de localStorage
    }
  }, []);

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
    if (submitting) return;

    const trimmedText = commentText.trim();
    const trimmedName = guestName.trim();

    if (!commentAsAnonymous) {
      if (trimmedName.length < TEXT_LIMITS.COMMENT_NAME_MIN) {
        setSubmitError(
          `Digite o seu nome (mínimo ${TEXT_LIMITS.COMMENT_NAME_MIN} caracteres) ou escolha comentar como Anónimo.`
        );
        return;
      }
      if (trimmedName.length > TEXT_LIMITS.COMMENT_NAME_MAX) {
        setSubmitError(
          `O nome não pode ultrapassar ${TEXT_LIMITS.COMMENT_NAME_MAX} caracteres.`
        );
        return;
      }
    }

    if (trimmedText.length < TEXT_LIMITS.COMMENT_TEXT_MIN) {
      setSubmitError(
        `O comentário deve ter pelo menos ${TEXT_LIMITS.COMMENT_TEXT_MIN} caracteres.`
      );
      return;
    }
    if (trimmedText.length > TEXT_LIMITS.COMMENT_TEXT_MAX) {
      setSubmitError(
        `O comentário não pode ultrapassar ${TEXT_LIMITS.COMMENT_TEXT_MAX} caracteres.`
      );
      return;
    }

    setSubmitting(true);
    setSubmitError(null);

    try {
      if (typeof window !== "undefined") {
        try {
          if (!commentAsAnonymous && trimmedName) {
            window.localStorage.setItem(GUEST_NAME_STORAGE_KEY, trimmedName);
          }
          window.localStorage.setItem(GUEST_PROVINCE_STORAGE_KEY, province);
        } catch {
          // Ignora erro de localStorage
        }
      }

      const res = await fetch("/api/comments", {
        method: "POST",
        headers: { "Content-Type": "application/json" },
        body: JSON.stringify({
          itemId,
          kind,
          text: trimmedText,
          anonymous: commentAsAnonymous,
          authorName: commentAsAnonymous ? "" : trimmedName,
          province,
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

  const trimmedTextLen = commentText.length;

  return (
    <div
      className="fixed inset-0 z-50 flex items-end justify-center bg-black/75 backdrop-blur-sm"
      role="dialog"
      aria-modal="true"
      aria-labelledby="comments-sheet-title"
      onClick={onClose}
    >
      <div
        className={`flex h-[88vh] w-full max-w-2xl flex-col rounded-t-3xl border-x border-t border-white/15 bg-konexao-surface shadow-2xl transition-transform duration-300 ease-out ${
          visible ? "translate-y-0" : "translate-y-full"
        }`}
        onClick={(e) => e.stopPropagation()}
      >
        <div className="flex justify-center pt-2.5">
          <span className="h-1 w-10 rounded-full bg-white/20" aria-hidden="true" />
        </div>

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
                Seja o primeiro a deixar uma pergunta ou comentário abaixo.
              </p>
            </div>
          ) : (
            <ul className="space-y-3">
              {comments.map((c) => {
                const relTime = formatRelativeTime(c.created_at);
                const isAnon =
                  c.author_name?.trim().toLowerCase() === "anónimo" ||
                  c.author_name?.trim().toLowerCase() === "anonimo";
                const displayAuthor = isAnon ? "Anónimo" : c.author_name || "Anónimo";
                return (
                  <li
                    key={c.id}
                    className={`flex gap-3 rounded-2xl border border-white/10 bg-black/25 p-3.5 ${
                      c.parent_comment_id ? "ml-5 border-konexao-primary/30 sm:ml-8" : ""
                    }`}
                  >
                    <div className="flex h-9 w-9 shrink-0 items-center justify-center overflow-hidden rounded-full border border-white/10 bg-konexao-primary/25 text-xs font-bold text-white">
                      {isAnon ? (
                        <EyeOff className="h-4 w-4 text-slate-300" aria-hidden="true" />
                      ) : (
                        <SmartAvatar name={displayAuthor} />
                      )}
                    </div>
                    <div className="min-w-0 flex-1">
                      <div className="flex flex-wrap items-center justify-between gap-2">
                        <div className="flex flex-wrap items-center gap-1.5">
                          <span className="truncate text-xs font-bold text-white sm:text-sm">
                            {displayAuthor}
                          </span>
                          {c.author_location && (
                            <span className="rounded-full bg-white/5 px-2 py-0.5 text-[10px] font-medium text-slate-400">
                              {c.author_location}
                            </span>
                          )}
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
                      <p className="mt-1 whitespace-pre-line break-words text-sm leading-relaxed text-slate-200">
                        {c.text}
                      </p>
                    </div>
                  </li>
                );
              })}
            </ul>
          )}
        </div>

        {/* Rodapé com opções idênticas ao app Android (Escrever nome ou Anónimo) + limites estritos */}
        <form
          onSubmit={(e) => void handleSubmit(e)}
          className="space-y-3 border-t border-white/10 bg-konexao-bg/95 p-4"
        >
          <div>
            <p className="mb-1.5 text-xs font-semibold text-slate-300">
              Como deseja comentar?
            </p>
            <div className="grid grid-cols-2 gap-2">
              <button
                type="button"
                disabled={submitting}
                onClick={() => {
                  setCommentAsAnonymous(false);
                  setSubmitError(null);
                }}
                className={`inline-flex min-h-[38px] items-center justify-center gap-1.5 rounded-xl border px-3 text-xs font-bold transition ${
                  !commentAsAnonymous
                    ? "border-konexao-primary bg-konexao-primary/20 text-white"
                    : "border-white/15 bg-black/30 text-slate-300 hover:border-white/25"
                }`}
              >
                <User className="h-3.5 w-3.5 shrink-0" aria-hidden="true" />
                <span>Escrever nome</span>
              </button>

              <button
                type="button"
                disabled={submitting}
                onClick={() => {
                  setCommentAsAnonymous(true);
                  setSubmitError(null);
                }}
                className={`inline-flex min-h-[38px] items-center justify-center gap-1.5 rounded-xl border px-3 text-xs font-bold transition ${
                  commentAsAnonymous
                    ? "border-konexao-primary bg-konexao-primary/20 text-white"
                    : "border-white/15 bg-black/30 text-slate-300 hover:border-white/25"
                }`}
              >
                <EyeOff className="h-3.5 w-3.5 shrink-0" aria-hidden="true" />
                <span>Anónimo</span>
              </button>
            </div>
          </div>

          {!commentAsAnonymous ? (
            <div className="grid grid-cols-1 gap-2 sm:grid-cols-[1fr_150px]">
              <div>
                <div className="mb-1 flex items-center justify-between text-[11px] text-slate-400">
                  <label htmlFor="comment-guest-name" className="font-semibold">
                    O seu nome *
                  </label>
                  <span>
                    {guestName.length}/{TEXT_LIMITS.COMMENT_NAME_MAX}
                  </span>
                </div>
                <input
                  id="comment-guest-name"
                  type="text"
                  value={guestName}
                  onChange={(e) => {
                    setGuestName(e.target.value.slice(0, TEXT_LIMITS.COMMENT_NAME_MAX));
                    if (submitError) setSubmitError(null);
                  }}
                  maxLength={TEXT_LIMITS.COMMENT_NAME_MAX}
                  disabled={submitting}
                  placeholder="Ex: João Pedro"
                  className="min-h-[40px] w-full rounded-xl border border-white/15 bg-black/40 px-3 py-2 text-sm text-white placeholder-slate-500 outline-none transition focus:border-konexao-primary disabled:opacity-60"
                />
              </div>

              <div>
                <label
                  htmlFor="comment-province"
                  className="mb-1 block text-[11px] font-semibold text-slate-400"
                >
                  Província
                </label>
                <select
                  id="comment-province"
                  value={province}
                  onChange={(e) => setProvince(e.target.value)}
                  disabled={submitting}
                  className="min-h-[40px] w-full rounded-xl border border-white/15 bg-black/40 px-3 py-2 text-xs font-semibold text-white outline-none transition focus:border-konexao-primary disabled:opacity-60"
                >
                  {COMMENT_PROVINCES.map((p) => (
                    <option key={p} value={p} className="bg-slate-900">
                      {p}
                    </option>
                  ))}
                </select>
              </div>
            </div>
          ) : (
            <div className="flex items-center justify-between gap-2 rounded-xl border border-white/10 bg-white/5 px-3 py-2 text-xs text-slate-200">
              <span className="inline-flex items-center gap-2 font-medium">
                <EyeOff className="h-4 w-4 shrink-0 text-slate-300" aria-hidden="true" />
                Vai publicar este comentário como Anónimo
              </span>
              <select
                aria-label="Província do comentário"
                value={province}
                onChange={(e) => setProvince(e.target.value)}
                disabled={submitting}
                className="rounded-lg border border-white/15 bg-black/40 px-2 py-1 text-[11px] font-semibold text-white outline-none focus:border-konexao-primary"
              >
                {COMMENT_PROVINCES.map((p) => (
                  <option key={p} value={p} className="bg-slate-900">
                    {p}
                  </option>
                ))}
              </select>
            </div>
          )}

          <div>
            <div className="flex items-center gap-2">
              <input
                type="text"
                value={commentText}
                onChange={(e) => {
                  setCommentText(e.target.value.slice(0, TEXT_LIMITS.COMMENT_TEXT_MAX));
                  if (submitError) setSubmitError(null);
                }}
                maxLength={TEXT_LIMITS.COMMENT_TEXT_MAX}
                disabled={submitting}
                placeholder="Escrever comentário ou dúvida..."
                aria-label="Escrever comentário"
                className="min-h-[44px] min-w-0 flex-1 rounded-xl border border-white/15 bg-black/40 px-4 py-2.5 text-sm text-white placeholder-slate-400 outline-none transition focus:border-konexao-primary disabled:opacity-60"
              />
              <button
                type="submit"
                disabled={submitting || commentText.trim().length < TEXT_LIMITS.COMMENT_TEXT_MIN}
                className="inline-flex min-h-[44px] shrink-0 items-center justify-center gap-1.5 rounded-xl bg-konexao-accent px-4 py-2.5 text-sm font-extrabold text-slate-950 transition hover:brightness-110 disabled:cursor-not-allowed disabled:opacity-50"
              >
                <Send className="h-4 w-4" aria-hidden="true" />
                <span>{submitting ? "..." : "Enviar"}</span>
              </button>
            </div>
            <div className="mt-1 flex items-center justify-between px-1 text-[11px] text-slate-400">
              <span>
                Mínimo {TEXT_LIMITS.COMMENT_TEXT_MIN} caracteres · Protegido contra spam por IP
              </span>
              <span
                className={
                  trimmedTextLen >= TEXT_LIMITS.COMMENT_TEXT_MAX - 20
                    ? "font-semibold text-amber-400"
                    : ""
                }
              >
                {trimmedTextLen}/{TEXT_LIMITS.COMMENT_TEXT_MAX}
              </span>
            </div>
          </div>

          {submitError && (
            <p
              role="alert"
              className="rounded-lg border border-red-500/30 bg-red-500/10 px-3 py-1.5 text-xs text-red-200"
            >
              {submitError}
            </p>
          )}
        </form>
      </div>
    </div>
  );
}
