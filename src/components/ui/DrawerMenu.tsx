import React from 'react';
import {
  User as UserIcon,
  Users as GroupIcon,
  FileText,
  Bell,
  Lightbulb,
  Settings,
  LogOut,
  LogIn,
  UserPlus,
  X,
  BarChart2,
  ShieldCheck
} from 'lucide-react';
import { useNavigate } from 'react-router-dom';
import { User } from '../../types';
import { KonexaoLogo } from './KonexaoLogo';

interface DrawerMenuProps {
  isOpen: boolean;
  onClose: () => void;
  currentUser: User | null;
  onSelectOption: (
    option:
      | 'perfil'
      | 'conexoes'
      | 'publicacoes'
      | 'denuncia'
      | 'notificacoes'
      | 'sugestao'
      | 'configuracoes'
      | 'estatisticas'
      | 'admin'
      | 'logout'
  ) => void;
  onUpdateUser?: (user: User) => void;
  onLogout?: () => void;
  unreadNotificationsCount?: number;
}

export const DrawerMenu: React.FC<DrawerMenuProps> = ({
  isOpen,
  onClose,
  currentUser,
  onSelectOption,
  unreadNotificationsCount
}) => {
  const navigate = useNavigate();
  if (!isOpen) return null;

  return (
    <div className="fixed inset-0 z-50 flex items-end justify-center bg-black/50 backdrop-blur-sm transition-opacity">
      <div
        className="w-full max-w-lg bg-white rounded-t-[40px] p-6 shadow-2xl transform transition-transform animate-in slide-in-from-bottom duration-300 max-h-[90vh] overflow-y-auto"
        onClick={(e) => e.stopPropagation()}
      >
        {/* Header */}
        <div className="flex items-center justify-between pb-4 border-b border-gray-100">
          <div className="flex items-center gap-3">
            {currentUser?.profilePhotoUrl ? (
              <img
                src={currentUser.profilePhotoUrl}
                alt={currentUser.fullName || 'Perfil'}
                className="w-12 h-12 rounded-full object-cover border-2 border-indigo-500 shadow-sm"
                onError={(e) => {
                  (e.target as HTMLElement).style.display = 'none';
                }}
              />
            ) : (
              <KonexaoLogo size={48} />
            )}
            <div>
              <h3 className="font-bold text-gray-900 text-base leading-tight">
                {currentUser
                  ? `Olá, ${currentUser.fullName || (currentUser.gender === 'Feminino' ? 'Utilizadora Konexão' : 'Utilizador Konexão')}`
                  : 'Visitante Konexão'}
              </h3>
              <p className="text-xs text-gray-600 mt-0.5">
                {currentUser
                  ? `${currentUser.gender === 'Feminino' ? 'Utilizadora' : 'Utilizador'} ${currentUser.municipalityName ? `de ${currentUser.municipalityName}` : 'da plataforma'}`
                  : 'Acesso livre • Navegação aberta'}
              </p>
            </div>
          </div>

          <button
            onClick={onClose}
            className="min-w-[44px] min-h-[44px] rounded-full bg-gray-100 hover:bg-gray-200 flex items-center justify-center text-gray-600 transition-colors"
          >
            <X className="w-5 h-5" />
          </button>
        </div>

        {/* Guest Auth CTA */}
        {!currentUser && (
          <div className="py-3 border-b border-gray-100 grid grid-cols-2 gap-2.5">
            <button
              onClick={() => {
                onClose();
                navigate('/login');
              }}
              className="py-2.5 px-3 rounded-2xl bg-indigo-600 hover:bg-indigo-700 text-white font-bold text-xs flex items-center justify-center gap-1.5 shadow-sm transition-all cursor-pointer"
            >
              <LogIn className="w-4 h-4" />
              <span>Entrar</span>
            </button>
            <button
              onClick={() => {
                onClose();
                navigate('/register');
              }}
              className="py-2.5 px-3 rounded-2xl bg-indigo-50 hover:bg-indigo-100 text-indigo-700 font-bold text-xs flex items-center justify-center gap-1.5 border border-indigo-100 transition-all cursor-pointer"
            >
              <UserPlus className="w-4 h-4" />
              <span>Criar Conta</span>
            </button>
          </div>
        )}

        {/* Menu Options List */}
        <div className="py-3 divide-y divide-gray-50">
          <button
            onClick={() => {
              onSelectOption('perfil');
              onClose();
            }}
            className="w-full flex items-center gap-4 py-3.5 px-2 hover:bg-gray-50 rounded-2xl text-left transition-colors group"
          >
            <div className="w-10 h-10 rounded-2xl bg-indigo-50 flex items-center justify-center text-indigo-600 group-hover:scale-105 transition-transform">
              <UserIcon className="w-5 h-5" />
            </div>
            <div>
              <span className="font-bold text-gray-800 text-sm block">Perfil</span>
              <span className="text-xs text-gray-600">Editar foto e informações pessoais</span>
            </div>
          </button>

          <button
            onClick={() => {
              onSelectOption('conexoes');
              onClose();
            }}
            className="w-full flex items-center gap-4 py-3.5 px-2 hover:bg-gray-50 rounded-2xl text-left transition-colors group"
          >
            <div className="w-10 h-10 rounded-2xl bg-indigo-50 flex items-center justify-center text-indigo-600 group-hover:scale-105 transition-transform">
              <GroupIcon className="w-5 h-5" />
            </div>
            <div>
              <span className="font-bold text-gray-800 text-sm block">Konexões</span>
              <span className="text-xs text-gray-600">
                {currentUser?.gender === 'Feminino' ? 'Konectadas' : 'Konectados'}, solicitações e bloqueios
              </span>
            </div>
          </button>

          <button
            onClick={() => {
              onSelectOption('sugestao');
              onClose();
            }}
            className="w-full flex items-center gap-4 py-3.5 px-2 hover:bg-gray-50 rounded-2xl text-left transition-colors group"
          >
            <div className="w-10 h-10 rounded-2xl bg-amber-50 flex items-center justify-center text-amber-600 group-hover:scale-105 transition-transform">
              <Lightbulb className="w-5 h-5" />
            </div>
            <div>
              <span className="font-bold text-gray-800 text-sm block">Sugestão</span>
              <span className="text-xs text-gray-600">Enviar melhorias para a equipa</span>
            </div>
          </button>

          <button
            onClick={() => {
              onSelectOption('estatisticas');
              onClose();
            }}
            className="w-full flex items-center gap-4 py-3.5 px-2 hover:bg-gray-50 rounded-2xl text-left transition-colors group"
          >
            <div className="w-10 h-10 rounded-2xl bg-indigo-50 flex items-center justify-center text-indigo-600 group-hover:scale-105 transition-transform">
              <BarChart2 className="w-5 h-5" />
            </div>
            <div>
              <span className="font-bold text-gray-800 text-sm block">Estatísticas</span>
              <span className="text-xs text-gray-600">Estatísticas de publicações e visualizações</span>
            </div>
          </button>

          {currentUser?.role === 'admin' && (
            <button
              onClick={() => {
                onSelectOption('admin');
                onClose();
              }}
              className="w-full flex items-center gap-4 py-3.5 px-2 hover:bg-indigo-50/90 rounded-2xl text-left transition-colors group bg-indigo-50/50 border border-indigo-100/80 my-1"
            >
              <div className="w-10 h-10 rounded-2xl bg-indigo-600 flex items-center justify-center text-white group-hover:scale-105 transition-transform shadow-xs">
                <ShieldCheck className="w-5 h-5" />
              </div>
              <div>
                <span className="font-extrabold text-indigo-950 text-sm block flex items-center gap-2">
                  Administração
                  <span className="bg-indigo-600 text-white text-[9px] uppercase font-black px-1.5 py-0.5 rounded-md">
                    Admin
                  </span>
                </span>
                <span className="text-xs text-indigo-600 font-medium">
                  Gestão da plataforma e agente IA
                </span>
              </div>
            </button>
          )}

          <button
            onClick={() => {
              onSelectOption('configuracoes');
              onClose();
            }}
            className="w-full flex items-center gap-4 py-3.5 px-2 hover:bg-gray-50 rounded-2xl text-left transition-colors group"
          >
            <div className="w-10 h-10 rounded-2xl bg-indigo-50 flex items-center justify-center text-indigo-600 group-hover:scale-105 transition-transform">
              <Settings className="w-5 h-5" />
            </div>
            <div>
              <span className="font-bold text-gray-800 text-sm block">Configurações</span>
              <span className="text-xs text-gray-600">PIN, temas, idioma e conta</span>
            </div>
          </button>

          {currentUser && (
            <button
              onClick={() => {
                onSelectOption('logout');
                onClose();
              }}
              className="w-full flex items-center gap-4 py-3.5 px-2 hover:bg-red-50 rounded-2xl text-left transition-colors group"
            >
              <div className="w-10 h-10 rounded-2xl bg-red-100 flex items-center justify-center text-red-600 group-hover:scale-105 transition-transform">
                <LogOut className="w-5 h-5" />
              </div>
              <div>
                <span className="font-bold text-red-600 text-sm block">Terminar Sessão</span>
                <span className="text-xs text-red-400">Sair com segurança da conta</span>
              </div>
            </button>
          )}
        </div>
      </div>
    </div>
  );
};
