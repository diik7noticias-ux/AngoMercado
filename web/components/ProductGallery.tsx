"use client";

import { useEffect, useState } from "react";
import { ChevronLeft, ChevronRight, Maximize2, X } from "lucide-react";
import { SmartImage } from "./SmartImage";

interface ProductGalleryProps {
  images: string[];
  title: string;
  category?: string | null;
  specialKind?: "VIDEO" | "AUDIO" | "FILE" | null;
  placeholderLabel?: string;
}

export default function ProductGallery({
  images,
  title,
  category,
  specialKind = null,
  placeholderLabel,
}: ProductGalleryProps) {
  const [selectedIndex, setSelectedIndex] = useState(0);
  const [lightboxOpen, setLightboxOpen] = useState(false);

  const safeIndex = images.length > 0 ? Math.min(selectedIndex, images.length - 1) : 0;
  const activeImage = images[safeIndex] ?? null;

  useEffect(() => {
    if (!lightboxOpen) return;
    const onKeyDown = (e: KeyboardEvent) => {
      if (e.key === "Escape") {
        setLightboxOpen(false);
      } else if (e.key === "ArrowRight" && images.length > 1) {
        setSelectedIndex((prev) => (prev + 1) % images.length);
      } else if (e.key === "ArrowLeft" && images.length > 1) {
        setSelectedIndex((prev) => (prev - 1 + images.length) % images.length);
      }
    };
    window.addEventListener("keydown", onKeyDown);
    return () => window.removeEventListener("keydown", onKeyDown);
  }, [lightboxOpen, images.length]);

  const goPrev = () => {
    if (images.length <= 1) return;
    setSelectedIndex((prev) => (prev - 1 + images.length) % images.length);
  };

  const goNext = () => {
    if (images.length <= 1) return;
    setSelectedIndex((prev) => (prev + 1) % images.length);
  };

  return (
    <div className="space-y-3">
      {/* Imagem principal */}
      <div className="group relative aspect-[4/3] w-full overflow-hidden rounded-2xl border border-white/10 bg-slate-900">
        <SmartImage
          src={activeImage}
          alt={title}
          category={category}
          specialKind={specialKind}
          placeholderLabel={placeholderLabel}
          priority
          className="h-full w-full object-cover object-center"
        />

        {activeImage && (
          <button
            type="button"
            onClick={() => setLightboxOpen(true)}
            aria-label="Ver em ecrã inteiro"
            className="absolute bottom-3 right-3 inline-flex min-h-[38px] items-center gap-1.5 rounded-xl border border-white/15 bg-black/75 px-3 py-1.5 text-xs font-semibold text-white backdrop-blur-sm transition hover:border-konexao-primary hover:bg-black/90"
          >
            <Maximize2 className="h-3.5 w-3.5" aria-hidden="true" />
            <span>Ver em ecrã inteiro</span>
          </button>
        )}

        {images.length > 1 && (
          <>
            <button
              type="button"
              onClick={goPrev}
              aria-label="Imagem anterior"
              className="absolute left-3 top-1/2 inline-flex h-9 w-9 -translate-y-1/2 items-center justify-center rounded-full border border-white/15 bg-black/65 text-white backdrop-blur-sm transition hover:bg-black/90"
            >
              <ChevronLeft className="h-5 w-5" />
            </button>
            <button
              type="button"
              onClick={goNext}
              aria-label="Próxima imagem"
              className="absolute right-3 top-1/2 inline-flex h-9 w-9 -translate-y-1/2 items-center justify-center rounded-full border border-white/15 bg-black/65 text-white backdrop-blur-sm transition hover:bg-black/90"
            >
              <ChevronRight className="h-5 w-5" />
            </button>
            <span className="absolute left-3 top-3 rounded-full border border-white/15 bg-black/70 px-2.5 py-0.5 text-[11px] font-semibold text-slate-100 backdrop-blur-sm">
              {safeIndex + 1}/{images.length}
            </span>
          </>
        )}
      </div>

      {/* Miniaturas */}
      {images.length > 1 && (
        <div className="no-scrollbar flex gap-2.5 overflow-x-auto pb-1">
          {images.map((imgUrl, index) => {
            const isSelected = index === safeIndex;
            return (
              <button
                key={`${imgUrl}-${index}`}
                type="button"
                onClick={() => setSelectedIndex(index)}
                aria-label={`Ver foto ${index + 1}`}
                aria-current={isSelected ? "true" : undefined}
                className={`relative h-16 w-16 shrink-0 overflow-hidden rounded-xl border-2 bg-slate-900 transition sm:h-20 sm:w-20 ${
                  isSelected
                    ? "border-konexao-primary ring-2 ring-konexao-primary/30"
                    : "border-white/10 opacity-75 hover:border-white/30 hover:opacity-100"
                }`}
              >
                <SmartImage
                  src={imgUrl}
                  alt={`${title} — miniatura ${index + 1}`}
                  category={category}
                  className="h-full w-full object-cover"
                />
              </button>
            );
          })}
        </div>
      )}

      {/* Lightbox modal */}
      {lightboxOpen && activeImage && (
        <div
          className="fixed inset-0 z-50 flex items-center justify-center bg-black/95 p-4 backdrop-blur-sm"
          role="dialog"
          aria-modal="true"
          aria-label={`Visualizador de imagens: ${title}`}
          onClick={() => setLightboxOpen(false)}
        >
          <button
            type="button"
            onClick={() => setLightboxOpen(false)}
            aria-label="Fechar visualizador"
            className="absolute right-4 top-4 z-10 inline-flex h-11 w-11 items-center justify-center rounded-full border border-white/20 bg-black/60 text-white transition hover:bg-white/15"
          >
            <X className="h-5 w-5" />
          </button>

          {images.length > 1 && (
            <div className="absolute left-1/2 top-4 -translate-x-1/2 rounded-full border border-white/15 bg-black/70 px-3 py-1 text-xs font-semibold text-white">
              {safeIndex + 1} / {images.length}
            </div>
          )}

          <div
            className="relative flex max-h-[88vh] max-w-5xl items-center justify-center"
            onClick={(e) => e.stopPropagation()}
          >
            {/* eslint-disable-next-line @next/next/no-img-element */}
            <img
              src={activeImage}
              alt={`${title} — foto ${safeIndex + 1}`}
              className="max-h-[85vh] w-auto max-w-full rounded-xl object-contain"
            />

            {images.length > 1 && (
              <>
                <button
                  type="button"
                  onClick={goPrev}
                  aria-label="Imagem anterior"
                  className="absolute left-2 top-1/2 inline-flex h-11 w-11 -translate-y-1/2 items-center justify-center rounded-full border border-white/20 bg-black/70 text-white transition hover:bg-white/20 sm:-left-14"
                >
                  <ChevronLeft className="h-6 w-6" />
                </button>
                <button
                  type="button"
                  onClick={goNext}
                  aria-label="Próxima imagem"
                  className="absolute right-2 top-1/2 inline-flex h-11 w-11 -translate-y-1/2 items-center justify-center rounded-full border border-white/20 bg-black/70 text-white transition hover:bg-white/20 sm:-right-14"
                >
                  <ChevronRight className="h-6 w-6" />
                </button>
              </>
            )}
          </div>
        </div>
      )}
    </div>
  );
}
