import { apiFetch } from "../utils/api";
import React, { useState, useEffect } from 'react';
import { EditPostModal } from '../components/feed/EditPostModal';
import { useNavigate } from 'react-router-dom';
import {
  Search,
  Bookmark,
  Settings,
  Eye,
  Heart,
  MessageSquare,
  Share2,
  Copy,
  Globe,
  Trash2,
  Edit3,
  X,
  ArrowLeft,
  Play,
  Pause,
  Volume2,
  VolumeX,
  Download,
  AlertTriangle,
  Flag,
  UserPlus,
  Send,
  MoreVertical,
  Clock,
  Camera,
  Radio,
  Plus,
  Video,
  Image as ImageIcon,
  Loader2
} from 'lucide-react';
import { FeedSkeletonLoader } from '../components/feed/FeedSkeletonLoader';
import { Post, Comment, User, Connection, Conversation, Message, LiveStream } from '../types';
import { compressImage } from '../utils/imageCompressor';
import { uploadMediaFile } from '../utils/mediaUploader';
import { sanitizeString } from '../utils/sanitize';
import { AuthorProfileModal } from '../components/feed/AuthorProfileModal';
import { FullscreenGalleryModal } from '../components/feed/FullscreenGalleryModal';
import { PostCard } from '../components/feed/PostCard';
import { BaseFeedLayout } from '../components/feed/BaseFeedLayout';
import { CommentDrawer } from '../components/feed/CommentDrawer';
import { CreatePostModal } from '../components/feed/CreatePostModal';
import { PublishingProgressBar } from '../components/common/PublishingProgressBar';
import { VideoTrimmerModal } from '../components/common/VideoTrimmerModal';
import {
  } from '../services/store';

import { useAuth } from '../hooks/useAuth';
import { usePosts } from '../hooks/usePosts';
import { useConnections } from '../hooks/useConnections';
import { useSavedPosts } from '../hooks/useSavedPosts';
import { useChat } from '../hooks/useChat';
import { useAppStore } from '../store';

interface MundoFeedPageProps {
  showCreatePostModal: boolean;
  onCloseCreatePostModal: () => void;
  onOpenDirectChatWithUser?: (user: { name: string; avatar: string; phone: string }) => void;
  initialActiveCommentPostId?: string | null;
  onClearInitialActiveCommentPostId?: () => void;
  externalSearchQuery?: string;
}

export const MundoFeedPage: React.FC<MundoFeedPageProps> = ({
  showCreatePostModal,
  onCloseCreatePostModal,
  onOpenDirectChatWithUser,
  initialActiveCommentPostId,
  onClearInitialActiveCommentPostId,
  externalSearchQuery = ''
}) => {
  const { connections } = useConnections();
  const { savedPostIds, toggleSavedPost } = useSavedPosts();
  const { conversations, updateConversations, messages, updateMessages } = useChat({ currentUser: undefined });

  const { currentUser } = useAuth();
  const navigate = useNavigate();
  const globalOpenDirectChat = useAppStore((state) => state.openDirectChatWithUser);

  const handleDirectChat = (user: { name: string; avatar: string; phone: string }) => {
    if (onOpenDirectChatWithUser) {
      onOpenDirectChatWithUser(user);
    } else {
      globalOpenDirectChat(user, navigate);
    }
  };

  // Search & Filter state
  const [searchQuery, setSearchQuery] = useState(externalSearchQuery);

  useEffect(() => {
    setSearchQuery(externalSearchQuery);
  }, [externalSearchQuery]);

  const {
    posts: filteredPosts,
    toggleReaction,
    deletePost,
    updatePost,
    addPost,
    isLoading,
    hasMore,
    loadMore
  } = usePosts({
    type: 'mundo',
    searchQuery: searchQuery || externalSearchQuery || undefined
  });

  // Page menu transition simulator
  const [isTransitioning, setIsTransitioning] = useState(true);

  useEffect(() => {
    setIsTransitioning(true);
    const timer = setTimeout(() => setIsTransitioning(false), 350);
    return () => clearTimeout(timer);
  }, []);

  const loadingTab = useAppStore((state) => state.loadingTab);
  const setLoadingTab = useAppStore((state) => state.setLoadingTab);
  const showSkeleton = isLoading || isTransitioning || loadingTab === 'mundo';

  useEffect(() => {
    if (!isLoading && !isTransitioning && loadingTab === 'mundo') {
      setLoadingTab(null);
    }
  }, [isLoading, isTransitioning, loadingTab, setLoadingTab]);

  // Modal mode: 'publish' | 'camera' | 'live' | null
  const [plusMode, setPlusMode] = useState<'publish' | 'camera' | 'live' | null>(null);

  // New Post Form State
  const [titleText, setTitleText] = useState('');
  const [descText, setDescText] = useState('');
  const [uploadedMedia, setUploadedMedia] = useState<{ url: string; type: 'image' | 'video'; seed?: string; width?: number; height?: number }[]>([]);
  const [pendingVideoFile, setPendingVideoFile] = useState<File | null>(null);
  const [isUploadingMedia, setIsUploadingMedia] = useState(false);
  const [uploadProgress, setUploadProgress] = useState(0);
  const [isSubmitting, setIsSubmitting] = useState(false);
  const [isSuccess, setIsSuccess] = useState(false);
  const [publishProgress, setPublishProgress] = useState(0);
  const [publishStageText, setPublishStageText] = useState('A otimizar fotos e vídeo...');
  const [isPreviewMode, setIsPreviewMode] = useState(false);
  const [limitNotice, setLimitNotice] = useState<string | null>(null);

  // Live Broadcaster State
  const [isBroadcasting, setIsBroadcasting] = useState(false);
  const [liveChatMessages, setLiveChatMessages] = useState<{ user: string; text: string }[]>([
    { user: 'Mateus M.', text: 'Boa tarde a todos no mundo!' },
    { user: 'Carla S.', text: 'Estou a ver de Luanda!' }
  ]);
  const [newLiveMsg, setNewLiveMsg] = useState('');

  // Viewer Mode
  const [viewingLive, setViewingLive] = useState<LiveStream | null>(null);

  // Active Live Stream in Mundo (simulated, like in Comunidade but for Mundo context)
  const [activeLiveStream, setActiveLiveStream] = useState<LiveStream | null>(null);

  const triggerLimitNotice = (msg: string) => {
    setLimitNotice(msg);
    setTimeout(() => setLimitNotice(null), 2500);
  };

  const handleTitleChange = (e: React.ChangeEvent<HTMLInputElement>) => {
    const val = e.target.value;
    if (val.length >= 50 && titleText.length < 50) {
      triggerLimitNotice('Atingiu o limite máximo de caracteres para o título!');
    }
    setTitleText(val);
  };

  const handleDescriptionChange = (e: React.ChangeEvent<HTMLTextAreaElement>) => {
    const val = e.target.value;
    if (val.length >= 500 && descText.length < 500) {
      triggerLimitNotice('Atingiu o limite máximo de caracteres para a descrição!');
    }
    setDescText(val);
  };

  // Handle Photo / Video Upload with 1 video, max 3 images with video, max 4 images without video rules
  const handleMediaUpload = async (e: React.ChangeEvent<HTMLInputElement>) => {
    if (e.target.files && e.target.files[0]) {
      const file = e.target.files[0];
      const isVideo = file.type.startsWith('video/');
      const hasVideo = uploadedMedia.some((m) => m.type === 'video');
      const imageCount = uploadedMedia.filter((m) => m.type === 'image').length;

      if (isVideo) {
        if (file.size > 100 * 1024 * 1024) {
          triggerLimitNotice('O vídeo é demasiado grande. O limite é de 100 MB.');
          return;
        }
        if (hasVideo) {
          triggerLimitNotice('Cada publicação só permite carregar um vídeo.');
          return;
        }
        if (imageCount > 3) {
          triggerLimitNotice('Só são possíveis carregar três imagens se houver um vídeo.');
          return;
        }

        setPendingVideoFile(file);
        e.target.value = '';
        return;
      } else {
        if (hasVideo && imageCount >= 3) {
          triggerLimitNotice('Limite de 3 imagens atingido (quando há um vídeo).');
          return;
        }
        if (!hasVideo && imageCount >= 4) {
          triggerLimitNotice('Limite de 4 imagens atingido.');
          return;
        }
      }

      setIsUploadingMedia(true);
      setUploadProgress(20);
      const timer1 = setTimeout(() => setUploadProgress(55), 300);
      const timer2 = setTimeout(() => setUploadProgress(88), 700);

      try {
        const uploaded = await uploadMediaFile(file, 'posts');
        setUploadProgress(100);
        setUploadedMedia((prev) => [
          ...prev,
          {
            url: uploaded.url,
            type: uploaded.type === 'video' ? 'video' : 'image',
            seed: uploaded.seed,
            width: uploaded.width,
            height: uploaded.height
          }
        ]);
      } catch (err: any) {
        console.error('Erro no upload de mídia em MundoFeedPage:', err);
        triggerLimitNotice(err.message || 'Sistema em alta demanda. Tente novamente dentro de alguns minutos.');
      } finally {
        clearTimeout(timer1);
        clearTimeout(timer2);
        setTimeout(() => {
          setIsUploadingMedia(false);
          setUploadProgress(0);
        }, 300);
      }
    }
  };

  const handleConfirmVideoTrim = async (trimmedFile: File, startTime: number, endTime: number) => {
    setPendingVideoFile(null);
    setIsUploadingMedia(true);
    setUploadProgress(20);
    try {
      const uploaded = await uploadMediaFile(trimmedFile, 'posts');
      setUploadProgress(100);
      setUploadedMedia((prev) => [
        ...prev,
        {
          url: uploaded.url,
          type: 'video',
          seed: uploaded.seed,
          width: uploaded.width,
          height: uploaded.height,
          startTime,
          endTime
        } as any
      ]);
    } catch (err: any) {
      console.error('Erro no upload de vídeo em MundoFeedPage:', err);
      triggerLimitNotice(err.message || 'Sistema em alta demanda. Tente novamente dentro de alguns minutos.');
    } finally {
      setIsUploadingMedia(false);
      setUploadProgress(0);
    }
  };

  // Submit Mundo Post
  const handlePublishMundoPost = (e: React.FormEvent) => {
    e.preventDefault();
    if (!descText.trim() || isSubmitting) return;

    setIsSubmitting(true);
    setIsSuccess(false);
    setPublishProgress(15);
    setPublishStageText('A otimizar e validar conteúdo...');

    const t1 = setTimeout(() => {
      setPublishProgress(50);
      setPublishStageText('A enviar para a rede do Mundo...');
    }, 400);

    const t2 = setTimeout(() => {
      setPublishProgress(85);
      setPublishStageText('A notificar conexões e atualizar feed...');
    }, 850);

    const hasVideo = uploadedMedia.some((m) => m.type === 'video');
    const mediaUrls = uploadedMedia.map((m) => m.url);

    addPost({
      userId: currentUser?.id || 'u-curr',
      authorName: currentUser?.fullName || 'Utilizador',
      authorAvatar:
        currentUser?.profilePhotoUrl ||
        'https://images.unsplash.com/photo-1534528741775-53994a69daeb?w=150',
      authorPhone: currentUser?.phone || '',
      authorCountry: currentUser?.countryName || 'Angola',
      authorProvince: currentUser?.provinceName || 'Luanda',
      authorMunicipality: currentUser?.municipalityName || 'Talatona',
      authorMunicipalityId: currentUser?.municipalityId || '',
      authorNeighborhood: currentUser?.neighborhoodName || 'Kilamba',
      authorConnectionsCount: 12,
      type: 'mundo',
      title: titleText.trim().substring(0, 50) || 'Publicação',
      description: sanitizeString(descText).trim().substring(0, 500),
      mediaUrls,
      isVideo: hasVideo,
      expiresAt: new Date(Date.now() + 72 * 3600 * 1000).toISOString()
    })
    .then(() => {
      clearTimeout(t1);
      clearTimeout(t2);
      setPublishProgress(100);
      setPublishStageText('Publicação criada com sucesso!');
      setIsSuccess(true);
      setTimeout(() => {
        setTitleText('');
        setDescText('');
        setUploadedMedia([]);
        setPlusMode(null);
        onCloseCreatePostModal();
        setIsSubmitting(false);
        setIsSuccess(false);
        showToast('Publicação criada com sucesso!');
      }, 1200);
    })
    .catch((err: any) => {
      clearTimeout(t1);
      clearTimeout(t2);
      setIsSubmitting(false);
      setIsSuccess(false);
      showToast(err.message || 'Erro ao criar publicação.');
    });
  };

  // Send message in live stream chat
  const handleSendLiveMessage = (e: React.FormEvent) => {
    e.preventDefault();
    if (!newLiveMsg.trim()) return;
    setLiveChatMessages((prev) => [
      ...prev,
      { user: currentUser?.fullName || 'Eu', text: newLiveMsg.trim() }
    ]);
    setNewLiveMsg('');
  };

  
  
  const [toastMsg, setToastMsg] = useState<string | null>(null);

  const [searchTab, setSearchTab] = useState<'posts' | 'pessoas'>('posts');
  const [showSearchBox, setShowSearchBox] = useState(false);

  // Toolbar toggles
  const [showFavoritesFilter, setShowFavoritesFilter] = useState(false);
  const [selectedFavFilter, setSelectedFavFilter] = useState<'provincia' | 'municipio' | null>(null);

  const [showGearFilter, setShowGearFilter] = useState(false);
  const [sortBy, setSortBy] = useState<'recentes' | 'vistos'>('recentes');
  const [mediaTypeFilter, setMediaTypeFilter] = useState<'todos' | 'imagens' | 'videos' | 'texto'>('todos');

  // Fullscreen Gallery & Author Profile Modal
  // Active Comment Popup
  const [commentsList, setCommentsList] = useState<Comment[]>([]);
  const [newCommentText, setNewCommentText] = useState('');

  // Report Modal
  const [reportReason, setReportReason] = useState('');
  const [selectedReportPreset, setSelectedReportPreset] = useState('');

  // Share Modal
  const [activeSharePost, setActiveSharePost] = useState<Post | null>(null);
  const [shareStep, setShareStep] = useState<'options' | 'connections'>('options');
  const [shareSearchQuery, setShareSearchQuery] = useState('');

  // Edit Post Modal
  const [editingPost, setEditingPost] = useState<Post | null>(null);
  const [editTitle, setEditTitle] = useState('');
  const [editDescription, setEditDescription] = useState('');

  // Video playback states
  const [playingVideoId, setPlayingVideoId] = useState<string | null>(null);
  const [isMuted, setIsMuted] = useState(true);

  // Card interaction states (Expand, Long Press, Gear Menu)
  const [expandedPostIds, setExpandedPostIds] = useState<Set<string>>(new Set());
  const [longPressPostIds, setLongPressPostIds] = useState<Set<string>>(new Set());
  const [openGearPostId, setOpenGearPostId] = useState<string | null>(null);
  const touchTimerRef = React.useRef<ReturnType<typeof setTimeout> | null>(null);

  const toggleExpandPost = (id: string) => {
    setExpandedPostIds((prev) => {
      const next = new Set(prev);
      if (next.has(id)) next.delete(id);
      else next.add(id);
      return next;
    });
  };

  const toggleQuickActions = (id: string) => {
    setLongPressPostIds((prev) => {
      const next = new Set(prev);
      if (next.has(id)) next.delete(id);
      else next.add(id);
      return next;
    });
  };

  const handleTouchStart = (id: string) => {
    touchTimerRef.current = setTimeout(() => {
      toggleQuickActions(id);
    }, 500);
  };

  const handleTouchEnd = () => {
    if (touchTimerRef.current) {
      clearTimeout(touchTimerRef.current);
    }
  };

  // Toast trigger helper
  const showToast = (msg: string) => {
    setToastMsg(msg);
    setTimeout(() => setToastMsg(null), 3000);
  };

  useEffect(() => {
    
    

    
    
  }, []);

  // Toggle Heart Reaction
  const handleReaction = (post: Post) => {
    toggleReaction(post.id);
  };

  // Toggle Save Post
  const handleToggleSave = (postId: string) => {
    let updatedSaved = [...savedPostIds];
    if (updatedSaved.includes(postId)) {
      updatedSaved = updatedSaved.filter((id) => id !== postId);
      showToast('Publicação removida dos guardados');
    } else {
      updatedSaved.push(postId);
      showToast('Publicação guardada nos seus favoritos');
    }
    
    (updatedSaved);
  };

  // Open Comments
  

  

  // Handle Translate
  const handleTranslate = async (text: string) => {
    try {
      const res = await apiFetch('/api/translate', {
        method: 'POST',
        headers: { 'Content-Type': 'application/json' },
        body: JSON.stringify({ text, targetLang: currentUser?.locale || 'Português' })
      });
      const data = await res.json();
      showToast(data.translatedText || 'Tradução concluída');
    } catch {
      showToast(`[Tradução] ${text}`);
    }
  };

  // Handle Submit Report
  

  // Delete Post
  const handleDeletePost = (postId: string) => {
    deletePost(postId);
    showToast('Publicação eliminada com sucesso');
  };

  // Save Edit Post
  const handleSaveEdit = () => {
    if (!editingPost) return;
    updatePost(editingPost.id, { title: editTitle, description: editDescription });
    setEditingPost(null);
    showToast('Alterações guardadas com sucesso');
  };

  return (
    <div className="pb-24 pt-28 max-w-xl mx-auto px-3">
      {/* Toast Notification */}
      {toastMsg && (
        <div className="fixed top-20 left-1/2 -translate-x-1/2 z-50 bg-gray-900 text-white text-xs font-bold px-4 py-2.5 rounded-full shadow-xl animate-in fade-in duration-200">
          {toastMsg}
        </div>
      )}

      {/* Global Mundo Header */}
      <div className="bg-slate-50 border border-slate-100 rounded-2xl px-4 py-3 mb-4 flex items-center justify-between">
        <div className="flex items-center gap-2.5">
          <div className="w-8 h-8 rounded-xl bg-indigo-50 flex items-center justify-center">
            <Globe className="w-4.5 h-4.5 text-indigo-600" />
          </div>
          <div>
            <span className="text-[10px] uppercase font-bold tracking-widest text-indigo-600 block leading-none mb-0.5">
              Mundo
            </span>
            <h2 className="font-bold text-xs text-gray-700">
              Explora o que o mundo partilha
            </h2>
          </div>
        </div>
      </div>

      {/* ACTIVE LIVE STREAM CARD (IF ANY) */}
      {activeLiveStream && (
        <div
          onClick={() => setViewingLive(activeLiveStream)}
          className="bg-white rounded-2xl p-4 border-2 border-red-500 shadow-lg mb-4 cursor-pointer hover:scale-101 transition-transform relative overflow-hidden"
        >
          <div className="flex items-center justify-between mb-2">
            <div className="flex items-center gap-2">
              <span className="bg-red-500 text-white text-[10px] font-black uppercase tracking-widest px-2.5 py-0.5 rounded-full animate-pulse flex items-center gap-1">
                <Radio className="w-3 h-3" /> AO VIVO NO MUNDO
              </span>
              <span className="text-xs font-bold text-gray-800">
                {activeLiveStream.authorName}
              </span>
            </div>
            <span className="text-xs text-gray-600 flex items-center gap-1 font-bold">
              <Eye className="w-3.5 h-3.5 text-red-500" /> {activeLiveStream.activeViewers} a ver
            </span>
          </div>

          <h3 className="font-bold text-sm text-gray-900 mb-2">{activeLiveStream.title}</h3>

          <div className="relative aspect-video rounded-xl bg-gray-900 overflow-hidden flex items-center justify-center">
            <img
              src="https://images.unsplash.com/photo-1511632765486-a01980e01a18?w=800"
              alt="Live"
              className="w-full h-full object-cover opacity-80"
            />
            <div className="absolute inset-0 bg-black/30 flex items-center justify-center">
              <span className="px-4 py-2 bg-red-500 text-white font-bold text-xs rounded-full shadow-lg">
                Toque para assistir transmissão global
              </span>
            </div>
          </div>
        </div>
      )}

      {/* 5.2 FEED POST CARDS LIST */}
      {showSkeleton ? (
        <FeedSkeletonLoader label="A processar publicações do Mundo com a base de dados..." />
      ) : (
        <BaseFeedLayout 
          posts={filteredPosts}
          hasMore={hasMore}
          onLoadMore={loadMore}
          onShareClick={(p) => setActiveSharePost(p)}
          onEditClick={(p) => {
            setEditingPost(p);
            setEditTitle(p.title || '');
            setEditDescription(p.description);
          }}
          onDeleteClick={handleDeletePost}
          onToast={showToast}
        />
      )}

      

      

      

      

      {/* EDIT POST MODAL */}
      <EditPostModal
        post={editingPost}
        onClose={() => setEditingPost(null)}
        onSave={async (updatedData) => {
          if (!editingPost) return;
          await updatePost(editingPost.id, updatedData);
        }}
      />

      {/* SHARE MODAL */}
      {activeSharePost && (
        <div className="fixed inset-0 z-50 bg-black/50 backdrop-blur-sm flex items-center justify-center p-4">
          <div className="bg-white rounded-[32px] p-6 max-w-sm w-full shadow-2xl">
            <div className="flex items-center justify-between pb-2 border-b border-gray-100 mb-4">
              <div className="flex items-center gap-2">
                {shareStep === 'connections' && (
                  <button
                    onClick={() => setShareStep('options')}
                    className="p-1 -ml-1 text-gray-500 hover:text-gray-700 rounded-lg transition-colors"
                    title="Voltar"
                  >
                    <ArrowLeft className="w-4 h-4" />
                  </button>
                )}
                <h3 className="font-bold text-gray-900 text-base">
                  {shareStep === 'options' ? 'Partilhar Publicação' : 'Selecionar Conexão'}
                </h3>
              </div>
              <button
                onClick={() => {
                  setActiveSharePost(null);
                  setShareStep('options');
                  setShareSearchQuery('');
                }}
                className="w-8 h-8 rounded-full bg-gray-100 flex items-center justify-center text-gray-600 hover:bg-gray-200 transition-colors"
                title="Fechar"
              >
                <X className="w-4 h-4" />
              </button>
            </div>

            {shareStep === 'options' ? (
              <div className="space-y-3">
                <button
                  onClick={() => setShareStep('connections')}
                  className="w-full py-3.5 px-4 bg-indigo-50 hover:bg-indigo-100 text-indigo-700 rounded-2xl font-bold text-xs flex items-center justify-between transition-colors cursor-pointer"
                >
                  <span>Conexões</span>
                  <Share2 className="w-4 h-4" />
                </button>
                <button
                  onClick={() => setShareStep('connections')}
                  className="w-full py-3.5 px-4 bg-indigo-50 hover:bg-indigo-100 text-indigo-700 rounded-2xl font-bold text-xs flex items-center justify-between transition-colors cursor-pointer"
                >
                  <span>Por Mensagem</span>
                  <Send className="w-4 h-4" />
                </button>
              </div>
            ) : (
              <div className="space-y-3">
                <input
                  type="text"
                  value={shareSearchQuery}
                  onChange={(e) => setShareSearchQuery(e.target.value)}
                  placeholder="Pesquisar por nome ou número..."
                  className="w-full px-3.5 py-2.5 bg-gray-50 border border-gray-200 rounded-2xl text-xs font-medium text-gray-800 outline-hidden focus:border-indigo-500"
                />

                <div className="max-h-64 overflow-y-auto space-y-2 pr-1">
                  {connections.filter((conn) => {
                    if (!shareSearchQuery.trim()) return true;
                    const q = shareSearchQuery.toLowerCase();
                    return (
                      conn.connectedUserName.toLowerCase().includes(q) ||
                      conn.connectedUserPhone.includes(q)
                    );
                  }).length === 0 ? (
                    <p className="text-center text-xs text-gray-500 py-6 font-medium">
                      Nenhuma conexão encontrada
                    </p>
                  ) : (
                    connections
                      .filter((conn) => {
                        if (!shareSearchQuery.trim()) return true;
                        const q = shareSearchQuery.toLowerCase();
                        return (
                          conn.connectedUserName.toLowerCase().includes(q) ||
                          conn.connectedUserPhone.includes(q)
                        );
                      })
                      .map((conn) => (
                        <div
                          key={conn.id}
                          onClick={() => {
                            if (activeSharePost) {
                              
                              
                              let conv = conversations.find(
                                (c) =>
                                  c.participantNames &&
                                  Object.values(c.participantNames).includes(conn.connectedUserName) &&
                                  c.type === 'direct'
                              );

                              if (!conv) {
                                conv = {
                                  id: `conv-mundo-${Date.now()}`,
                                  type: 'direct',
                                  participantIds: ['u-curr', conn.connectedUserId || 'u-target'],
                                  participantNames: { 'u-curr': 'Eu', 'u-target': conn.connectedUserName },
                                  participantAvatars: {
                                    'u-curr': currentUser?.profilePhotoUrl || '',
                                    'u-target': conn.connectedUserAvatar
                                  },
                                  participantPhones: { 'u-target': conn.connectedUserPhone },
                                  lastMessageText: `Partilhou publicação: ${activeSharePost.text?.substring(0, 30) || 'Post'}`,
                                  lastMessageTime: new Date().toISOString(),
                                  unreadCount: 0
                                };
                                conversations.unshift(conv);
                              } else {
                                conv.lastMessageText = `Partilhou publicação: ${activeSharePost.text?.substring(0, 30) || 'Post'}`;
                                conv.lastMessageTime = new Date().toISOString();
                                const idx = conversations.indexOf(conv);
                                if (idx > -1) conversations.splice(idx, 1);
                                conversations.unshift(conv);
                              }

                              const newMsg: Message = {
                                id: `msg-${Date.now()}`,
                                conversationId: conv.id,
                                senderId: currentUser?.id || 'u-curr',
                                senderName: currentUser?.fullName || 'Eu',
                                text: `Partilhou a publicação: ${activeSharePost.text || ''}`,
                                imageUrl: activeSharePost.image,
                                createdAt: new Date().toISOString()
                              };

                              (conversations);
                              ([...messages, newMsg]);
                            }

                            showToast(`Publicação partilhada com ${conn.connectedUserName}`);
                            setActiveSharePost(null);
                            setShareStep('options');
                            setShareSearchQuery('');

                            handleDirectChat({
                              name: conn.connectedUserName,
                              avatar: conn.connectedUserAvatar,
                              phone: conn.connectedUserPhone
                            });
                          }}
                          className="w-full text-left p-3 bg-gray-50 hover:bg-indigo-50/70 rounded-2xl flex items-center justify-between border border-gray-100 transition-all cursor-pointer group active:scale-[0.99]"
                        >
                          <div className="flex items-center gap-3">
                            <img
                              src={conn.connectedUserAvatar || 'https://images.unsplash.com/photo-1507003211169-0a1dd7228f2d?w=150'}
                              alt={conn.connectedUserName}
                              className="w-10 h-10 rounded-full object-cover border border-indigo-200"
                            />
                            <div>
                              <h4 className="font-bold text-xs text-gray-900 group-hover:text-indigo-600 transition-colors">
                                {conn.connectedUserName}
                              </h4>
                              <p className="text-[10px] text-gray-500 font-medium">
                                {conn.connectedUserLocation}
                              </p>
                            </div>
                          </div>
                          <span className="text-[10px] font-bold px-2.5 py-1 bg-indigo-100 text-indigo-700 rounded-full">
                            Partilhar
                          </span>
                        </div>
                      ))
                  )}
                </div>
              </div>
            )}
          </div>
        </div>
      )}

      {/* PLUS BUTTON OPTIONS MODAL */}
      {showCreatePostModal && (
        <div className="fixed inset-0 z-50 bg-black/50 backdrop-blur-sm flex items-end justify-center">
          <div className="bg-white rounded-t-[40px] w-full max-w-lg p-6 shadow-2xl animate-in slide-in-from-bottom duration-300">
            <div className="flex flex-col gap-1 pb-4 border-b border-gray-100 mb-4">
              <div className="flex items-center justify-between">
                <h3 className="font-bold text-gray-900 text-base">O que deseja criar no Mundo?</h3>
                <button
                  onClick={onCloseCreatePostModal}
                  className="w-8 h-8 rounded-full bg-gray-100 flex items-center justify-center text-gray-600"
                >
                  <X className="w-5 h-5" />
                </button>
              </div>
              <p className="text-xs text-gray-500 font-medium">Partilhe ideias, fotos, vídeos ou transmissões com todo o mundo!</p>
            </div>

            {/* Horizontal 3 Options */}
            <div className="grid grid-cols-3 gap-3">
              <button
                onClick={() => {
                  onCloseCreatePostModal();
                  setPlusMode('publish');
                  setTitleText('');
                  setDescText('');
                  setUploadedMedia([]);
                  setIsPreviewMode(false);
                }}
                className="p-4 bg-indigo-50 hover:bg-indigo-100 text-indigo-600 rounded-2xl flex flex-col items-center text-center gap-2 transition-colors cursor-pointer"
              >
                <Plus className="w-6 h-6" />
                <span className="text-xs font-bold">Publicar</span>
              </button>

              <button
                onClick={() => {
                  onCloseCreatePostModal();
                  const fileInput = document.createElement('input');
                  fileInput.type = 'file';
                  fileInput.accept = 'image/*';
                  fileInput.capture = 'environment';
                  fileInput.onchange = async (e: any) => {
                    if (e.target.files && e.target.files[0]) {
                      const compressed = await compressImage(e.target.files[0]);
                      setUploadedMedia([{ url: compressed, type: 'image' }]);
                      setPlusMode('camera');
                      setDescText('');
                      setTitleText('');
                      setIsPreviewMode(false);
                    }
                  };
                  fileInput.click();
                }}
                className="p-4 bg-indigo-50 hover:bg-indigo-100 text-indigo-600 rounded-2xl flex flex-col items-center text-center gap-2 transition-colors cursor-pointer"
              >
                <Camera className="w-6 h-6" />
                <span className="text-xs font-bold">Abrir Câmera</span>
              </button>

              <button
                onClick={() => {
                  onCloseCreatePostModal();
                  setPlusMode('live');
                }}
                className="p-4 bg-red-50 hover:bg-red-100 text-red-600 rounded-2xl flex flex-col items-center text-center gap-2 transition-colors cursor-pointer"
              >
                <Radio className="w-6 h-6 animate-pulse" />
                <span className="text-xs font-bold">Em Direto</span>
              </button>
            </div>
          </div>
        </div>
      )}

      {/* FORM MODAL FOR PUBLICAR / CAMERA */}
      {(plusMode === 'publish' || plusMode === 'camera') && (
        <CreatePostModal
          currentUser={currentUser}
          mode="mundo"
          onClose={() => {
            setPlusMode(null);
            setUploadedMedia([]);
          }}
          initialMedia={uploadedMedia.length > 0 ? uploadedMedia : undefined}
          onPostCreated={(newPost) => {
            const currentPosts = useAppStore.getState().posts;
            useAppStore.getState().setPosts([newPost, ...currentPosts]);
            setPlusMode(null);
            setUploadedMedia([]);
            showToast('Publicação criada com sucesso!');
          }}
        />
      )}

      {/* EM DIRETO (LIVE BROADCASTER / VIEWER MODAL) */}
      {(plusMode === 'live' || viewingLive) && (
        <div className="fixed inset-0 z-50 bg-black text-white flex flex-col justify-between">
          {/* Top Live Bar */}
          <div className="p-4 bg-gradient-to-b from-black/80 to-transparent flex items-center justify-between">
            <div className="flex items-center gap-2">
              <span className="bg-red-500 text-white text-xs font-black px-3 py-1 rounded-full animate-pulse flex items-center gap-1">
                <Radio className="w-3.5 h-3.5" /> AO VIVO NO MUNDO
              </span>
              <span className="font-bold text-xs">
                {viewingLive ? viewingLive.authorName : 'Sua Transmissão Global'}
              </span>
            </div>

            <button
              onClick={() => {
                setPlusMode(null);
                setViewingLive(null);
                setIsBroadcasting(false);
              }}
              className="p-2 bg-white/20 hover:bg-white/30 rounded-full text-white"
            >
              <X className="w-6 h-6" />
            </button>
          </div>

          {/* Live Stream Streamed Video Simulation */}
          <div className="relative flex-1 bg-gray-900 flex items-center justify-center overflow-hidden">
            <img
              src="https://images.unsplash.com/photo-1511632765486-a01980e01a18?w=1200"
              alt="Live Broadcaster"
              className="w-full h-full object-cover"
            />

            {!isBroadcasting && !viewingLive && (
              <div className="absolute inset-0 bg-black/60 flex flex-col items-center justify-center p-6 text-center">
                <Radio className="w-12 h-12 text-red-500 animate-pulse mb-3" />
                <h3 className="font-black text-xl mb-1">Pronto para transmitir para o Mundo?</h3>
                <p className="text-xs text-gray-300 mb-6 max-w-xs">
                  A sua transmissão efémera será vista por utilizadores de todo o mundo em tempo real.
                </p>
                <button
                  onClick={() => setIsBroadcasting(true)}
                  className="px-8 py-3.5 bg-red-500 hover:bg-red-600 text-white font-black text-sm rounded-full shadow-2xl active:scale-95 transition-transform"
                >
                  Iniciar Direto Global
                </button>
              </div>
            )}
          </div>

          {/* Overlay Chat Bar */}
          <div className="p-4 bg-gradient-to-t from-black/90 via-black/50 to-transparent">
            {/* Live Chat Message Stream */}
            <div className="max-h-40 overflow-y-auto space-y-2 mb-3">
              {liveChatMessages.map((msg, i) => (
                <div key={i} className="bg-black/60 backdrop-blur-md px-3 py-1.5 rounded-xl text-xs">
                  <span className="font-bold text-indigo-300 mr-2">{msg.user}:</span>
                  <span>{msg.text}</span>
                </div>
              ))}
            </div>

            <form onSubmit={handleSendLiveMessage} className="flex gap-2">
              <input
                type="text"
                value={newLiveMsg}
                onChange={(e) => setNewLiveMsg(e.target.value)}
                placeholder="Comente na transmissão..."
                className="flex-1 px-4 py-2.5 bg-white/20 backdrop-blur-md rounded-full text-xs text-white placeholder-gray-300 outline-hidden"
              />
              <button
                type="submit"
                className="w-10 h-10 rounded-full bg-red-500 text-white flex items-center justify-center"
              >
                <Send className="w-4 h-4" />
              </button>
            </form>
          </div>
        </div>
      )}

      {pendingVideoFile && (
        <VideoTrimmerModal
          file={pendingVideoFile}
          maxDurationSeconds={60}
          onConfirm={handleConfirmVideoTrim}
          onCancel={() => setPendingVideoFile(null)}
        />
      )}
    </div>
  );
};
