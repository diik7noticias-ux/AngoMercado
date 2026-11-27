import React, { useEffect } from 'react';
import { X } from 'lucide-react';

export interface FullscreenOverlayProps {
  isOpen: boolean;
  onClose: () => void;
  children: React.ReactNode;
  title?: string;
  className?: string;
  showCloseButton?: boolean;
}

export const FullscreenOverlay: React.FC<FullscreenOverlayProps> = ({
  isOpen,
  onClose,
  children,
  title,
  className = '',
  showCloseButton = true
}) => {
  // Fecha com a tecla Escape e bloqueia scroll do body
  useEffect(() => {
    if (!isOpen) return;

    const originalOverflow = document.body.style.overflow;
    document.body.style.overflow = 'hidden';

    const handleKeyDown = (e: KeyboardEvent) => {
      if (e.key === 'Escape') {
        onClose();
      }
    };

    window.addEventListener('keydown', handleKeyDown);

    return () => {
      document.body.style.overflow = originalOverflow;
      window.removeEventListener('keydown', handleKeyDown);
    };
  }, [isOpen, onClose]);

  if (!isOpen) return null;

  return (
    <div
      id="fullscreen-overlay-container"
      className={`fixed inset-0 z-[9999] bg-black text-white flex flex-col overflow-hidden select-none animate-in fade-in duration-150 ${className}`}
      style={{
        position: 'fixed',
        inset: 0,
        zIndex: 9999,
        backgroundColor: 'black'
      }}
    >
      {/* Botão de Fechar X no canto superior direito */}
      {showCloseButton && (
        <div className="absolute top-3 right-3 sm:top-4 sm:right-4 z-[10000] flex items-center gap-3 pointer-events-auto">
          {title && (
            <span className="text-xs font-semibold text-white/80 bg-black/40 backdrop-blur-md px-3 py-1.5 rounded-full">
              {title}
            </span>
          )}
          <button
            type="button"
            onClick={onClose}
            aria-label="Fechar tela cheia"
            className="min-w-[44px] min-h-[44px] w-11 h-11 rounded-full bg-black/60 hover:bg-black/80 text-white flex items-center justify-center backdrop-blur-md border border-white/10 shadow-lg active:scale-95 transition-all cursor-pointer"
          >
            <X className="w-6 h-6" />
          </button>
        </div>
      )}

      {/* Conteúdo Renderizado em Tela Cheia */}
      <div className="relative w-full h-full flex-1 flex flex-col overflow-hidden">
        {children}
      </div>
    </div>
  );
};
