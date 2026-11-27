import React from 'react';
import { User } from '../../types';
import { ShoppingBag, Users, Globe, MessageCircle } from 'lucide-react';
import { KonexaoLogo } from './KonexaoLogo';
import { useAppStore } from '../../store';

interface NavbarProps {
  activeTab: 'mercado' | 'comunidade' | 'mundo' | 'conversas';
  setActiveTab: (tab: 'mercado' | 'comunidade' | 'mundo' | 'conversas') => void;
  currentUser: User | null;
  onOpenDrawer: () => void;
  unreadNotificationsCount?: number;
  unreadMundoCount?: number;
  unreadComunidadeCount?: number;
  unreadMercadoCount?: number;
  unreadConversasCount?: number;
}

export const Navbar: React.FC<NavbarProps> = ({
  activeTab,
  setActiveTab,
  currentUser,
  onOpenDrawer,
  unreadNotificationsCount,
  unreadMundoCount = 0,
  unreadComunidadeCount = 0,
  unreadMercadoCount = 0,
  unreadConversasCount = 0
}) => {
  const loadingTab = useAppStore((state) => state.loadingTab);

  return (
    <header className="fixed top-0 left-0 right-0 z-40 bg-white/85 backdrop-blur-xl border-b border-gray-100 shadow-xs transition-all">
      <div className="max-w-md mx-auto px-2 h-16 flex items-center">
        <nav className="w-full grid grid-cols-5 items-start pt-2 gap-1 text-center">
          {/* Mercado */}
          <button
            onClick={() => setActiveTab('mercado')}
            className={`uppercase tracking-wider transition-all flex flex-col items-center justify-center min-w-[44px] min-h-[44px] active:scale-95 transition-transform duration-100 ${
              activeTab === 'mercado'
                ? 'text-indigo-600 font-black'
                : 'text-gray-600 hover:text-gray-800'
            }`}
          >
            <div className="relative flex items-center justify-center">
              <ShoppingBag className={`w-5 h-5 md:hidden mx-auto transition-all duration-200 ${loadingTab === 'mercado' ? 'opacity-20 scale-75' : ''}`} />
              <span className={`hidden md:inline text-[10px] sm:text-[11px] truncate px-1 py-1 transition-all duration-200 ${loadingTab === 'mercado' ? 'opacity-20' : ''}`}>Mercado</span>
              {loadingTab === 'mercado' && (
                <div className="absolute inset-0 flex items-center justify-center pointer-events-none">
                  <svg className="w-6 h-6 animate-spin text-indigo-600" viewBox="0 0 24 24" fill="none">
                    <circle className="opacity-20" cx="12" cy="12" r="10" stroke="currentColor" strokeWidth="2.5"></circle>
                    <path className="opacity-80" fill="currentColor" d="M4 12a8 8 0 018-8V0C5.373 0 0 5.373 0 12h4zm2 5.291A7.962 7.962 0 014 12H0c0 3.042 1.135 5.824 3 7.938l3-2.647z"></path>
                  </svg>
                </div>
              )}
              {unreadMercadoCount > 0 && activeTab !== 'mercado' && !loadingTab && (
                <span className="bg-red-500 text-white text-[7px] rounded-full w-3.5 h-3.5 flex items-center justify-center absolute -top-1 -right-1 font-black z-10 shadow-xs">
                  {unreadMercadoCount > 9 ? '9+' : unreadMercadoCount}
                </span>
              )}
            </div>
            <span className="text-[8px] md:hidden mt-0.5 truncate max-w-full font-bold">Mercado</span>
          </button>

          {/* Comunidade */}
          <button
            onClick={() => setActiveTab('comunidade')}
            className={`uppercase tracking-wider transition-all flex flex-col items-center justify-center min-w-[44px] min-h-[44px] active:scale-95 transition-transform duration-100 ${
              activeTab === 'comunidade'
                ? 'text-indigo-600 font-black'
                : 'text-gray-600 hover:text-gray-800'
            }`}
          >
            <div className="relative flex items-center justify-center">
              <Users className={`w-5 h-5 md:hidden mx-auto transition-all duration-200 ${loadingTab === 'comunidade' ? 'opacity-20 scale-75' : ''}`} />
              <span className={`hidden md:inline text-[10px] sm:text-[11px] truncate px-1 py-1 transition-all duration-200 ${loadingTab === 'comunidade' ? 'opacity-20' : ''}`}>Comunidade</span>
              {loadingTab === 'comunidade' && (
                <div className="absolute inset-0 flex items-center justify-center pointer-events-none">
                  <svg className="w-6 h-6 animate-spin text-indigo-600" viewBox="0 0 24 24" fill="none">
                    <circle className="opacity-20" cx="12" cy="12" r="10" stroke="currentColor" strokeWidth="2.5"></circle>
                    <path className="opacity-80" fill="currentColor" d="M4 12a8 8 0 018-8V0C5.373 0 0 5.373 0 12h4zm2 5.291A7.962 7.962 0 014 12H0c0 3.042 1.135 5.824 3 7.938l3-2.647z"></path>
                  </svg>
                </div>
              )}
              {unreadComunidadeCount > 0 && activeTab !== 'comunidade' && !loadingTab && (
                <span className="bg-red-500 text-white text-[7px] rounded-full w-3.5 h-3.5 flex items-center justify-center absolute -top-1 -right-1 font-black z-10 shadow-xs">
                  {unreadComunidadeCount > 9 ? '9+' : unreadComunidadeCount}
                </span>
              )}
            </div>
            <span className="text-[8px] md:hidden mt-0.5 truncate max-w-full font-bold">Comunidade</span>
          </button>

          {/* Profile Photo Circular Icon */}
          <div className="flex justify-center items-center">
            <button
              onClick={onOpenDrawer}
              className="relative flex-shrink-0 group focus:outline-hidden flex flex-col items-center min-w-[44px] min-h-[44px] active:scale-95 transition-transform duration-100"
              title="Abrir menu do perfil"
            >
              <div className="relative group-hover:scale-105 transition-transform">
                {currentUser?.profilePhotoUrl ? (
                  <div className="relative w-9 h-9 sm:w-10 sm:h-10">
                    <img
                      src={currentUser.profilePhotoUrl}
                      alt={currentUser.fullName || 'Perfil'}
                      className="w-9 h-9 sm:w-10 sm:h-10 rounded-full object-cover border-2 border-indigo-500 shadow-xs"
                      onError={(e) => {
                        // Fallback if image fails to load
                        (e.target as HTMLElement).style.display = 'none';
                        const parent = (e.target as HTMLElement).parentElement;
                        if (parent) {
                          const logo = parent.querySelector('.fallback-logo');
                          if (logo) (logo as HTMLElement).style.display = 'block';
                        }
                      }}
                    />
                    <div className="fallback-logo hidden">
                      <KonexaoLogo className="w-9 h-9 sm:w-10 sm:h-10" />
                    </div>
                  </div>
                ) : (
                  <KonexaoLogo className="w-9 h-9 sm:w-10 sm:h-10" />
                )}
              </div>
            </button>
          </div>

          {/* Mundo */}
          <button
            onClick={() => setActiveTab('mundo')}
            className={`uppercase tracking-wider transition-all flex flex-col items-center justify-center min-w-[44px] min-h-[44px] active:scale-95 transition-transform duration-100 ${
              activeTab === 'mundo'
                ? 'text-indigo-600 font-black'
                : 'text-gray-600 hover:text-gray-800'
            }`}
          >
            <div className="relative flex items-center justify-center">
              <Globe className={`w-5 h-5 md:hidden mx-auto transition-all duration-200 ${loadingTab === 'mundo' ? 'opacity-20 scale-75' : ''}`} />
              <span className={`hidden md:inline text-[10px] sm:text-[11px] truncate px-1 py-1 transition-all duration-200 ${loadingTab === 'mundo' ? 'opacity-20' : ''}`}>Mundo</span>
              {loadingTab === 'mundo' && (
                <div className="absolute inset-0 flex items-center justify-center pointer-events-none">
                  <svg className="w-6 h-6 animate-spin text-indigo-600" viewBox="0 0 24 24" fill="none">
                    <circle className="opacity-20" cx="12" cy="12" r="10" stroke="currentColor" strokeWidth="2.5"></circle>
                    <path className="opacity-80" fill="currentColor" d="M4 12a8 8 0 018-8V0C5.373 0 0 5.373 0 12h4zm2 5.291A7.962 7.962 0 014 12H0c0 3.042 1.135 5.824 3 7.938l3-2.647z"></path>
                  </svg>
                </div>
              )}
              {unreadMundoCount > 0 && activeTab !== 'mundo' && !loadingTab && (
                <span className="bg-red-500 text-white text-[7px] rounded-full w-3.5 h-3.5 flex items-center justify-center absolute -top-1 -right-1 font-black z-10 shadow-xs">
                  {unreadMundoCount > 9 ? '9+' : unreadMundoCount}
                </span>
              )}
            </div>
            <span className="text-[8px] md:hidden mt-0.5 truncate max-w-full font-bold">Mundo</span>
          </button>

          {/* Conversas */}
          <button
            onClick={() => setActiveTab('conversas')}
            className={`uppercase tracking-wider transition-all flex flex-col items-center justify-center min-w-[44px] min-h-[44px] active:scale-95 transition-transform duration-100 ${
              activeTab === 'conversas'
                ? 'text-indigo-600 font-black'
                : 'text-gray-600 hover:text-gray-800'
            }`}
          >
            <div className="relative flex items-center justify-center">
              <MessageCircle className={`w-5 h-5 md:hidden mx-auto transition-all duration-200 ${loadingTab === 'conversas' ? 'opacity-20 scale-75' : ''}`} />
              <span className={`hidden md:inline text-[10px] sm:text-[11px] truncate px-1 py-1 transition-all duration-200 ${loadingTab === 'conversas' ? 'opacity-20' : ''}`}>Conversas</span>
              {loadingTab === 'conversas' && (
                <div className="absolute inset-0 flex items-center justify-center pointer-events-none">
                  <svg className="w-6 h-6 animate-spin text-indigo-600" viewBox="0 0 24 24" fill="none">
                    <circle className="opacity-20" cx="12" cy="12" r="10" stroke="currentColor" strokeWidth="2.5"></circle>
                    <path className="opacity-80" fill="currentColor" d="M4 12a8 8 0 018-8V0C5.373 0 0 5.373 0 12h4zm2 5.291A7.962 7.962 0 014 12H0c0 3.042 1.135 5.824 3 7.938l3-2.647z"></path>
                  </svg>
                </div>
              )}
              {unreadConversasCount > 0 && activeTab !== 'conversas' && !loadingTab && (
                <span className="bg-red-500 text-white text-[7px] rounded-full w-3.5 h-3.5 flex items-center justify-center absolute -top-1 -right-1 font-black z-10 shadow-xs">
                  {unreadConversasCount > 9 ? '9+' : unreadConversasCount}
                </span>
              )}
            </div>
            <span className="text-[8px] md:hidden mt-0.5 truncate max-w-full font-bold">Conversas</span>
          </button>
        </nav>
      </div>
    </header>
  );
};

