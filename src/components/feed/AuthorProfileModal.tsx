import { apiFetch } from "../../utils/api";
import React, { useEffect, useState } from 'react';
import { useNavigate } from 'react-router-dom';
import { X, MapPin, Users, MessageSquare, UserPlus, UserMinus, Settings, Clock, BadgeCheck, Crown, ShieldCheck } from 'lucide-react';
import { isSeedProfile } from '../../utils/seedProfile';

interface AuthorProfileModalProps {
  author: {
    id?: string;
    name: string;
    avatar: string;
    province?: string;
    municipality?: string;
    neighborhood?: string;
    connectionsCount?: number;
    phone?: string;
    tier?: 'standard' | 'active' | 'community_leader';
    isConnected?: boolean;
    connectionStatus?: 'pending' | 'accepted' | 'rejected' | string;
    connectionDirection?: 'sent' | 'received';
    connectionId?: string;
    isOwnProfile?: boolean;
  } | null;
  currentUser?: { id?: string; fullName?: string; name?: string; phone?: string } | null;
  onClose: () => void;
  onStartChat?: (author: any) => void;
  onConnect?: (author: any) => void;
  onDisconnect?: (author: any) => void;
  onEditProfile?: () => void;
  onAcceptConnection?: (connectionId: string) => void;
  onRejectConnection?: (connectionId: string) => void;
}

export const AuthorProfileModal: React.FC<AuthorProfileModalProps> = ({
  author,
  currentUser,
  onClose,
  onStartChat,
  onConnect,
  onDisconnect,
  onEditProfile,
  onAcceptConnection,
  onRejectConnection
}) => {
  const navigate = useNavigate();
  const [isConnected, setIsConnected] = useState<boolean>(!!author?.isConnected || author?.connectionStatus === 'accepted');
  const [connectionStatus, setConnectionStatus] = useState<string | undefined>(
    author?.connectionStatus || (author?.isConnected ? 'accepted' : undefined)
  );
  const [isProcessingConnect, setIsProcessingConnect] = useState(false);
  const [profileDetails, setProfileDetails] = useState<{
    id?: string;
    birthday?: string;
    gender?: string;
    maritalStatus?: string;
    phone?: string;
    biography?: string;
    tier?: string;
  } | null>(null);
  const [connectionsCount, setConnectionsCount] = useState<number>(author?.connectionsCount !== undefined ? author.connectionsCount : 0);

  useEffect(() => {
    if (author) {
      setIsConnected(!!author.isConnected || author.connectionStatus === 'accepted');
      setConnectionStatus(author.connectionStatus || (author.isConnected ? 'accepted' : undefined));
      if (author.connectionsCount !== undefined) {
        setConnectionsCount(author.connectionsCount);
      }
      document.body.style.overflow = 'hidden';
    }
    return () => {
      document.body.style.overflow = 'auto';
    };
  }, [author]);

  useEffect(() => {
    if (author?.phone) {
      apiFetch(`/api/users/profile?phone=${encodeURIComponent(author.phone)}`)
        .then((res) => res.json())
        .then((data) => {
          if (data && !data.error) {
            setProfileDetails(data);
          }
        })
        .catch(() => {});
    } else {
      setProfileDetails(null);
    }
  }, [author]);

  useEffect(() => {
    const userId = author?.id || profileDetails?.id;
    if (userId) {
      apiFetch(`/api/users/${userId}/stats`)
        .then((res) => res.json())
        .then((data) => {
          if (data && data.connectionsCount !== undefined) {
            setConnectionsCount(data.connectionsCount);
          }
        })
        .catch(() => {});
    }
  }, [author, profileDetails]);

  const isOwn = Boolean(
    author?.isOwnProfile ||
      (currentUser &&
        ((author?.id && currentUser.id && author.id === currentUser.id) ||
          (author?.name && (currentUser.fullName || (currentUser as any).name) && author.name === (currentUser.fullName || (currentUser as any).name)) ||
          (author?.phone && currentUser.phone && author.phone === currentUser.phone)))
  );

  useEffect(() => {
    if (author && isOwn) {
      onClose();
      if (onEditProfile) {
        onEditProfile();
      }
    }
  }, [author, isOwn]);

  if (!author || isOwn) return null;

  return (
    <div className="fixed inset-0 z-50 bg-black/60 backdrop-blur-sm flex items-center justify-center p-4">
      <div className="bg-white rounded-[32px] p-6 max-w-sm w-full shadow-2xl relative animate-in zoom-in-95">
        {/* Right side close button */}
        <button
          onClick={onClose}
          className="absolute top-4 right-4 min-w-[44px] min-h-[44px] rounded-full bg-gray-100 hover:bg-gray-200 flex items-center justify-center text-gray-600 transition-colors shadow-sm cursor-pointer"
          title="Fechar"
        >
          <X className="w-5 h-5" />
        </button>

        <div className="flex flex-col items-center text-center pt-2">
          {/* Large circular centered profile picture */}
          <div className="relative mb-4">
            <img
              src={author.avatar || 'https://images.unsplash.com/photo-1507003211169-0a1dd7228f2d?w=200'}
              alt={author.name}
              className="w-24 h-24 rounded-full object-cover border-4 border-indigo-500 shadow-xl"
            />
          </div>

          {/* Full name */}
          <h3 className="font-black text-gray-900 text-lg leading-tight mb-1 flex items-center justify-center gap-1.5 flex-wrap">
            <span>{author.name}</span>
            {isSeedProfile(author) && (
              <span className="text-[10px] font-extrabold bg-indigo-50 text-indigo-700 px-2 py-0.5 rounded-full border border-indigo-200">
                Equipa Konexão
              </span>
            )}
            {((profileDetails as any)?.tier === 'active' || author.tier === 'active') && !isSeedProfile(author) && (
              <BadgeCheck className="w-5 h-5 text-blue-500" title="Membro Ativo" />
            )}
            {((profileDetails as any)?.tier === 'community_leader' || author.tier === 'community_leader') && !isSeedProfile(author) && (
              <Crown className="w-5 h-5 text-amber-500" title="Chefe de Comunidade" />
            )}
          </h3>

          {/* Location */}
          <p className="text-xs text-gray-600 mb-1 flex items-center justify-center gap-1 font-semibold">
            <MapPin className="w-3.5 h-3.5 text-indigo-500 shrink-0" />
            <span>
              {[author.province, author.municipality, author.neighborhood].filter(Boolean).join(', ') || 'Luanda, Talatona'}
            </span>
          </p>

          {/* Registration Date */}
          <p className="text-[11px] text-gray-500 mb-3 font-medium">
            {(() => {
              const dateStr = (profileDetails as any)?.createdAt || (author as any)?.createdAt;
              if (!dateStr) return 'Usuário desde agosto/2025';
              try {
                const d = new Date(dateStr);
                if (isNaN(d.getTime())) return 'Usuário desde agosto/2025';
                const months = ['janeiro', 'fevereiro', 'março', 'abril', 'maio', 'junho', 'julho', 'agosto', 'setembro', 'outubro', 'novembro', 'dezembro'];
                const month = months[d.getMonth()];
                const year = d.getFullYear();
                return `Usuário desde ${month}/${year}`;
              } catch (e) {
                return 'Usuário desde agosto/2025';
              }
            })()}
          </p>

          {/* Expanded Profile Info (Alargado) */}
          <div className="w-full bg-gray-50 rounded-2xl p-3 mb-4 border border-gray-100 text-xs space-y-2.5">
            {((profileDetails as any)?.biography || author.biography) && (
              <div className="border-b border-gray-100 pb-2.5">
                <span className="text-[10px] font-bold text-gray-500 uppercase tracking-wider block mb-0.5">Biografia</span>
                <p className="text-xs italic text-gray-700 leading-relaxed">
                  "{(profileDetails as any)?.biography || author.biography}"
                </p>
              </div>
            )}

            <div>
              <span className="text-[10px] font-bold text-gray-500 uppercase tracking-wider block">Contacto</span>
              <p className="text-sm font-bold text-indigo-600 mt-0.5">
                {isSeedProfile(author) || isSeedProfile(profileDetails)
                  ? 'Equipa Konexão'
                  : (author.phone || profileDetails?.phone || 'Sem contacto')}
              </p>
            </div>

            <div className="grid grid-cols-2 gap-2 border-t border-gray-100 pt-2.5">
              <div className="border-r border-gray-100 pr-1 text-center">
                <span className="text-[10px] font-bold text-gray-500 uppercase tracking-wider block">Aniversário</span>
                <p className="font-bold text-gray-800 mt-0.5">
                  {profileDetails?.birthday
                    ? (() => {
                        const d = new Date(profileDetails.birthday);
                        return isNaN(d.getTime())
                          ? profileDetails.birthday
                          : d.toLocaleDateString('pt-PT', { day: 'numeric', month: 'short' });
                      })()
                    : 'Não definido'}
                </p>
              </div>

              <div className="text-center">
                <span className="text-[10px] font-bold text-gray-500 uppercase tracking-wider block">Estado Civil</span>
                <p className="font-bold text-gray-800 mt-0.5">
                  {profileDetails
                    ? (() => {
                        const status = profileDetails.maritalStatus || 'Solteiro';
                        if (profileDetails.gender === 'Feminino') {
                          if (status.toLowerCase() === 'solteiro') return 'Solteira';
                          if (status.toLowerCase() === 'casado') return 'Casada';
                          if (status.toLowerCase() === 'divorciado') return 'Divorciada';
                          if (status.toLowerCase() === 'viúvo') return 'Viúva';
                        }
                        return status;
                      })()
                    : 'Não definido'}
                </p>
              </div>
            </div>
          </div>

          {/* Connection count */}
          <div className="mb-4 bg-indigo-50 text-indigo-700 px-4 py-2 rounded-2xl text-xs font-bold flex items-center justify-center gap-2 border border-indigo-100 shadow-sm w-full">
            <Users className="w-4 h-4 text-indigo-600" />
            <span>
              {isSeedProfile(author) || isSeedProfile(profileDetails)
                ? 'Equipa Konexão'
                : `${connectionsCount} Konexões`}
            </span>
          </div>

          {/* Contextual Action Buttons */}
          <div className="w-full space-y-2">
            {isOwn ? (
              <button
                onClick={() => {
                  onClose();
                  if (onEditProfile) onEditProfile();
                }}
                className="w-full py-3 bg-indigo-600 hover:bg-indigo-500 text-white font-bold text-xs rounded-2xl shadow-md shadow-indigo-600/30 flex items-center justify-center gap-2 transition-all active:scale-95 cursor-pointer"
              >
                <Settings className="w-4 h-4" />
                <span>Editar perfil</span>
              </button>
            ) : isSeedProfile(author) || isSeedProfile(profileDetails) ? (
              <div className="w-full py-3 bg-indigo-50/90 border border-indigo-200/80 rounded-2xl text-center flex items-center justify-center gap-2">
                <ShieldCheck className="w-4 h-4 text-indigo-600" />
                <span className="text-xs font-bold text-indigo-700">Membro Oficial da Equipa Konexão</span>
              </div>
            ) : connectionStatus === 'pending' ? (
              author?.connectionDirection === 'received' ? (
                <div className="grid grid-cols-2 gap-2">
                  <button
                    onClick={() => {
                      if (author?.connectionId && onAcceptConnection) {
                        onAcceptConnection(author.connectionId);
                      }
                      setConnectionStatus('accepted');
                      setIsConnected(true);
                    }}
                    className="py-3 bg-indigo-600 hover:bg-indigo-500 text-white font-bold text-xs rounded-2xl shadow-md shadow-indigo-600/30 flex items-center justify-center gap-1.5 transition-all active:scale-95 cursor-pointer"
                  >
                    <span>Aceitar</span>
                  </button>
                  <button
                    onClick={() => {
                      if (author?.connectionId && onRejectConnection) {
                        onRejectConnection(author.connectionId);
                      }
                      setConnectionStatus(undefined);
                      setIsConnected(false);
                    }}
                    className="py-3 bg-red-50 hover:bg-red-100 text-red-600 font-bold text-xs rounded-2xl border border-red-100 flex items-center justify-center gap-1.5 transition-all active:scale-95 cursor-pointer"
                  >
                    <span>Rejeitar</span>
                  </button>
                </div>
              ) : (
                <div className="space-y-2">
                  <div className="w-full py-3 bg-gray-100 text-gray-700 font-bold text-xs rounded-2xl border border-gray-200 flex items-center justify-center gap-2 shadow-none">
                    <Clock className="w-4 h-4 text-gray-500" />
                    <span>Solicitação Enviada</span>
                  </div>
                  <button
                    onClick={() => {
                      setConnectionStatus(undefined);
                      setIsConnected(false);
                      if (onDisconnect && author?.connectionId) {
                        onDisconnect(author);
                      }
                    }}
                    className="w-full py-2.5 bg-red-50 hover:bg-red-100 text-red-600 font-bold text-xs rounded-2xl border border-red-100 flex items-center justify-center gap-1.5 transition-all active:scale-95 cursor-pointer"
                  >
                    <span>Cancelar Pedido</span>
                  </button>
                </div>
              )
            ) : isConnected || connectionStatus === 'accepted' ? (
              <div className="grid grid-cols-2 gap-2">
                 <button
                  onClick={() => {
                    setIsConnected(false);
                    setConnectionStatus(undefined);
                    if (onDisconnect) onDisconnect(author);
                  }}
                  className="py-3 bg-red-50 hover:bg-red-100 text-red-600 font-bold text-xs rounded-2xl border border-red-100 flex items-center justify-center gap-1.5 transition-all active:scale-95 cursor-pointer"
                >
                  <UserMinus className="w-4 h-4" />
                  <span>Deskonectar</span>
                </button>

                <button
                  onClick={async () => {
                    onClose();
                    if (!currentUser) {
                      navigate('/login');
                      return;
                    }
                    try {
                      await apiFetch('/api/conversations', {
                        method: 'POST',
                        headers: { 'Content-Type': 'application/json' },
                        body: JSON.stringify({ participantId: author.id })
                      });
                      navigate(`/conversas?userId=${author.id}`);
                      if (onStartChat) onStartChat(author);
                    } catch (e) {
                      console.error('Failed to initiate conversation', e);
                      navigate(`/conversas?userId=${author.id}`);
                      if (onStartChat) onStartChat(author);
                    }
                  }}
                  className="py-3 bg-indigo-600 hover:bg-indigo-500 text-white font-bold text-xs rounded-2xl shadow-md shadow-indigo-600/30 flex items-center justify-center gap-1.5 transition-all active:scale-95 cursor-pointer"
                >
                  <MessageSquare className="w-4 h-4" />
                  <span>Conversar</span>
                </button>
              </div>
            ) : (
              <button
                disabled={isProcessingConnect}
                onClick={() => {
                  if (!currentUser) {
                    onClose();
                    navigate('/login');
                    return;
                  }
                  setIsProcessingConnect(true);
                  setTimeout(() => {
                    setIsProcessingConnect(false);
                    setConnectionStatus('pending');
                    if (onConnect) onConnect(author);
                  }, 600);
                }}
                className="w-full py-3 bg-indigo-600 hover:bg-indigo-500 text-white font-bold text-xs rounded-2xl shadow-md shadow-indigo-600/30 flex items-center justify-center gap-2 transition-all active:scale-95 cursor-pointer disabled:opacity-75"
              >
                {isProcessingConnect ? (
                  <>
                    <Clock className="w-4 h-4 animate-spin text-white" />
                    <span>A processar...</span>
                  </>
                ) : (
                  <>
                    <UserPlus className="w-4 h-4" />
                    <span>{currentUser ? 'Konectar' : 'Entrar para Konectar'}</span>
                  </>
                )}
              </button>
            )}
          </div>
        </div>
      </div>
    </div>
  );
};
