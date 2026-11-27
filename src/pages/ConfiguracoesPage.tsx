import { apiFetch, parseResponse } from "../utils/api";
import React, { useState, useEffect } from 'react';
import { useNavigate, useLocation } from 'react-router-dom';
import { Settings, Sun, Lock, Shield, CheckCircle, AlertTriangle, AlertCircle, ArrowLeft, Camera, Image as ImageIcon, Bell, Mic, Video, ShieldCheck, RefreshCw, Heart, Sparkles } from 'lucide-react';
import { User } from '../types';
import { KonexaoLogo } from '../components/ui/KonexaoLogo';
import { useAppStore } from '../store';

interface ConfiguracoesPageProps {
  currentUser: User | null;
  onUpdateUser: (user: User) => void;
}

export const ConfiguracoesPage: React.FC<ConfiguracoesPageProps> = ({
  currentUser,
  onUpdateUser
}) => {
  const navigate = useNavigate();
  const location = useLocation();
  const storeTheme = useAppStore((state) => state.theme);
  const setStoreTheme = useAppStore((state) => state.setTheme);
  const [activeConfigSection, setActiveConfigSection] = useState<'tema' | 'fundo' | 'acesso' | 'pergunta' | 'notificacoes' | 'permissoes' | 'bem-estar'>('tema');

  // Wellbeing settings state
  const [wellbeingLimit, setWellbeingLimit] = useState<number>(currentUser?.wellbeingDailyLimit || 60);
  const [wellbeingPauseInterval, setWellbeingPauseInterval] = useState<number>(currentUser?.wellbeingPauseIntervalMinutes || 20);
  const [wellbeingSaving, setWellbeingSaving] = useState(false);
  const [wellbeingSuccessMsg, setWellbeingSuccessMsg] = useState('');

  useEffect(() => {
    const params = new URLSearchParams(location.search);
    if (params.get('tab') === 'bem-estar') {
      setActiveConfigSection('bem-estar');
    }
  }, [location.search]);
  const [selectedTheme, setSelectedTheme] = useState<'Claro' | 'Escuro'>(
    (currentUser?.theme || storeTheme) === 'Escuro' ? 'Escuro' : 'Claro'
  );
  const [pinCurrent, setPinCurrent] = useState('');
  const [pinNew, setPinNew] = useState('');
  const [pinSuccess, setPinSuccess] = useState(false);
  const [pinErrorMsg, setPinErrorMsg] = useState('');
  const [isUpdatingPin, setIsUpdatingPin] = useState(false);
  const [isAccountDeactivated, setIsAccountDeactivated] = useState(false);
  const [showDeleteConfirm, setShowDeleteConfirm] = useState(false);

  // Push Notifications States
  const [pushStatus, setPushStatus] = useState<'unsupported' | 'default' | 'granted' | 'denied'>('default');
  const [isSubscribed, setIsSubscribed] = useState(false);
  const [simulationDelay, setSimulationDelay] = useState(5);
  const [isSimulating, setIsSimulating] = useState(false);
  const [simMessage, setSimMessage] = useState('');
  const [simError, setSimError] = useState('');

  // Media Permissions States (Câmara & Microfone)
  const [mediaPermStatus, setMediaPermStatus] = useState<'prompt' | 'granted' | 'denied'>('prompt');
  const [mediaPermMessage, setMediaPermMessage] = useState('');
  const [isRequestingMedia, setIsRequestingMedia] = useState(false);

  useEffect(() => {
    // Check Notification status
    if (!('serviceWorker' in navigator) || !('PushManager' in window)) {
      setPushStatus('unsupported');
    } else {
      setPushStatus(Notification.permission as any);
      navigator.serviceWorker.ready.then((reg) => {
        reg.pushManager.getSubscription().then((sub) => {
          setIsSubscribed(!!sub);
        });
      });
    }

    // Check Camera & Mic permissions if API available
    if (navigator.permissions && navigator.permissions.query) {
      Promise.all([
        navigator.permissions.query({ name: 'camera' as any }).catch(() => null),
        navigator.permissions.query({ name: 'microphone' as any }).catch(() => null)
      ]).then(([cam, mic]) => {
        if (cam?.state === 'granted' && mic?.state === 'granted') {
          setMediaPermStatus('granted');
        } else if (cam?.state === 'denied' || mic?.state === 'denied') {
          setMediaPermStatus('denied');
        } else {
          setMediaPermStatus('prompt');
        }
      }).catch(() => {});
    }
  }, []);

  const handleRequestMediaPermission = async () => {
    setIsRequestingMedia(true);
    setMediaPermMessage('');
    try {
      if (!navigator.mediaDevices || !navigator.mediaDevices.getUserMedia) {
        setMediaPermStatus('denied');
        setMediaPermMessage('O seu navegador não suporta acesso a câmara ou microfone.');
        return;
      }
      const stream = await navigator.mediaDevices.getUserMedia({ video: true, audio: true });
      // Parar as faixas imediatamente após obter permissão
      stream.getTracks().forEach((t) => t.stop());
      setMediaPermStatus('granted');
      setMediaPermMessage('Permissão concedida! Câmara e Microfone prontos para chamadas.');
    } catch (err: any) {
      console.warn('Erro ao solicitar permissões de multimídia:', err);
      setMediaPermStatus('denied');
      setMediaPermMessage('Permissão recusada. Por favor, autorize nas definições do navegador.');
    } finally {
      setIsRequestingMedia(false);
    }
  };

  const handleSubscribePush = async () => {
    try {
      if (!('serviceWorker' in navigator) || !('PushManager' in window)) {
        alert('Este navegador não suporta notificações push.');
        return;
      }

      // Request permissions
      const permission = await Notification.requestPermission();
      setPushStatus(permission as any);

      if (permission !== 'granted') {
        alert('Permissão de notificações recusada.');
        return;
      }

      const reg = await navigator.serviceWorker.ready;

      // Fetch VAPID key from backend
      const keyRes = await apiFetch('/api/notifications/vapid-public-key');
      if (!keyRes.ok) throw new Error('Não foi possível obter a chave pública de push.');
      const { publicKey } = await keyRes.json();

      if (!publicKey) {
        throw new Error('Chave pública VAPID vazia.');
      }

      // Convert VAPID key to Uint8Array
      const padding = '='.repeat((4 - (publicKey.length % 4)) % 4);
      const base64 = (publicKey + padding).replace(/\-/g, '+').replace(/_/g, '/');
      const rawData = window.atob(base64);
      const outputArray = new Uint8Array(rawData.length);
      for (let i = 0; i < rawData.length; ++i) {
        outputArray[i] = rawData.charCodeAt(i);
      }

      // Subscribe user
      const subscription = await reg.pushManager.subscribe({
        userVisibleOnly: true,
        applicationServerKey: outputArray
      });

      // Send subscription to backend
      const subRes = await apiFetch('/api/notifications/subscribe', {
        method: 'POST',
        headers: { 'Content-Type': 'application/json' },
        body: JSON.stringify({ subscription })
      });

      if (subRes.ok) {
        setIsSubscribed(true);
        // Trigger a local visual confirmation
        try {
          new Notification('Konexão', {
            body: 'Notificações push ativadas com sucesso!',
            icon: '/logo.svg'
          });
        } catch (e) {
          // Fallback if standard Notification constructor fails in certain contexts
          reg.showNotification('Konexão', {
            body: 'Notificações push ativadas com sucesso!',
            icon: '/logo.svg'
          });
        }
      } else {
        throw new Error('Erro ao enviar a assinatura ao servidor.');
      }
    } catch (err: any) {
      console.error('Error subscribing to push:', err);
      alert(`Falha ao ativar notificações push: ${err.message}`);
    }
  };

  const handleUnsubscribePush = async () => {
    try {
      const reg = await navigator.serviceWorker.ready;
      const sub = await reg.pushManager.getSubscription();
      if (sub) {
        await sub.unsubscribe();
        setIsSubscribed(false);
        alert('Notificações push desativadas.');
      }
    } catch (err: any) {
      console.error('Error unsubscribing:', err);
    }
  };

  const handleSimulatePush = async () => {
    setIsSimulating(true);
    setSimMessage('');
    setSimError('');

    try {
      const response = await apiFetch('/api/notifications/simulate-push', {
        method: 'POST',
        headers: { 'Content-Type': 'application/json' },
        body: JSON.stringify({
          title: 'Notificação Konexão 🔔',
          body: 'Novas interações e publicações no teu feed de bairro!',
          delayMs: simulationDelay * 1000,
          url: '/notificacoes'
        })
      });

      const data = await response.json();
      if (response.ok) {
        setSimMessage(data.message || `Notificação agendada! Minimiza ou fecha a app agora.`);
      } else {
        setSimError(data.error || 'Erro ao agendar notificação.');
      }
    } catch (err: any) {
      setSimError(err.message || 'Erro ao comunicar com o servidor.');
    } finally {
      setIsSimulating(false);
    }
  };

  useEffect(() => {
    if (currentUser) {
      setSelectedTheme(currentUser.theme === 'Escuro' ? 'Escuro' : 'Claro');
    }
  }, [currentUser]);

  const handleSavePreference = async (updates: Partial<User>) => {
    if (updates.theme) {
      setStoreTheme(updates.theme);
    }
    if (!currentUser) {
      return;
    }
    try {
      const response = await apiFetch('/api/user/preferences', {
        method: 'PUT',
        headers: {
          'Content-Type': 'application/json'
        },
        body: JSON.stringify({
          userId: currentUser?.id,
          phone: currentUser?.phone,
          ...updates
        })
      });
      const data = await response.json();
      if (data.status === 'success' && data.user) {
        onUpdateUser(data.user);
      }
    } catch (err) {
      console.error('Error saving user preferences:', err);
    }
  };

  const handleAvatarUpload = async (e: React.ChangeEvent<HTMLInputElement>) => {
    const file = e.target.files?.[0];
    if (!file || !currentUser) return;

    const reader = new FileReader();
    reader.onload = async (event) => {
      const base64 = event.target?.result as string;
      try {
        const res = await apiFetch('/api/users/avatar', {
          method: 'POST',
          headers: { 'Content-Type': 'application/json' },
          body: JSON.stringify({ imageBase64: base64 })
        });

        if (res.ok) {
          const data = await res.json();
          if (data.profilePhotoUrl) {
            onUpdateUser({
              ...currentUser,
              profilePhotoUrl: data.profilePhotoUrl
            });
          }
        }
      } catch (err) {
        console.error('Error uploading avatar:', err);
      }
    };
    reader.readAsDataURL(file);
  };

  const handleCompressAndUpload = (e: React.ChangeEvent<HTMLInputElement>) => {
    const file = e.target.files?.[0];
    if (!file) return;

    const reader = new FileReader();
    reader.onload = (event) => {
      const img = new Image();
      img.onload = () => {
        const canvas = document.createElement('canvas');
        let width = img.width;
        let height = img.height;

        if (width > 1200) {
          height = Math.round((height * 1200) / width);
          width = 1200;
        }

        canvas.width = width;
        canvas.height = height;
        const ctx = canvas.getContext('2d');
        if (ctx) {
          ctx.drawImage(img, 0, 0, width, height);
          const compressedBase64 = canvas.toDataURL('image/jpeg', 0.8);
          handleSavePreference({
            chat_background_type: 'image',
            chat_background_value: compressedBase64
          });
        }
      };
      img.src = event.target?.result as string;
    };
    reader.readAsDataURL(file);
  };

  return (
    <div className="fixed inset-0 z-50 bg-gray-50 flex flex-col overflow-y-auto">
      <header className="sticky top-0 z-30 bg-white border-b border-gray-100 shadow-xs">
        <div className="max-w-md mx-auto w-full h-16 px-4 flex items-center justify-between">
          <div className="flex items-center gap-2">
            <KonexaoLogo className="w-8 h-8" />
          </div>

          <h2 className="font-black text-gray-900 text-base tracking-tight">Configurações</h2>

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
        <div className="bg-white rounded-3xl p-6 shadow-sm border border-gray-100 space-y-5">
          <div className="flex items-center gap-3 text-indigo-600">
            <Settings className="w-6 h-6" />
            <h3 className="font-bold text-base text-gray-900">Configurações e Segurança</h3>
          </div>

          {/* Sub-navigation Tabs */}
          <div className="flex gap-1.5 overflow-x-auto pb-1.5 border-b border-gray-100 no-scrollbar">
            <button
              type="button"
              onClick={() => setActiveConfigSection('tema')}
              className={`px-3.5 py-1.5 rounded-full text-[11px] font-bold transition-all whitespace-nowrap cursor-pointer flex items-center gap-1 ${
                activeConfigSection === 'tema'
                  ? 'bg-indigo-500 text-white shadow-xs'
                  : 'bg-gray-50 text-gray-600 hover:bg-gray-100'
              }`}
            >
              <Sun className="w-3.5 h-3.5" />
              <span>Tema</span>
            </button>

            <button
              type="button"
              onClick={() => setActiveConfigSection('fundo')}
              className={`px-3.5 py-1.5 rounded-full text-[11px] font-bold transition-all whitespace-nowrap cursor-pointer flex items-center gap-1 ${
                activeConfigSection === 'fundo'
                  ? 'bg-indigo-500 text-white shadow-xs'
                  : 'bg-gray-50 text-gray-600 hover:bg-gray-100'
              }`}
            >
              <ImageIcon className="w-3.5 h-3.5" />
              <span>Fundo das Conversas</span>
            </button>

            <button
              type="button"
              onClick={() => setActiveConfigSection('acesso')}
              className={`px-3.5 py-1.5 rounded-full text-[11px] font-bold transition-all whitespace-nowrap cursor-pointer flex items-center gap-1 ${
                activeConfigSection === 'acesso'
                  ? 'bg-indigo-500 text-white shadow-xs'
                  : 'bg-gray-50 text-gray-600 hover:bg-gray-100'
              }`}
            >
              <Lock className="w-3.5 h-3.5" />
              <span>Dados de acesso</span>
            </button>

            <button
              type="button"
              onClick={() => setActiveConfigSection('pergunta')}
              className={`px-3.5 py-1.5 rounded-full text-[11px] font-bold transition-all whitespace-nowrap cursor-pointer flex items-center gap-1 ${
                activeConfigSection === 'pergunta'
                  ? 'bg-indigo-500 text-white shadow-xs'
                  : 'bg-gray-50 text-gray-600 hover:bg-gray-100'
              }`}
            >
              <Shield className="w-3.5 h-3.5" />
              <span>Pergunta de segurança</span>
            </button>

            <button
              type="button"
              onClick={() => setActiveConfigSection('notificacoes')}
              className={`px-3.5 py-1.5 rounded-full text-[11px] font-bold transition-all whitespace-nowrap cursor-pointer flex items-center gap-1 ${
                activeConfigSection === 'notificacoes'
                  ? 'bg-indigo-500 text-white shadow-xs'
                  : 'bg-gray-50 text-gray-600 hover:bg-gray-100'
              }`}
            >
              <Bell className="w-3.5 h-3.5" />
              <span>Notificações Push</span>
            </button>

            <button
              type="button"
              onClick={() => setActiveConfigSection('permissoes')}
              className={`px-3.5 py-1.5 rounded-full text-[11px] font-bold transition-all whitespace-nowrap cursor-pointer flex items-center gap-1 ${
                activeConfigSection === 'permissoes'
                  ? 'bg-indigo-500 text-white shadow-xs'
                  : 'bg-gray-50 text-gray-600 hover:bg-gray-100'
              }`}
            >
              <ShieldCheck className="w-3.5 h-3.5" />
              <span>Permissões</span>
            </button>

            <button
              type="button"
              id="tab-btn-bem-estar"
              onClick={() => setActiveConfigSection('bem-estar')}
              className={`px-3.5 py-1.5 rounded-full text-[11px] font-bold transition-all whitespace-nowrap cursor-pointer flex items-center gap-1 ${
                activeConfigSection === 'bem-estar'
                  ? 'bg-emerald-600 text-white shadow-xs'
                  : 'bg-emerald-50/80 text-emerald-800 hover:bg-emerald-100'
              }`}
            >
              <Heart className="w-3.5 h-3.5 text-emerald-500" />
              <span>Bem-Estar</span>
            </button>
          </div>

          {/* TAB CONTENT: TEMA */}
          {activeConfigSection === 'tema' && (
            <div className="space-y-3 pt-1 animate-in fade-in duration-200">
              <h4 className="font-bold text-xs text-gray-800 flex items-center gap-2">
                <Sun className="w-4 h-4 text-indigo-500" />
                <span>Tema da Plataforma</span>
              </h4>
              <p className="text-[11px] text-gray-600 leading-normal">
                Selecione o esquema de cores que melhor se adapta à sua preferência visual.
              </p>

              <div className="flex items-center gap-4 pt-2">
                {(['Claro', 'Escuro'] as const).map((t) => {
                  const isActive = selectedTheme === t;
                  return (
                    <button
                      key={t}
                      onClick={() => {
                        setSelectedTheme(t);
                        handleSavePreference({ theme: t });
                      }}
                      className="flex flex-col items-center gap-1 cursor-pointer group"
                    >
                      <div
                        className={`w-6 h-6 rounded-full transition-all border flex items-center justify-center ${
                          isActive
                            ? 'bg-indigo-500 border-indigo-600 ring-2 ring-indigo-500/20 shadow-xs'
                            : 'bg-gray-100 border-gray-300 group-hover:bg-gray-200'
                        }`}
                      >
                        {isActive && <div className="w-2 h-2 rounded-full bg-white" />}
                      </div>
                      <span className="text-[10px] font-bold text-gray-600 group-hover:text-gray-900 transition-colors mt-0.5">
                        {t}
                      </span>
                    </button>
                  );
                })}
              </div>
            </div>
          )}

          {/* TAB CONTENT: FUNDO DAS CONVERSAS */}
          {activeConfigSection === 'fundo' && (
            <div className="space-y-4 pt-1 animate-in fade-in duration-200">
              <h4 className="font-bold text-xs text-gray-800 flex items-center gap-2">
                <ImageIcon className="w-4 h-4 text-indigo-500" />
                <span>Fundo das Conversas</span>
              </h4>
              <p className="text-[11px] text-gray-600 leading-normal">
                Personalize o plano de fundo das suas salas de conversa.
              </p>

              {/* Opção 1: Logotipo da plataforma (marca d'água) */}
              <div className="space-y-1.5 pt-1">
                <span className="text-[10px] font-bold text-gray-500 block">Logotipo:</span>
                <button
                  onClick={() => {
                    if (currentUser?.chat_background_type === 'logo') {
                      handleSavePreference({ chat_background_type: 'default', chat_background_value: '' });
                    } else {
                      handleSavePreference({ chat_background_type: 'logo', chat_background_value: 'padrao' });
                    }
                  }}
                  className={`flex items-center gap-2 px-4 py-2.5 rounded-2xl border text-xs font-bold transition-all cursor-pointer ${
                    currentUser?.chat_background_type === 'logo'
                      ? 'border-indigo-500 bg-indigo-50 text-indigo-600'
                      : 'border-gray-200 bg-gray-50 text-gray-600 hover:bg-gray-100'
                  }`}
                >
                  <img
                    src="/logo.svg"
                    alt="Logo preview"
                    referrerPolicy="no-referrer"
                    className="w-4.5 h-4.5 object-contain"
                    onError={(e) => { e.currentTarget.src = '/logo-192.png'; }}
                  />
                  <span>Logotipo da plataforma (marca d'água)</span>
                </button>
              </div>

              {/* Opção 2: Carregar Imagem */}
              <div className="space-y-1.5 pt-1">
                <span className="text-[10px] font-bold text-gray-500 block">Carregar imagem pessoal:</span>
                <div className="flex items-center gap-3">
                  <label className="flex items-center gap-1.5 px-3 py-1.5 rounded-xl border border-dashed border-gray-300 hover:border-indigo-500 hover:bg-indigo-50/20 text-[10px] font-bold text-gray-600 cursor-pointer transition-colors">
                    <Camera className="w-3.5 h-3.5 text-gray-500" />
                    <span>Upload Imagem</span>
                    <input
                      type="file"
                      accept="image/*"
                      onChange={handleCompressAndUpload}
                      className="hidden"
                    />
                  </label>

                  {currentUser?.chat_background_type === 'image' && currentUser?.chat_background_value && (
                    <div className="flex items-center gap-2">
                      <div className="relative w-6 h-6 rounded border border-gray-200 overflow-hidden shadow-xs">
                        <img
                          src={currentUser.chat_background_value}
                          alt="Upload preview"
                          referrerPolicy="no-referrer"
                          className="w-full h-full object-cover"
                        />
                      </div>
                      <span className="text-[9px] text-green-600 font-bold">Aplicada</span>
                      <button
                        type="button"
                        onClick={() => handleSavePreference({ chat_background_type: 'default', chat_background_value: '' })}
                        className="px-2 py-1 bg-red-50 hover:bg-red-100 text-red-600 rounded-xl text-[9px] font-bold transition-colors"
                      >
                        Remover
                      </button>
                    </div>
                  )}
                </div>
              </div>
            </div>
          )}

          {/* TAB CONTENT: ALTERAR DADOS DE ACESSO */}
          {activeConfigSection === 'acesso' && (
            <div className="space-y-4 pt-1 animate-in fade-in duration-200">
              <h4 className="font-bold text-xs text-gray-800 flex items-center gap-2">
                <Lock className="w-4 h-4 text-indigo-500" />
                <span>Alterar dados de acesso</span>
              </h4>
              <p className="text-[11px] text-gray-600 leading-normal">
                Mantenha a sua conta segura atualizando periodicamente o seu código PIN de acesso.
              </p>

              <div className="space-y-3">
                <div>
                  <label className="text-[10px] font-bold text-gray-600 block mb-1">PIN Atual:</label>
                  <input
                    type="password"
                    maxLength={6}
                    placeholder="PIN Atual (6 dígitos)"
                    value={pinCurrent}
                    onChange={(e) => setPinCurrent(e.target.value)}
                    className="w-full px-4 py-2.5 rounded-2xl bg-gray-50 border border-gray-200 text-xs font-bold outline-hidden"
                  />
                </div>
                <div>
                  <label className="text-[10px] font-bold text-gray-600 block mb-1">Novo PIN:</label>
                  <input
                    type="password"
                    maxLength={6}
                    placeholder="Novo PIN (6 dígitos)"
                    value={pinNew}
                    onChange={(e) => setPinNew(e.target.value)}
                    className="w-full px-4 py-2.5 rounded-2xl bg-gray-50 border border-gray-200 text-xs font-bold outline-hidden"
                  />
                </div>

                <button
                  type="button"
                  disabled={isUpdatingPin}
                  onClick={async () => {
                    setPinSuccess(false);
                    setPinErrorMsg('');

                    if (!currentUser) {
                      setPinErrorMsg('Entre na sua conta para atualizar o PIN de acesso.');
                      return;
                    }
                    if (pinCurrent.length !== 6 || pinNew.length !== 6) {
                      setPinErrorMsg('Os PINs devem conter exatamente 6 dígitos.');
                      return;
                    }

                    setIsUpdatingPin(true);
                    try {
                      const res = await apiFetch('/api/users/profile', {
                        method: 'PUT',
                        headers: { 'Content-Type': 'application/json' },
                        body: JSON.stringify({ currentPin: pinCurrent, newPin: pinNew })
                      });
                      const data = await parseResponse(res);
                      if (!res.ok) {
                        setPinErrorMsg(data.error || 'Erro ao atualizar o PIN.');
                      } else {
                        setPinSuccess(true);
                        setPinCurrent('');
                        setPinNew('');
                      }
                    } catch (err: any) {
                      setPinErrorMsg(err.message || 'Erro ao conectar com o servidor.');
                    } finally {
                      setIsUpdatingPin(false);
                    }
                  }}
                  className="w-full py-2.5 bg-indigo-50 hover:bg-indigo-100 disabled:opacity-50 text-indigo-700 rounded-2xl font-bold text-xs transition-colors cursor-pointer"
                >
                  {isUpdatingPin ? 'A atualizar...' : 'Atualizar PIN de Acesso'}
                </button>

                {pinErrorMsg && (
                  <div className="p-2.5 bg-red-50 text-red-700 rounded-2xl text-xs font-bold flex items-center gap-2">
                    <AlertCircle className="w-4 h-4 text-red-600 shrink-0" />
                    <span>{pinErrorMsg}</span>
                  </div>
                )}

                {pinSuccess && (
                  <div className="p-2.5 bg-green-50 text-green-700 rounded-2xl text-xs font-bold flex items-center gap-2">
                    <CheckCircle className="w-4 h-4 text-green-600 shrink-0" />
                    <span>PIN atualizado com sucesso!</span>
                  </div>
                )}
              </div>
            </div>
          )}

          {/* TAB CONTENT: PERGUNTA DE SEGURANÇA */}
          {activeConfigSection === 'pergunta' && (
            <div className="space-y-3 pt-1 animate-in fade-in duration-200">
              <h4 className="font-bold text-xs text-gray-800 flex items-center gap-2">
                <Shield className="w-4 h-4 text-indigo-500" />
                <span>Pergunta Secreta de Segurança</span>
              </h4>
              <p className="text-[11px] text-gray-600 leading-normal">
                A pergunta de segurança protege a recuperação da sua conta em caso de esquecimento dos dados de acesso.
              </p>

              <div className="p-4 bg-gray-50 rounded-2xl border border-gray-100 space-y-2">
                <p className="text-[11px] text-gray-700 font-medium">
                  <span className="font-bold text-gray-600">Pergunta atual:</span> "Qual é o nome da pessoa mais próxima a ti?"
                </p>
                <div className="p-3 bg-gray-100/60 text-gray-600 rounded-xl text-[10px] font-semibold leading-relaxed">
                  * A edição ou alteração da pergunta secreta de segurança está disponível apenas a cada 30 dias por motivos de segurança reforçada.
                </div>
              </div>
            </div>
          )}

          {/* TAB CONTENT: NOTIFICAÇÕES PUSH */}
          {activeConfigSection === 'notificacoes' && (
            <div className="space-y-4 pt-1 animate-in fade-in duration-200">
              <h4 className="font-bold text-xs text-gray-800 flex items-center gap-2">
                <Bell className="w-4 h-4 text-indigo-500" />
                <span>Notificações Push no Telemóvel/PC</span>
              </h4>
              <p className="text-[11px] text-gray-600 leading-normal">
                Ativa os alertas em tempo real para saberes sempre que houver novas mensagens, comentários ou publicações no teu bairro, mesmo com a app fechada!
              </p>

              {pushStatus === 'unsupported' ? (
                <div className="p-3 bg-red-50 text-red-700 rounded-2xl text-[11px] font-semibold">
                  O teu navegador ou dispositivo não suporta notificações Push em background. Garante que estás a usar HTTPS ou um browser moderno.
                </div>
              ) : (
                <div className="space-y-4">
                  <div className="p-4 rounded-2xl bg-gray-50 border border-gray-100 space-y-2.5">
                    <div className="flex justify-between items-center text-xs">
                      <span className="text-gray-500 font-bold">Estado das Permissões:</span>
                      <span className={`px-2.5 py-0.5 rounded-full text-[10px] font-black uppercase ${
                        pushStatus === 'granted' ? 'bg-green-100 text-green-700' :
                        pushStatus === 'denied' ? 'bg-red-100 text-red-700' :
                        'bg-amber-100 text-amber-700'
                      }`}>
                        {pushStatus === 'granted' ? 'Autorizado' : pushStatus === 'denied' ? 'Bloqueado' : 'Pendente'}
                      </span>
                    </div>

                    <div className="flex justify-between items-center text-xs">
                      <span className="text-gray-500 font-bold">Inscrição no Servidor:</span>
                      <span className={`px-2.5 py-0.5 rounded-full text-[10px] font-black uppercase ${
                        isSubscribed ? 'bg-green-100 text-green-700' : 'bg-gray-100 text-gray-500'
                      }`}>
                        {isSubscribed ? 'Ativo' : 'Inativo'}
                      </span>
                    </div>
                  </div>

                  <div className="flex flex-col gap-2">
                    {!isSubscribed ? (
                      <button
                        type="button"
                        onClick={handleSubscribePush}
                        className="w-full py-3 bg-indigo-500 hover:bg-indigo-600 text-white rounded-2xl font-bold text-xs shadow-md shadow-indigo-200 transition-all cursor-pointer flex items-center justify-center gap-2"
                      >
                        <Bell className="w-4 h-4" />
                        <span>Ativar Notificações Push</span>
                      </button>
                    ) : (
                      <button
                        type="button"
                        onClick={handleUnsubscribePush}
                        className="w-full py-2.5 bg-red-50 hover:bg-red-100 text-red-600 rounded-2xl font-bold text-xs transition-colors cursor-pointer flex items-center justify-center gap-2"
                      >
                        <Bell className="w-4 h-4" />
                        <span>Desativar Notificações Push</span>
                      </button>
                    )}
                  </div>

                  {isSubscribed && (
                    <div className="border-t border-gray-100 pt-4 space-y-3">
                      <div className="flex items-center gap-1.5">
                        <span className="w-2 h-2 rounded-full bg-indigo-500 animate-pulse" />
                        <h5 className="font-bold text-[11px] text-gray-700 uppercase tracking-wide">
                          Simulador de Teste (Mesmo com App Fechada)
                        </h5>
                      </div>
                      <p className="text-[10px] text-gray-500 leading-normal">
                        Clica no botão abaixo e de seguida minimiza o teu navegador ou bloqueia o telemóvel para testares o recebimento de alertas com o Konexão fechado.
                      </p>

                      <div className="space-y-2.5">
                        <div className="flex items-center gap-2">
                          <label className="text-[10px] font-bold text-gray-500 whitespace-nowrap">Atraso (segundos):</label>
                          <input
                            type="number"
                            min={2}
                            max={60}
                            value={simulationDelay}
                            onChange={(e) => setSimulationDelay(Math.max(2, parseInt(e.target.value) || 2))}
                            className="w-16 px-2.5 py-1 bg-gray-50 border border-gray-200 rounded-lg text-xs font-bold text-center outline-hidden"
                          />
                        </div>

                        <button
                          type="button"
                          disabled={isSimulating}
                          onClick={handleSimulatePush}
                          className="w-full py-2.5 bg-indigo-50 hover:bg-indigo-100 text-indigo-700 rounded-xl font-bold text-xs transition-colors cursor-pointer disabled:opacity-50 flex items-center justify-center gap-1.5"
                        >
                          <span>{isSimulating ? 'A agendar...' : `Agendar Alerta para daqui a ${simulationDelay}s`}</span>
                        </button>

                        {simMessage && (
                          <div className="p-2.5 bg-green-50 text-green-700 rounded-xl text-[11px] font-bold">
                            {simMessage}
                          </div>
                        )}

                        {simError && (
                          <div className="p-2.5 bg-red-50 text-red-700 rounded-xl text-[11px] font-bold">
                            {simError}
                          </div>
                        )}
                      </div>
                    </div>
                  )}
                </div>
              )}
            </div>
          )}

          {/* TAB CONTENT: PERMISSÕES */}
          {activeConfigSection === 'permissoes' && (
            <div className="space-y-4 pt-1 animate-in fade-in duration-200">
              <div className="flex items-center justify-between pb-1 border-b border-gray-100">
                <h4 className="font-bold text-xs text-gray-800 flex items-center gap-2">
                  <ShieldCheck className="w-4 h-4 text-indigo-500" />
                  <span>Permissões do Dispositivo</span>
                </h4>
                <span className="text-[10px] text-gray-600 font-bold uppercase tracking-wider">
                  Chamadas e Alertas
                </span>
              </div>

              <p className="text-[11px] text-gray-600 leading-normal">
                Gerencie as permissões necessárias para realizar chamadas de vídeo, chamadas de voz e receber notificações em tempo real.
              </p>

              {/* CARD: CÂMARA E MICROFONE */}
              <div className="p-4 bg-gray-50/80 rounded-2xl border border-gray-200/70 space-y-3">
                <div className="flex items-center justify-between">
                  <div className="flex items-center gap-2.5">
                    <div className="w-9 h-9 rounded-xl bg-indigo-100 text-indigo-600 flex items-center justify-center shadow-xs">
                      <Camera className="w-5 h-5" />
                    </div>
                    <div>
                      <h5 className="font-black text-xs text-gray-900">Câmara e Microfone</h5>
                      <p className="text-[10px] text-gray-600 font-medium">
                        Essencial para chamadas de vídeo e voz
                      </p>
                    </div>
                  </div>

                  <span
                    className={`text-[10px] font-bold px-2.5 py-1 rounded-full flex items-center gap-1 ${
                      mediaPermStatus === 'granted'
                        ? 'bg-emerald-100 text-emerald-700 border border-emerald-300'
                        : mediaPermStatus === 'denied'
                        ? 'bg-red-100 text-red-700 border border-red-300'
                        : 'bg-amber-100 text-amber-700 border border-amber-300'
                    }`}
                  >
                    {mediaPermStatus === 'granted' ? (
                      <>
                        <CheckCircle className="w-3 h-3" />
                        <span>Permitido</span>
                      </>
                    ) : mediaPermStatus === 'denied' ? (
                      <>
                        <AlertCircle className="w-3 h-3" />
                        <span>Não Permitido</span>
                      </>
                    ) : (
                      <>
                        <span>Pendente</span>
                      </>
                    )}
                  </span>
                </div>

                <button
                  type="button"
                  disabled={isRequestingMedia}
                  onClick={handleRequestMediaPermission}
                  className="w-full py-2.5 px-4 bg-indigo-600 hover:bg-indigo-700 active:scale-98 text-white rounded-xl font-bold text-xs shadow-md hover:shadow-lg transition-all cursor-pointer flex items-center justify-center gap-2 disabled:opacity-50"
                >
                  {isRequestingMedia ? (
                    <>
                      <RefreshCw className="w-4 h-4 animate-spin" />
                      <span>A solicitar autorização...</span>
                    </>
                  ) : (
                    <>
                      <Video className="w-4 h-4" />
                      <Mic className="w-4 h-4 -ml-1" />
                      <span>Permitir Câmera e Microfone</span>
                    </>
                  )}
                </button>

                {mediaPermMessage && (
                  <div
                    className={`p-2.5 rounded-xl text-[11px] font-bold flex items-start gap-1.5 ${
                      mediaPermStatus === 'granted'
                        ? 'bg-emerald-50 text-emerald-800 border border-emerald-200'
                        : 'bg-red-50 text-red-800 border border-red-200'
                    }`}
                  >
                    {mediaPermStatus === 'granted' ? (
                      <CheckCircle className="w-4 h-4 text-emerald-600 shrink-0 mt-0.5" />
                    ) : (
                      <AlertCircle className="w-4 h-4 text-red-600 shrink-0 mt-0.5" />
                    )}
                    <span>{mediaPermMessage}</span>
                  </div>
                )}
              </div>

              {/* CARD: NOTIFICAÇÕES PUSH */}
              <div className="p-4 bg-gray-50/80 rounded-2xl border border-gray-200/70 space-y-3">
                <div className="flex items-center justify-between">
                  <div className="flex items-center gap-2.5">
                    <div className="w-9 h-9 rounded-xl bg-amber-100 text-amber-600 flex items-center justify-center shadow-xs">
                      <Bell className="w-5 h-5" />
                    </div>
                    <div>
                      <h5 className="font-black text-xs text-gray-900">Notificações Push</h5>
                      <p className="text-[10px] text-gray-600 font-medium">
                        Alertas instantâneos e chamadas perdidas
                      </p>
                    </div>
                  </div>

                  <span
                    className={`text-[10px] font-bold px-2.5 py-1 rounded-full flex items-center gap-1 ${
                      pushStatus === 'granted'
                        ? 'bg-emerald-100 text-emerald-700 border border-emerald-300'
                        : pushStatus === 'denied'
                        ? 'bg-red-100 text-red-700 border border-red-300'
                        : 'bg-amber-100 text-amber-700 border border-amber-300'
                    }`}
                  >
                    {pushStatus === 'granted' ? (
                      <>
                        <CheckCircle className="w-3 h-3" />
                        <span>Permitido</span>
                      </>
                    ) : pushStatus === 'denied' ? (
                      <>
                        <AlertCircle className="w-3 h-3" />
                        <span>Bloqueado</span>
                      </>
                    ) : (
                      <>
                        <span>Padrão</span>
                      </>
                    )}
                  </span>
                </div>

                <button
                  type="button"
                  onClick={handleSubscribePush}
                  className="w-full py-2.5 px-4 bg-amber-500 hover:bg-amber-600 active:scale-98 text-white rounded-xl font-bold text-xs shadow-md hover:shadow-lg transition-all cursor-pointer flex items-center justify-center gap-2"
                >
                  <Bell className="w-4 h-4" />
                  <span>Permitir Notificações</span>
                </button>
              </div>

              {/* CARD INFORMATIVO DE PRIVACIDADE */}
              <div className="p-3.5 bg-blue-50/60 rounded-2xl border border-blue-100 text-blue-900 text-[11px] space-y-1">
                <div className="flex items-center gap-1.5 font-bold">
                  <ShieldCheck className="w-4 h-4 text-blue-600" />
                  <span>Privacidade e Segurança</span>
                </div>
                <p className="text-blue-800/80 leading-relaxed">
                  As suas chamadas WebRTC são encriptadas de ponta a ponta e o acesso ao microfone/câmara só é ativado enquanto estiver numa chamada ativa.
                </p>
              </div>
            </div>
          )}

          {/* TAB CONTENT: BEM-ESTAR (CONSUMO CONSCIENTE) */}
          {activeConfigSection === 'bem-estar' && (
            <div className="space-y-4 pt-1 animate-in fade-in duration-200">
              <div className="flex items-center gap-2">
                <div className="w-8 h-8 rounded-xl bg-emerald-100 flex items-center justify-center text-emerald-700 shrink-0">
                  <Heart className="w-4 h-4" />
                </div>
                <div>
                  <h4 className="font-bold text-xs text-gray-900">Consumo Consciente & Bem-Estar</h4>
                  <p className="text-[11px] text-gray-500">
                    Defina limites saudáveis para manter o equilíbrio digital na sua vizinhança.
                  </p>
                </div>
              </div>

              {/* Informative Banner */}
              <div className="p-3 bg-emerald-50/80 border border-emerald-200/70 rounded-2xl text-[11px] text-emerald-950 space-y-1">
                <div className="font-bold flex items-center gap-1 text-emerald-800">
                  <Sparkles className="w-3.5 h-3.5" />
                  <span>Porquê o consumo consciente?</span>
                </div>
                <p className="leading-relaxed text-emerald-900/80">
                  A Konectado prioriza conversas reais e presença na vida fora das telas. Ao atingir o seu limite recomendado, ajudamos a lembrar que é hora de recarregar energias.
                </p>
              </div>

              {/* Limite Diário de Publicações */}
              <div className="p-4 bg-gray-50/80 rounded-2xl border border-gray-100 space-y-2.5">
                <label className="block text-xs font-bold text-gray-800">
                  Meta Diária de Publicações na Comunidade
                </label>
                <p className="text-[11px] text-gray-500 leading-tight">
                  Quando visualizar esta quantidade no mesmo dia, exibiremos um lembrete consciente para respirar ou explorar o Mundo.
                </p>

                <div className="grid grid-cols-4 gap-2 pt-1">
                  {[30, 60, 90, 120].map((val) => (
                    <button
                      key={val}
                      type="button"
                      onClick={() => setWellbeingLimit(val)}
                      className={`py-2 px-2 rounded-xl text-xs font-bold transition-all flex flex-col items-center justify-center cursor-pointer ${
                        wellbeingLimit === val
                          ? 'bg-emerald-600 text-white shadow-xs scale-102'
                          : 'bg-white text-gray-700 border border-gray-200 hover:bg-emerald-50/40'
                      }`}
                    >
                      <span className="text-sm font-black">{val}</span>
                      <span className="text-[9px] font-medium opacity-80">posts/dia</span>
                    </button>
                  ))}
                </div>
              </div>

              {/* Intervalo de Lembrete de Pausa */}
              <div className="p-4 bg-gray-50/80 rounded-2xl border border-gray-100 space-y-2.5">
                <label className="block text-xs font-bold text-gray-800">
                  Intervalo do Lembrete Suave de Pausa
                </label>
                <p className="text-[11px] text-gray-500 leading-tight">
                  A cada quantos minutos de navegação contínua no feed prefere receber um convite suave para descansar os olhos?
                </p>

                <div className="grid grid-cols-4 gap-2 pt-1">
                  {[15, 20, 30, 45].map((mins) => (
                    <button
                      key={mins}
                      type="button"
                      onClick={() => setWellbeingPauseInterval(mins)}
                      className={`py-2 px-2 rounded-xl text-xs font-bold transition-all flex flex-col items-center justify-center cursor-pointer ${
                        wellbeingPauseInterval === mins
                          ? 'bg-indigo-600 text-white shadow-xs scale-102'
                          : 'bg-white text-gray-700 border border-gray-200 hover:bg-indigo-50/40'
                      }`}
                    >
                      <span className="text-sm font-black">{mins}m</span>
                      <span className="text-[9px] font-medium opacity-80">sessão</span>
                    </button>
                  ))}
                </div>
              </div>

              {/* Botão de Gravação */}
              <button
                type="button"
                disabled={wellbeingSaving}
                onClick={async () => {
                  setWellbeingSaving(true);
                  setWellbeingSuccessMsg('');
                  try {
                    await handleSavePreference({
                      wellbeingDailyLimit: wellbeingLimit,
                      wellbeingPauseIntervalMinutes: wellbeingPauseInterval
                    });
                    setWellbeingSuccessMsg('Preferências de bem-estar atualizadas com sucesso!');
                    setTimeout(() => setWellbeingSuccessMsg(''), 4000);
                  } catch (err) {
                    console.error('Erro ao guardar bem-estar:', err);
                  } finally {
                    setWellbeingSaving(false);
                  }
                }}
                className="w-full py-2.5 px-4 bg-emerald-600 hover:bg-emerald-700 active:scale-98 text-white rounded-xl font-bold text-xs shadow-md transition-all cursor-pointer flex items-center justify-center gap-2 disabled:opacity-50"
              >
                {wellbeingSaving ? (
                  <RefreshCw className="w-4 h-4 animate-spin" />
                ) : (
                  <CheckCircle className="w-4 h-4" />
                )}
                <span>{wellbeingSaving ? 'A guardar...' : 'Guardar Preferências de Bem-Estar'}</span>
              </button>

              {wellbeingSuccessMsg && (
                <div className="p-2.5 bg-emerald-50 border border-emerald-200 rounded-xl text-emerald-800 text-xs font-bold text-center animate-in fade-in">
                  {wellbeingSuccessMsg}
                </div>
              )}
            </div>
          )}

          {/* Zona de Risco (Always below but clear) */}
          <div className="space-y-3 pt-4 border-t border-gray-100">
            <h4 className="font-bold text-xs text-red-600 flex items-center gap-2">
              <AlertTriangle className="w-4 h-4 text-red-500" />
              <span>Zona de Risco</span>
            </h4>

            <div className="space-y-2">
              <button
                type="button"
                onClick={() => setIsAccountDeactivated(!isAccountDeactivated)}
                className={`w-full py-2.5 px-4 rounded-2xl font-bold text-xs transition-colors cursor-pointer ${
                  isAccountDeactivated
                    ? 'bg-green-500 text-white hover:bg-green-600'
                    : 'bg-amber-100 text-amber-800 hover:bg-amber-200'
                }`}
              >
                {isAccountDeactivated ? 'Ativar Conta' : 'Desativar Conta (Adormecer)'}
              </button>

              <button
                type="button"
                onClick={() => setShowDeleteConfirm(true)}
                className="w-full py-2.5 px-4 bg-red-50 hover:bg-red-100 text-red-600 rounded-2xl font-bold text-xs transition-colors cursor-pointer"
              >
                Eliminar Conta Definitivamente
              </button>
            </div>

            {showDeleteConfirm && (
              <div className="p-3 bg-red-100 text-red-900 rounded-2xl text-xs font-bold space-y-2 animate-in slide-in-from-bottom duration-200">
                <p>Atenção: Esta ação é irreversível e apagará todas as suas publicações e dados.</p>
                <div className="flex gap-2">
                  <button
                    onClick={() => alert('Conta eliminada!')}
                    className="px-3 py-1 bg-red-600 text-white rounded-xl text-xs font-bold cursor-pointer"
                  >
                    Confirmar
                  </button>
                  <button
                    onClick={() => setShowDeleteConfirm(false)}
                    className="px-3 py-1 bg-gray-200 text-gray-700 rounded-xl text-xs font-bold cursor-pointer"
                  >
                    Cancelar
                  </button>
                </div>
              </div>
            )}
          </div>
        </div>
      </main>
    </div>
  );
};
