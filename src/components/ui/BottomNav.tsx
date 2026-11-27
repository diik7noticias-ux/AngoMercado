import React from 'react';
import { Plus } from 'lucide-react';

interface BottomNavProps {
  activeTab: 'mercado' | 'comunidade' | 'mundo' | 'conversas';
  setActiveTab?: (tab: 'mercado' | 'comunidade' | 'mundo' | 'conversas') => void;
  onPlusClick: () => void;
  isVisible?: boolean;
}

export const BottomNav: React.FC<BottomNavProps> = ({
  activeTab,
  onPlusClick,
  isVisible = true
}) => {
  if (!isVisible) return null;

  const getTooltip = () => {
    switch (activeTab) {
      case 'mundo':
        return 'Criar publicação no Mundo';
      case 'comunidade':
        return 'Publicar / Câmera / Em Direto';
      case 'mercado':
        return 'Vender / Procurar no Mercado';
      case 'conversas':
        return 'Enviar Mensagem / Ligar';
      default:
        return 'Nova ação';
    }
  };

  return (
    <div className="fixed bottom-0 left-0 right-0 z-40 flex items-center justify-center pointer-events-none px-4 pb-3 pt-2">
      <button
        onClick={onPlusClick}
        className="pointer-events-auto w-13 h-13 rounded-full bg-indigo-500 hover:bg-indigo-600 text-white flex items-center justify-center shadow-xl shadow-indigo-500/35 active:scale-95 hover:scale-105 transition-all cursor-pointer focus:outline-hidden"
        title={getTooltip()}
        aria-label={getTooltip()}
      >
        <Plus className="w-7 h-7 stroke-[3] transition-transform duration-300" />
      </button>
    </div>
  );
};

