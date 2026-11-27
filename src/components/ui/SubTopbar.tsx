import React, { useState, useEffect, useRef } from 'react';
import { Search, FileText, Bell, X, Maximize2 } from 'lucide-react';
import { useAppStore } from '../../store';

interface SubTopbarProps {
  activeTab: 'mercado' | 'comunidade' | 'mundo' | 'conversas';
  onSearch: (query: string) => void;
  onMyPostsClick: () => void;
  onNotificationsClick: () => void;
  unreadNotificationsCount?: number;
  initialQuery?: string;
}

export const SubTopbar: React.FC<SubTopbarProps> = ({
  activeTab,
  onSearch,
  onMyPostsClick,
  onNotificationsClick,
  unreadNotificationsCount = 0,
  initialQuery = ''
}) => {
  const [isExpanded, setIsExpanded] = useState(false);
  const setSearchQuery = useAppStore((state) => state.setSearchQuery);
  const globalSearchQuery = useAppStore((state) => state.searchQuery);
  const setIsImmersiveMode = useAppStore((state) => state.setIsImmersiveMode);
  const [localQuery, setLocalQuery] = useState(initialQuery || globalSearchQuery);
  const inputRef = useRef<HTMLInputElement>(null);
  const containerRef = useRef<HTMLDivElement>(null);

  useEffect(() => {
    setLocalQuery(initialQuery || globalSearchQuery);
  }, [initialQuery, globalSearchQuery]);

  // Click outside listener to collapse search bar
  useEffect(() => {
    const handleClickOutside = (event: MouseEvent) => {
      if (containerRef.current && !containerRef.current.contains(event.target as Node)) {
        setIsExpanded(false);
      }
    };

    document.addEventListener('mousedown', handleClickOutside);
    return () => {
      document.removeEventListener('mousedown', handleClickOutside);
    };
  }, []);

  const getPlaceholder = () => {
    switch (activeTab) {
      case 'mundo':
        return 'Pesquisar...';
      case 'comunidade':
        return 'Comunidade...';
      case 'mercado':
        return 'Mercado...';
      case 'conversas':
        return 'Conversas...';
      default:
        return 'Pesquisar...';
    }
  };

  const handleExecuteSearch = () => {
    setSearchQuery(localQuery);
    onSearch(localQuery);
  };

  const handleKeyDown = (e: React.KeyboardEvent<HTMLInputElement>) => {
    if (e.key === 'Enter') {
      handleExecuteSearch();
    } else if (e.key === 'Escape') {
      handleClose();
    }
  };

  const handleClose = () => {
    setIsExpanded(false);
    setLocalQuery('');
    setSearchQuery('');
    onSearch('');
  };

  return (
    <div className="fixed top-16 left-0 right-0 z-30 bg-white/80 backdrop-blur-md border-b border-gray-100 shadow-2xs">
      <div className="max-w-md mx-auto px-2.5 h-12 flex items-center justify-between gap-1 relative">
        
        {/* Esquerda: Minhas Publicações (only shown when search is not expanded) */}
        {!isExpanded && (
          <button
            onClick={onMyPostsClick}
            className="group flex flex-col items-center justify-center gap-0.5 px-0.5 py-1 rounded-lg text-gray-500 hover:text-indigo-600 transition-colors cursor-pointer w-12 shrink-0"
            title="Minhas Publicações"
          >
            <FileText className="w-3.5 h-3.5 text-gray-500 group-hover:text-indigo-600 transition-colors" />
            <span className="text-[7.5px] font-extrabold tracking-tight text-gray-500 group-hover:text-indigo-600 text-center leading-none whitespace-nowrap">
              Publicações
            </span>
          </button>
        )}

        {/* Centro: Barra de Pesquisa */}
        <div
          ref={containerRef}
          className={`relative transition-all duration-300 flex items-center ${
            isExpanded ? 'w-full animate-in fade-in duration-200' : 'flex-1 min-w-0'
          }`}
        >
          <div className="relative w-full flex items-center">
            <input
              ref={inputRef}
              type="text"
              value={localQuery}
              onChange={(e) => setLocalQuery(e.target.value)}
              onFocus={() => setIsExpanded(true)}
              onKeyDown={handleKeyDown}
              placeholder={getPlaceholder()}
              className="w-full pl-7 pr-16 py-1.5 bg-gray-50 hover:bg-gray-100/80 focus:bg-white rounded-xl text-[11px] font-semibold border border-gray-200 focus:border-indigo-500 outline-hidden transition-all text-gray-800 placeholder:text-gray-500"
            />
            {/* Search icon left */}
            <Search className="w-3 h-3 text-gray-400 absolute left-2.5 top-1/2 -translate-y-1/2 pointer-events-none" />

            {/* In expanded mode: Action icons right */}
            {isExpanded && (
              <div className="absolute right-1 top-1/2 -translate-y-1/2 flex items-center gap-0.5 bg-white/90 rounded-lg pl-1 pr-0.5 py-0.5">
                <button
                  onClick={() => {
                    setLocalQuery('');
                    setSearchQuery('');
                    onSearch('');
                    inputRef.current?.focus();
                  }}
                  className="p-1 text-gray-400 hover:text-gray-600 hover:bg-gray-100 rounded-full transition-colors cursor-pointer"
                  title="Limpar"
                >
                  <X className="w-3 h-3" />
                </button>
                {/* Lupa clicável para executar a pesquisa */}
                <button
                  onClick={handleExecuteSearch}
                  className="p-1 bg-indigo-500 hover:bg-indigo-600 text-white rounded-md transition-colors flex items-center justify-center cursor-pointer shadow-2xs"
                  title="Pesquisar"
                >
                  <Search className="w-3 h-3" />
                </button>
              </div>
            )}
          </div>
        </div>

        {/* Direita: Notificações (only shown when search is not expanded) */}
        {!isExpanded && (
          <button
            onClick={onNotificationsClick}
            className="group flex flex-col items-center justify-center gap-0.5 px-0.5 py-1 rounded-lg text-gray-500 hover:text-indigo-600 transition-colors cursor-pointer w-12 shrink-0 relative"
            title="Notificações"
          >
            <div className="relative">
              <Bell className="w-3.5 h-3.5 text-gray-500 group-hover:text-indigo-600 transition-colors" />
              {unreadNotificationsCount > 0 && (
                <span className="bg-red-500 text-white text-[7px] font-black rounded-full min-w-[12px] h-3 px-0.5 flex items-center justify-center absolute -top-1 -right-1 shadow-xs leading-none">
                  {unreadNotificationsCount > 99 ? '99+' : unreadNotificationsCount}
                </span>
              )}
            </div>
            <span className="text-[7.5px] font-extrabold tracking-tight text-gray-500 group-hover:text-indigo-600 text-center leading-none whitespace-nowrap">
              Notificações
            </span>
          </button>
        )}

        {/* Direita: Maximizar Modo Imersivo (only shown in comunidade and when search is not expanded) */}
        {!isExpanded && activeTab === 'comunidade' && (
          <button
            onClick={() => setIsImmersiveMode(true)}
            className="group flex flex-col items-center justify-center gap-0.5 px-0.5 py-1 rounded-lg text-gray-500 hover:text-indigo-600 transition-colors cursor-pointer w-12 shrink-0 relative"
            title="Ecrã Inteiro (Modo Imersivo)"
          >
            <Maximize2 className="w-3.5 h-3.5 text-gray-500 group-hover:text-indigo-600 transition-colors" />
            <span className="text-[7.5px] font-extrabold tracking-tight text-gray-500 group-hover:text-indigo-600 text-center leading-none whitespace-nowrap">
              Ecrã Cheio
            </span>
          </button>
        )}

      </div>
    </div>
  );
};


