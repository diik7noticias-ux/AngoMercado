"use client";

import Link from "next/link";
import { FormEvent, useEffect, useRef, useState } from "react";
import {
  Copy,
  Eye,
  Flag,
  Languages,
  MoreVertical,
  Share2,
  X,
} from "lucide-react";
import type { UnifiedItemKind } from "@/lib/format";
import { ALLOWED_REPORT_REASONS, TEXT_LIMITS } from "@/lib/limits";
import { useUIModals } from "./UIModalsContext";

const REPORT_REASONS = ALLOWED_REPORT_REASONS;

interface CardActionsMenuProps {
  itemId: string;
  kind: UnifiedItemKind;
  itemHref: string;
  title: string;
  description: string;
  authorName: string;
}

export default function CardActionsMenu({
  itemId,
  kind,
  itemHref,
  title,
  description,
  authorName,
}: CardActionsMenuProps) {
  const { showToast } = useUIModals();
  const [open, setOpen] = useState(false);
  const [reportOpen, setReportOpen] = useState(false);
  const [selectedReason, setSelectedReason] = useState<string>(REPORT_REASONS[0]);
  const [details, setDetails] = useState("");
  const [submitting, setSubmitting] = useState(false);
  const [reportError, setReportError] = useState<string | null>(null);
  const containerRef = useRef<HTMLDivElement>(null);

  useEffect(() => {
    if (!open) return;
    const handleClickOutside = (e: MouseEvent) => {
      if (containerRef.current && !containerRef.current.contains(e.target as Node)) {
        setOpen(false);
      }
    };
    const handleEsc = (e: KeyboardEvent) => {
      if (e.key === "Escape") setOpen(false);
    };
    document.addEventListener("mousedown", handleClickOutside);
    document.addEventListener("keydown", handleEsc);
    return () => {
      document.removeEventListener("mousedown", handleClickOutside);
      document.removeEventListener("keydown", handleEsc);
    };
  }, [open]);

  useEffect(() => {
    if (!reportOpen) return;
    const handleEsc = (e: KeyboardEvent) => {
      if (e.key === "Escape" && !submitting) setReportOpen(false);
    };
    const prevOverflow = document.body.style.overflow;
    document.body.style.overflow = "hidden";
    window.addEventListener("keydown", handleEsc);
    return () => {
      document.body.style.overflow = prevOverflow;
      window.removeEventListener("keydown", handleEsc);
    };
  }, [reportOpen, submitting]);

  const handleShare = async () => {
    if (typeof window === "undefined") return;
    const fullUrl = new URL(itemHref, window.location.origin).toString();
    try {
      if (navigator.share) {
        await navigator.share({ title, url: fullUrl });
        setOpen(false);
        return;
      }
      if (navigator.clipboard?.writeText) {
        await navigator.clipboard.writeText(fullUrl);
        showToast("Link copiado!");
      }
    } catch {
      // Usuário cancelou partilha ou browser bloqueou clipboard
    } finally {
      setOpen(false);
    }
  };

  const handleCopyText = async () => {
    const content = [title.trim(), description.trim()].filter(Boolean).join("\n\n");
    try {
      if (content && navigator.clipboard?.writeText) {
        await navigator.clipboard.writeText(content);
        showToast("Copiado!");
      } else if (content) {
        const area = document.createElement("textarea");
        area.value = content;
        area.style.position = "fixed";
        area.style.opacity = "0";
        document.body.appendChild(area);
        area.select();
        document.execCommand("copy");
        document.body.removeChild(area);
        showToast("Copiado!");
      }
    } catch {
      showToast("Não foi possível copiar o texto.");
    } finally {
      setOpen(false);
    }
  };

  const handleTranslate = () => {
    const content = [title.trim(), description.trim()].filter(Boolean).join("\n\n");
    const translateUrl = `https://translate.google.com/?sl=auto&tl=en&text=${encodeURIComponent(
      content.slice(0, 2000)
    )}`;
    window.open(translateUrl, "_blank", "noopener,noreferrer");
    setOpen(false);
  };

  const handleSubmitReport = async (e: FormEvent) => {
    e.preventDefault();
    setReportError(null);
    setSubmitting(true);

    try {
      const res = await fetch("/api/reports", {
        method: "POST",
        headers: { "Content-Type": "application/json" },
        body: JSON.stringify({
          targetId: itemId,
          targetAuthor: authorName,
          kind,
          reason: selectedReason,
          details: details.trim().slice(0, TEXT_LIMITS.REPORT_DETAILS_MAX),
        }),
      });
      const data = (await res.json()) as { ok?: boolean; error?: string };
      if (!res.ok || !data.ok) {
        setReportError(data.error || "Não foi possível enviar a denúncia.");
        return;
      }
      setReportOpen(false);
      setDetails("");
      setSelectedReason(REPORT_REASONS[0]);
      showToast("Denúncia registada");
    } catch {
      setReportError("Erro de ligação. Tente novamente.");
    } finally {
      setSubmitting(false);
    }
  };

  return (
    <>
      <div ref={containerRef} className="relative shrink-0">
        <button
          type="button"
          onClick={() => setOpen((prev) => !prev)}
          aria-label="Mais opções da publicação"
          aria-expanded={open}
          className="inline-flex h-8 w-8 items-center justify-center rounded-lg text-slate-400 transition hover:bg-white/10 hover:text-white"
        >
          <MoreVertical className="h-4 w-4" aria-hidden="true" />
        </button>

        {open && (
          <div
            role="menu"
            className="absolute bottom-9 right-0 z-30 min-w-[185px] rounded-xl border border-white/15 bg-konexao-surface p-1.5 shadow-2xl"
          >
            <button
              type="button"
              role="menuitem"
              onClick={() => void handleShare()}
              className="flex w-full items-center gap-2.5 rounded-lg px-3 py-2 text-left text-xs font-semibold text-slate-200 transition hover:bg-white/10 hover:text-white"
            >
              <Share2 className="h-3.5 w-3.5 shrink-0" aria-hidden="true" />
              <span>Partilhar</span>
            </button>

            <button
              type="button"
              role="menuitem"
              onClick={() => void handleCopyText()}
              className="flex w-full items-center gap-2.5 rounded-lg px-3 py-2 text-left text-xs font-semibold text-slate-200 transition hover:bg-white/10 hover:text-white"
            >
              <Copy className="h-3.5 w-3.5 shrink-0" aria-hidden="true" />
              <span>Copiar texto</span>
            </button>

            <button
              type="button"
              role="menuitem"
              onClick={handleTranslate}
              className="flex w-full items-center gap-2.5 rounded-lg px-3 py-2 text-left text-xs font-semibold text-slate-200 transition hover:bg-white/10 hover:text-white"
            >
              <Languages className="h-3.5 w-3.5 shrink-0" aria-hidden="true" />
              <span>Traduzir</span>
            </button>

            <Link
              href={itemHref}
              role="menuitem"
              onClick={() => setOpen(false)}
              className="flex items-center gap-2.5 rounded-lg px-3 py-2 text-xs font-semibold text-slate-200 transition hover:bg-white/10 hover:text-white"
            >
              <Eye className="h-3.5 w-3.5 shrink-0" aria-hidden="true" />
              <span>Ver detalhes</span>
            </Link>

            <div className="my-1 border-t border-white/10" />

            <button
              type="button"
              role="menuitem"
              onClick={() => {
                setOpen(false);
                setReportError(null);
                setReportOpen(true);
              }}
              className="flex w-full items-center gap-2.5 rounded-lg px-3 py-2 text-left text-xs font-semibold text-red-400 transition hover:bg-red-500/15 hover:text-red-300"
            >
              <Flag className="h-3.5 w-3.5 shrink-0" aria-hidden="true" />
              <span>Denunciar</span>
            </button>
          </div>
        )}
      </div>

      {reportOpen && (
        <div
          className="fixed inset-0 z-50 flex items-center justify-center bg-black/75 p-4 backdrop-blur-sm"
          role="dialog"
          aria-modal="true"
          aria-labelledby={`report-title-${itemId}`}
          onClick={() => {
            if (!submitting) setReportOpen(false);
          }}
        >
          <form
            onSubmit={(e) => void handleSubmitReport(e)}
            onClick={(e) => e.stopPropagation()}
            className="w-full max-w-md rounded-2xl border border-white/15 bg-konexao-surface p-5 shadow-2xl"
          >
            <div className="flex items-center justify-between gap-2 border-b border-white/10 pb-3">
              <div className="flex items-center gap-2">
                <Flag className="h-4 w-4 text-red-400" aria-hidden="true" />
                <h2
                  id={`report-title-${itemId}`}
                  className="text-base font-extrabold text-white"
                >
                  Denunciar publicação
                </h2>
              </div>
              <button
                type="button"
                disabled={submitting}
                onClick={() => setReportOpen(false)}
                aria-label="Fechar janela de denúncia"
                className="inline-flex h-8 w-8 items-center justify-center rounded-lg text-slate-400 transition hover:bg-white/10 hover:text-white"
              >
                <X className="h-4 w-4" aria-hidden="true" />
              </button>
            </div>

            <div className="mt-4 space-y-3">
              <div>
                <label
                  htmlFor={`report-reason-${itemId}`}
                  className="mb-1.5 block text-xs font-semibold text-slate-300"
                >
                  Motivo da denúncia
                </label>
                <select
                  id={`report-reason-${itemId}`}
                  value={selectedReason}
                  onChange={(e) => setSelectedReason(e.target.value)}
                  className="w-full rounded-xl border border-white/15 bg-black/40 px-3 py-2.5 text-sm text-white outline-none focus:border-konexao-primary"
                >
                  {REPORT_REASONS.map((reason) => (
                    <option key={reason} value={reason} className="bg-slate-900">
                      {reason}
                    </option>
                  ))}
                </select>
              </div>

              <div>
                <div className="mb-1.5 flex items-center justify-between text-[11px] text-slate-400">
                  <label
                    htmlFor={`report-details-${itemId}`}
                    className="text-xs font-semibold text-slate-300"
                  >
                    Detalhes adicionais (opcional)
                  </label>
                  <span>
                    {details.length}/{TEXT_LIMITS.REPORT_DETAILS_MAX}
                  </span>
                </div>
                <textarea
                  id={`report-details-${itemId}`}
                  rows={3}
                  maxLength={TEXT_LIMITS.REPORT_DETAILS_MAX}
                  value={details}
                  onChange={(e) =>
                    setDetails(e.target.value.slice(0, TEXT_LIMITS.REPORT_DETAILS_MAX))
                  }
                  placeholder="Explique brevemente o problema encontrado..."
                  className="w-full resize-none rounded-xl border border-white/15 bg-black/40 px-3 py-2.5 text-sm text-white placeholder-slate-500 outline-none focus:border-konexao-primary"
                />
              </div>

              {reportError && (
                <p className="rounded-xl border border-red-500/30 bg-red-500/10 px-3 py-2 text-xs text-red-200">
                  {reportError}
                </p>
              )}
            </div>

            <div className="mt-5 flex items-center justify-end gap-2">
              <button
                type="button"
                disabled={submitting}
                onClick={() => setReportOpen(false)}
                className="inline-flex min-h-[40px] items-center justify-center rounded-xl border border-white/15 px-4 text-xs font-semibold text-slate-200 transition hover:bg-white/10"
              >
                Cancelar
              </button>
              <button
                type="submit"
                disabled={submitting}
                className="inline-flex min-h-[40px] items-center justify-center rounded-xl bg-red-500 px-4 text-xs font-bold text-white transition hover:bg-red-400 disabled:opacity-60"
              >
                {submitting ? "A enviar..." : "Enviar denúncia"}
              </button>
            </div>
          </form>
        </div>
      )}
    </>
  );
}
