import React, { useState, useEffect } from 'react';
import { useNavigate } from 'react-router-dom';
import {
  Users,
  Video,
  Camera,
  Plus,
  Radio,
  Send,
  X,
  Heart,
  MessageSquare,
  Eye,
  CheckCircle,
  Clock,
  Settings,
  Share2,
  Bookmark,
  Trash2,
  AlertTriangle,
  Flag,
  Globe,
  Copy,
  Search,
  Loader2,
  Image as ImageIcon,
  Music,
  Minimize2
} from 'lucide-react';
import { FeedSkeletonLoader } from '../components/feed/FeedSkeletonLoader';
import { Post, Comment, User, LiveStream } from '../types';
import {
  } from '../services/store';
import { compressImage } from '../utils/imageCompressor';
import { uploadMediaFile } from '../utils/mediaUploader';
import { AuthorProfileModal } from '../components/feed/AuthorProfileModal';
import { FullscreenGalleryModal } from '../components/feed/FullscreenGalleryModal';
import { FullscreenOverlay } from '../components/common/FullscreenOverlay';
import { PostCard } from '../components/feed/PostCard';
import { BaseFeedLayout } from '../components/feed/BaseFeedLayout';
import { CommentDrawer } from '../components/feed/CommentDrawer';
import { CreatePostModal } from '../components/feed/CreatePostModal';
import { VideoTrimmerModal } from '../components/common/VideoTrimmerModal';
import { PublishingProgressBar } from '../components/common/PublishingProgressBar';
import { usePosts } from '../hooks/usePosts';
import { useConnections } from '../hooks/useConnections';
import { useSavedPosts } from '../hooks/useSavedPosts';
import { useChat } from '../hooks/useChat';
import { useAppStore } from '../store';
import { PostEmotionalCategory } from '../types';

interface ComunidadeFeedPageProps {
  currentUser: User | null;
  showPlusModal: boolean;
  onClosePlusModal: () => void;
  onOpenDirectChatWithUser?: (user: { name: string; avatar: string; phone: string }) => void;
  externalSearchQuery?: string;
}

export const ComunidadeFeedPage: React.FC<ComunidadeFeedPageProps> = ({
  currentUser,
  showPlusModal,
  onClosePlusModal,
  onOpenDirectChatWithUser,
  externalSearchQuery = ''
}) => {
  const { connections } = useConnections();
  const { savedPostIds, toggleSavedPost } = useSavedPosts();
  const { conversations, updateConversations, messages, updateMessages } = useChat({ currentUser: undefined });

  const navigate = useNavigate();
  const globalOpenDirectChat = useAppStore((state) => state.openDirectChatWithUser);

  const handleDirectChat = (user: { name: string; avatar: string; phone: string }) => {
    if (onOpenDirectChatWithUser) {
      onOpenDirectChatWithUser(user);
    } else {
      globalOpenDirectChat(user, navigate);
    }
  };

  const {
    posts: filteredPosts,
    addPost,
    toggleReaction,
    deletePost,
    updatePost,
    isLoading,
    hasMore,
    loadMore
  } = usePosts({ type: 'comunidade' });

  // Emotional Category Filter Tab
  const [selectedCategory, setSelectedCategory] = useState<'all' | 'humor' | 'debate' | 'alerta'>('all');

  const displayPosts = React.useMemo(() => {
    let list = filteredPosts;
    if (selectedCategory !== 'all') {
      list = list.filter((p) => {
        const cat = (p.category || '').toLowerCase();
        if (selectedCategory === 'alerta') {
          return cat === 'alerta' || cat === 'ajuda';
        }
        return cat === selectedCategory;
      });
    }
    return list;
  }, [filteredPosts, selectedCategory]);

  const categoryCounts = React.useMemo(() => {
    const counts = { all: filteredPosts.length, humor: 0, debate: 0, alerta: 0 };
    filteredPosts.forEach((p) => {
      const cat = (p.category || '').toLowerCase();
      if (cat === 'humor') counts.humor += 1;
      else if (cat === 'debate') counts.debate += 1;
      else if (cat === 'alerta' || cat === 'ajuda') counts.alerta += 1;
    });
    return counts;
  }, [filteredPosts]);

  // Page menu transition simulator
  const [isTransitioning, setIsTransitioning] = useState(true);

  useEffect(() => {
    setIsTransitioning(true);
    const timer = setTimeout(() => setIsTransitioning(false), 350);
    return () => clearTimeout(timer);
  }, []);

  const loadingTab = useAppStore((state) => state.loadingTab);
  const setLoadingTab = useAppStore((state) => state.setLoadingTab);
  const isImmersiveMode = useAppStore((state) => state.isImmersiveMode);
  const setIsImmersiveMode = useAppStore((state) => state.setIsImmersiveMode);
  const showSkeleton = isLoading || isTransitioning || loadingTab === 'comunidade';

  useEffect(() => {
    if (!isLoading && !isTransitioning && loadingTab === 'comunidade') {
      setLoadingTab(null);
    }
  }, [isLoading, isTransitioning, loadingTab, setLoadingTab]);

  const [expandedPostIds, setExpandedPostIds] = useState<Set<string>>(new Set());
  const [longPressPostIds, setLongPressPostIds] = useState<Set<string>>(new Set());
  const [openGearPostId, setOpenGearPostId] = useState<string | null>(null);
  const [toastMsg, setToastMsg] = useState<string | null>(null);

  // Report state
  const [reportReason, setReportReason] = useState('');
  const [selectedReportPreset, setSelectedReportPreset] = useState('');

  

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

  const showToast = (msg: string) => {
    setToastMsg(msg);
    setTimeout(() => setToastMsg(null), 3000);
  };
  const [activeLiveStream, setActiveLiveStream] = useState<LiveStream | null>(null);

  const [commentsList, setCommentsList] = useState<Comment[]>([]);
  

  useEffect(() => {
    
  }, []);

  

  const handleReaction = (post: Post) => {
    toggleReaction(post.id);
  };

  const handleToggleSave = (postId: string) => {
    let updated: string[];
    if (savedPostIds.includes(postId)) {
      updated = savedPostIds.filter((id) => id !== postId);
      showToast('Publicação removida dos guardados');
    } else {
      updated = [...savedPostIds, postId];
      showToast('Publicação guardada com sucesso!');
    }
    
    (updated);
  };

  const handleDeletePostWrapper = (postId: string) => {
    deletePost(postId);
    showToast('Publicação eliminada');
  };

  // Modal mode: 'publish' | 'camera' | 'live'
  const [plusMode, setPlusMode] = useState<'publish' | 'camera' | 'live' | null>(null);

  // New Post Form State
  const [titleText, setTitleText] = useState('');
  const [descText, setDescText] = useState('');
  const [selectedMusicUrl, setSelectedMusicUrl] = useState('');
  const [selectedMusicTitle, setSelectedMusicTitle] = useState('');
  const [uploadedMedia, setUploadedMedia] = useState<{ url: string; type: 'image' | 'video'; seed?: string; width?: number; height?: number }[]>([]);
  const [pendingVideoFile, setPendingVideoFile] = useState<File | null>(null);
  const [isUploadingMedia, setIsUploadingMedia] = useState(false);
  const [uploadProgress, setUploadProgress] = useState(0);
  const [isSubmitting, setIsSubmitting] = useState(false);
  const [isSuccess, setIsSuccess] = useState(false);
  const [publishProgress, setPublishProgress] = useState(0);
  const [publishStageText, setPublishStageText] = useState('A otimizar fotos e vídeo...');
  const [isPreviewMode, setIsPreviewMode] = useState(false);

  // Live Broadcaster State
  const [isBroadcasting, setIsBroadcasting] = useState(false);
  const [liveChatMessages, setLiveChatMessages] = useState<{ user: string; text: string }[]>([
    { user: 'Mateus M.', text: 'Boa tarde a todos da vizinhança!' },
    { user: 'Carla S.', text: 'Ótima iniciativa!' }
  ]);
  const [newLiveMsg, setNewLiveMsg] = useState('');

  // Viewer Mode
  const [viewingLive, setViewingLive] = useState<LiveStream | null>(null);

  // Handle Photo / Video Upload with 1 video, max 3 images with video, max 4 images without video rules
  const handleMediaUpload = async (e: React.ChangeEvent<HTMLInputElement>) => {
    if (e.target.files && e.target.files[0]) {
      const file = e.target.files[0];
      const isVideo = file.type.startsWith('video/');
      const hasVideo = uploadedMedia.some((m) => m.type === 'video');
      const imageCount = uploadedMedia.filter((m) => m.type === 'image').length;

      if (isVideo) {
        if (file.size > 100 * 1024 * 1024) {
          showToast('O vídeo é demasiado grande. O limite é de 100 MB.');
          return;
        }
        if (hasVideo) {
          showToast('Cada publicação só permite carregar um vídeo.');
          return;
        }
        if (imageCount > 3) {
          showToast('Só são possíveis carregar três imagens se houver um vídeo.');
          return;
        }

        setPendingVideoFile(file);
        e.target.value = '';
        return;
      } else {
        if (hasVideo && imageCount >= 3) {
          showToast('Limite de 3 imagens atingido (quando há um vídeo).');
          return;
        }
        if (!hasVideo && imageCount >= 4) {
          showToast('Limite de 4 imagens atingido.');
          return;
        }
      }

      setIsUploadingMedia(true);
      try {
        const uploaded = await uploadMediaFile(file, 'posts');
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
        console.error('Erro no upload de mídia em ComunidadeFeedPage:', err);
        showToast(err.message || 'Sistema em alta demanda. Tente novamente dentro de alguns minutos.');
      } finally {
        setIsUploadingMedia(false);
      }
    }
  };

  const handleConfirmVideoTrim = async (trimmedFile: File, startTime: number, endTime: number) => {
    setPendingVideoFile(null);
    setIsUploadingMedia(true);
    try {
      const uploaded = await uploadMediaFile(trimmedFile, 'posts');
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
      console.error('Erro no upload de vídeo em ComunidadeFeedPage:', err);
      showToast(err.message || 'Sistema em alta demanda. Tente novamente dentro de alguns minutos.');
    } finally {
      setIsUploadingMedia(false);
    }
  };

  // Submit Community Post
  const handlePublishCommunityPost = (e: React.FormEvent) => {
    e.preventDefault();
    if (!descText.trim() || isSubmitting) return;

    setIsSubmitting(true);
    setIsSuccess(false);
    setPublishProgress(20);
    setPublishStageText('A validar conteúdo...');

    const t1 = setTimeout(() => {
      setPublishProgress(65);
      setPublishStageText('A publicar na sua comunidade...');
    }, 400);

    const hasVideo = uploadedMedia.some((m) => m.type === 'video');

    addPost({
      userId: currentUser?.id || 'u-curr',
      authorName: currentUser?.fullName || 'Morador Local',
      authorAvatar:
        currentUser?.profilePhotoUrl ||
        'https://images.unsplash.com/photo-1534528741775-53994a69daeb?w=150',
      authorPhone: currentUser?.phone || '',
      authorCountry: currentUser?.countryName || 'Angola',
      authorProvince: currentUser?.provinceName || 'Luanda',
      authorMunicipality: currentUser?.municipalityName || 'Talatona',
      authorMunicipalityId: currentUser?.municipalityId || '',
      authorNeighborhood: currentUser?.neighborhoodName || 'Kilamba',
      authorConnectionsCount: 15,
      type: 'comunidade',
      title: plusMode === 'publish' ? titleText.trim().substring(0, 50) : undefined,
      description: descText.trim(),
      mediaUrls: uploadedMedia.map((m) => m.url),
      isVideo: hasVideo,
      bgMusicUrl: selectedMusicUrl || undefined,
      bgMusicTitle: selectedMusicTitle || undefined,
      expiresAt: new Date(Date.now() + 72 * 3600 * 1000).toISOString()
    } as any)
    .then(() => {
      clearTimeout(t1);
      setPublishProgress(100);
      setPublishStageText('Publicação criada com sucesso!');
      setIsSuccess(true);
      setTimeout(() => {
        setDescText('');
        setTitleText('');
        setSelectedMusicUrl('');
        setSelectedMusicTitle('');
        setUploadedMedia([]);
        setPlusMode(null);
        onClosePlusModal();
        setIsSubmitting(false);
        setIsSuccess(false);
        showToast('Publicação criada com sucesso!');
      }, 1200);
    })
    .catch((err: any) => {
      clearTimeout(t1);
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

  return (
    <div className={`max-w-xl mx-auto px-3 transition-all duration-300 ${isImmersiveMode ? 'pb-4 pt-16 bg-slate-950/90 text-white rounded-[32px] shadow-2xl border border-slate-800/40 p-4' : 'pb-24 pt-28'}`}>
      {isImmersiveMode && (
        <div className="fixed top-4 left-4 right-4 z-50 flex items-center justify-between pointer-events-none">
          <button
            onClick={() => setIsImmersiveMode(false)}
            className="p-2.5 bg-slate-900/95 hover:bg-black text-white rounded-full transition-all pointer-events-auto border border-white/10 shadow-lg flex items-center justify-center cursor-pointer"
            title="Sair do Modo Imersivo"
          >
            <X className="w-4 h-4" />
          </button>
          <div className="bg-slate-900/95 border border-white/10 text-white text-[10px] font-bold uppercase tracking-wider px-3 py-1.5 rounded-full pointer-events-auto flex items-center gap-1.5 shadow-md">
            <span className="w-1.5 h-1.5 rounded-full bg-indigo-500 animate-pulse"></span>
            Modo Imersivo
          </div>
        </div>
      )}
      {/* ACTIVE LIVE STREAM CARD (IF ANY) */}
      {activeLiveStream && (
        <div
          onClick={() => setViewingLive(activeLiveStream)}
          className="bg-white rounded-2xl p-4 border-2 border-red-500 shadow-lg mb-4 cursor-pointer hover:scale-101 transition-transform relative overflow-hidden"
        >
          <div className="flex items-center justify-between mb-2">
            <div className="flex items-center gap-2">
              <span className="bg-red-500 text-white text-[10px] font-black uppercase tracking-widest px-2.5 py-0.5 rounded-full animate-pulse flex items-center gap-1">
                <Radio className="w-3 h-3" /> AO VIVO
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
                Toque para assistir transmissão
              </span>
            </div>
          </div>
        </div>
      )}

      {/* EMOTIONAL CATEGORIES AND CONSCIOUS CONSUMPTION BAR */}
      <div className="mb-3 space-y-2">
        {/* Category Intent Tabs */}
        <div className="flex items-center gap-1.5 overflow-x-auto no-scrollbar py-1 px-0.5">
          <button
            type="button"
            id="tab-category-all"
            onClick={() => setSelectedCategory('all')}
            className={`px-3.5 py-2 rounded-2xl text-xs font-bold whitespace-nowrap transition-all flex items-center gap-1.5 shrink-0 cursor-pointer ${
              selectedCategory === 'all'
                ? 'bg-slate-900 text-white shadow-md'
                : 'bg-white/80 hover:bg-white text-slate-700 border border-slate-200/80 shadow-2xs'
            }`}
          >
            <span>Todas</span>
            <span className={`text-[10px] px-1.5 py-0.2 rounded-full ${
              selectedCategory === 'all' ? 'bg-white/20 text-white' : 'bg-slate-100 text-slate-600'
            }`}>
              {categoryCounts.all}
            </span>
          </button>

          <button
            type="button"
            id="tab-category-humor"
            onClick={() => setSelectedCategory('humor')}
            className={`px-3.5 py-2 rounded-2xl text-xs font-bold whitespace-nowrap transition-all flex items-center gap-1.5 shrink-0 cursor-pointer ${
              selectedCategory === 'humor'
                ? 'bg-amber-500 text-white shadow-md shadow-amber-500/20'
                : 'bg-white/80 hover:bg-amber-50/60 text-slate-700 border border-slate-200/80 shadow-2xs'
            }`}
          >
            <span>😂 Humor</span>
            <span className={`text-[10px] px-1.5 py-0.2 rounded-full ${
              selectedCategory === 'humor' ? 'bg-white/25 text-white' : 'bg-amber-100 text-amber-800'
            }`}>
              {categoryCounts.humor}
            </span>
          </button>

          <button
            type="button"
            id="tab-category-debate"
            onClick={() => setSelectedCategory('debate')}
            className={`px-3.5 py-2 rounded-2xl text-xs font-bold whitespace-nowrap transition-all flex items-center gap-1.5 shrink-0 cursor-pointer ${
              selectedCategory === 'debate'
                ? 'bg-blue-600 text-white shadow-md shadow-blue-600/20'
                : 'bg-white/80 hover:bg-blue-50/60 text-slate-700 border border-slate-200/80 shadow-2xs'
            }`}
          >
            <span>💬 Debate</span>
            <span className={`text-[10px] px-1.5 py-0.2 rounded-full ${
              selectedCategory === 'debate' ? 'bg-white/25 text-white' : 'bg-blue-100 text-blue-800'
            }`}>
              {categoryCounts.debate}
            </span>
          </button>

          <button
            type="button"
            id="tab-category-alerta"
            onClick={() => setSelectedCategory('alerta')}
            className={`px-3.5 py-2 rounded-2xl text-xs font-bold whitespace-nowrap transition-all flex items-center gap-1.5 shrink-0 cursor-pointer ${
              selectedCategory === 'alerta'
                ? 'bg-rose-600 text-white shadow-md shadow-rose-600/20'
                : 'bg-white/80 hover:bg-rose-50/60 text-slate-700 border border-slate-200/80 shadow-2xs'
            }`}
          >
            <span>📢 Alerta</span>
            <span className={`text-[10px] px-1.5 py-0.2 rounded-full ${
              selectedCategory === 'alerta' ? 'bg-white/25 text-white' : 'bg-rose-100 text-rose-800'
            }`}>
              {categoryCounts.alerta}
            </span>
          </button>
        </div>
      </div>

      {/* COMMUNITY POSTS LIST */}
      {showSkeleton ? (
        <FeedSkeletonLoader label="A processar publicações da Comunidade com a base de dados..." />
      ) : (
        <BaseFeedLayout 
          posts={displayPosts}
          useComunidadeCard={true}
          hasMore={hasMore}
          onLoadMore={loadMore}
          onShareClick={() => showToast('Link da publicação copiado!')}
          onDeleteClick={handleDeletePostWrapper}
          onToast={showToast}
          onUpdatePost={updatePost}
          onToggleReaction={toggleReaction}
        />
      )}

      

      {/* PLUS BUTTON OPTIONS MODAL */}
      {showPlusModal && (
        <div className="fixed inset-0 z-50 bg-black/50 backdrop-blur-sm flex items-end justify-center">
          <div className="bg-white rounded-t-[40px] w-full max-w-lg p-6 shadow-2xl animate-in slide-in-from-bottom duration-300">
            <div className="flex flex-col gap-1 pb-4 border-b border-gray-100 mb-4">
              <div className="flex items-center justify-between">
                <h3 className="font-bold text-gray-900 text-base">O que deseja criar na Comunidade?</h3>
                <button
                  onClick={onClosePlusModal}
                  className="w-8 h-8 rounded-full bg-gray-100 flex items-center justify-center text-gray-600"
                >
                  <X className="w-5 h-5" />
                </button>
              </div>
              <p className="text-xs text-gray-500 font-medium">O que desejas partilhar com a comunidade?</p>
            </div>

            {/* Horizontal 3 Options */}
            <div className="grid grid-cols-3 gap-3">
              <button
                onClick={() => {
                  onClosePlusModal();
                  setPlusMode('publish');
                  setTitleText('');
                  setDescText('');
                  setUploadedMedia([]);
                }}
                className="p-4 bg-indigo-50 hover:bg-indigo-100 text-indigo-600 rounded-2xl flex flex-col items-center text-center gap-2 transition-colors cursor-pointer"
              >
                <Plus className="w-6 h-6" />
                <span className="text-xs font-bold">Publicar</span>
              </button>

              <button
                onClick={() => {
                  onClosePlusModal();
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
                  onClosePlusModal();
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
          mode="comunidade"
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
        <FullscreenOverlay
          isOpen={true}
          onClose={() => {
            setPlusMode(null);
            setViewingLive(null);
            setIsBroadcasting(false);
          }}
          showCloseButton={true}
        >
          {/* Top Live Bar */}
          <div className="p-4 bg-gradient-to-b from-black/80 to-transparent flex items-center justify-between z-10">
            <div className="flex items-center gap-2">
              <span className="bg-red-500 text-white text-xs font-black px-3 py-1 rounded-full animate-pulse flex items-center gap-1">
                <Radio className="w-3.5 h-3.5" /> AO VIVO
              </span>
              <span className="font-bold text-xs">
                {viewingLive ? viewingLive.authorName : 'Sua Transmissão'}
              </span>
            </div>
          </div>

          {/* Live Stream Streamed Video Simulation */}
          <div className="relative flex-1 bg-gray-900 flex items-center justify-center overflow-hidden w-full h-full">
            <img
              src="https://images.unsplash.com/photo-1511632765486-a01980e01a18?w=1200"
              alt="Live Broadcaster"
              className="w-full h-full object-cover"
            />

            {!isBroadcasting && !viewingLive && (
              <div className="absolute inset-0 bg-black/60 flex flex-col items-center justify-center p-6 text-center">
                <Radio className="w-12 h-12 text-red-500 animate-pulse mb-3" />
                <h3 className="font-black text-xl mb-1">Pronto para iniciar a transmissão?</h3>
                <p className="text-xs text-gray-300 mb-6 max-w-xs">
                  A sua transmissão efémera será vista pelos seus vizinhos do bairro em tempo real.
                </p>
                <button
                  onClick={() => setIsBroadcasting(true)}
                  className="px-8 py-3.5 bg-red-500 hover:bg-red-600 text-white font-black text-sm rounded-full shadow-2xl active:scale-95 transition-transform cursor-pointer"
                >
                  Iniciar Direto
                </button>
              </div>
            )}
          </div>

          {/* Overlay Chat Bar */}
          <div className="p-4 bg-gradient-to-t from-black/90 via-black/50 to-transparent z-10">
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
                className="w-10 h-10 rounded-full bg-red-500 text-white flex items-center justify-center cursor-pointer"
              >
                <Send className="w-4 h-4" />
              </button>
            </form>
          </div>
        </FullscreenOverlay>
      )}

      

      

      

      {/* TOAST FEEDBACK */}
      {toastMsg && (
        <div className="fixed bottom-20 left-1/2 -translate-x-1/2 bg-gray-900 text-white px-4 py-2 rounded-full text-xs font-bold shadow-2xl z-50 animate-in fade-in duration-200">
          {toastMsg}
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
