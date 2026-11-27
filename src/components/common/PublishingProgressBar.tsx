import React from 'react';
import { Loader2, CheckCircle2, UploadCloud, Sparkles } from 'lucide-react';

interface PublishingProgressBarProps {
  isSubmitting: boolean;
  progress: number; // 0 to 100
  stageText?: string;
  isMediaUploading?: boolean;
  uploadProgress?: number;
  isSuccess?: boolean;
  asOverlay?: boolean;
}

export const PublishingProgressBar: React.FC<PublishingProgressBarProps> = ({
  isSubmitting,
  progress,
  stageText = 'A publicar...',
  isMediaUploading = false,
  uploadProgress = 0,
  isSuccess = false,
  asOverlay = true
}) => {
  if (!isSubmitting && !isMediaUploading) return null;

  const currentProgress = isMediaUploading ? uploadProgress : progress;
  const isComplete = isSuccess || currentProgress >= 100;

  const content = (
    <div className="w-full bg-gradient-to-br from-indigo-950 via-slate-900 to-indigo-900 text-white p-5 rounded-3xl shadow-2xl border border-indigo-500/30 animate-in zoom-in-95 space-y-4 max-w-sm mx-auto select-none">
      <div className="flex items-center justify-between gap-3">
        <div className="flex items-center gap-3">
          {isComplete ? (
            <div className="w-10 h-10 rounded-2xl bg-emerald-500/20 border border-emerald-500/40 flex items-center justify-center text-emerald-400 animate-bounce shrink-0">
              <CheckCircle2 className="w-6 h-6" />
            </div>
          ) : isMediaUploading ? (
            <div className="w-10 h-10 rounded-2xl bg-indigo-500/20 border border-indigo-500/40 flex items-center justify-center text-indigo-400 animate-pulse shrink-0">
              <UploadCloud className="w-6 h-6" />
            </div>
          ) : (
            <div className="w-10 h-10 rounded-2xl bg-indigo-500/20 border border-indigo-500/40 flex items-center justify-center text-indigo-400 shrink-0">
              <Loader2 className="w-6 h-6 animate-spin" />
            </div>
          )}

          <div className="min-w-0">
            <span className="font-extrabold text-sm tracking-wide flex items-center gap-1.5 text-white">
              {isComplete
                ? 'Concluído com Sucesso!'
                : isMediaUploading
                ? 'A Carregar Mídia'
                : 'A Publicar...'}
              <Sparkles className="w-4 h-4 text-amber-300 shrink-0" />
            </span>
            <p className="text-xs text-gray-300 font-medium mt-0.5 truncate">{stageText}</p>
          </div>
        </div>

        <span
          className={`text-xs font-black font-mono px-3 py-1 rounded-full border shrink-0 ${
            isComplete
              ? 'bg-emerald-950/80 text-emerald-300 border-emerald-800/50'
              : 'bg-indigo-950/80 text-indigo-300 border-indigo-800/50'
          }`}
        >
          {Math.min(100, Math.max(0, Math.round(currentProgress)))}%
        </span>
      </div>

      {/* Progress Bar Container */}
      <div className="w-full bg-gray-800/80 h-3 rounded-full overflow-hidden p-0.5 border border-indigo-900/50 relative">
        <div
          className={`h-full rounded-full transition-all duration-300 relative ${
            isComplete
              ? 'bg-gradient-to-r from-emerald-500 to-teal-400'
              : 'bg-gradient-to-r from-indigo-500 via-indigo-400 to-emerald-400'
          }`}
          style={{ width: `${Math.min(100, Math.max(0, currentProgress))}%` }}
        >
          <div className="absolute inset-0 bg-white/25 animate-pulse rounded-full"></div>
        </div>
      </div>

      {isComplete && (
        <p className="text-[11px] text-emerald-300 text-center font-bold animate-in fade-in">
          ✨ A fechar automaticamente...
        </p>
      )}
    </div>
  );

  if (asOverlay) {
    return (
      <div className="absolute inset-0 z-50 bg-slate-950/75 backdrop-blur-md rounded-[40px] p-6 flex items-center justify-center transition-all animate-in fade-in">
        {content}
      </div>
    );
  }

  return content;
};
