import { setStoredCurrentUser, getStoredCurrentUser } from '../services/userService';
import { useNavigate } from "react-router-dom";
import { apiFetch, parseResponse } from "../utils/api";
import React, { useState, useEffect } from 'react';
import { ArrowLeft, Shield, KeyRound, AlertCircle, Users, Loader2 } from 'lucide-react';
import bcrypt from 'bcryptjs';
import { User } from '../types';

import { KonexaoLogo } from '../components/ui/KonexaoLogo';

interface LoginPageProps {
  onLoginSuccess: (user: User) => void;
  onNavigateRegister?: () => void;
  onNavigateWelcome?: () => void;
  onOpenPrivacy: () => void;
}

export const LoginPage: React.FC<LoginPageProps> = ({
  onLoginSuccess,
  onNavigateRegister,
  onNavigateWelcome,
  onOpenPrivacy
}) => {
  const navigate = useNavigate();
  const [activeUsersCount, setActiveUsersCount] = useState<number>(12480);
  const [phone, setPhone] = useState('');
  const [pin, setPin] = useState('');
  const [errorMsg, setErrorMsg] = useState('');
  const [isLoading, setIsLoading] = useState(false);

  // Recovery Modal State
  const [showRecoveryModal, setShowRecoveryModal] = useState(false);
  const [recoveryStep, setRecoveryStep] = useState<1 | 2 | 3>(1);
  const [recoveryPhone, setRecoveryPhone] = useState('');
  const [recoveryAnswer, setRecoveryAnswer] = useState('');
  const [newPin, setNewPin] = useState('');
  const [confirmNewPin, setConfirmNewPin] = useState('');
  const [recoveryToken, setRecoveryToken] = useState('');
  const [recoveryError, setRecoveryError] = useState('');
  const [recoverySuccess, setRecoverySuccess] = useState('');

  useEffect(() => {
    apiFetch('/api/users/count')
      .then((res) => res.json())
      .then((data) => {
        if (data?.count) setActiveUsersCount(data.count);
      })
      .catch(() => {});
  }, []);

  const handleLogin = async (e: React.FormEvent) => {
    e.preventDefault();
    setErrorMsg('');

    if (!phone || !pin) {
      setErrorMsg('Por favor, preencha o contacto e o PIN de 6 dígitos.');
      return;
    }

    if (pin.length !== 6) {
      setErrorMsg('O PIN deve conter exatamente 6 dígitos.');
      return;
    }

    setIsLoading(true);

    try {
      const res = await apiFetch('/api/auth/login', {
        method: 'POST',
        headers: { 'Content-Type': 'application/json' },
        body: JSON.stringify({ phone, pin })
      });

      const data = await parseResponse(res);

      if (!res.ok) {
        setErrorMsg(data.error || 'Erro ao efetuar login.');
        setIsLoading(false);
        return;
      }

      if (data.token) { localStorage.setItem('auth_token', data.token); }
      setStoredCurrentUser(data.user);
      onLoginSuccess(data.user);
    } catch (err: any) {
      let msg = err?.message || 'Erro de ligação ao servidor.';
      if (msg.includes('JSON') || msg.includes('Unexpected token') || msg.includes('SyntaxError')) {
        msg = 'Não foi possível comunicar com o servidor. Por favor, tente novamente mais tarde.';
      }
      setErrorMsg(msg);
    } finally {
      setIsLoading(false);
    }
  };

  const handleRecoveryStep1 = async (e: React.FormEvent) => {
    e.preventDefault();
    setRecoveryError('');
    setRecoverySuccess('');

    if (!recoveryPhone) {
      setRecoveryError('Introduza o seu contacto de telefone.');
      return;
    }

    try {
      setIsLoading(true);
      const res = await apiFetch('/api/auth/recover/step1', {
        method: 'POST',
        headers: { 'Content-Type': 'application/json' },
        body: JSON.stringify({ phone: recoveryPhone })
      });
      const data = await res.json();
      if (!res.ok) {
        throw new Error(data.error || 'Número não encontrado.');
      }
      setRecoveryStep(2);
    } catch (err: any) {
      setRecoveryError(err.message || 'Erro ao verificar número.');
    } finally {
      setIsLoading(false);
    }
  };

  const handleRecoveryStep2 = async (e: React.FormEvent) => {
    e.preventDefault();
    setRecoveryError('');
    setRecoverySuccess('');

    if (!recoveryAnswer) {
      setRecoveryError('Introduza a resposta de segurança.');
      return;
    }

    try {
      setIsLoading(true);
      const res = await apiFetch('/api/auth/recover/step2', {
        method: 'POST',
        headers: { 'Content-Type': 'application/json' },
        body: JSON.stringify({ phone: recoveryPhone, securityAnswer: recoveryAnswer })
      });
      const data = await res.json();
      if (!res.ok) {
        throw new Error(data.error || 'Resposta incorreta.');
      }
      setRecoveryToken(data.recoveryToken);
      setRecoveryStep(3);
    } catch (err: any) {
      setRecoveryError(err.message || 'Erro ao validar resposta.');
    } finally {
      setIsLoading(false);
    }
  };

  const handleRecoveryStep3 = async (e: React.FormEvent) => {
    e.preventDefault();
    setRecoveryError('');
    setRecoverySuccess('');

    if (!newPin || !confirmNewPin) {
      setRecoveryError('Preencha e confirme o novo PIN.');
      return;
    }

    if (newPin !== confirmNewPin) {
      setRecoveryError('Os PINs não coincidem.');
      return;
    }

    if (newPin.length !== 6) {
      setRecoveryError('O PIN deve ter exatamente 6 dígitos.');
      return;
    }

    try {
      setIsLoading(true);
      const res = await apiFetch('/api/auth/recover/step3', {
        method: 'POST',
        headers: { 'Content-Type': 'application/json' },
        body: JSON.stringify({ phone: recoveryPhone, newPin, recoveryToken })
      });
      const data = await res.json();
      if (!res.ok) {
        throw new Error(data.error || 'Erro ao redefinir PIN.');
      }

      setRecoverySuccess('PIN redefinido com sucesso! Já pode iniciar sessão.');
      setTimeout(() => {
        setShowRecoveryModal(false);
        setRecoveryStep(1);
        setRecoveryPhone('');
        setRecoveryAnswer('');
        setNewPin('');
        setConfirmNewPin('');
        setRecoveryToken('');
        setPin(newPin);
        setPhone(recoveryPhone);
      }, 1500);
    } catch (err: any) {
      setRecoveryError(err.message || 'Ocorreu um erro ao redefinir o PIN.');
    } finally {
      setIsLoading(false);
    }
  };

  return (
    <div className="min-h-screen bg-gray-50 flex flex-col justify-between">
      {/* Topbar Fixed */}
      <header className="fixed top-0 left-0 right-0 z-30 bg-white/70 backdrop-blur-xl border-b border-gray-100 px-4 h-16 flex items-center justify-between max-w-md mx-auto w-full shadow-xs">
        <div className="flex items-center gap-2">
          <button
            onClick={onNavigateWelcome || (() => navigate('/'))}
            className="w-9 h-9 rounded-full bg-gray-100 hover:bg-gray-200 flex items-center justify-center text-gray-600 transition-colors"
            title="Voltar"
          >
            <ArrowLeft className="w-5 h-5" />
          </button>
          <div className="flex items-center gap-1.5">
            <KonexaoLogo size={34} />
            <span className="font-black text-xl tracking-tight text-gray-900">Konexão</span>
          </div>
        </div>

        {/* Active Users Badge Box */}
        <div className="bg-indigo-50 text-indigo-600 text-xs font-bold rounded-2xl px-3 py-1.5 flex items-center gap-1.5 border border-indigo-100 shadow-2xs">
          <Users className="w-3.5 h-3.5 text-indigo-500" />
          <span className="w-2 h-2 rounded-full bg-green-500 animate-pulse" />
          <span>{activeUsersCount.toLocaleString()} ativos</span>
        </div>
      </header>

      {/* Login Card */}
      <main className="max-w-md mx-auto w-full px-4 pt-20 pb-8 my-auto">
        <div className="bg-white rounded-2xl p-6 shadow-xl border border-gray-100">
          <div className="text-center mb-6">
            <h2 className="font-black text-2xl text-gray-900 tracking-tight">Bem-vindo de volta!</h2>
            <p className="text-xs text-gray-600 mt-1">Insira os seus dados de acesso para entrar</p>
          </div>

          {errorMsg && (
            <div className="mb-4 p-3 bg-red-50 border border-red-100 text-red-600 text-xs font-bold rounded-xl flex items-center gap-2">
              <AlertCircle className="w-4 h-4 flex-shrink-0" />
              <span>{errorMsg}</span>
            </div>
          )}

          <form onSubmit={handleLogin} className="space-y-4">
            <div>
              <label className="block text-xs font-bold uppercase tracking-wider text-gray-700 mb-1">
                Contacto (Telefone)
              </label>
              <input
                type="tel"
                value={phone}
                onChange={(e) => setPhone(e.target.value.replace(/\D/g, ''))}
                placeholder="Ex: 923456789"
                className="w-full px-4 py-3 rounded-xl border border-gray-200 focus:border-indigo-500 focus:ring-1 focus:ring-indigo-500 text-sm font-medium outline-hidden transition-all bg-gray-50/50"
                required
              />
            </div>

            <div>
              <label className="block text-xs font-bold uppercase tracking-wider text-gray-700 mb-1">
                PIN de Acesso (6 Dígitos)
              </label>
              <input
                type="password"
                maxLength={6}
                value={pin}
                onChange={(e) => setPin(e.target.value.replace(/\D/g, ''))}
                placeholder="••••••"
                className="w-full px-4 py-3 rounded-xl border border-gray-200 focus:border-indigo-500 focus:ring-1 focus:ring-indigo-500 text-sm font-medium outline-hidden transition-all bg-gray-50/50 tracking-widest text-center"
                required
              />
            </div>

            <div className="flex items-center justify-between text-xs font-bold pt-1">
              <button
                type="button"
                onClick={onNavigateRegister || (() => navigate('/register'))}
                className="text-indigo-600 hover:underline cursor-pointer"
              >
                Criar Conta
              </button>
              <button
                type="button"
                onClick={() => setShowRecoveryModal(true)}
                className="text-gray-600 hover:text-gray-800"
              >
                Esqueci o meu PIN
              </button>
            </div>

            <button
              type="submit"
              disabled={isLoading}
              className="w-full mt-4 py-3.5 px-4 bg-indigo-500 hover:bg-indigo-600 text-white rounded-2xl font-bold text-sm shadow-md shadow-indigo-500/20 active:scale-95 transition-all disabled:opacity-50 flex items-center justify-center gap-2"
            >
              {isLoading ? (
                <>
                  <Loader2 className="w-5 h-5 animate-spin" />
                  <span>A verificar...</span>
                </>
              ) : (
                'Entrar'
              )}
            </button>
          </form>
        </div>
      </main>

      {/* Footer */}
      <footer className="py-4 px-6 text-center border-t border-gray-100 bg-white/80 backdrop-blur-md flex items-center justify-between max-w-md mx-auto w-full text-xs text-gray-500">
        <button
          onClick={() => navigate('/privacidade')}
          className="hover:text-indigo-600 transition-colors flex items-center gap-1"
        >
          <Shield className="w-3.5 h-3.5" />
          <span>Política de Privacidade</span>
        </button>
        <span className="font-bold text-gray-600">Diik7</span>
      </footer>

      {/* PIN Recovery Modal */}
      {showRecoveryModal && (
        <div className="fixed inset-0 z-50 flex items-center justify-center p-4 bg-black/50 backdrop-blur-sm">
          <div className="bg-white rounded-[40px] p-6 max-w-sm w-full shadow-2xl animate-in zoom-in-95">
            <div className="flex items-center justify-between mb-3">
              <div className="flex items-center gap-2">
                <div className="w-9 h-9 rounded-2xl bg-indigo-50 flex items-center justify-center text-indigo-600">
                  <KeyRound className="w-5 h-5" />
                </div>
                <h3 className="font-bold text-lg text-gray-900">Recuperar PIN</h3>
              </div>
              <span className="text-xs font-bold px-2.5 py-1 bg-indigo-50 text-indigo-600 rounded-full">
                {recoveryStep}/3
              </span>
            </div>

            {/* Progress Bar */}
            <div className="w-full bg-gray-100 h-1.5 rounded-full mb-4 overflow-hidden">
              <div 
                className="bg-indigo-600 h-full transition-all duration-300" 
                style={{ width: `${(recoveryStep / 3) * 100}%` }}
              />
            </div>

            <p className="text-xs text-gray-600 mb-4">
              {recoveryStep === 1 && 'Etapa 1: Insira o seu número de telefone para iniciar a recuperação.'}
              {recoveryStep === 2 && 'Etapa 2: Responda à sua Pergunta de Segurança ("Nome da pessoa mais próxima").'}
              {recoveryStep === 3 && 'Etapa 3: Defina e confirme o seu novo PIN de 6 dígitos.'}
            </p>

            {recoveryError && (
              <div className="mb-3 p-2.5 bg-red-50 text-red-600 text-xs font-bold rounded-xl">
                {recoveryError}
              </div>
            )}

            {recoverySuccess && (
              <div className="mb-3 p-2.5 bg-green-50 text-green-600 text-xs font-bold rounded-xl">
                {recoverySuccess}
              </div>
            )}

            {recoveryStep === 1 && (
              <form onSubmit={handleRecoveryStep1} className="space-y-3">
                <div>
                  <label className="block text-[10px] font-bold uppercase text-gray-600 mb-1">
                    Contacto (Telefone)
                  </label>
                  <input
                    type="tel"
                    value={recoveryPhone}
                    onChange={(e) => setRecoveryPhone(e.target.value.replace(/\D/g, ''))}
                    placeholder="Ex: 923456789"
                    className="w-full px-3 py-2.5 rounded-xl border border-gray-200 text-xs font-medium bg-gray-50/50"
                    required
                  />
                </div>

                <div className="pt-2 flex gap-2">
                  <button
                    type="button"
                    onClick={() => {
                      setShowRecoveryModal(false);
                      setRecoveryStep(1);
                    }}
                    className="flex-1 py-2.5 bg-gray-100 hover:bg-gray-200 text-gray-700 text-xs font-bold rounded-xl"
                  >
                    Cancelar
                  </button>
                  <button
                    type="submit"
                    disabled={isLoading}
                    className="flex-1 py-2.5 bg-indigo-500 hover:bg-indigo-600 text-white text-xs font-bold rounded-xl shadow-md disabled:opacity-50 flex items-center justify-center gap-2"
                  >
                    {isLoading ? (
                      <>
                        <Loader2 className="w-4 h-4 animate-spin" />
                        <span>A verificar...</span>
                      </>
                    ) : (
                      'Continuar'
                    )}
                  </button>
                </div>
              </form>
            )}

            {recoveryStep === 2 && (
              <form onSubmit={handleRecoveryStep2} className="space-y-3">
                <div>
                  <label className="block text-[10px] font-bold uppercase text-gray-600 mb-1">
                    Nome da pessoa mais próxima
                  </label>
                  <input
                    type="text"
                    value={recoveryAnswer}
                    onChange={(e) => setRecoveryAnswer(e.target.value)}
                    placeholder="Resposta secreta"
                    className="w-full px-3 py-2.5 rounded-xl border border-gray-200 text-xs font-medium bg-gray-50/50"
                    required
                  />
                </div>

                <div className="pt-2 flex gap-2">
                  <button
                    type="button"
                    onClick={() => setRecoveryStep(1)}
                    className="flex-1 py-2.5 bg-gray-100 hover:bg-gray-200 text-gray-700 text-xs font-bold rounded-xl"
                  >
                    Voltar
                  </button>
                  <button
                    type="submit"
                    disabled={isLoading}
                    className="flex-1 py-2.5 bg-indigo-500 hover:bg-indigo-600 text-white text-xs font-bold rounded-xl shadow-md disabled:opacity-50 flex items-center justify-center gap-2"
                  >
                    {isLoading ? (
                      <>
                        <Loader2 className="w-4 h-4 animate-spin" />
                        <span>A verificar...</span>
                      </>
                    ) : (
                      'Verificar'
                    )}
                  </button>
                </div>
              </form>
            )}

            {recoveryStep === 3 && (
              <form onSubmit={handleRecoveryStep3} className="space-y-3">
                <div>
                  <label className="block text-[10px] font-bold uppercase text-gray-600 mb-1">
                    Novo PIN (6 Dígitos)
                  </label>
                  <input
                    type="password"
                    maxLength={6}
                    value={newPin}
                    onChange={(e) => setNewPin(e.target.value.replace(/\D/g, ''))}
                    placeholder="••••••"
                    className="w-full px-3 py-2.5 rounded-xl border border-gray-200 text-xs font-medium tracking-widest text-center bg-gray-50/50"
                    required
                  />
                </div>

                <div>
                  <label className="block text-[10px] font-bold uppercase text-gray-600 mb-1">
                    Confirmar Novo PIN
                  </label>
                  <input
                    type="password"
                    maxLength={6}
                    value={confirmNewPin}
                    onChange={(e) => setConfirmNewPin(e.target.value.replace(/\D/g, ''))}
                    placeholder="••••••"
                    className="w-full px-3 py-2.5 rounded-xl border border-gray-200 text-xs font-medium tracking-widest text-center bg-gray-50/50"
                    required
                  />
                </div>

                <div className="pt-2 flex gap-2">
                  <button
                    type="button"
                    onClick={() => setRecoveryStep(2)}
                    className="flex-1 py-2.5 bg-gray-100 hover:bg-gray-200 text-gray-700 text-xs font-bold rounded-xl"
                  >
                    Voltar
                  </button>
                  <button
                    type="submit"
                    disabled={isLoading}
                    className="flex-1 py-2.5 bg-indigo-500 hover:bg-indigo-600 text-white text-xs font-bold rounded-xl shadow-md disabled:opacity-50 flex items-center justify-center gap-2"
                  >
                    {isLoading ? (
                      <>
                        <Loader2 className="w-4 h-4 animate-spin" />
                        <span>A guardar...</span>
                      </>
                    ) : (
                      'Redefinir PIN'
                    )}
                  </button>
                </div>
              </form>
            )}
          </div>
        </div>
      )}
    </div>
  );
};
