import React from 'react';
import { useLocation, useNavigate } from 'react-router-dom';
import { Bell, Heart, MessageSquare, Repeat, ShoppingBag, Clock, Flag, Trash2, AlertTriangle, CheckCircle, Share2, Tv, UserPlus, Check, MessageCircle, ArrowLeft, PhoneOff } from 'lucide-react';
import { KonexaoLogo } from '../components/ui/KonexaoLogo';
import { useAppStore } from '../store';

interface NotificacoesPageProps {
  notifications: any[];
  onMarkNotificationRead?: (id: string) => Promise<void> | void;
  onOpenMundoComments?: (postId: string) => void;
  setActiveTab?: (tab: 'mercado' | 'comunidade' | 'mundo' | 'conversas') => void;
  onClose: () => void;
  onOpenDirectChatWithUser?: (user: { name: string; avatar: string; phone: string }) => void;
  onNavigateToSubScreen?: (screen: 'perfil' | 'conexoes' | 'publicacoes' | 'denuncia' | 'notificacoes' | 'sugestao' | 'configuracoes', state?: any) => void;
}

export const NotificacoesPage: React.FC<NotificacoesPageProps> = ({
  notifications,
  onMarkNotificationRead,
  onOpenMundoComments,
  setActiveTab,
  onClose,
  onOpenDirectChatWithUser,
  onNavigateToSubScreen
}) => {
  const navigate = useNavigate();
  const location = useLocation();
  const currentUser = useAppStore((state) => state.currentUser);
  const fromTab = location.state?.fromTab || 'mundo';

  // Filter out message/call notifications - notifications menu only receives comments, reactions, views, and publications
  const filteredNotifications = notifications.filter((notif) => {
    const type = notif.type || '';
    const refType = notif.reference_type || '';
    if (
      type === 'market_message' ||
      type === 'message' ||
      type === 'conversation' ||
      refType === 'conversation' ||
      type === 'missed_call'
    ) {
      return false;
    }
    return true;
  });

  // Sort notifications: newest to oldest by default (unified across all menus)
  const sortedNotifications = [...filteredNotifications].sort((a, b) => {
    const timeA = new Date(a.created_at).getTime();
    const timeB = new Date(b.created_at).getTime();
    return timeB - timeA;
  });

  const getNotificationIconDetails = (type: string) => {
    switch (type) {
      case 'comment':
      case 'community_comment':
        return {
          icon: <MessageSquare className="w-4 h-4 text-blue-600" />,
          bg: 'bg-blue-50 border border-blue-100'
        };
      case 'reaction':
      case 'community_reaction':
      case 'market_reaction':
        return {
          icon: <Heart className="w-4 h-4 text-red-500 fill-red-500" />,
          bg: 'bg-red-50 border border-red-100'
        };
      case 'share':
        return {
          icon: <Share2 className="w-4 h-4 text-indigo-600" />,
          bg: 'bg-indigo-50 border border-indigo-100'
        };
      case 'community_live':
        return {
          icon: (
            <div className="relative flex items-center justify-center">
              <Tv className="w-4 h-4 text-red-600" />
              <span className="absolute -top-1 -right-1 w-2 h-2 bg-red-500 rounded-full animate-ping" />
            </div>
          ),
          bg: 'bg-red-100 border border-red-200'
        };
      case 'market_message':
        return {
          icon: <MessageCircle className="w-4 h-4 text-emerald-600" />,
          bg: 'bg-emerald-50 border border-emerald-100'
        };
      case 'connection_request':
        return {
          icon: <UserPlus className="w-4 h-4 text-indigo-600" />,
          bg: 'bg-indigo-50 border border-indigo-100'
        };
      case 'connection_accepted':
        return {
          icon: <Check className="w-4 h-4 text-green-600" />,
          bg: 'bg-green-50 border border-green-100'
        };
      case 'post_expiring':
        return {
          icon: <Clock className="w-4 h-4 text-amber-600" />,
          bg: 'bg-amber-50 border border-amber-100'
        };
      case 'report':
        return {
          icon: <Flag className="w-4 h-4 text-red-600" />,
          bg: 'bg-red-50 border border-red-100'
        };
      case 'post_deleted':
        return {
          icon: <Trash2 className="w-4 h-4 text-gray-600" />,
          bg: 'bg-gray-100 border border-gray-200'
        };
      case 'account_suspended':
        return {
          icon: <AlertTriangle className="w-4 h-4 text-red-600" />,
          bg: 'bg-red-100 border border-red-200'
        };
      case 'account_reactivated':
        return {
          icon: <CheckCircle className="w-4 h-4 text-green-600" />,
          bg: 'bg-green-50 border border-green-100'
        };
      case 'missed_call':
        return {
          icon: <PhoneOff className="w-4 h-4 text-red-600" />,
          bg: 'bg-red-50 border border-red-100'
        };
      default:
        return {
          icon: <Bell className="w-4 h-4 text-gray-600" />,
          bg: 'bg-gray-50 border border-gray-100'
        };
    }
  };

  const formatRelativeTime = (dateStr: string) => {
    try {
      const date = new Date(dateStr);
      const now = new Date();
      const diffMs = now.getTime() - date.getTime();
      const diffMin = Math.floor(diffMs / 60000);
      const diffHrs = Math.floor(diffMs / 3600000);
      const diffDays = Math.floor(diffMs / 86400000);

      if (diffMin < 1) return 'agora';
      if (diffMin < 60) return `${diffMin} min`;
      if (diffHrs < 24) return `${diffHrs} h`;
      return `${diffDays} ${diffDays === 1 ? 'dia' : 'dias'}`;
    } catch (e) {
      return 'algum tempo';
    }
  };

  const handleNotificationClick = async (notif: any) => {
    if (onMarkNotificationRead) {
      await onMarkNotificationRead(notif.id);
    }

    // 1. Conversation notifications: reference_type === 'conversation' or message types
    if (notif.reference_type === 'conversation' || notif.type === 'market_message' || notif.type === 'message') {
      const targetUserId = notif.reference_id || notif.sender_id || notif.user_id;
      if (targetUserId) {
        navigate(`/conversas?userId=${targetUserId}`);
      } else {
        const senderName = notif.sender_name || notif.user_name || 'Utilizador';
        const senderAvatar = notif.sender_avatar || notif.user_avatar || '';
        const senderPhone = notif.sender_phone || '';
        if (onOpenDirectChatWithUser) {
          onOpenDirectChatWithUser({
            name: senderName,
            avatar: senderAvatar,
            phone: senderPhone
          });
        } else if (setActiveTab) {
          setActiveTab('conversas');
        }
      }
      onClose();
      return;
    }

    // 2. Post notifications: reference_type === 'post' or post-related types
    if (
      notif.reference_type === 'post' ||
      notif.type === 'comment' ||
      notif.type === 'reaction' ||
      notif.type === 'share' ||
      notif.type === 'post' ||
      notif.type === 'community_comment' ||
      notif.type === 'community_reaction' ||
      notif.type === 'market_reaction'
    ) {
      const postId = notif.reference_id || notif.post_id;
      const isMarket = notif.type?.includes('market') || notif.post_type === 'mercado' || fromTab === 'mercado';
      const isCommunity = notif.type?.includes('community') || notif.post_type === 'comunidade' || fromTab === 'comunidade';
      const openComments = notif.type === 'comment' || notif.type === 'community_comment';

      if (isMarket) {
        if (postId) {
          navigate(`/mercado?postId=${postId}${openComments ? '&openComments=true' : ''}`);
        }
        if (setActiveTab) {
          setActiveTab('mercado');
        }
      } else if (isCommunity) {
        if (postId) {
          navigate(`/comunidade?postId=${postId}${openComments ? '&openComments=true' : ''}`);
        }
        if (setActiveTab) {
          setActiveTab('comunidade');
        }
      } else {
        if (postId) {
          navigate(`/?postId=${postId}${openComments ? '&openComments=true' : ''}`);
        } else if (setActiveTab) {
          setActiveTab('mundo');
        }
      }
      onClose();
      return;
    }

    // 3. Connection notifications
    if (notif.reference_type === 'connection' || notif.type === 'connection_request' || notif.type === 'connection_accepted') {
      if (onNavigateToSubScreen) {
        if (notif.type === 'connection_request') {
          onNavigateToSubScreen('conexoes', { initialTab: 'solicitacoes' });
        } else {
          onNavigateToSubScreen('conexoes');
        }
      }
      onClose();
      return;
    }

    // Other system notifications
    if (notif.type === 'post_expiring') {
      if (notif.reference_id && onOpenMundoComments) {
        onOpenMundoComments(notif.reference_id);
      } else if (onNavigateToSubScreen) {
        onNavigateToSubScreen('publicacoes');
      }
    }

    onClose();
  };

  const getHeaderTitle = () => {
    switch (fromTab) {
      case 'mundo':
        return 'Notificações do mundo';
      case 'comunidade':
        return 'Notificações da comunidade';
      case 'mercado':
        return 'Notificações do mercado';
      default:
        return 'Notificações';
    }
  };

  return (
    <div className="fixed inset-0 z-50 bg-gray-50 flex flex-col overflow-y-auto">
      <header className="sticky top-0 z-30 bg-white border-b border-gray-100 shadow-xs">
        <div className="max-w-md mx-auto w-full h-16 px-4 flex items-center justify-between">
          <div className="flex items-center gap-2">
            <KonexaoLogo className="w-8 h-8" />
          </div>

          <h2 className="font-black text-gray-900 text-base tracking-tight">{getHeaderTitle()}</h2>

          <button
            onClick={onClose}
            className="w-11 h-11 rounded-full bg-gray-100 hover:bg-gray-200 flex items-center justify-center text-gray-700 font-bold transition-colors shrink-0"
            title="Voltar"
          >
            <ArrowLeft className="w-5 h-5" />
          </button>
        </div>
      </header>

      <main className="flex-1 max-w-md mx-auto w-full p-4 space-y-4 pb-12">
        <div className="space-y-4 animate-in fade-in duration-200">

          {/* Notifications List */}
          <div className="space-y-2.5">
            {sortedNotifications.length === 0 ? (
              <div className="bg-white rounded-3xl p-12 text-center border border-gray-100 flex flex-col items-center justify-center space-y-3">
                <div className="w-12 h-12 bg-gray-50 rounded-2xl flex items-center justify-center text-gray-600">
                  <Bell className="w-6 h-6" />
                </div>
                <div className="space-y-1">
                  <h4 className="font-bold text-gray-800 text-xs">
                    {!currentUser ? 'Notificações em Acesso Livre' : 'Nenhuma notificação'}
                  </h4>
                  <p className="text-[10px] text-gray-600 max-w-[220px] mx-auto">
                    {!currentUser
                      ? 'Entre na sua conta para receber e acompanhar notificações personalizadas.'
                      : 'Não tem notificações novas de momento para o filtro selecionado.'}
                  </p>
                </div>
                {!currentUser && (
                  <div className="flex items-center gap-2 pt-2">
                    <button
                      onClick={() => navigate('/login')}
                      className="px-4 py-2 rounded-xl bg-indigo-600 hover:bg-indigo-700 text-white text-xs font-bold cursor-pointer"
                    >
                      Entrar
                    </button>
                    <button
                      onClick={() => navigate('/register')}
                      className="px-4 py-2 rounded-xl bg-gray-100 hover:bg-gray-200 text-gray-800 text-xs font-bold cursor-pointer"
                    >
                      Criar Conta
                    </button>
                  </div>
                )}
              </div>
            ) : (
              sortedNotifications.map((notif) => {
                const iconDetails = getNotificationIconDetails(notif.type);
                return (
                  <button
                    key={notif.id}
                    onClick={() => handleNotificationClick(notif)}
                    className={`w-full text-left p-4 rounded-3xl transition-all border flex items-start gap-3 hover:shadow-xs group cursor-pointer ${
                      notif.is_read ? 'bg-white border-gray-100' : 'bg-indigo-50/50 border-indigo-100 hover:bg-indigo-50 shadow-sm relative'
                    }`}
                  >
                    {/* Icon Container */}
                    <div className={`w-9 h-9 shrink-0 rounded-2xl flex items-center justify-center ${iconDetails.bg}`}>
                      {iconDetails.icon}
                    </div>

                    {/* Content details */}
                    <div className="flex-1 space-y-1 min-w-0">
                      <p className={`text-xs leading-relaxed transition-colors break-words ${notif.is_read ? 'text-gray-700 font-medium group-hover:text-gray-900' : 'text-gray-900 font-bold group-hover:text-indigo-950'}`}>
                        {notif.message}
                      </p>
                      <span className="text-[9px] text-gray-600 font-bold block">
                        {formatRelativeTime(notif.created_at)}
                      </span>
                    </div>

                    {/* Unread circle dot */}
                    {!notif.is_read && (
                      <span className="w-2 h-2 rounded-full bg-indigo-500 mt-1.5 shrink-0 animate-pulse" />
                    )}
                  </button>
                );
              })
            )}
          </div>
        </div>
      </main>
    </div>
  );
};
