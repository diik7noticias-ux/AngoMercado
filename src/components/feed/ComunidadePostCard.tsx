import React, { useState, useRef, useEffect } from 'react';
import {
  Eye,
  MessageSquare,
  Heart,
  Settings,
  Share2,
  Bookmark,
  Edit3,
  Trash2,
  AlertTriangle,
  X,
  Play,
  Pause,
  Volume2,
  VolumeX,
  Music,
  ChevronUp,
  ChevronDown,
  FileText,
  BadgeCheck,
  RotateCcw,
  RotateCw
} from 'lucide-react';
import { Post, User, ReactionType } from '../../types';
import { registerView } from '../../services/postViews';
import { useAppStore } from '../../store';
import { parsePostDescription, getFontClassName } from '../../utils/fontHelper';
import { isSeedProfile } from '../../utils/seedProfile';

export interface ComunidadePostCardProps {
  post: Post;
  currentUser?: User | null;
  savedPostIds?: string[];
  onAuthorClick: (author: {
    id?: string;
    name: string;
    avatar: string;
    province: string;
    municipality: string;
    neighborhood?: string;
    connectionsCount?: number;
    phone?: string;
  }) => void;
  onReactionClick: (post: Post, type?: ReactionType) => void;
  onCommentClick?: (post: Post) => void;
  onReportClick: (post: Post) => void;
  onShareClick?: (post: Post) => void;
  onSaveClick?: (postId: string) => void;
  onEditClick?: (post: Post) => void;
  onDeleteClick?: (postId: string) => void;
  onToast?: (msg: string) => void;
}

export const ComunidadePostCard: React.FC<ComunidadePostCardProps> = ({
  post,
  currentUser,
  savedPostIds = [],
  onAuthorClick,
  onReactionClick,
  onCommentClick,
  onReportClick,
  onShareClick,
  onSaveClick,
  onEditClick,
  onDeleteClick,
  onToast
}) => {
  const isImmersiveMode = useAppStore((state) => state.isImmersiveMode);
  const { font: postFont, text: cleanDesc } = parsePostDescription(post.description || '');

  const [isPlaying, setIsPlaying] = useState(true);
  const [isMuted, setIsMuted] = useState(false);
  const [showGearMenu, setShowGearMenu] = useState(false);
  const [showFullDescModal, setShowFullDescModal] = useState(false);
  const [isDescExpanded, setIsDescExpanded] = useState(false);
  const [descTouchStartY, setDescTouchStartY] = useState<number | null>(null);
  const [currentSlideIndex, setCurrentSlideIndex] = useState(0);

  const cardRef = useRef<HTMLDivElement | null>(null);
  const videoRef = useRef<HTMLVideoElement | null>(null);
  const audioRef = useRef<HTMLAudioElement | null>(null);
  const gearRef = useRef<HTMLDivElement | null>(null);

  const isSaved = savedPostIds.includes(post.id);
  const isOwner = post.userId === currentUser?.id;

  const mediaList = post.mediaUrls && (post.mediaUrls || []).length > 0
    ? (post.mediaUrls || [])
    : ['https://images.unsplash.com/photo-1544005313-94ddf0286df2?w=800'];

  const isVideoPost = post.isVideo || mediaList.some(url => url.endsWith('.mp4') || url.endsWith('.webm') || url.includes('video'));

  // Slideshow timer for photo posts
  useEffect(() => {
    if (isVideoPost || mediaList.length <= 1 || !isPlaying) return;

    const interval = setInterval(() => {
      setCurrentSlideIndex((prev) => (prev + 1) % mediaList.length);
    }, 3800);

    return () => clearInterval(interval);
  }, [isVideoPost, mediaList.length, isPlaying]);

  // View counter & Auto-play on viewport intersection
  useEffect(() => {
    const el = cardRef.current;
    if (!el || !post?.id) return;

    let viewTimer: ReturnType<typeof setTimeout> | null = null;

    const observer = new IntersectionObserver(
      (entries) => {
        entries.forEach((entry) => {
          if (entry.isIntersecting) {
            setIsPlaying(true);
            if (videoRef.current) {
              videoRef.current.play().catch(() => {});
            }
            if (audioRef.current) {
              audioRef.current.play().catch(() => {});
            }
            if (!viewTimer) {
              viewTimer = setTimeout(() => {
                registerView(post.id);
              }, 2000);
            }
          } else {
            setIsPlaying(false);
            if (videoRef.current) {
              videoRef.current.pause();
            }
            if (audioRef.current) {
              audioRef.current.pause();
            }
            if (viewTimer) {
              clearTimeout(viewTimer);
              viewTimer = null;
            }
          }
        });
      },
      { threshold: 0.6 }
    );

    observer.observe(el);

    return () => {
      if (viewTimer) clearTimeout(viewTimer);
      observer.disconnect();
    };
  }, [post.id]);

  // Click outside gear menu
  useEffect(() => {
    function handleClickOutside(e: MouseEvent) {
      if (gearRef.current && !gearRef.current.contains(e.target as Node)) {
        setShowGearMenu(false);
      }
    }
    document.addEventListener('mousedown', handleClickOutside);
    return () => document.removeEventListener('mousedown', handleClickOutside);
  }, []);

  const togglePlayPause = () => {
    if (isPlaying) {
      setIsPlaying(false);
      if (videoRef.current) videoRef.current.pause();
      if (audioRef.current) audioRef.current.pause();
    } else {
      setIsPlaying(true);
      if (videoRef.current) videoRef.current.play().catch(() => {});
      if (audioRef.current) audioRef.current.play().catch(() => {});
    }
  };

  const handleRewind = (e: React.MouseEvent) => {
    e.stopPropagation();
    if (videoRef.current) {
      videoRef.current.currentTime = Math.max(0, videoRef.current.currentTime - 2);
      if (onToast) onToast('Recuado 2s');
    }
  };

  const handleForward = (e: React.MouseEvent) => {
    e.stopPropagation();
    if (videoRef.current) {
      videoRef.current.currentTime = Math.min(videoRef.current.duration || 99999, videoRef.current.currentTime + 2);
      if (onToast) onToast('Avançado 2s');
    }
  };

  const bgMusic = post.bgMusicUrl || (post as any).musicUrl;

  return (
    <div
      ref={cardRef}
      id={`post-${post.id}`}
      className={`snap-start relative w-full transition-all duration-300 overflow-hidden bg-black shadow-2xl border border-gray-800/80 group select-none flex flex-col justify-between ${
        isImmersiveMode
          ? 'h-full rounded-[24px] mb-0 snap-always'
          : 'h-[540px] sm:h-[600px] rounded-[32px] mb-6'
      }`}
    >
      {/* BACKGROUND MEDIA CANVAS (Video or Photo-Slideshow) */}
      <div className="absolute inset-0 z-0 bg-black overflow-hidden" onClick={togglePlayPause}>
        {isVideoPost ? (
          <video
            ref={videoRef}
            src={mediaList[0]}
            className="w-full h-full object-cover"
            loop
            playsInline
            muted={Boolean(bgMusic) || isMuted}
          />
        ) : (
          <div className="relative w-full h-full">
            {mediaList.map((url, idx) => (
              <img
                key={idx}
                src={url}
                alt={`slide-${idx}`}
                className={`absolute inset-0 w-full h-full object-cover transition-all duration-1000 ease-in-out ${
                  idx === currentSlideIndex
                    ? 'opacity-100 scale-105'
                    : 'opacity-0 scale-100 pointer-events-none'
                }`}
              />
            ))}
          </div>
        )}

        {/* Ambient Dark Gradient Overlays */}
        <div className="absolute inset-0 bg-gradient-to-b from-black/70 via-transparent to-black/85 pointer-events-none" />

        {/* Play/Pause Animated Indicator on Tap */}
        {!isPlaying && (
          <div className="absolute inset-0 flex items-center justify-center bg-black/5">
            <div className="w-16 h-16 rounded-full bg-white/20 border border-white/40 flex items-center justify-center text-white shadow-2xl transition-transform hover:scale-105 active:scale-95 cursor-pointer">
              <Play className="w-8 h-8 ml-1 fill-white" />
            </div>
          </div>
        )}
      </div>

      {/* TOP BACKGROUND MUSIC / AUDIO CONTROLLER IF ANY */}
      {bgMusic && (
        <audio
          ref={audioRef}
          src={bgMusic}
          loop
          muted={isMuted}
        />
      )}

      {/* TOP HEADER CONTROLS WRAPPER (Prevents flex justify-between from separating slideshow ticks and header) */}
      <div className="w-full flex flex-col relative z-10">
        {/* PHOTO SLIDESHOW TICK PROGRESS BARS (IF MULTIPLE PHOTOS) */}
        {!isVideoPost && mediaList.length > 1 && (
          <div className="pt-3 px-4 flex gap-1.5">
            {mediaList.map((_, idx) => (
              <div
                key={idx}
                className="flex-1 h-1 rounded-full bg-white/30 overflow-hidden"
              >
                <div
                  className={`h-full bg-white transition-all duration-300 ${
                    idx === currentSlideIndex ? 'w-full' : idx < currentSlideIndex ? 'w-full opacity-60' : 'w-0'
                  }`}
                />
              </div>
            ))}
          </div>
        )}

        {/* TOP OVERLAY HEADER (LOCALIZAÇÃO À ESQUERDA, VISUALIZAÇÕES, CATEGORIA E BADGE COMUNIDADE) */}
        <div className="p-3 pt-3 flex flex-wrap items-center justify-between gap-1.5 w-full">
          {/* Canto Esquerdo: Localização Compacta em Linha Única */}
          <div className="flex items-center gap-1 bg-black/50 backdrop-blur-md px-2 py-0.5 rounded-full border border-white/15 text-white shadow-xs shrink-0 max-w-[45%] truncate">
            <span className="text-[9px] font-bold text-emerald-300 truncate">
              {[post.authorMunicipality || post.authorNeighborhood || 'Luanda', post.authorProvince || 'Angola'].filter(Boolean).join(', ')}
            </span>
          </div>

          {/* Canto Direito / Centro: Visualizações, Categoria & Badge Comunidade */}
          <div className="flex items-center gap-1.5 shrink-0 ml-auto">
            {/* Visualizações */}
            <div className="flex items-center gap-1 bg-black/50 backdrop-blur-md px-2 py-0.5 rounded-full border border-white/15 text-white shadow-xs">
              <Eye className="w-3 h-3 text-emerald-400" />
              <span className="text-[9px] font-black">{post.viewsCount || 0}</span>
            </div>

            {/* Badge Categoria */}
            {post.category && (
              <div className={`border backdrop-blur-md px-2 py-0.5 rounded-full text-[9px] font-extrabold shadow-xs ${
                post.category.toLowerCase() === 'humor'
                  ? 'bg-amber-500/90 border-amber-300/40 text-white'
                  : post.category.toLowerCase() === 'debate'
                  ? 'bg-blue-600/90 border-blue-300/40 text-white'
                  : 'bg-rose-600/90 border-rose-300/40 text-white'
              }`}>
                {post.category.toLowerCase() === 'humor' && '😂 Humor'}
                {post.category.toLowerCase() === 'debate' && '💬 Debate'}
                {(post.category.toLowerCase() === 'alerta' || post.category.toLowerCase() === 'ajuda') && '📢 Alerta'}
              </div>
            )}

            {/* Badge Comunidade */}
            <div className="bg-emerald-600/90 border border-emerald-400/40 backdrop-blur-md px-2 py-0.5 rounded-full text-[9px] font-extrabold text-white shadow-xs">
              Comunidade
            </div>
          </div>
        </div>

        {/* Music Track Badge if present (Floating top center below header) */}
        {(bgMusic || (post as any).bgMusicTitle) && (
          <div className="mx-auto -mt-2 flex items-center gap-1.5 px-3 py-0.5 bg-emerald-950/70 backdrop-blur-md rounded-full border border-emerald-500/30 text-emerald-300 text-[9px] font-bold shadow-md">
            <Music className="w-3 h-3 animate-spin" />
            <span>{(post as any).bgMusicTitle || 'Trilha Sonora da Comunidade'}</span>
          </div>
        )}
      </div>

      {/* BOTTOM OVERLAY AREA (BOTÃO DESCRIÇÃO & SILENCIADOR + CAIXA DE AÇÕES INFERIOR) */}
      <div className="relative z-10 p-4 pb-4 space-y-2">
      {/* Silenciador de Som flutuante na lateral direita (Subiu um pouco) */}
      <button
        onClick={(e) => {
          e.stopPropagation();
          setIsMuted(!isMuted);
        }}
        className="absolute right-4 bottom-32 w-10 h-10 rounded-full bg-black/60 backdrop-blur-md border border-white/20 text-white flex items-center justify-center hover:bg-black/80 transition-all active:scale-90 cursor-pointer z-20 shadow-lg"
        title={isMuted ? "Ativar som" : "Desativar som"}
      >
        {isMuted ? <VolumeX className="w-5 h-5 text-red-400" /> : <Volume2 className="w-5 h-5 text-emerald-400" />}
      </button>
        
        {/* LINHA DO BOTÃO "VER DESCRIÇÃO DA PUBLICAÇÃO" + CONTROLOS DE VÍDEO (AVANÇAR/RECUAR) AO LADO */}
        <div className="flex items-center gap-2.5 w-full">
          {/* Botão Ver Descrição da Publicação (Visibilidade reduzida, largura elegante) */}
          <button
            onClick={(e) => {
              e.stopPropagation();
              setShowFullDescModal(true);
            }}
            className="flex-1 bg-emerald-600/50 hover:bg-emerald-600/70 text-white border border-emerald-400/30 rounded-2xl px-4 py-2 shadow-lg backdrop-blur-md flex items-center justify-between transition-all active:scale-95 cursor-pointer font-extrabold text-[11px] uppercase tracking-wider"
          >
            <div className="flex items-center gap-1.5 truncate">
              <FileText className="w-3.5 h-3.5 text-emerald-200 shrink-0" />
              <span className="truncate">Ver Descrição</span>
            </div>
            <ChevronUp className="w-3.5 h-3.5 text-emerald-200 shrink-0 ml-1" />
          </button>

          {/* Botões de Avançar e Recuar o Vídeo por 2 segundos (Apenas para publicações de vídeo) */}
          {isVideoPost && (
            <div className="flex items-center gap-1.5 shrink-0">
              <button
                onClick={handleRewind}
                className="w-10 h-9 rounded-2xl bg-black/50 hover:bg-black/70 border border-white/15 text-white flex flex-col items-center justify-center transition-all active:scale-90 cursor-pointer shadow-md"
                title="Recuar 2 segundos"
              >
                <RotateCcw className="w-3.5 h-3.5 text-emerald-300" />
                <span className="text-[7px] font-bold text-gray-300 mt-0.5 leading-none">-2s</span>
              </button>

              <button
                onClick={handleForward}
                className="w-10 h-9 rounded-2xl bg-black/50 hover:bg-black/70 border border-white/15 text-white flex flex-col items-center justify-center transition-all active:scale-90 cursor-pointer shadow-md"
                title="Avançar 2 segundos"
              >
                <RotateCw className="w-3.5 h-3.5 text-emerald-300" />
                <span className="text-[7px] font-bold text-gray-300 mt-0.5 leading-none">+2s</span>
              </button>
            </div>
          )}
        </div>

        {/* FLOATING GLASS ACTION ICONS BOX (PERFIL + CONEXÕES + COMENTÁRIOS + REAÇÕES + ENGRENAGEM) */}
        <div className="bg-black/65 backdrop-blur-xl border border-white/20 rounded-2xl px-3.5 py-2 flex items-center justify-between text-white shadow-2xl">
          {/* Perfil do Usuário + Nome + Número de Conexões (Substituiu o ícone de visualizações) */}
          <div
            onClick={(e) => {
              e.stopPropagation();
              onAuthorClick({
                id: post.userId,
                name: post.authorName,
                avatar: post.authorAvatar,
                province: post.authorProvince,
                municipality: post.authorMunicipality,
                neighborhood: post.authorNeighborhood,
                connectionsCount: post.authorConnectionsCount,
                phone: post.authorPhone
              });
            }}
            className="flex items-center gap-2 cursor-pointer hover:opacity-90 transition-opacity min-w-0 pr-2"
          >
            <img
              src={post.authorAvatar || 'https://images.unsplash.com/photo-1534528741775-53994a69daeb?w=150'}
              alt={post.authorName}
              className="w-7 h-7 rounded-full object-cover border border-white/40 shadow-xs shrink-0"
            />
            <div className="flex flex-col text-left min-w-0">
              <span className="text-[11px] font-black text-white leading-none flex items-center gap-1 truncate">
                {post.authorName}
                {isSeedProfile(post) ? (
                  <span className="text-[8px] font-extrabold bg-indigo-500/80 text-white px-1.5 py-0.2 rounded-full border border-indigo-300/40 shrink-0">
                    Equipa Konexão
                  </span>
                ) : post.authorBadge && (
                  <BadgeCheck className="w-3 h-3 text-indigo-400 fill-indigo-400/20 shrink-0" />
                )}
              </span>
              <span className="text-[9px] font-bold text-emerald-300 leading-tight mt-0.5 truncate">
                {isSeedProfile(post)
                  ? 'Equipa Konexão'
                  : `${post.authorConnectionsCount || 0} conexões`}
              </span>
            </div>
          </div>

          <div className="flex items-center gap-3 shrink-0">
            {/* Comentários */}
            <button
              onClick={(e) => {
                e.stopPropagation();
                if (onCommentClick) onCommentClick(post);
              }}
              className="flex items-center gap-1 text-gray-200 hover:text-indigo-300 transition-colors cursor-pointer"
              title="Comentários"
            >
              <MessageSquare className="w-4 h-4 text-indigo-400" />
              <span className="text-xs font-black">{post.commentsCount || 0}</span>
            </button>

            {/* Reações */}
            <button
              onClick={(e) => {
                e.stopPropagation();
                onReactionClick(post);
              }}
              className={`flex items-center gap-1 transition-all cursor-pointer ${
                post.userReacted ? 'text-pink-400 scale-105' : 'text-gray-200 hover:text-pink-300'
              }`}
              title="Reagir"
            >
              <Heart className={`w-4 h-4 ${post.userReacted ? 'fill-pink-500 text-pink-500' : 'text-pink-400'}`} />
              <span className="text-xs font-black">{post.reactionsCount || 0}</span>
            </button>

            {/* Engrenagem / Definições */}
            <div className="relative" ref={gearRef}>
              <button
                onClick={(e) => {
                  e.stopPropagation();
                  setShowGearMenu(!showGearMenu);
                }}
                className="p-1 rounded-full hover:bg-white/20 transition-colors text-gray-200 cursor-pointer flex items-center justify-center"
                title="Opções da publicação"
              >
                <Settings className="w-4 h-4 text-emerald-300" />
              </button>

              {/* GEAR POPUP MENU */}
              {showGearMenu && (
                <div className="absolute right-0 bottom-10 w-48 bg-gray-900/95 backdrop-blur-xl border border-gray-700/80 rounded-2xl shadow-2xl p-1.5 z-50 text-left animate-in zoom-in-95 duration-150">
                  <button
                    onClick={(e) => {
                      e.stopPropagation();
                      setShowGearMenu(false);
                      if (onSaveClick) onSaveClick(post.id);
                    }}
                    className="w-full text-left px-3 py-2 text-xs font-bold text-gray-200 hover:bg-gray-800 rounded-xl flex items-center gap-2 cursor-pointer"
                  >
                    <Bookmark className={`w-4 h-4 ${isSaved ? 'text-indigo-400 fill-indigo-400' : ''}`} />
                    <span>{isSaved ? 'Remover dos Guardados' : 'Guardar Publicação'}</span>
                  </button>

                  <button
                    onClick={(e) => {
                      e.stopPropagation();
                      setShowGearMenu(false);
                      if (onShareClick) onShareClick(post);
                    }}
                    className="w-full text-left px-3 py-2 text-xs font-bold text-gray-200 hover:bg-gray-800 rounded-xl flex items-center gap-2 cursor-pointer"
                  >
                    <Share2 className="w-4 h-4 text-indigo-400" />
                    <span>Partilhar</span>
                  </button>

                  {isOwner ? (
                    <>
                      <button
                        onClick={(e) => {
                          e.stopPropagation();
                          setShowGearMenu(false);
                          if (onEditClick) onEditClick(post);
                        }}
                        className="w-full text-left px-3 py-2 text-xs font-bold text-amber-400 hover:bg-gray-800 rounded-xl flex items-center gap-2 cursor-pointer"
                      >
                        <Edit3 className="w-4 h-4" />
                        <span>Editar</span>
                      </button>

                      <button
                        onClick={(e) => {
                          e.stopPropagation();
                          setShowGearMenu(false);
                          if (onDeleteClick) onDeleteClick(post.id);
                        }}
                        className="w-full text-left px-3 py-2 text-xs font-bold text-red-400 hover:bg-gray-800 rounded-xl flex items-center gap-2 cursor-pointer"
                      >
                        <Trash2 className="w-4 h-4" />
                        <span>Eliminar</span>
                      </button>
                    </>
                  ) : (
                    <button
                      onClick={(e) => {
                        e.stopPropagation();
                        setShowGearMenu(false);
                        onReportClick(post);
                      }}
                      className="w-full text-left px-3 py-2 text-xs font-bold text-red-400 hover:bg-gray-800 rounded-xl flex items-center gap-2 cursor-pointer"
                    >
                      <AlertTriangle className="w-4 h-4" />
                      <span>Denunciar</span>
                    </button>
                  )}
                </div>
              )}
            </div>
          </div>
        </div>
      </div>

      {/* FULL DESCRIPTION FLOATING BOTTOM DRAWER (40% to 70% HEIGHT) */}
      {showFullDescModal && (
        <div
          className="fixed inset-0 z-50 bg-black/30 backdrop-blur-[2px] flex items-end justify-center"
          onClick={(e) => {
            e.stopPropagation();
            setShowFullDescModal(false);
          }}
        >
          <div
            onClick={(e) => e.stopPropagation()}
            onTouchStart={(e) => setDescTouchStartY(e.touches[0].clientY)}
            onTouchMove={(e) => {
              if (descTouchStartY === null) return;
              const diffY = descTouchStartY - e.touches[0].clientY;
              if (diffY > 40) setIsDescExpanded(true);
              else if (diffY < -40) setIsDescExpanded(false);
            }}
            className={`bg-emerald-950/95 text-white border-t border-x border-emerald-500/40 rounded-t-[32px] w-full max-w-lg p-5 pt-1.5 flex flex-col shadow-2xl transition-all duration-300 ease-out relative backdrop-blur-xl ${
              isDescExpanded ? 'h-[70vh]' : 'h-[40vh]'
            }`}
          >
            {/* Top Pull Handle */}
            <div
              className="w-full pt-1 pb-1.5 flex flex-col items-center justify-center cursor-pointer select-none"
              onClick={() => setIsDescExpanded(!isDescExpanded)}
            >
              <div className="w-12 h-1.5 bg-emerald-400/50 rounded-full mb-1 hover:bg-emerald-300 transition-colors" />
              <span className="text-[9px] font-bold text-emerald-300/80 flex items-center gap-1 uppercase tracking-wider">
                {isDescExpanded ? (
                  <>
                    <span>Reduzir para 40%</span>
                    <ChevronDown className="w-3 h-3" />
                  </>
                ) : (
                  <>
                    <span>Expandir para 70%</span>
                    <ChevronUp className="w-3 h-3" />
                  </>
                )}
              </span>
            </div>

            <div className="flex items-center justify-between pb-2.5 border-b border-emerald-800/60 mb-2">
              <div className="flex items-center gap-2">
                <FileText className="w-5 h-5 text-emerald-400" />
                <h4 className="font-extrabold text-sm text-emerald-100">Descrição da Publicação</h4>
              </div>
              <button
                onClick={() => setShowFullDescModal(false)}
                className="w-8 h-8 rounded-full bg-emerald-900/80 hover:bg-emerald-800 text-emerald-200 flex items-center justify-center cursor-pointer"
              >
                <X className="w-4 h-4" />
              </button>
            </div>

            {post.title && (
              <h5 className="font-black text-base text-emerald-300 mb-2 shrink-0">{post.title}</h5>
            )}

            <div className="flex-1 overflow-y-auto pr-1">
              <p className="text-xs font-medium text-emerald-50 leading-relaxed whitespace-pre-wrap">
                {post.description}
              </p>
            </div>

            <div className="mt-3 pt-2 border-t border-emerald-800/60 flex items-center justify-between text-[10px] text-emerald-300/80 shrink-0">
              <span>Publicado por {post.authorName}</span>
              <span>{post.authorNeighborhood || post.authorMunicipality || post.authorProvince || 'Angola'}</span>
            </div>
          </div>
        </div>
      )}
    </div>
  );
};
