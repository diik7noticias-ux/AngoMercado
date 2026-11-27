import React, { useState } from 'react';
import { useNavigate } from 'react-router-dom';
import { Camera, Save, CheckCircle, ArrowLeft, User, BadgeCheck, Crown } from 'lucide-react';
import { useAuth } from '../hooks/useAuth';
import { apiFetch } from '../utils/api';
import { compressImage } from '../utils/imageCompressor';
import { KonexaoLogo } from '../components/ui/KonexaoLogo';

export const PerfilPage: React.FC = () => {
  const { currentUser, updateUser } = useAuth();
  const navigate = useNavigate();

  const [fullName, setFullName] = useState(currentUser?.fullName || '');
  const [neighborhood, setNeighborhood] = useState(currentUser?.neighborhoodName || '');
  const [birthday, setBirthday] = useState(currentUser?.birthday || '');
  const [gender, setGender] = useState<any>(currentUser?.gender || '');
  const [maritalStatus, setMaritalStatus] = useState<any>(currentUser?.maritalStatus || '');
  const [biography, setBiography] = useState(currentUser?.biography || '');
  const [saveSuccess, setSaveSuccess] = useState(false);
  const [isSaving, setIsSaving] = useState(false);

  const handleAvatarUpload = async (e: React.ChangeEvent<HTMLInputElement>) => {
    const file = e.target.files?.[0];
    if (!file || !currentUser) return;

    try {
      setIsSaving(true);
      const base64 = await compressImage(file);
      const res = await apiFetch('/api/users/avatar', {
        method: 'POST',
        headers: { 'Content-Type': 'application/json' },
        body: JSON.stringify({ imageBase64: base64 })
      });

      if (res.ok) {
        const data = await res.json();
        if (data.profilePhotoUrl) {
          updateUser({
            ...currentUser,
            profilePhotoUrl: data.profilePhotoUrl
          });
          setSaveSuccess(true);
          setTimeout(() => setSaveSuccess(false), 2500);
        }
      } else {
        const errData = await res.json().catch(() => ({}));
        setErrorMessage(errData.error || 'Erro ao carregar avatar.');
      }
    } catch (err) {
      console.error('Error uploading avatar:', err);
      setErrorMessage('Erro ao comprimir ou carregar foto.');
    } finally {
      setIsSaving(false);
    }
  };
  const [errorMessage, setErrorMessage] = useState('');

  const handleSaveProfile = async (e: React.FormEvent) => {
    e.preventDefault();
    if (!currentUser) return;
    setIsSaving(true);
    setErrorMessage('');

    try {
      const res = await apiFetch('/api/users/profile', {
        method: 'PUT',
        headers: { 'Content-Type': 'application/json' },
        body: JSON.stringify({
          fullName,
          neighborhoodName: neighborhood,
          birthday: birthday || undefined,
          gender: gender || undefined,
          maritalStatus: maritalStatus || undefined,
          biography: biography || undefined
        })
      });

      if (!res.ok) {
        const errData = await res.json().catch(() => ({}));
        throw new Error(errData.error || 'Erro ao atualizar perfil.');
      }

      const data = await res.json();
      if (data.user) {
        updateUser({
          ...currentUser,
          ...data.user
        });
      } else {
        updateUser({
          ...currentUser,
          fullName,
          neighborhoodName: neighborhood,
          birthday: birthday || undefined,
          gender: gender || undefined,
          maritalStatus: maritalStatus || undefined
        });
      }

      setSaveSuccess(true);
      setTimeout(() => setSaveSuccess(false), 2500);
    } catch (err: any) {
      setErrorMessage(err.message || 'Falha ao atualizar perfil');
    } finally {
      setIsSaving(false);
    }
  };

  return (
    <div className="fixed inset-0 z-50 bg-gray-50 flex flex-col overflow-y-auto">
      <header className="sticky top-0 z-30 bg-white border-b border-gray-100 shadow-xs">
        <div className="max-w-md mx-auto w-full h-16 px-4 flex items-center justify-between">
          <div className="flex items-center gap-2">
            <KonexaoLogo className="w-8 h-8" />
          </div>

          <h2 className="font-black text-gray-900 text-base tracking-tight">Meu Perfil</h2>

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
        {!currentUser ? (
          <div className="bg-white rounded-3xl p-8 shadow-sm border border-gray-100 text-center space-y-4">
            <div className="w-16 h-16 rounded-full bg-indigo-50 text-indigo-600 flex items-center justify-center mx-auto">
              <User className="w-8 h-8" />
            </div>
            <div className="space-y-1">
              <h3 className="font-black text-gray-900 text-base">Modo Visitante (Acesso Livre)</h3>
              <p className="text-xs text-gray-600 leading-relaxed">
                Está a explorar a plataforma livremente. Inicie sessão ou crie uma conta para gerir o seu perfil.
              </p>
            </div>
            <div className="grid grid-cols-2 gap-2.5 pt-2">
              <button
                onClick={() => navigate('/login')}
                className="py-2.5 px-4 rounded-xl bg-indigo-600 hover:bg-indigo-700 text-white font-bold text-xs shadow-sm cursor-pointer"
              >
                Entrar
              </button>
              <button
                onClick={() => navigate('/register')}
                className="py-2.5 px-4 rounded-xl bg-gray-100 hover:bg-gray-200 text-gray-800 font-bold text-xs cursor-pointer"
              >
                Criar Conta
              </button>
            </div>
          </div>
        ) : (
        <div className="bg-white rounded-3xl p-6 shadow-sm border border-gray-100 space-y-6">
          <div className="flex flex-col items-center text-center">
            <div className="relative mb-3">
              {currentUser?.profilePhotoUrl ? (
                <img
                  src={currentUser.profilePhotoUrl}
                  alt="Foto Perfil"
                  className="w-24 h-24 rounded-full object-cover border-4 border-indigo-500 shadow-md"
                />
              ) : (
                <div className="w-24 h-24 rounded-full bg-indigo-50 border-4 border-indigo-500 shadow-md flex items-center justify-center text-indigo-500 font-black text-2xl">
                  {currentUser?.fullName ? currentUser.fullName.charAt(0).toUpperCase() : <User className="w-10 h-10" />}
                </div>
              )}
              <label
                className="absolute bottom-0 right-0 p-2 rounded-full bg-indigo-500 text-white shadow-md hover:bg-indigo-600 transition-all cursor-pointer"
                title="Alterar Foto"
              >
                <Camera className="w-4 h-4" />
                <input
                  type="file"
                  accept="image/*"
                  onChange={handleAvatarUpload}
                  className="hidden"
                />
              </label>
            </div>
            <h3 className="font-black text-lg text-gray-900 flex items-center justify-center gap-1.5">
              {currentUser?.fullName}
              {currentUser?.tier === 'active' && (
                <BadgeCheck className="w-5 h-5 text-blue-500" title="Membro Ativo" />
              )}
              {currentUser?.tier === 'community_leader' && (
                <Crown className="w-5 h-5 text-amber-500" title="Chefe de Comunidade" />
              )}
            </h3>
            
            <div className="w-full mt-3 p-4 bg-gray-50/70 rounded-2xl border border-gray-100 space-y-3 text-sm">
              <div className="flex flex-col items-center">
                <span className="text-[10px] font-bold text-gray-600 uppercase tracking-wider">Localização</span>
                <p className="text-xs font-semibold text-gray-700">
                  {currentUser?.municipalityName}, {currentUser?.provinceName}
                </p>
                <p className="text-[11px] font-medium text-gray-500 mt-2">
                  Usuário desde {(() => {
                    const dateStr = currentUser?.createdAt;
                    if (!dateStr) return 'Agosto/2026';
                    const d = new Date(dateStr);
                    if (isNaN(d.getTime())) return 'Agosto/2026';
                    const month = d.toLocaleDateString('pt-PT', { month: 'long' });
                    return `${month.charAt(0).toUpperCase() + month.slice(1)}/${d.getFullYear()}`;
                  })()}
                </p>
              </div>

              <div className="flex flex-col items-center border-t border-gray-100 pt-2.5">
                <span className="text-[10px] font-bold text-gray-600 uppercase tracking-wider">Contacto</span>
                <p className="text-sm font-bold text-indigo-600">
                  {currentUser?.phone || 'Sem contacto'}
                </p>
              </div>

              <div className="grid grid-cols-2 gap-2 border-t border-gray-100 pt-2.5">
                <div className="flex flex-col items-center border-r border-gray-100">
                  <span className="text-[10px] font-bold text-gray-600 uppercase tracking-wider">Aniversário</span>
                  <p className="text-xs font-bold text-gray-800">
                    {currentUser?.birthday
                      ? (() => {
                          const d = new Date(currentUser.birthday);
                          return isNaN(d.getTime())
                            ? currentUser.birthday
                            : d.toLocaleDateString('pt-PT', { day: 'numeric', month: 'long', year: 'numeric' });
                        })()
                      : 'Não definido'}
                  </p>
                </div>

                <div className="flex flex-col items-center">
                  <span className="text-[10px] font-bold text-gray-600 uppercase tracking-wider">Estado Civil</span>
                  <p className="text-xs font-bold text-gray-800">
                    {(() => {
                      const status = currentUser?.maritalStatus || 'Solteiro';
                      if (currentUser?.gender === 'Feminino') {
                        if (status.toLowerCase() === 'solteiro') return 'Solteira';
                        if (status.toLowerCase() === 'casado') return 'Casada';
                        if (status.toLowerCase() === 'divorciado') return 'Divorciada';
                        if (status.toLowerCase() === 'viúvo') return 'Viúva';
                        if (status.toLowerCase() === 'noivo') return 'Noiva';
                        if (status.toLowerCase() === 'procurando') return 'Procurando';
                      }
                      return status;
                    })()}
                  </p>
                </div>
              </div>
            </div>
          </div>

          <form onSubmit={handleSaveProfile} className="space-y-4">
            <h4 className="text-xs font-black text-indigo-600 uppercase tracking-wider border-b border-gray-100 pb-1 mb-2">
              Editar Dados Pessoais
            </h4>

            <div>
              <label className="block text-xs font-bold text-gray-700 mb-1">Nome Completo</label>
              <input
                type="text"
                value={fullName}
                onChange={(e) => setFullName(e.target.value)}
                className="w-full px-4 py-3 rounded-2xl bg-gray-50 border border-gray-200 text-sm font-semibold text-gray-800 focus:bg-white focus:border-indigo-500 outline-hidden"
                required
              />
            </div>

            <div>
              <label className="block text-xs font-bold text-gray-700 mb-1">Biografia</label>
              <textarea
                value={biography}
                onChange={(e) => setBiography(e.target.value)}
                placeholder="Escreva uma breve biografia sobre si..."
                rows={3}
                maxLength={200}
                className="w-full p-3 rounded-2xl bg-gray-50 border border-gray-200 text-sm font-semibold text-gray-800 focus:bg-white focus:border-indigo-500 outline-hidden resize-none"
              />
            </div>

            <div>
              <label className="block text-xs font-bold text-gray-700 mb-1">Bairro</label>
              <input
                type="text"
                value={neighborhood}
                onChange={(e) => setNeighborhood(e.target.value)}
                className="w-full px-4 py-3 rounded-2xl bg-gray-50 border border-gray-200 text-sm font-semibold text-gray-800 focus:bg-white focus:border-indigo-500 outline-hidden"
              />
            </div>

            <div>
              <label className="block text-xs font-bold text-gray-700 mb-1">Data de Nascimento / Aniversário</label>
              <input
                type="date"
                value={birthday}
                onChange={(e) => setBirthday(e.target.value)}
                className="w-full px-4 py-3 rounded-2xl bg-gray-50 border border-gray-200 text-sm font-semibold text-gray-800 focus:bg-white focus:border-indigo-500 outline-hidden"
              />
            </div>

            <div className="grid grid-cols-2 gap-3">
              <div>
                <label className="block text-xs font-bold text-gray-700 mb-1">Gênero</label>
                <select
                  value={gender}
                  onChange={(e) => setGender(e.target.value)}
                  className="w-full px-4 py-3 rounded-2xl bg-gray-50 border border-gray-200 text-xs font-semibold text-gray-800 focus:bg-white focus:border-indigo-500 outline-hidden"
                >
                  <option value="">Selecione...</option>
                  <option value="Masculino">Masculino</option>
                  <option value="Feminino">Feminino</option>
                  <option value="Outro">Outro</option>
                </select>
              </div>

              <div>
                <label className="block text-xs font-bold text-gray-700 mb-1">Estado Civil</label>
                <select
                  value={maritalStatus}
                  onChange={(e) => setMaritalStatus(e.target.value)}
                  className="w-full px-4 py-3 rounded-2xl bg-gray-50 border border-gray-200 text-xs font-semibold text-gray-800 focus:bg-white focus:border-indigo-500 outline-hidden"
                >
                  <option value="">Selecione...</option>
                  <option value="Solteiro">Solteiro</option>
                  <option value="Casado">Casado</option>
                  <option value="Noivo">Noivo</option>
                  <option value="Procurando">Procurando</option>
                </select>
              </div>
            </div>

            {saveSuccess && (
              <div className="p-3 bg-green-50 text-green-700 rounded-2xl text-xs font-bold flex items-center gap-2">
                <CheckCircle className="w-4 h-4 text-green-600" />
                <span>Perfil atualizado com sucesso!</span>
              </div>
            )}

            <button
              type="submit"
              className="w-full py-3.5 px-4 rounded-2xl bg-indigo-500 hover:bg-indigo-600 text-white font-bold text-sm shadow-md shadow-indigo-500/20 active:scale-98 transition-all flex items-center justify-center gap-2"
            >
              <Save className="w-4 h-4" />
              <span>Guardar Alterações</span>
            </button>
          </form>
        </div>
        )}
      </main>
    </div>
  );
};
