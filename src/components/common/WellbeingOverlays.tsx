import React from 'react';
import { Sparkles, Heart, Coffee, ArrowRight, Settings, X } from 'lucide-react';
import { useNavigate } from 'react-router-dom';

interface WellbeingOverlaysProps {
  showSoftWarning: boolean;
  showDailyLimitModal: boolean;
  postsViewedToday: number;
  limitDaily: number;
  onDismissSoftWarning: () => void;
  onTakePause: () => void;
  onContinuePastLimit: () => void;
  onAdjustLimit?: () => void;
}

export const WellbeingOverlays: React.FC<WellbeingOverlaysProps> = ({
  showSoftWarning,
  showDailyLimitModal,
  postsViewedToday,
  limitDaily,
  onDismissSoftWarning,
  onTakePause,
  onContinuePastLimit,
  onAdjustLimit
}) => {
  const navigate = useNavigate();

  const handleGoToSettings = () => {
    if (onAdjustLimit) {
      onAdjustLimit();
    } else {
      navigate('/configuracoes?tab=bem-estar');
    }
  };

  return (
    <>
      {/* 3.1 AVISO SUAVE (TOAST FLUTUANTE) */}
      {showSoftWarning && !showDailyLimitModal && (
        <div
          id="wellbeing-soft-warning-toast"
          className="fixed bottom-20 left-4 right-4 md:left-auto md:right-8 md:w-96 z-50 animate-in fade-in slide-in-from-bottom-5 duration-300 pointer-events-auto"
        >
          <div className="bg-white/95 backdrop-blur-md border border-amber-200/80 shadow-xl rounded-2xl p-4 flex flex-col gap-3 text-slate-800 ring-1 ring-black/5">
            <div className="flex items-start justify-between gap-2">
              <div className="flex items-center gap-2.5">
                <div className="w-9 h-9 rounded-xl bg-amber-100/90 text-amber-700 flex items-center justify-center shrink-0">
                  <Coffee className="w-5 h-5" />
                </div>
                <div>
                  <h4 className="text-sm font-bold text-slate-900 leading-tight">
                    Consumo Consciente
                  </h4>
                  <p className="text-xs text-slate-600 mt-0.5">
                    Que tal uma pequena pausa?
                  </p>
                </div>
              </div>
              <button
                type="button"
                onClick={onDismissSoftWarning}
                className="text-slate-400 hover:text-slate-600 p-1 rounded-lg hover:bg-slate-100 transition-colors"
                aria-label="Fechar aviso"
              >
                <X className="w-4 h-4" />
              </button>
            </div>

            <div className="flex items-center gap-2 pt-1">
              <button
                type="button"
                id="btn-wellbeing-continue-soft"
                onClick={onDismissSoftWarning}
                className="flex-1 py-2 px-3 rounded-xl border border-slate-200 text-xs font-semibold text-slate-700 hover:bg-slate-50 active:scale-95 transition-all text-center"
              >
                Continuar
              </button>
              <button
                type="button"
                id="btn-wellbeing-take-pause"
                onClick={onTakePause}
                className="flex-1 py-2 px-3 rounded-xl bg-gradient-to-r from-emerald-600 to-teal-600 text-xs font-semibold text-white hover:from-emerald-700 hover:to-teal-700 shadow-sm active:scale-95 transition-all text-center flex items-center justify-center gap-1.5"
              >
                <span>Fazer pausa</span>
                <ArrowRight className="w-3.5 h-3.5" />
              </button>
            </div>
          </div>
        </div>
      )}

      {/* 3.2 LIMITE DIÁRIO (MODAL CONSCIENTE) */}
      {showDailyLimitModal && (
        <div
          id="wellbeing-daily-limit-modal"
          className="fixed inset-0 z-50 flex items-center justify-center bg-slate-900/60 backdrop-blur-sm p-4 animate-in fade-in duration-200"
        >
          <div className="bg-white rounded-3xl max-w-sm w-full p-6 shadow-2xl border border-slate-100 text-center flex flex-col items-center animate-in zoom-in-95 duration-200">
            <div className="w-16 h-16 rounded-full bg-emerald-50 text-emerald-600 flex items-center justify-center mb-4 ring-8 ring-emerald-50/50">
              <Heart className="w-8 h-8" />
            </div>

            <h3 className="text-lg font-bold text-slate-900 leading-snug">
              Chegaste ao teu limite consciente de hoje.
            </h3>

            <p className="text-sm text-slate-600 mt-2 leading-relaxed">
              A tua comunidade estará aqui amanhã.
            </p>

            <div className="w-full bg-slate-50 rounded-2xl p-3 my-4 border border-slate-100 text-xs text-slate-500 flex items-center justify-between">
              <span>Publicações hoje:</span>
              <span className="font-bold text-slate-800">
                {postsViewedToday} / {limitDaily}
              </span>
            </div>

            <div className="w-full flex flex-col gap-2.5 mt-2">
              <button
                type="button"
                id="btn-wellbeing-continue-limit"
                onClick={onContinuePastLimit}
                className="w-full py-3 px-4 rounded-xl border border-slate-200 text-xs font-semibold text-slate-700 hover:bg-slate-50 active:scale-98 transition-all"
              >
                Continuar mesmo assim
              </button>

              <button
                type="button"
                id="btn-wellbeing-adjust-limit"
                onClick={handleGoToSettings}
                className="w-full py-3 px-4 rounded-xl bg-slate-900 text-xs font-semibold text-white hover:bg-slate-800 shadow-md active:scale-98 transition-all flex items-center justify-center gap-2"
              >
                <Settings className="w-3.5 h-3.5" />
                <span>Ajustar limite</span>
              </button>
            </div>
          </div>
        </div>
      )}
    </>
  );
};
