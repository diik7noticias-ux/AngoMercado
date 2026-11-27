import React, { useState, useEffect } from 'react';
import { BrowserRouter, Routes, Route, Navigate, useLocation, useNavigate } from 'react-router-dom';
import { motion, AnimatePresence } from 'motion/react';
import { Analytics } from '@vercel/analytics/react';



import { Navbar } from './components/ui/Navbar';
import { SubTopbar } from './components/ui/SubTopbar';
import { BottomNav } from './components/ui/BottomNav';
import { DrawerMenu } from './components/ui/DrawerMenu';











import { CreatePostModal } from './components/feed/CreatePostModal';
import { VoiceCallOverlay } from './components/chat/VoiceCallOverlay';
import { useAuth } from './hooks/useAuth';
import { useNotifications } from './hooks/useNotifications';
import { useAppStore } from './store';
import { User, Contact } from './types';
import { getStoredConversations } from './services/chatService';

import { supabase } from './utils/supabase';
import { apiFetch } from './utils/api';
import { AppInitializer } from './components/AppInitializer';

const FeedSkeleton = () => (
  <div className="pb-24 pt-28 max-w-xl mx-auto px-3 space-y-4">
    <div className="bg-gradient-to-r from-gray-200 to-gray-300 rounded-2xl p-4 h-20 mb-4 animate-pulse flex items-center justify-between shadow-xs">
      <div className="w-1/2 h-5 bg-gray-300 rounded-lg" />
      <div className="w-8 h-8 bg-gray-300 rounded-full" />
    </div>
    {[1, 2, 3, 4].map((i) => (
      <div key={i} className="animate-pulse bg-gray-200 rounded-2xl h-40 mb-4 p-4 flex flex-col justify-between shadow-xs">
        <div className="flex items-center gap-3">
          <div className="w-10 h-10 rounded-full bg-gray-300" />
          <div className="flex-1 space-y-2">
            <div className="w-32 h-3.5 bg-gray-300 rounded-md" />
            <div className="w-20 h-2.5 bg-gray-300/60 rounded-md" />
          </div>
        </div>
        <div className="space-y-2 pt-2">
          <div className="w-3/4 h-3 bg-gray-300 rounded-md" />
          <div className="w-1/2 h-3 bg-gray-300 rounded-md" />
        </div>
      </div>
    ))}
  </div>
);

import { WelcomePage } from './pages/WelcomePage';
import { LoginPage } from './pages/LoginPage';
import { RegisterPage } from './pages/RegisterPage';
import { MundoFeedPage } from './pages/MundoFeedPage';
import { ComunidadeFeedPage } from './pages/ComunidadeFeedPage';
import { MercadoFeedPage } from './pages/MercadoFeedPage';
import { ConversasHubPage } from './pages/ConversasHubPage';
import { PerfilPage } from './pages/PerfilPage';
import { ConexoesPage } from './pages/ConexoesPage';
import { PublicacoesPage } from './pages/PublicacoesPage';
import { DenunciaPage } from './pages/DenunciaPage';
import { NotificacoesPage } from './pages/NotificacoesPage';
import { SugestaoPage } from './pages/SugestaoPage';
import { ConfiguracoesPage } from './pages/ConfiguracoesPage';
import { PrivacyPolicyPage } from './pages/PrivacyPolicyPage';
import { AdminPage } from './pages/AdminPage';


const AuthRoute = ({ children }: { children: React.ReactNode }) => {
  const { currentUser, isInitializing, isLoggingIn } = useAuth();
  if (isInitializing || isLoggingIn) return <FeedSkeleton />;
  if (currentUser) {
    const redirectUrl = sessionStorage.getItem('redirect_after_login');
    if (redirectUrl) {
      sessionStorage.removeItem('redirect_after_login');
      return <Navigate to={redirectUrl} replace />;
    }
    return <Navigate to="/" replace />;
  }
  return <>{children}</>;
};

const MainLayout = () => {
  const navigate = useNavigate();
  const location = useLocation();
  const { currentUser, logout, updateUser } = useAuth();
  const { notifications, markAsRead } = useNotifications(currentUser?.id);
  const theme = useAppStore(state => state.theme);
  const isImmersiveMode = useAppStore(state => state.isImmersiveMode);
  const setIsImmersiveMode = useAppStore(state => state.setIsImmersiveMode);
  
  useEffect(() => {
    // Automatically turn off immersive mode when navigating to other screens
    setIsImmersiveMode(false);
  }, [location.pathname, setIsImmersiveMode]);

  // Smart Data Prefetching (Stale-While-Revalidate & Background Preload)
  useEffect(() => {
    const prefetchData = async () => {
      try {
        const types = ['comunidade', 'mundo', 'mercado'] as const;
        for (const t of types) {
          let url = `/api/posts?type=${t}`;
          if (t === 'comunidade' && currentUser?.municipalityId) {
            url += `&municipalityId=${encodeURIComponent(currentUser.municipalityId)}`;
          }
          apiFetch(url).then(async (res) => {
            if (res.ok) {
              const data = await res.json();
              useAppStore.getState().setPosts((prevPosts) => {
                const other = prevPosts.filter(p => p.type !== t);
                return [...other, ...data];
              });
            }
          }).catch(() => {});
        }

        if (currentUser?.id) {
          apiFetch('/api/conversations').then(async (res) => {
            if (res.ok) {
              const data = await res.json();
              if (Array.isArray(data)) {
                useAppStore.getState().setConversations(data);
              }
            }
          }).catch(() => {});

          apiFetch(`/api/notifications?userId=${currentUser.id}`).then(async (res) => {
            if (res.ok) {
              const data = await res.json();
              if (Array.isArray(data)) {
                useAppStore.getState().setNotifications(data);
              }
            }
          }).catch(() => {});
        }
      } catch (err) {
        console.error('Prefetch error:', err);
      }
    };

    prefetchData();
  }, [currentUser?.id]);
  
  const [isDrawerOpen, setIsDrawerOpen] = useState(false);
  const [showPlusModal, setShowPlusModal] = useState(false);
  const [showCreateMundoPostModal, setShowCreateMundoPostModal] = useState(false);
  const [showGuestAuthModal, setShowGuestAuthModal] = useState(false);
  const [activeVoiceCall, setActiveVoiceCall] = useState<Contact | null>(null);
  const [directChatUser, setDirectChatUser] = useState<any>(null);

  useEffect(() => {
    const params = new URLSearchParams(window.location.search);
    if (params.get('callAction') === 'accept' && params.get('callId')) {
      const callId = params.get('callId')!;
      const callerName = params.get('callerName') || 'Utilizador';
      const callType = (params.get('callType') || 'voz') as 'voz' | 'video';
      
      setActiveVoiceCall({
        id: callId,
        name: callerName,
        phone: '',
        location: '',
        callType,
        isIncoming: true
      });
      
      // Clean up URL
      window.history.replaceState({}, '', window.location.pathname);
    }
  }, []);
  const conversations = useAppStore(state => state.conversations);
  const setConversations = useAppStore(state => state.setConversations);

  const handleUpdate = () => {
    setConversations(getStoredConversations());
  };

  useEffect(() => {
    window.addEventListener('storage', handleUpdate);

    let channel: any = null;
    const rawUrl = (import.meta as any).env.VITE_SUPABASE_URL;
    if (rawUrl && !rawUrl.includes('placeholder')) {
      const channelName = `app-conversations-${Math.random().toString(36).substring(2, 9)}`;
      channel = supabase
        .channel(channelName)
        .on(
          'postgres_changes',
          { event: '*', schema: 'public', table: 'conversations' },
          () => {
            setConversations(getStoredConversations());
          }
        )
        .subscribe();
    }

    const handleKeyDown = (e: KeyboardEvent) => {
      if (e.key === 'Escape') {
        setIsDrawerOpen(false);
        setShowPlusModal(false);
        setShowCreateMundoPostModal(false);
        setActiveVoiceCall(null);
        setDirectChatUser(null);
      }
    };
    window.addEventListener('keydown', handleKeyDown);

    return () => {
      window.removeEventListener('storage', handleUpdate);
      window.removeEventListener('keydown', handleKeyDown);
      if (channel) {
        supabase.removeChannel(channel);
      }
    };
  }, []);

  const unreadSystemNotifs = notifications.filter((n) => !n.is_read);
  const unreadMissedCalls = unreadSystemNotifs.filter(n => n.type === 'missed_call').length;
  const unreadConversasCount = conversations.reduce((acc, c) => acc + (c.unreadCount || 0), 0) + unreadMissedCalls;

  const unreadMercadoPosts = unreadSystemNotifs.filter(n => ['new_post_market', 'post_market', 'market_post'].includes(n.type)).length;
  const unreadComunidadePosts = unreadSystemNotifs.filter(n => ['new_post_community', 'post_community', 'community_post'].includes(n.type)).length;
  const unreadMundoPosts = unreadSystemNotifs.filter(n => ['new_post_mundo', 'post_mundo', 'mundo_post', 'post'].includes(n.type)).length;

  const nonMessageSystemNotifs = unreadSystemNotifs.filter((n) => {
    const type = n.type || '';
    const refType = n.reference_type || '';
    return type !== 'market_message' && type !== 'message' && type !== 'conversation' && refType !== 'conversation' && type !== 'missed_call';
  });

  const totalUnreadCount = unreadConversasCount + nonMessageSystemNotifs.length;

  // Dynamic Browser Tab Title Counter (Free, Built-in algorithm)
  useEffect(() => {
    if (totalUnreadCount > 0) {
      document.title = `(${totalUnreadCount > 99 ? '99+' : totalUnreadCount}) Konexão`;
    } else {
      document.title = 'Konexão - Rede Social';
    }
  }, [totalUnreadCount]);

  // Free Native Browser Notification API support
  useEffect(() => {
    if ('Notification' in window && Notification.permission === 'default') {
      Notification.requestPermission().catch(() => {});
    }
  }, []);

  const getContextualNotificationCount = () => {
    return nonMessageSystemNotifs.length;
  };

  const getActiveTab = () => {
    const path = location.pathname;
    if (path === '/') return 'mundo';
    if (path.startsWith('/comunidade')) return 'comunidade';
    if (path.startsWith('/mercado')) return 'mercado';
    if (path.startsWith('/conversas')) return 'conversas';
    return 'mundo';
  };
  const activeTab = getActiveTab();

  const handlePlusClick = () => {
    setIsDrawerOpen(false);
    setActiveVoiceCall(null);
    setDirectChatUser(null);
    if (!currentUser) {
      setShowGuestAuthModal(true);
      return;
    }
    if (activeTab === 'mundo') {
      setShowPlusModal(false);
      setShowCreateMundoPostModal(true);
    } else {
      setShowCreateMundoPostModal(false);
      setShowPlusModal(true);
    }
  };

  const [searchQuery, setSearchQuery] = useState('');

  useEffect(() => {
    setSearchQuery('');
    setShowPlusModal(false);
    setShowCreateMundoPostModal(false);
  }, [location.pathname]);

  const handleOpenDrawer = () => {
    setShowPlusModal(false);
    setShowCreateMundoPostModal(false);
    setActiveVoiceCall(null);
    setIsDrawerOpen(true);
  };

  const handleOpenDirectChatWithUser = (user: { name: string; avatar: string; phone: string }) => {
    setIsDrawerOpen(false);
    setShowPlusModal(false);
    setShowCreateMundoPostModal(false);
    setDirectChatUser(user);
    navigate('/conversas');
  };

  const platformBg = currentUser?.platform_background;
  const customBgStyle = platformBg && platformBg !== 'default'
    ? { backgroundColor: platformBg }
    : undefined;

  const setLoadingTab = useAppStore((state) => state.setLoadingTab);

  const handleTabClick = (tab: 'mercado' | 'comunidade' | 'mundo' | 'conversas') => {
    setLoadingTab(tab);
    // Dispatch global refresh event
    window.dispatchEvent(new CustomEvent('konexao-refresh', { detail: { tab } }));
    navigate(tab === 'mundo' ? '/' : `/${tab}`);
  };

  const subScreens = ['/perfil', '/configuracoes', '/notificacoes', '/conexoes', '/publicacoes', '/denuncia', '/sugestao', '/admin'];
  const isSubScreen = subScreens.some(path => location.pathname.startsWith(path));

  return (
    <div data-theme={theme} style={customBgStyle} className="min-h-screen font-sans text-gray-900 antialiased selection:bg-indigo-500 selection:text-white transition-colors duration-200">
      <div className="min-h-screen flex flex-col">
        {!isSubScreen && !isImmersiveMode && (
          <>
            <Navbar
              activeTab={activeTab as any}
              setActiveTab={handleTabClick}
              currentUser={currentUser}
              onOpenDrawer={handleOpenDrawer}
              unreadNotificationsCount={nonMessageSystemNotifs.length}
              unreadMundoCount={activeTab === 'mundo' ? 0 : unreadMundoPosts}
              unreadComunidadeCount={activeTab === 'comunidade' ? 0 : unreadComunidadePosts}
              unreadMercadoCount={activeTab === 'mercado' ? 0 : unreadMercadoPosts}
              unreadConversasCount={activeTab === 'conversas' ? 0 : unreadConversasCount}
            />
            {location.pathname !== '/conversas' && (
              <SubTopbar
                activeTab={activeTab as any}
                onSearch={(query) => setSearchQuery(query)}
                initialQuery={searchQuery}
                onMyPostsClick={() => {
                  const targetTab = activeTab === 'conversas' ? 'mercado' : activeTab;
                  navigate('/publicacoes', { state: { initialPubTab: targetTab, fromTab: activeTab } });
                }}
                onNotificationsClick={() => {
                  const targetTab = activeTab === 'conversas' ? 'mercado' : activeTab;
                  navigate('/notificacoes', { state: { fromTab: targetTab } });
                }}
                unreadNotificationsCount={getContextualNotificationCount()}
              />
            )}
          </>
        )}
        <main className="flex-1">
          <React.Suspense fallback={<FeedSkeleton />}>
<Routes>
            <Route path="/" element={
              <MundoFeedPage
                currentUser={currentUser}
                showCreatePostModal={showCreateMundoPostModal}
                onCloseCreatePostModal={() => setShowCreateMundoPostModal(false)}
                onOpenDirectChatWithUser={handleOpenDirectChatWithUser}
                initialActiveCommentPostId={null}
                onClearInitialActiveCommentPostId={() => {}}
                externalSearchQuery={searchQuery}
              />
            } />
            <Route path="/comunidade" element={
              <ComunidadeFeedPage
                currentUser={currentUser}
                showPlusModal={showPlusModal}
                onClosePlusModal={() => setShowPlusModal(false)}
                onOpenDirectChatWithUser={handleOpenDirectChatWithUser}
                externalSearchQuery={searchQuery}
              />
            } />
            <Route path="/mercado" element={
              <MercadoFeedPage
                currentUser={currentUser}
                showPlusModal={showPlusModal}
                onClosePlusModal={() => setShowPlusModal(false)}
                onOpenDirectChatWithUser={handleOpenDirectChatWithUser}
                externalSearchQuery={searchQuery}
              />
            } />
            <Route path="/conversas" element={
              <ConversasHubPage
                currentUser={currentUser}
                onUpdateUser={updateUser}
                onInitiateVoiceCall={(contact) => setActiveVoiceCall(contact)}
                directChatUser={directChatUser}
                onClearDirectChatUser={() => setDirectChatUser(null)}
                showPlusModal={showPlusModal}
                onClosePlusModal={() => setShowPlusModal(false)}
                externalSearchQuery={searchQuery}
              />
            } />
            <Route path="/perfil" element={<PerfilPage />} />
            <Route path="/conexoes" element={<ConexoesPage />} />
            <Route path="/publicacoes" element={<PublicacoesPage />} />
            <Route path="/denuncia" element={<DenunciaPage />} />
            <Route path="/sugestao" element={<SugestaoPage />} />
            <Route path="/notificacoes" element={
              <NotificacoesPage
                notifications={notifications}
                onMarkNotificationRead={markAsRead}
                onOpenMundoComments={(postId) => navigate(postId ? `/?postId=${postId}` : '/')}
                setActiveTab={(tab) => navigate(tab === 'mundo' ? '/' : `/${tab}`)}
                onClose={() => navigate(-1)}
                onOpenDirectChatWithUser={handleOpenDirectChatWithUser}
                onNavigateToSubScreen={(s, state) => navigate(`/${s}`, { state })}
              />
            } />
            <Route path="/configuracoes" element={
              <ConfiguracoesPage
                currentUser={currentUser}
                onUpdateUser={updateUser}
              />
            } />
            <Route path="/admin" element={
              <AdminPage
                currentUser={currentUser}
                onBackToHome={() => navigate('/')}
              />
            } />
            <Route path="*" element={<Navigate to="/" />} />
          </Routes>
</React.Suspense>
        </main>

        {!isSubScreen && !isImmersiveMode && (
          <BottomNav
            activeTab={activeTab as any}
            onPlusClick={handlePlusClick}
            isVisible={true}
          />
        )}

        <DrawerMenu
          isOpen={isDrawerOpen}
          onClose={() => setIsDrawerOpen(false)}
          currentUser={currentUser}
          onSelectOption={(option) => {
            setIsDrawerOpen(false);
            if (option === 'logout') {
              logout();
            } else if (option === 'estatisticas') {
              navigate('/publicacoes', { state: { initialPubTab: 'estatistica' } });
            } else {
              navigate(`/${option}`);
            }
          }}
          onUpdateUser={updateUser}
          onLogout={logout}
        />



        {activeVoiceCall && (
          <VoiceCallOverlay
            contact={activeVoiceCall}
            onEndCall={() => setActiveVoiceCall(null)}
          />
        )}

        {showGuestAuthModal && (
          <div
            className="fixed inset-0 z-50 bg-black/50 backdrop-blur-sm flex items-center justify-center p-4"
            onClick={() => setShowGuestAuthModal(false)}
          >
            <div
              className="bg-white rounded-3xl p-6 max-w-sm w-full shadow-2xl border border-gray-100 text-center space-y-4 animate-in zoom-in-95 duration-200"
              onClick={(e) => e.stopPropagation()}
            >
              <h3 className="font-black text-lg text-gray-900">Participe na Konexão</h3>
              <p className="text-xs text-gray-600 leading-relaxed">
                Está a navegar em acesso livre. Entre na sua conta ou crie uma gratuitamente para publicar conteúdo.
              </p>
              <div className="grid grid-cols-2 gap-2.5 pt-1">
                <button
                  onClick={() => {
                    setShowGuestAuthModal(false);
                    navigate('/login');
                  }}
                  className="py-2.5 px-4 rounded-xl bg-indigo-600 hover:bg-indigo-700 text-white font-bold text-xs shadow-md transition-all cursor-pointer"
                >
                  Entrar
                </button>
                <button
                  onClick={() => {
                    setShowGuestAuthModal(false);
                    navigate('/register');
                  }}
                  className="py-2.5 px-4 rounded-xl bg-gray-100 hover:bg-gray-200 text-gray-800 font-bold text-xs transition-all cursor-pointer"
                >
                  Criar Conta
                </button>
              </div>
              <button
                onClick={() => setShowGuestAuthModal(false)}
                className="w-full py-2 text-xs font-semibold text-gray-500 hover:text-gray-700 cursor-pointer"
              >
                Continuar a explorar
              </button>
            </div>
          </div>
        )}
      </div>
    </div>
  );
};

export default function App() {
  const { login, isInitializing } = useAuth();

  useEffect(() => {
    sessionStorage.removeItem('chunk_reload_retry');
  }, []);

  if (isInitializing) return null;

  return (
    <AppInitializer>
      <BrowserRouter>
        <React.Suspense fallback={<FeedSkeleton />}>
  <Routes>
          <Route path="/welcome" element={
            <AuthRoute>
              <WelcomePage />
            </AuthRoute>
          } />
          <Route path="/login" element={
            <AuthRoute>
              <LoginPage
                onLoginSuccess={(u) => login(u)}
              />
            </AuthRoute>
          } />
          <Route path="/register" element={
            <AuthRoute>
              <RegisterPage
                onRegisterSuccess={(u) => login(u)}
              />
            </AuthRoute>
          } />
          <Route path="/privacidade" element={<PrivacyPolicyPage />} />
          <Route path="/*" element={<MainLayout />} />
        </Routes>
  </React.Suspense>
        <Analytics />
      </BrowserRouter>
    </AppInitializer>
  );
}
