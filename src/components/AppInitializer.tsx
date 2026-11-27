import React, { useState, useEffect } from 'react';
import { RefreshCw } from 'lucide-react';
import { supabase } from '../utils/supabase';
import { KonexaoLogo } from './ui/KonexaoLogo';

export const AppInitializer = ({ children }: { children: React.ReactNode }) => {
  const [isReady, setIsReady] = useState(false);
  const [showSlowMessage, setShowSlowMessage] = useState(false);
  const [isRetrying, setIsRetrying] = useState(false);
  const [progress, setProgress] = useState(30);

  const initSessionCheck = async () => {
    try {
      // Non-blocking quick check: max 1.5s
      await Promise.race([
        supabase.auth.getSession().catch(() => null),
        new Promise((resolve) => setTimeout(resolve, 1500))
      ]);
    } catch {
      // Ignore network errors on launch
    } finally {
      setProgress(100);
      setIsReady(true);
    }
  };

  useEffect(() => {
    let isMounted = true;

    const interval = setInterval(() => {
      setProgress((prev) => (prev < 90 ? prev + 15 : prev));
    }, 150);

    const timer = setTimeout(() => {
      if (isMounted && !isReady) {
        setShowSlowMessage(true);
      }
    }, 6000);

    initSessionCheck();

    return () => {
      isMounted = false;
      clearInterval(interval);
      clearTimeout(timer);
    };
  }, []);

  const handleRetry = async () => {
    setIsRetrying(true);
    setShowSlowMessage(false);
    setProgress(30);
    await initSessionCheck();
    setIsRetrying(false);
  };


  if (!isReady) {
    return (
      <div className="fixed inset-0 z-50 flex flex-col items-center justify-center bg-white p-6 select-none">
        <div className="flex flex-col items-center gap-3">
          <div className="relative flex items-center justify-center animate-pulse drop-shadow-md">
            <KonexaoLogo size={80} />
          </div>
          <span className="font-black text-2xl text-gray-900 tracking-tight">Konexão</span>

          {/* Barra de processamento por baixo do logotipo */}
          <div className="w-48 h-1.5 bg-gray-100 rounded-full overflow-hidden mt-1 shadow-inner relative">
            <div 
              className="h-full bg-gradient-to-r from-indigo-500 via-purple-500 to-indigo-600 rounded-full transition-all duration-300 ease-out"
              style={{ width: `${progress}%` }}
            />
          </div>
          <span className="text-xs font-medium text-gray-400 animate-pulse mt-0.5">
            A carregar dados do sistema...
          </span>
        </div>

        {showSlowMessage && (
          <div className="mt-8 flex flex-col items-center gap-3 text-center max-w-xs animate-fade-in">
            <p className="text-xs text-gray-600 font-medium leading-relaxed">
              O carregamento está a demorar mais do que o habitual. Verifique a sua ligação à internet.
            </p>
            <button
              onClick={handleRetry}
              disabled={isRetrying}
              className="px-5 py-2.5 bg-indigo-600 hover:bg-indigo-700 active:scale-95 text-white text-xs font-bold rounded-xl shadow-sm transition-all flex items-center gap-2 disabled:opacity-50 cursor-pointer"
            >
              <RefreshCw className={`w-3.5 h-3.5 ${isRetrying ? 'animate-spin' : ''}`} />
              <span>{isRetrying ? 'A tentar novamente...' : 'Tentar novamente'}</span>
            </button>
          </div>
        )}
      </div>
    );
  }

  return <>{children}</>;
};



