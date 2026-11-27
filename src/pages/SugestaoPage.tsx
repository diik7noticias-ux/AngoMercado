import React, { useState } from 'react';
import { useNavigate } from 'react-router-dom';
import { Lightbulb, Send, CheckCircle, ArrowLeft } from 'lucide-react';
import { KonexaoLogo } from '../components/ui/KonexaoLogo';
import { apiFetch } from '../utils/api';

export const SugestaoPage: React.FC = () => {
  const navigate = useNavigate();
  const [sugestionText, setSugestionText] = useState('');
  const [sugestionNotice, setSugestionNotice] = useState<string | null>(null);
  const [sugestionSent, setSugestionSent] = useState(false);
  const [isSubmitting, setIsSubmitting] = useState(false);

  const handleSendSugestion = async (e: React.FormEvent) => {
    e.preventDefault();
    if (!sugestionText.trim()) {
      setSugestionNotice('Por favor, escreva a sua sugestão antes de enviar.');
      return;
    }

    setIsSubmitting(true);
    try {
      const res = await apiFetch('/api/suggestions', {
        method: 'POST',
        headers: { 'Content-Type': 'application/json' },
        body: JSON.stringify({ text: sugestionText })
      });

      if (!res.ok) {
        const errData = await res.json().catch(() => ({}));
        throw new Error(errData.error || 'Erro ao enviar sugestão.');
      }

      setSugestionSent(true);
      setSugestionText('');
      setSugestionNotice(null);
      setTimeout(() => {
        setSugestionSent(false);
      }, 4000);
    } catch (err: any) {
      setSugestionNotice(err.message || 'Falha ao enviar sugestão.');
    } finally {
      setIsSubmitting(false);
    }
  };

  return (
    <div className="fixed inset-0 z-50 bg-gray-50 flex flex-col overflow-y-auto">
      <header className="sticky top-0 z-30 bg-white border-b border-gray-100 shadow-xs">
        <div className="max-w-md mx-auto w-full h-16 px-4 flex items-center justify-between">
          <div className="flex items-center gap-2">
            <KonexaoLogo className="w-8 h-8" />
          </div>

          <h2 className="font-black text-gray-900 text-base tracking-tight">Nova Sugestão</h2>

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
        <div className="bg-white rounded-3xl p-6 shadow-sm border border-gray-100 space-y-4 max-h-[90vh] overflow-y-auto">
          <div className="flex items-center gap-3 text-amber-600">
            <Lightbulb className="w-6 h-6" />
            <h3 className="font-bold text-base text-gray-900">Nova Sugestão</h3>
          </div>
          <p className="text-xs text-gray-600 leading-relaxed">
            Tem uma ideia para melhorar o Konexão? Queremos ouvir a sua sugestão.
          </p>

          <form onSubmit={handleSendSugestion} className="space-y-3">
            <div>
              <label className="block text-xs font-bold text-gray-700 mb-1">A sua ideia</label>
              <textarea
                value={sugestionText}
                onChange={(e) => {
                  setSugestionText(e.target.value);
                  setSugestionNotice(null);
                }}
                placeholder="Descreva a sua ideia de forma clara..."
                className={`w-full px-4 py-3 rounded-2xl bg-gray-50 border ${sugestionNotice ? 'border-red-300' : 'border-gray-200'} text-xs font-medium text-gray-800 outline-hidden h-32 resize-none`}
                required
              />
              {sugestionNotice && (
                <p className="text-[10px] font-bold text-red-500 mt-1 pl-1">{sugestionNotice}</p>
              )}
            </div>

            {sugestionSent && (
              <div className="p-3 bg-green-50 text-green-700 rounded-2xl text-xs font-bold flex items-center gap-2">
                <CheckCircle className="w-4 h-4 text-green-600" />
                <span>Sugestão enviada com sucesso! Obrigado.</span>
              </div>
            )}

            <button
              type="submit"
              disabled={isSubmitting}
              className="w-full py-3.5 px-4 rounded-2xl bg-amber-500 hover:bg-amber-600 disabled:opacity-50 text-white font-bold text-sm shadow-md shadow-amber-500/20 active:scale-98 transition-all flex items-center justify-center gap-2"
            >
              <Send className="w-4 h-4" />
              <span>{isSubmitting ? 'A enviar...' : 'Enviar Sugestão'}</span>
            </button>
          </form>
        </div>
      </main>
    </div>
  );
};
