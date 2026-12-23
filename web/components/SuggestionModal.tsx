"use client";

import React, { FormEvent, useEffect, useState } from "react";
import { EyeOff, Lightbulb, Send, User, X } from "lucide-react";
import { TEXT_LIMITS } from "@/lib/limits";
import { useUIModals } from "./UIModalsContext";

interface SuggestionModalProps {
  open: boolean;
  onClose: () => void;
}

export default function SuggestionModal({ open, onClose }: SuggestionModalProps) {
  const { showToast } = useUIModals();
  const [subject, setSubject] = useState("");
  const [details, setDetails] = useState("");
  const [anonymous, setAnonymous] = useState(true);
  const [authorName, setAuthorName] = useState("");
  const [submitting, setSubmitting] = useState(false);
  const [error, setError] = useState<string | null>(null);

  useEffect(() => {
    if (!open) return;
    setError(null);
    const onKeyDown = (e: KeyboardEvent) => {
      if (e.key === "Escape" && !submitting) onClose();
    };
    const prevOverflow = document.body.style.overflow;
    document.body.style.overflow = "hidden";
    window.addEventListener("keydown", onKeyDown);
    return () => {
      document.body.style.overflow = prevOverflow;
      window.removeEventListener("keydown", onKeyDown);
    };
  }, [open, submitting, onClose]);

  if (!open) return null;

  const handleSubmit = async (e: FormEvent) => {
    e.preventDefault();
    if (submitting) return;
    setError(null);

    const cleanSubject = subject.trim();
    const cleanDetails = details.trim();
    const cleanName = authorName.trim();

    if (cleanSubject.length < TEXT_LIMITS.SUGGESTION_SUBJECT_MIN) {
      setError(
        `O assunto deve ter pelo menos ${TEXT_LIMITS.SUGGESTION_SUBJECT_MIN} caracteres.`
      );
      return;
    }
    if (cleanSubject.length > TEXT_LIMITS.SUGGESTION_SUBJECT_MAX) {
      setError(
        `O assunto não pode ultrapassar ${TEXT_LIMITS.SUGGESTION_SUBJECT_MAX} caracteres.`
      );
      return;
    }
    if (cleanDetails.length < TEXT_LIMITS.SUGGESTION_DETAILS_MIN) {
      setError(
        `Descreva a sua sugestão com pelo menos ${TEXT_LIMITS.SUGGESTION_DETAILS_MIN} caracteres.`
      );
      return;
    }
    if (cleanDetails.length > TEXT_LIMITS.SUGGESTION_DETAILS_MAX) {
      setError(
        `A sugestão não pode ultrapassar ${TEXT_LIMITS.SUGGESTION_DETAILS_MAX} caracteres.`
      );
      return;
    }
    if (!anonymous && cleanName.length < TEXT_LIMITS.SUGGESTION_NAME_MIN) {
      setError(
        `Escreva o seu nome (mínimo ${TEXT_LIMITS.SUGGESTION_NAME_MIN} caracteres) ou escolha Anónimo.`
      );
      return;
    }

    setSubmitting(true);
    try {
      const res = await fetch("/api/suggestions", {
        method: "POST",
        headers: { "Content-Type": "application/json" },
        body: JSON.stringify({
          subject: cleanSubject,
          details: cleanDetails,
          anonymous,
          authorName: anonymous ? "" : cleanName,
        }),
      });
      const data = (await res.json()) as { ok?: boolean; error?: string };
      if (!res.ok || !data.ok) {
        setError(data.error || "Não foi possível enviar a sua sugestão agora.");
        return;
      }

      setSubject("");
      setDetails("");
      setAuthorName("");
      onClose();
      showToast("Sugestão enviada à equipa Konexão!");
    } catch {
      setError("Erro de ligação. Tente novamente.");
    } finally {
      setSubmitting(false);
    }
  };

  return (
    <div
      className="fixed inset-0 z-50 flex items-center justify-center bg-black/75 p-4 backdrop-blur-sm"
      role="dialog"
      aria-modal="true"
      aria-labelledby="suggestion-modal-title"
      onClick={() => {
        if (!submitting) onClose();
      }}
    >
      <form
        onSubmit={(e) => void handleSubmit(e)}
        onClick={(e) => e.stopPropagation()}
        className="w-full max-w-md rounded-3xl border border-white/15 bg-konexao-surface p-6 shadow-2xl"
      >
        <div className="mb-4 flex items-center justify-between gap-3 border-b border-white/10 pb-3">
          <div className="flex items-center gap-2.5">
            <span className="inline-flex h-9 w-9 items-center justify-center rounded-xl bg-amber-500/20 text-amber-400">
              <Lightbulb className="h-5 w-5" aria-hidden="true" />
            </span>
            <div>
              <h2
                id="suggestion-modal-title"
                className="text-base font-extrabold text-white sm:text-lg"
              >
                Sugestão de melhoria
              </h2>
              <p className="text-[11px] text-slate-400">
                Ajude-nos a melhorar a Konexão
              </p>
            </div>
          </div>

          <button
            type="button"
            disabled={submitting}
            onClick={onClose}
            aria-label="Fechar janela de sugestão"
            className="inline-flex h-9 w-9 items-center justify-center rounded-xl text-slate-400 transition hover:bg-white/10 hover:text-white"
          >
            <X className="h-5 w-5" aria-hidden="true" />
          </button>
        </div>

        <div className="space-y-3.5">
          <div>
            <p className="mb-1.5 text-xs font-semibold text-slate-300">Identificação</p>
            <div className="grid grid-cols-2 gap-2">
              <button
                type="button"
                disabled={submitting}
                onClick={() => setAnonymous(false)}
                className={`inline-flex min-h-[38px] items-center justify-center gap-1.5 rounded-xl border px-3 text-xs font-bold transition ${
                  !anonymous
                    ? "border-konexao-primary bg-konexao-primary/20 text-white"
                    : "border-white/15 bg-black/30 text-slate-300 hover:border-white/25"
                }`}
              >
                <User className="h-3.5 w-3.5" aria-hidden="true" />
                <span>Escrever nome</span>
              </button>
              <button
                type="button"
                disabled={submitting}
                onClick={() => setAnonymous(true)}
                className={`inline-flex min-h-[38px] items-center justify-center gap-1.5 rounded-xl border px-3 text-xs font-bold transition ${
                  anonymous
                    ? "border-konexao-primary bg-konexao-primary/20 text-white"
                    : "border-white/15 bg-black/30 text-slate-300 hover:border-white/25"
                }`}
              >
                <EyeOff className="h-3.5 w-3.5" aria-hidden="true" />
                <span>Anónimo</span>
              </button>
            </div>
          </div>

          {!anonymous && (
            <div>
              <div className="mb-1 flex items-center justify-between text-[11px] text-slate-400">
                <label htmlFor="suggestion-author-name" className="font-semibold">
                  O seu nome *
                </label>
                <span>
                  {authorName.length}/{TEXT_LIMITS.SUGGESTION_NAME_MAX}
                </span>
              </div>
              <input
                id="suggestion-author-name"
                type="text"
                value={authorName}
                onChange={(e) =>
                  setAuthorName(e.target.value.slice(0, TEXT_LIMITS.SUGGESTION_NAME_MAX))
                }
                maxLength={TEXT_LIMITS.SUGGESTION_NAME_MAX}
                disabled={submitting}
                placeholder="Ex: Maria Silva"
                className="w-full rounded-xl border border-white/15 bg-black/40 px-3.5 py-2.5 text-sm text-white placeholder-slate-500 outline-none focus:border-konexao-primary"
              />
            </div>
          )}

          <div>
            <div className="mb-1 flex items-center justify-between text-[11px] text-slate-400">
              <label htmlFor="suggestion-subject" className="font-semibold text-slate-300">
                Assunto da sugestão *
              </label>
              <span>
                {subject.length}/{TEXT_LIMITS.SUGGESTION_SUBJECT_MAX}
              </span>
            </div>
            <input
              id="suggestion-subject"
              type="text"
              value={subject}
              onChange={(e) => {
                setSubject(e.target.value.slice(0, TEXT_LIMITS.SUGGESTION_SUBJECT_MAX));
                if (error) setError(null);
              }}
              maxLength={TEXT_LIMITS.SUGGESTION_SUBJECT_MAX}
              disabled={submitting}
              required
              placeholder="Ex: Pesquisa por bairro ou nova funcionalidade"
              className="w-full rounded-xl border border-white/15 bg-black/40 px-3.5 py-2.5 text-sm text-white placeholder-slate-500 outline-none focus:border-konexao-primary"
            />
          </div>

          <div>
            <div className="mb-1 flex items-center justify-between text-[11px] text-slate-400">
              <label htmlFor="suggestion-details" className="font-semibold text-slate-300">
                Detalhes da sugestão *
              </label>
              <span
                className={
                  details.length >= TEXT_LIMITS.SUGGESTION_DETAILS_MAX - 30
                    ? "font-semibold text-amber-400"
                    : ""
                }
              >
                {details.length}/{TEXT_LIMITS.SUGGESTION_DETAILS_MAX}
              </span>
            </div>
            <textarea
              id="suggestion-details"
              rows={4}
              value={details}
              onChange={(e) => {
                setDetails(e.target.value.slice(0, TEXT_LIMITS.SUGGESTION_DETAILS_MAX));
                if (error) setError(null);
              }}
              maxLength={TEXT_LIMITS.SUGGESTION_DETAILS_MAX}
              disabled={submitting}
              required
              placeholder="Explique o que podemos melhorar na experiência da Konexão..."
              className="w-full resize-none rounded-xl border border-white/15 bg-black/40 px-3.5 py-2.5 text-sm text-white placeholder-slate-500 outline-none focus:border-konexao-primary"
            />
            <p className="mt-1 text-[11px] text-slate-400">
              Mínimo {TEXT_LIMITS.SUGGESTION_DETAILS_MIN} caracteres · Limite por IP ativo
            </p>
          </div>

          {error && (
            <p
              role="alert"
              className="rounded-xl border border-red-500/30 bg-red-500/10 px-3 py-2 text-xs font-semibold text-red-200"
            >
              {error}
            </p>
          )}
        </div>

        <div className="mt-5 flex items-center justify-end gap-2">
          <button
            type="button"
            disabled={submitting}
            onClick={onClose}
            className="inline-flex min-h-[42px] items-center justify-center rounded-xl border border-white/15 px-4 text-xs font-semibold text-slate-200 transition hover:bg-white/10"
          >
            Cancelar
          </button>
          <button
            type="submit"
            disabled={submitting}
            className="inline-flex min-h-[42px] items-center justify-center gap-1.5 rounded-xl bg-konexao-accent px-4 text-xs font-extrabold text-slate-950 shadow-lg shadow-konexao-accent/20 transition hover:brightness-110 disabled:opacity-60"
          >
            <Send className="h-3.5 w-3.5" aria-hidden="true" />
            <span>{submitting ? "A enviar..." : "Enviar sugestão"}</span>
          </button>
        </div>
      </form>
    </div>
  );
}
