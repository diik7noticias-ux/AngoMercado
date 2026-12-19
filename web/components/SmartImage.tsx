"use client";

import React, { useEffect, useState } from "react";

function isSafeImageSrc(src?: string | null): src is string {
  if (!src || typeof src !== "string") return false;
  const trimmed = src.trim();
  if (!trimmed) return false;
  const lower = trimmed.toLowerCase();
  if (lower.startsWith("https://") || lower.startsWith("http://")) return true;
  if (/^data:image\/(png|jpe?g|webp|gif);base64,/i.test(trimmed)) return true;
  if (trimmed.startsWith("/") && !trimmed.startsWith("//")) return true;
  return false;
}

function CategoryPlaceholderIcon({ category }: { category?: string | null }) {
  const norm = (category || "")
    .normalize("NFD")
    .replace(/[\u0300-\u036f]/g, "")
    .toLowerCase();

  if (norm.includes("eletron")) {
    return (
      <svg className="h-6 w-6" viewBox="0 0 24 24" fill="none" stroke="currentColor" strokeWidth="1.8" aria-hidden="true">
        <rect x="6" y="2" width="12" height="20" rx="2" />
        <line x1="12" y1="18" x2="12.01" y2="18" />
      </svg>
    );
  }
  if (norm.includes("casa")) {
    return (
      <svg className="h-6 w-6" viewBox="0 0 24 24" fill="none" stroke="currentColor" strokeWidth="1.8" aria-hidden="true">
        <path d="M3 10.5 12 3l9 7.5" />
        <path d="M5 9.5V20h14V9.5" />
      </svg>
    );
  }
  if (norm.includes("veic")) {
    return (
      <svg className="h-6 w-6" viewBox="0 0 24 24" fill="none" stroke="currentColor" strokeWidth="1.8" aria-hidden="true">
        <path d="M5 17h14M6 17l1.5-6h9L18 17" />
        <circle cx="8" cy="17" r="2" />
        <circle cx="16" cy="17" r="2" />
      </svg>
    );
  }
  if (norm.includes("moda")) {
    return (
      <svg className="h-6 w-6" viewBox="0 0 24 24" fill="none" stroke="currentColor" strokeWidth="1.8" aria-hidden="true">
        <path d="M6 2 3 6v14a2 2 0 0 0 2 2h14a2 2 0 0 0 2-2V6l-3-4Z" />
        <path d="M3 6h18" />
        <path d="M16 10a4 4 0 0 1-8 0" />
      </svg>
    );
  }
  if (norm.includes("servic") || norm.includes("negoc")) {
    return (
      <svg className="h-6 w-6" viewBox="0 0 24 24" fill="none" stroke="currentColor" strokeWidth="1.8" aria-hidden="true">
        <rect x="3" y="7" width="18" height="13" rx="2" />
        <path d="M8 7V5a2 2 0 0 1 2-2h4a2 2 0 0 1 2 2v2" />
      </svg>
    );
  }
  if (
    norm.includes("humor") ||
    norm.includes("debate") ||
    norm.includes("alerta") ||
    norm.includes("noticia") ||
    norm.includes("motiv") ||
    norm.includes("relacion")
  ) {
    return (
      <svg className="h-6 w-6" viewBox="0 0 24 24" fill="none" stroke="currentColor" strokeWidth="1.8" aria-hidden="true">
        <path d="M21 15a2 2 0 0 1-2 2H7l-4 4V5a2 2 0 0 1 2-2h14a2 2 0 0 1 2 2z" />
      </svg>
    );
  }

  // Ícone Storefront padrão
  return (
    <svg className="h-6 w-6" viewBox="0 0 24 24" fill="none" stroke="currentColor" strokeWidth="1.8" aria-hidden="true">
      <path d="M3 9 4.5 4h15L21 9" />
      <path d="M3 9a3 3 0 0 0 6 0 3 3 0 0 0 6 0 3 3 0 0 0 6 0" />
      <path d="M5 12v8h14v-8" />
    </svg>
  );
}

interface SmartImageProps {
  src?: string | null;
  alt: string;
  category?: string | null;
  placeholderLabel?: string;
  className?: string;
  specialKind?: "VIDEO" | "AUDIO" | "FILE" | null;
  showPlaceholderWhenEmpty?: boolean;
  sizes?: string;
  priority?: boolean;
}

export function SmartImage({
  src,
  alt,
  category,
  placeholderLabel,
  className = "h-full w-full object-cover object-center",
  specialKind = null,
  showPlaceholderWhenEmpty = true,
  priority = false,
}: SmartImageProps) {
  const [hasError, setHasError] = useState(false);

  useEffect(() => {
    setHasError(false);
  }, [src]);

  const validSrc = isSafeImageSrc(src) ? src.trim() : null;

  if (!validSrc || hasError) {
    if (!showPlaceholderWhenEmpty) return null;
    return (
      <div className="flex h-full w-full flex-col items-center justify-center gap-2 bg-gradient-to-br from-slate-800 via-konexao-surface to-konexao-bg p-4 text-center">
        <div className="flex h-12 w-12 items-center justify-center rounded-2xl border border-white/15 bg-white/5 text-konexao-primary">
          {specialKind === "VIDEO" ? (
            <svg className="h-6 w-6" viewBox="0 0 24 24" fill="currentColor" aria-hidden="true">
              <path d="M8 5v14l11-7z" />
            </svg>
          ) : specialKind === "AUDIO" ? (
            <svg className="h-6 w-6" viewBox="0 0 24 24" fill="currentColor" aria-hidden="true">
              <path d="M12 3v10.55c-.59-.34-1.27-.55-2-.55-2.21 0-4 1.79-4 4s1.79 4 4 4 4-1.79 4-4V7h4V3h-6z" />
            </svg>
          ) : specialKind === "FILE" ? (
            <svg className="h-6 w-6" viewBox="0 0 24 24" fill="currentColor" aria-hidden="true">
              <path d="M14 2H6a2 2 0 0 0-2 2v16a2 2 0 0 0 2 2h12a2 2 0 0 0 2-2V8l-6-6zm1 7V3.5L19.5 9H15z" />
            </svg>
          ) : (
            <CategoryPlaceholderIcon category={category} />
          )}
        </div>
        <span className="text-[11px] font-medium text-slate-400">
          {placeholderLabel || category || "Sem imagem"}
        </span>
      </div>
    );
  }

  return (
    // eslint-disable-next-line @next/next/no-img-element
    <img
      src={validSrc}
      alt={alt}
      loading={priority ? "eager" : "lazy"}
      decoding="async"
      onError={() => setHasError(true)}
      className={className}
    />
  );
}

interface SmartAvatarProps {
  src?: string | null;
  name: string;
  className?: string;
}

export function SmartAvatar({
  src,
  name,
  className = "h-full w-full object-cover",
}: SmartAvatarProps) {
  const [hasError, setHasError] = useState(false);

  useEffect(() => {
    setHasError(false);
  }, [src]);

  const validSrc = isSafeImageSrc(src) ? src.trim() : null;
  const initial = (name || "K").trim().charAt(0).toUpperCase() || "K";

  if (!validSrc || hasError) {
    return <span>{initial}</span>;
  }

  return (
    // eslint-disable-next-line @next/next/no-img-element
    <img
      src={validSrc}
      alt={name}
      loading="lazy"
      decoding="async"
      onError={() => setHasError(true)}
      className={className}
    />
  );
}
