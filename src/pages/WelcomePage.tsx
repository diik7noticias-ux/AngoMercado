import { useNavigate } from "react-router-dom";
import React, { useState, useEffect } from 'react';
import { Globe, Download, Shield } from 'lucide-react';
import { LanguageLocale } from '../types';
import { KonexaoLogo } from '../components/ui/KonexaoLogo';

interface WelcomePageProps {
  onNavigateLogin?: () => void;
  onNavigateRegister?: () => void;
  onOpenPrivacy?: () => void;
  currentLocale?: LanguageLocale;
  onChangeLocale?: (locale: LanguageLocale) => void;
  onGuestLogin?: () => void;
}

const BG_IMAGES = [
  'https://images.unsplash.com/photo-1529156069898-49953e39b3ac?w=1600&auto=format&fit=crop', // Diverse friends
  'https://images.unsplash.com/photo-1511632765486-a01980e01a18?w=1600&auto=format&fit=crop', // Community group
  'https://images.unsplash.com/photo-1522202176988-66273c2fd55f?w=1600&auto=format&fit=crop', // Global collaboration
  'https://images.unsplash.com/photo-1573496359142-b8d87734a5a2?w=1600&auto=format&fit=crop', // Diverse people
  'https://images.unsplash.com/photo-1531206715517-5c0ba140b2b8?w=1600&auto=format&fit=crop'  // Smiling team
];

export const WelcomePage: React.FC<WelcomePageProps> = ({
  onNavigateLogin,
  onNavigateRegister,
  onOpenPrivacy,
  currentLocale = 'Português',
  onChangeLocale,
  onGuestLogin
}) => {
  interface CountryStat {
    countryId: string;
    countryName: string;
    count: number;
    capital: string;
  }

  const navigate = useNavigate();
  const handleLogin = onNavigateLogin || (() => navigate('/login'));
  const handleRegister = onNavigateRegister || (() => navigate('/register'));
  const [bgIndex, setBgIndex] = useState(() => Math.floor(Math.random() * BG_IMAGES.length));
  const [showLanguageModal, setShowLanguageModal] = useState(false);
  const [deferredPrompt, setDeferredPrompt] = useState<any>(null);
  const [countryStats, setCountryStats] = useState<CountryStat[]>([]);

  const getPreviousMonthName = () => {
    const date = new Date();
    date.setMonth(date.getMonth() - 1);
    const months = [
      'Janeiro', 'Fevereiro', 'Março', 'Abril', 'Maio', 'Junho',
      'Julho', 'Agosto', 'Setembro', 'Outubro', 'Novembro', 'Dezembro'
    ];
    return months[date.getMonth()];
  };

  const previousMonth = getPreviousMonthName();

  useEffect(() => {
    fetch('/api/stats/countries')
      .then((res) => {
        if (res.ok) return res.json();
        throw new Error('Error fetching stats');
      })
      .then((data) => {
        if (Array.isArray(data)) {
          setCountryStats(data);
        }
      })
      .catch((err) => console.error('Stats fetch error:', err));
  }, []);

  useEffect(() => {
    const timer = setInterval(() => {
      setBgIndex((prev) => {
        let next = Math.floor(Math.random() * BG_IMAGES.length);
        if (next === prev) next = (prev + 1) % BG_IMAGES.length;
        return next;
      });
    }, 4500);
    return () => clearInterval(timer);
  }, []);

  useEffect(() => {
    const handler = (e: any) => {
      e.preventDefault();
      setDeferredPrompt(e);
    };
    window.addEventListener('beforeinstallprompt', handler);
    return () => window.removeEventListener('beforeinstallprompt', handler);
  }, []);

  const handleInstallApp = () => {
    if (deferredPrompt) {
      deferredPrompt.prompt();
    } else {
      alert('PWA Konexão: Adicione este app ao seu ecrã principal usando o menu do seu navegador!');
    }
  };

  return (
    <div className="relative min-h-screen flex flex-col justify-between overflow-hidden bg-gray-900 text-gray-900 select-none pb-4">
      {/* Background image slideshow with smooth opacity transitions */}
      {BG_IMAGES.map((imgUrl, idx) => (
        <div
          key={imgUrl}
          className={`absolute inset-0 bg-cover bg-center transition-opacity duration-1000 ${
            idx === bgIndex ? 'opacity-35 scale-105' : 'opacity-0 scale-100'
          }`}
          style={{ backgroundImage: `url('${imgUrl}')` }}
        />
      ))}
      <div className="absolute inset-0 bg-black/40 pointer-events-none z-10" />
      <div className="absolute inset-0 bg-gradient-to-b from-white/95 via-white/85 to-white/95" />

      {/* Fixed Topbar */}
      <header className="fixed top-0 left-0 right-0 z-40 bg-white/70 backdrop-blur-xl border-b border-gray-100 px-4 h-16 flex items-center justify-between max-w-md mx-auto w-full shadow-xs">
        <div className="flex items-center gap-2 flex-1">
          <KonexaoLogo size={38} />
          <span className="font-black text-2xl tracking-tight text-gray-900">Konexão</span>
        </div>

        <div className="flex items-center gap-2">
          <button
            onClick={() => setShowLanguageModal(true)}
            className="p-2.5 rounded-xl bg-gray-100 hover:bg-gray-200 text-gray-700 flex items-center gap-1.5 text-xs font-bold transition-colors"
            title="Escolher idioma"
          >
            <Globe className="w-4 h-4 text-indigo-500" />
            <span className="hidden sm:inline">{currentLocale}</span>
          </button>

          <button
            onClick={handleInstallApp}
            className="px-3 py-2 rounded-xl bg-indigo-50 text-indigo-600 hover:bg-indigo-100 flex items-center gap-1.5 text-xs font-bold transition-colors"
          >
            <Download className="w-4 h-4" />
            <span className="text-xs">Instalar app</span>
          </button>
        </div>
      </header>

      {/* Fixed Action Strip below topbar */}
      <div className="relative z-20 max-w-md mx-auto w-full px-4 pt-20 space-y-2">
        <div className="grid grid-cols-2 gap-3 p-1.5 bg-white/90 backdrop-blur-md rounded-2xl border border-gray-100 shadow-sm">
          <button
            onClick={handleRegister}
            className="py-3 px-4 rounded-xl bg-indigo-500 hover:bg-indigo-600 text-white font-bold text-sm shadow-md shadow-indigo-500/20 active:scale-95 transition-all text-center"
          >
            Criar Conta
          </button>
          <button
            onClick={handleLogin}
            className="py-3 px-4 rounded-xl bg-gray-100 hover:bg-gray-200 text-gray-800 font-bold text-sm active:scale-95 transition-all text-center"
          >
            Entrar
          </button>
        </div>
        <button
          onClick={onGuestLogin || (() => navigate('/'))}
          className="w-full py-2.5 px-4 rounded-2xl bg-white/90 hover:bg-white text-indigo-600 font-bold text-xs border border-indigo-100 shadow-xs active:scale-95 transition-all text-center cursor-pointer"
        >
          Explorar com Acesso Livre →
        </button>
      </div>

      {/* Center Welcome Content */}
      <main className="relative z-20 max-w-md mx-auto w-full px-5 py-6 my-auto flex flex-col items-center text-center">
        <div className="inline-flex items-center gap-2 px-3.5 py-1.5 rounded-full bg-indigo-50 text-indigo-600 text-xs font-bold mb-4 border border-indigo-100 shadow-xs">
          <span className="w-2 h-2 rounded-full bg-green-500 animate-pulse" />
          Mais de 12.000 pessoas ativas esta semana
        </div>

        <h1 className="font-black text-3xl sm:text-4xl text-gray-900 tracking-tight leading-tight mb-3">
          Esteja Konectado ao mundo.
        </h1>

        <p className="text-gray-600 text-sm leading-relaxed mb-6 max-w-sm">
          Junta-te a milhares de pessoas que já conversam, fazem negócios e partilham o que importa.
        </p>

        {/* Growth Indicator by Countries (Top 3 Países com mais utilizadores) */}
        {countryStats.length > 0 && (
          <div className="w-full bg-white/95 backdrop-blur-md rounded-3xl p-5 border border-gray-100 shadow-xl text-left">
            <div className="flex items-center justify-between mb-3.5">
              <span className="font-bold text-xs uppercase tracking-wider text-indigo-600">
                Países com mais utilizadores online em {previousMonth}
              </span>
              <span className="text-[10px] bg-indigo-50 text-indigo-700 font-extrabold px-2 py-0.5 rounded-full">
                Ranking
              </span>
            </div>

            <div className="space-y-3">
              {countryStats.map((stat, idx) => {
                const colors = ['bg-indigo-500', 'bg-indigo-400', 'bg-indigo-300'];
                const maxCount = Math.max(...countryStats.map(s => s.count), 1);
                const percent = Math.round((stat.count / maxCount) * 100);
                return (
                  <div key={stat.countryId}>
                    <div className="flex justify-between text-xs font-bold text-gray-800 mb-1">
                      <span className="flex items-center gap-1.5">
                        <span className={`w-4 h-4 rounded-full ${colors[idx] || 'bg-indigo-200'} text-white text-[10px] font-black flex items-center justify-center`}>
                          {idx + 1}
                        </span>
                        {stat.countryName}
                      </span>
                      <span className="text-indigo-600 font-extrabold">
                        {stat.count} {stat.count === 1 ? 'utilizador' : 'utilizadores'}
                      </span>
                    </div>
                    <div className="w-full bg-gray-100 h-2.5 rounded-full overflow-hidden">
                      <div className={`${colors[idx] || 'bg-indigo-200'} h-full rounded-full`} style={{ width: `${percent}%` }} />
                    </div>
                  </div>
                );
              })}
            </div>
          </div>
        )}
      </main>

      {/* Footer */}
      <footer className="relative z-20 py-3.5 px-6 border-t border-gray-100 bg-white/80 backdrop-blur-md flex items-center justify-between max-w-md mx-auto w-full text-xs text-gray-600">
        <button
          onClick={() => navigate('/privacidade')}
          className="hover:text-indigo-600 transition-colors flex items-center gap-1 font-medium"
        >
          <Shield className="w-3.5 h-3.5 text-indigo-500" />
          <span>Política de Privacidade</span>
        </button>
        <span className="font-bold text-gray-600">Diik7</span>
      </footer>

      {/* Language Modal */}
      {showLanguageModal && (
        <div className="fixed inset-0 z-50 flex items-center justify-center p-4 bg-black/50 backdrop-blur-sm">
          <div className="bg-white rounded-[40px] p-6 max-w-sm w-full shadow-2xl animate-in zoom-in-95">
            <h3 className="font-bold text-lg text-gray-900 mb-4 text-center">Escolha o Idioma</h3>
            <div className="space-y-2">
              {(['Português', 'English', 'Français'] as LanguageLocale[]).map((loc) => (
                <button
                  key={loc}
                  onClick={() => {
                    if (onChangeLocale) onChangeLocale(loc);
                    setShowLanguageModal(false);
                  }}
                  className={`w-full py-3 px-4 rounded-2xl font-bold text-sm text-left transition-all ${
                    currentLocale === loc
                      ? 'bg-indigo-500 text-white shadow-md'
                      : 'bg-gray-100 text-gray-800 hover:bg-gray-200'
                  }`}
                >
                  {loc}
                </button>
              ))}
            </div>
            <button
              onClick={() => setShowLanguageModal(false)}
              className="mt-4 w-full py-2.5 text-xs text-gray-600 font-bold hover:text-gray-800"
            >
              Cancelar
            </button>
          </div>
        </div>
      )}
    </div>
  );
};
