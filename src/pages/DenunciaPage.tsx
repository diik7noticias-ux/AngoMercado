import React, { useState } from 'react';
import { useNavigate } from 'react-router-dom';
import { Flag, Send, CheckCircle, X, ArrowLeft } from 'lucide-react';
import { KonexaoLogo } from '../components/ui/KonexaoLogo';
import { apiFetch } from '../utils/api';

interface DenunciaPageProps {
  targetId?: string;
  targetType?: string;
  onClose?: () => void;
}

export const DenunciaPage: React.FC<DenunciaPageProps> = ({ targetId, targetType, onClose }) => {
  const navigate = useNavigate();
  const [reportText, setReportText] = useState('');
  const [reportReason, setReportReason] = useState('Conteúdo impróprio');
  const [reportSent, setReportSent] = useState(false);
  const [isSubmitting, setIsSubmitting] = useState(false);
  const [errorMessage, setErrorMessage] = useState('');

  const handleSendReport = async (e: React.FormEvent) => {
    e.preventDefault();
    if (!reportText.trim()) return;

    setIsSubmitting(true);
    setErrorMessage('');

    try {
      const res = await apiFetch('/api/reports', {
        method: 'POST',
        headers: { 'Content-Type': 'application/json' },
        body: JSON.stringify({
          targetId: targetId || 'geral',
          targetType: targetType || 'geral',
          reason: reportReason,
          details: reportText
        })
      });

      if (!res.ok) {
        const errData = await res.json().catch(() => ({}));
        throw new Error(errData.error || 'Erro ao submeter denúncia.');
      }

      setReportSent(true);
      setReportText('');
      setTimeout(() => {
        setReportSent(false);
        if (onClose) {
          onClose();
        } else {
          navigate(-1);
        }
      }, 2500);
    } catch (err: any) {
      setErrorMessage(err.message || 'Falha ao submeter denúncia.');
    } finally {
      setIsSubmitting(false);
    }
  };

  const isModal = !!onClose;

  const content = (
    <div className="bg-white rounded-3xl p-6 shadow-sm border border-gray-100 space-y-4 max-w-md mx-auto w-full max-h-[90vh] overflow-y-auto">
      <div className="flex items-center justify-between text-red-600 border-b border-gray-50 pb-3">
        <div className="flex items-center gap-3">
          <Flag className="w-6 h-6" />
          <h3 className="font-bold text-base text-gray-900">Nova Denúncia</h3>
        </div>
        {isModal && (
          <button
            onClick={onClose}
            className="w-8 h-8 rounded-full bg-gray-100 hover:bg-gray-200 flex items-center justify-center text-gray-500 cursor-pointer"
          >
            <X className="w-4 h-4" />
          </button>
        )}
      </div>
      <p className="text-xs text-gray-600 leading-relaxed">
        Ajude a manter a nossa comunidade segura. Todas as denúncias são confidenciais e analisadas pela equipa Konexão.
        {targetType && targetId ? ` (Denunciando ${targetType === 'post' ? 'publicação' : targetType}: ${targetId})` : ''}
      </p>

      <form onSubmit={handleSendReport} className="space-y-3">
        <div>
          <label className="block text-xs font-bold text-gray-700 mb-1">Motivo da Denúncia</label>
          <select
            value={reportReason}
            onChange={(e) => setReportReason(e.target.value)}
            className="w-full px-4 py-3 rounded-2xl bg-gray-50 border border-gray-200 text-xs font-bold text-gray-800 outline-hidden"
          >
            <option value="Conteúdo impróprio">Conteúdo impróprio ou ofensivo</option>
            <option value="Perfil falso">Perfil falso ou fraude</option>
            <option value="Spam">Spam ou mensagens indesejadas</option>
            <option value="Outro">Outro problema</option>
          </select>
        </div>

        <div>
          <label className="block text-xs font-bold text-gray-700 mb-1">Detalhes da ocorrência</label>
          <textarea
            value={reportText}
            onChange={(e) => setReportText(e.target.value)}
            placeholder="Descreva o motivo com detalhes..."
            className="w-full px-4 py-3 rounded-2xl bg-gray-50 border border-gray-200 text-xs font-medium text-gray-800 outline-hidden h-28 resize-none"
            required
          />
        </div>

        {errorMessage && (
          <p className="text-[10px] font-bold text-red-500">{errorMessage}</p>
        )}

        {reportSent && (
          <div className="p-3 bg-green-50 text-green-700 rounded-2xl text-xs font-bold flex items-center gap-2">
            <CheckCircle className="w-4 h-4 text-green-600" />
            <span>Denúncia enviada! Analisaremos com brevidade.</span>
          </div>
        )}

        <button
          type="submit"
          disabled={isSubmitting}
          className="w-full py-3.5 px-4 rounded-2xl bg-red-500 hover:bg-red-600 disabled:opacity-50 text-white font-bold text-sm shadow-md shadow-red-500/20 active:scale-98 transition-all flex items-center justify-center gap-2 cursor-pointer"
        >
          <Send className="w-4 h-4" />
          <span>{isSubmitting ? 'A submeter...' : 'Submeter Denúncia'}</span>
        </button>
      </form>
    </div>
  );

  if (isModal) {
    return (
      <div className="fixed inset-0 z-50 bg-black/60 backdrop-blur-xs flex items-center justify-center p-4">
        {content}
      </div>
    );
  }

  return (
    <div className="fixed inset-0 z-50 bg-gray-50 flex flex-col overflow-y-auto">
      <header className="sticky top-0 z-30 bg-white border-b border-gray-100 shadow-xs">
        <div className="max-w-md mx-auto w-full h-16 px-4 flex items-center justify-between">
          <div className="flex items-center gap-2">
            <KonexaoLogo className="w-8 h-8" />
          </div>

          <h2 className="font-black text-gray-900 text-base tracking-tight">Nova Denúncia</h2>

          <button
            onClick={() => navigate(-1)}
            className="w-11 h-11 rounded-full bg-gray-100 hover:bg-gray-200 flex items-center justify-center text-gray-700 font-bold transition-colors shrink-0"
            title="Voltar"
          >
            <ArrowLeft className="w-5 h-5" />
          </button>
        </div>
      </header>

      <main className="flex-1 max-w-md mx-auto w-full p-4 space-y-4 pb-12">
        {content}
      </main>
    </div>
  );
};
