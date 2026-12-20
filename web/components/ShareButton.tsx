"use client";

import { useState } from "react";
import { Check, Share2 } from "lucide-react";

interface ShareButtonProps {
  title: string;
  text?: string;
  className?: string;
}

export default function ShareButton({
  title,
  text,
  className = "",
}: ShareButtonProps) {
  const [copied, setCopied] = useState(false);

  const handleShare = async () => {
    if (typeof window === "undefined") return;
    const shareUrl = window.location.href;

    if (typeof navigator !== "undefined" && typeof navigator.share === "function") {
      try {
        await navigator.share({
          title,
          text: text || title,
          url: shareUrl,
        });
        return;
      } catch (err) {
        if (err instanceof Error && err.name === "AbortError") {
          return;
        }
      }
    }

    try {
      if (navigator.clipboard && typeof navigator.clipboard.writeText === "function") {
        await navigator.clipboard.writeText(shareUrl);
      } else {
        const input = document.createElement("input");
        input.value = shareUrl;
        document.body.appendChild(input);
        input.select();
        document.execCommand("copy");
        document.body.removeChild(input);
      }
      setCopied(true);
      window.setTimeout(() => setCopied(false), 2500);
    } catch {
      // Sem permissão de clipboard no navegador
    }
  };

  return (
    <button
      type="button"
      onClick={handleShare}
      aria-label="Partilhar publicação"
      className={`inline-flex min-h-[44px] items-center justify-center gap-2 rounded-xl border border-white/15 bg-white/5 px-4 py-2.5 text-sm font-semibold text-slate-100 transition hover:border-konexao-primary hover:bg-konexao-primary/15 ${className}`}
    >
      {copied ? (
        <Check className="h-4 w-4 shrink-0 text-konexao-accent" aria-hidden="true" />
      ) : (
        <Share2 className="h-4 w-4 shrink-0" aria-hidden="true" />
      )}
      <span>{copied ? "Link copiado!" : "Partilhar"}</span>
    </button>
  );
}
