import React, { Component, ErrorInfo, ReactNode } from 'react';
import { RefreshCw, AlertTriangle, Copy, Check } from 'lucide-react';

interface Props {
  children: ReactNode;
}

interface State {
  hasError: boolean;
  error?: Error;
  copied?: boolean;
}

export class ErrorBoundary extends Component<Props, State> {
  public state: State = {
    hasError: false,
    copied: false
  };

  public static getDerivedStateFromError(error: Error): State {
    return { hasError: true, error };
  }

  public componentDidCatch(error: Error, errorInfo: ErrorInfo) {
    console.error('ErrorBoundary caught an error:', error, errorInfo);
  }

  private handleCopy = () => {
    if (!this.state.error) return;
    const errorText = `Error: ${this.state.error.message}\n\nStack:\n${this.state.error.stack || 'No stack trace available'}`;
    navigator.clipboard.writeText(errorText)
      .then(() => {
        (this as any).setState({ copied: true });
        setTimeout(() => {
          (this as any).setState({ copied: false });
        }, 2000);
      })
      .catch((err) => {
        console.error('Failed to copy: ', err);
      });
  };

  private handleResetState = () => {
    try {
      localStorage.clear();
      sessionStorage.clear();
    } catch (e) {
      console.error(e);
    }
    this.handleReload();
  };

  private handleReload = () => {
    if ('caches' in window) {
      caches.keys().then((names) => {
        names.forEach((name) => caches.delete(name));
      });
    }
    window.location.reload();
  };

  public render() {
    if (this.state.hasError) {
      const error = this.state.error;
      const errorMessage = error?.message || 'Erro desconhecido';
      const errorStack = error?.stack || 'Nenhuma stack trace disponível';

      return (
        <div className="fixed inset-0 z-50 flex flex-col items-center justify-center bg-gray-50 p-4 md:p-6 text-center select-none overflow-y-auto">
          <div className="max-w-2xl w-full bg-white rounded-2xl p-6 md:p-8 shadow-xl border border-gray-100 flex flex-col items-center">
            <div className="w-16 h-16 bg-red-50 text-red-600 rounded-full flex items-center justify-center mb-4 shadow-sm animate-pulse">
              <AlertTriangle className="w-8 h-8 text-red-600" />
            </div>
            
            <h2 className="text-2xl font-bold text-gray-900 mb-2">Ocorreu um Imprevisto</h2>
            <p className="text-sm text-gray-600 mb-6">
              A aplicação encontrou um problema crítico. Veja os detalhes de diagnóstico abaixo:
            </p>

            {/* Error Message & Stack Trace Container */}
            <div className="w-full text-left mb-6 bg-gray-900 rounded-xl p-4 overflow-hidden border border-gray-800 flex flex-col">
              <div className="flex items-center justify-between mb-3 border-b border-gray-800 pb-2">
                <span className="text-xs font-mono text-red-400 font-semibold uppercase tracking-wider">
                  Detalhes do Erro
                </span>
                <button
                  onClick={this.handleCopy}
                  className="px-3 py-1 bg-gray-800 hover:bg-gray-700 text-gray-300 text-xs font-medium rounded-lg flex items-center gap-1.5 transition-colors cursor-pointer active:scale-95"
                >
                  {this.state.copied ? (
                    <>
                      <Check className="w-3.5 h-3.5 text-green-400" />
                      <span className="text-green-400">Copiado!</span>
                    </>
                  ) : (
                    <>
                      <Copy className="w-3.5 h-3.5" />
                      <span>Copiar erro</span>
                    </>
                  )}
                </button>
              </div>
              <div className="font-mono text-xs text-gray-300 overflow-auto max-h-60 select-text leading-relaxed whitespace-pre-wrap">
                <div className="font-semibold text-red-300 mb-2">{errorMessage}</div>
                <div className="text-gray-400 break-all">{errorStack}</div>
              </div>
            </div>

            <div className="flex flex-col sm:flex-row gap-3 w-full justify-center">
              <button
                onClick={this.handleReload}
                className="px-6 py-3 bg-indigo-600 text-white font-semibold rounded-xl shadow-md hover:bg-indigo-700 transition-all active:scale-95 flex items-center justify-center gap-2 cursor-pointer"
              >
                <RefreshCw className="w-4 h-4" />
                Recarregar Página
              </button>
              <button
                onClick={this.handleResetState}
                className="px-6 py-3 bg-gray-100 text-gray-700 font-semibold rounded-xl hover:bg-gray-200 transition-all active:scale-95 flex items-center justify-center gap-2 cursor-pointer"
              >
                Reiniciar Sessão
              </button>
            </div>
          </div>
        </div>
      );
    }

    return (this as any).props.children;
  }
}

