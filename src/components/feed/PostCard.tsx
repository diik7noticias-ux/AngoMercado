import React, { useState, useRef, useEffect } from 'react';
import {
  Eye,
  MessageSquare,
  MessageCircle,
  Settings,
  Share2,
  Bookmark,
  Globe,
  Copy,
  Edit3,
  Trash2,
  AlertTriangle,
  X,
  BadgeCheck,
  Crown
} from 'lucide-react';
import { Post, User, ReactionType } from '../../types';
import { ReactionPicker } from './ReactionPicker';
import { registerView } from '../../services/postViews';
import { SeedImage } from '../common/SeedImage';
import { parsePostDescription, getFontClassName } from '../../utils/fontHelper';
import { isSeedProfile } from '../../utils/seedProfile';

export interface PostCardProps {
  post: Post;
  currentUser?: User | null;
  savedPostIds?: string[];
  onAuthorClick: (author: {
    name: string;
    avatar: string;
    province: string;
    municipality: string;
    neighborhood?: string;
    connectionsCount?: number;
    phone?: string;
  }) => void;
  onMediaClick?: (post: Post) => void;
  onReactionClick: (post: Post, type?: ReactionType) => void;
  onCommentClick?: (post: Post) => void;
  onReportClick: (post: Post) => void;
  onShareClick?: (post: Post) => void;
  onSaveClick?: (postId: string) => void;
  onEditClick?: (post: Post) => void;
  onDeleteClick?: (postId: string) => void;
  onChatClick?: (post: Post) => void;
  onTranslate?: (text: string) => void;
  onToast?: (msg: string) => void;
}

export const PostCard: React.FC<PostCardProps> = ({
  post,
  currentUser,
  savedPostIds = [],
  onAuthorClick,
  onMediaClick,
  onReactionClick,
  onCommentClick,
  onReportClick,
  onShareClick,
  onSaveClick,
  onEditClick,
  onDeleteClick,
  onChatClick,
  onTranslate,
  onToast
}) => {
  const { font: postFont, text: cleanDesc } = parsePostDescription(post.description || '');

  const [isExpanded, setIsExpanded] = useState(false);
  const [showQuickActions, setShowQuickActions] = useState(false);
  const [showGearMenu, setShowGearMenu] = useState(false);
  const touchTimerRef = useRef<ReturnType<typeof setTimeout> | null>(null);
  const cardRef = useRef<HTMLElement | null>(null);
  const gearRef = useRef<HTMLDivElement | null>(null);

  useEffect(() => {
    function handleClickOutside(event: MouseEvent) {
      if (gearRef.current && !gearRef.current.contains(event.target as Node)) {
        setShowGearMenu(false);
      }
    }
    document.addEventListener('mousedown', handleClickOutside);
    return () => document.removeEventListener('mousedown', handleClickOutside);
  }, []);

  const isSaved = savedPostIds.includes(post.id);
  const isOwner = post.userId === currentUser?.id;
  const isSeedUser = isSeedProfile(post);

  // IntersectionObserver para contagem de visualizações após 2 segundos no viewport
  useEffect(() => {
    const el = cardRef.current;
    if (!el || !post?.id) return;

    let timer: ReturnType<typeof setTimeout> | null = null;

    const observer = new IntersectionObserver(
      (entries) => {
        entries.forEach((entry) => {
          if (entry.isIntersecting) {
            if (!timer) {
              timer = setTimeout(() => {
                registerView(post.id);
              }, 2000);
            }
          } else {
            if (timer) {
              clearTimeout(timer);
              timer = null;
            }
          }
        });
      },
      { threshold: 0.2 }
    );

    observer.observe(el);

    return () => {
      if (timer) clearTimeout(timer);
      observer.disconnect();
    };
  }, [post.id]);

  const handleMediaClick = () => {
    registerView(post.id);
    onMediaClick?.(post);
  };

  const handleExpandDescription = () => {
    registerView(post.id);
    setIsExpanded((prev) => !prev);
  };

  const handleCommentClick = () => {
    registerView(post.id);
    onCommentClick?.(post);
  };

  const handleReactionClick = () => {
    registerView(post.id);
    onReactionClick(post);
  };

  const handleReactionSelect = (type: ReactionType) => {
    registerView(post.id);
    onReactionClick(post, type);
  };

  const handleTouchStart = () => {
    touchTimerRef.current = setTimeout(() => {
      setShowQuickActions((prev) => !prev);
    }, 500);
  };

  const handleTouchEnd = () => {
    if (touchTimerRef.current) {
      clearTimeout(touchTimerRef.current);
    }
  };

  const locationText = [post.authorProvince, post.authorMunicipality]
    .filter(Boolean)
    .join(', ') || 'Luanda, Talatona';

  const hasMedia = (post.mediaUrls || []).length > 0;

  return (
    <article
      id={`post-${post.id}`}
      ref={cardRef}
      className="bg-white rounded-2xl shadow-indigo-50/20 border border-gray-100 overflow-hidden hover:shadow-md transition-shadow"
    >
      {/* 1. AUTHOR HEADER */}
      <div className="p-4 flex items-center justify-between">
        <div
          onClick={() =>
            onAuthorClick({
              id: post.userId,
              name: post.authorName,
              avatar: post.authorAvatar,
              province: post.authorProvince,
              municipality: post.authorMunicipality,
              neighborhood: post.authorNeighborhood,
              connectionsCount: post.authorConnectionsCount,
              phone: post.authorPhone
            })
          }
          className="flex items-center gap-3 cursor-pointer group"
        >
          <img
            src={post.authorAvatar}
            alt={post.authorName}
            className="w-12 h-12 rounded-full object-cover border border-gray-100 flex-shrink-0 group-hover:opacity-90 transition-opacity"
          />
          <div>
            <h4 className="font-bold text-gray-900 text-sm leading-tight group-hover:text-indigo-600 transition-colors flex items-center gap-1.5 flex-wrap">
              <span className="flex items-center gap-1">
                {post.authorName}
                {post.authorTier === 'active' && (
                  <BadgeCheck className="w-4 h-4 text-blue-500" title="Membro Ativo" />
                )}
                {post.authorTier === 'community_leader' && (
                  <Crown className="w-4 h-4 text-amber-500" title="Chefe de Comunidade" />
                )}
              </span>
              {isSeedUser && (
                <span className="inline-flex items-center gap-1 text-[9px] font-extrabold bg-indigo-50 text-indigo-700 px-2 py-0.5 rounded-full border border-indigo-200 shrink-0">
                  Equipa Konexão
                </span>
              )}
              {post.authorBadge === 'member' && !isSeedUser && (
                <span className="inline-flex items-center gap-1 text-[9px] font-bold bg-green-50 text-green-700 px-2 py-0.5 rounded-full border border-green-100 shrink-0">
                  🟢 Membro
                </span>
              )}
              {post.authorBadge === 'pillar' && !isSeedUser && (
                <span className="inline-flex items-center gap-1 text-[9px] font-bold bg-purple-50 text-purple-700 px-2 py-0.5 rounded-full border border-purple-100 shrink-0">
                  🟣 Pilar
                </span>
              )}
              {post.isFeatured && (
                <span title="Publicação Destacada" className="inline-flex items-center gap-1 text-[9px] font-extrabold bg-amber-100 text-amber-800 px-1.5 py-0.5 rounded-md border border-amber-200 shrink-0">
                  📌 Destacado
                </span>
              )}
            </h4>
            <div className="flex items-center gap-1.5 flex-wrap mt-0.5">
              <p className="text-xs text-gray-500">{locationText}</p>
            </div>
          </div>
        </div>

        <div className="text-right shrink-0">
          <span className="text-xs text-gray-500 font-medium">
            {post.authorConnectionsCount || 0} conexões
          </span>
        </div>
      </div>

      {/* 2. MEDIA SECTION */}
      {post.type === 'mercado' ? (
        <div className="relative bg-black/5 overflow-hidden">
          {(post.mediaUrls || []).length <= 1 ? (
            <div
              onClick={handleMediaClick}
              className="relative aspect-4/3 cursor-pointer group"
            >
              <SeedImage
                src={
                  (post.mediaUrls || [])[0] ||
                  'https://images.unsplash.com/photo-1632661674596-df8be070a5c5?w=800'
                }
                seed={post.mediaSeeds?.[0] || post.media_seeds?.[0]}
                alt={post.title || 'Produto'}
                className="w-full h-full group-hover:scale-101 transition-transform duration-300"
              />

              {/* Condition Tags */}
              <div className="absolute top-3 left-3 flex gap-2 z-10">
                <span className="bg-black/60 backdrop-blur-md text-white text-[10px] font-bold uppercase px-2.5 py-1 rounded-full">
                  {post.condition || 'Usado'}
                </span>
                {post.negotiable && (
                  <span className="bg-green-500 text-white text-[10px] font-bold uppercase px-2.5 py-1 rounded-full">
                    Negociável
                  </span>
                )}
              </div>

              {/* Price & Title stamped on gradient */}
              <div className="absolute bottom-0 inset-x-0 bg-gradient-to-t from-black/90 via-black/50 to-transparent p-4 flex items-end justify-between z-10">
                <div className={post.price && Number(post.price) > 0 ? "max-w-[65%]" : "max-w-full"}>
                  <span className="text-[10px] text-indigo-300 font-bold uppercase block">
                    {post.categoryName || 'Produto'}
                  </span>
                  <h3 className="font-bold text-white text-base leading-tight drop-shadow-md truncate">
                    {post.title}
                  </h3>
                </div>

                {post.price && Number(post.price) > 0 ? (
                  <div className="text-right">
                    <span className="font-black text-lg sm:text-xl text-white drop-shadow-md">
                      {Number(post.price).toLocaleString()} {post.currency || 'Kz'}
                    </span>
                  </div>
                ) : null}
              </div>
            </div>
          ) : (
            <div
              onClick={handleMediaClick}
              className="grid grid-cols-4 gap-1 aspect-4/3 cursor-pointer group"
            >
              <div className="col-span-3 relative h-full overflow-hidden">
                <SeedImage
                  src={post.mediaUrls[0]}
                  seed={post.mediaSeeds?.[0] || post.media_seeds?.[0]}
                  alt="Principal"
                  className="w-full h-full group-hover:scale-101 transition-transform duration-300"
                />

                {/* Condition Tags */}
                <div className="absolute top-3 left-3 flex gap-2 z-10">
                  <span className="bg-black/60 backdrop-blur-md text-white text-[10px] font-bold uppercase px-2.5 py-1 rounded-full">
                    {post.condition || 'Usado'}
                  </span>
                  {post.negotiable && (
                    <span className="bg-green-500 text-white text-[10px] font-bold uppercase px-2.5 py-1 rounded-full">
                      Negociável
                    </span>
                  )}
                </div>

                {/* Price & Title stamped on gradient */}
                <div className="absolute bottom-0 inset-x-0 bg-gradient-to-t from-black/90 via-black/50 to-transparent p-3 pt-6 flex items-end justify-between z-10">
                  <div className={post.price && Number(post.price) > 0 ? "max-w-[60%]" : "max-w-full"}>
                    <span className="text-[10px] text-indigo-300 font-bold uppercase block">
                      {post.categoryName || 'Produto'}
                    </span>
                    <h3 className="font-bold text-white text-sm sm:text-base leading-tight drop-shadow-md truncate">
                      {post.title}
                    </h3>
                  </div>

                  {post.price && Number(post.price) > 0 ? (
                    <div className="text-right">
                      <span className="font-black text-base sm:text-lg text-white drop-shadow-md">
                        {Number(post.price).toLocaleString()} {post.currency || 'Kz'}
                      </span>
                    </div>
                  ) : null}
                </div>
              </div>

              <div className="col-span-1 flex flex-col gap-1 h-full overflow-hidden">
                {(post.mediaUrls || []).slice(1, 4).map((thumb, idx) => (
                  <div key={idx} className="relative flex-1 bg-black/20 overflow-hidden">
                    <SeedImage
                      src={thumb}
                      seed={post.mediaSeeds?.[idx + 1] || post.media_seeds?.[idx + 1]}
                      alt={`Miniatura ${idx + 1}`}
                      className="w-full h-full"
                    />
                    {idx === 2 && (post.mediaUrls || []).length > 4 && (
                      <div className="absolute inset-0 bg-black/60 flex items-center justify-center text-white font-bold text-xs z-10">
                        +{(post.mediaUrls || []).length - 4}
                      </div>
                    )}
                  </div>
                ))}
              </div>
            </div>
          )}
        </div>
      ) : (
        (post.mediaUrls || []).length > 0 && (
          <div className="relative bg-black/5 overflow-hidden">
            {(post.mediaUrls || []).length === 1 ? (
              <div
                onClick={handleMediaClick}
                className="relative aspect-4/3 cursor-pointer group"
              >
                <SeedImage
                  src={post.mediaUrls[0]}
                  seed={post.mediaSeeds?.[0] || post.media_seeds?.[0]}
                  isVideo={
                    post.isVideo ||
                    (post.mediaSeeds && typeof post.mediaSeeds[0] === 'object' && (post.mediaSeeds[0] as any)?.type === 'video') ||
                    (post.media_seeds && typeof post.media_seeds[0] === 'object' && (post.media_seeds[0] as any)?.type === 'video') ||
                    (/\.(mp4|webm|mov|mkv|avi|ogv)(\?.*)?$/i.test(post.mediaUrls[0] || ''))
                  }
                  alt="Media principal"
                  className="w-full h-full group-hover:scale-101 transition-transform duration-300"
                />
                {post.title && (
                  <div className="absolute bottom-0 inset-x-0 bg-gradient-to-t from-black/85 via-black/40 to-transparent p-4 pt-8 z-10">
                    <h3 className="font-black text-white text-base sm:text-lg drop-shadow-md leading-tight">
                      {post.title}
                    </h3>
                  </div>
                )}
              </div>
            ) : (
              <div
                onClick={handleMediaClick}
                className="grid grid-cols-4 gap-1 aspect-4/3 cursor-pointer group"
              >
                <div className="col-span-3 relative h-full overflow-hidden">
                  <SeedImage
                    src={post.mediaUrls[0]}
                    seed={post.mediaSeeds?.[0] || post.media_seeds?.[0]}
                    alt="Principal"
                    className="w-full h-full group-hover:scale-101 transition-transform duration-300"
                  />
                  {post.title && (
                    <div className="absolute bottom-0 inset-x-0 bg-gradient-to-t from-black/85 via-black/40 to-transparent p-3 pt-6 z-10">
                      <h3 className="font-black text-white text-sm sm:text-base drop-shadow-md leading-tight">
                        {post.title}
                      </h3>
                    </div>
                  )}
                </div>

                <div className="col-span-1 flex flex-col gap-1 h-full overflow-hidden">
                  {(post.mediaUrls || []).slice(1, 4).map((thumb, idx) => (
                    <div key={idx} className="relative flex-1 bg-black/20 overflow-hidden">
                      <SeedImage
                        src={thumb}
                        seed={post.mediaSeeds?.[idx + 1] || post.media_seeds?.[idx + 1]}
                        alt={`Miniatura ${idx + 1}`}
                        className="w-full h-full"
                      />
                      {idx === 2 && (post.mediaUrls || []).length > 4 && (
                        <div className="absolute inset-0 bg-black/60 flex items-center justify-center text-white font-bold text-xs z-10">
                          +{(post.mediaUrls || []).length - 4}
                        </div>
                      )}
                    </div>
                  ))}
                </div>
              </div>
            )}
          </div>
        )
      )}

      {/* 3. DESCRIPTION & TEXT BODY */}
      <div className="px-4 pt-3 pb-1">
        {hasMedia ? (
          <div
            onClick={handleExpandDescription}
            className="cursor-pointer select-none"
          >
            {!isExpanded ? (
              <button
                onClick={async (e) => {
                  e.stopPropagation();
                  handleExpandDescription();
                  // Trigger view count
                  try {
                    await fetch(`/api/posts/${post.id}/view`, { method: 'POST' });
                  } catch (e) {
                    console.error('Failed to increment view count', e);
                  }
                }}
                className="w-full flex items-center justify-center gap-2 text-xs font-bold text-indigo-700 bg-indigo-50/90 py-3 rounded-xl border border-indigo-100 hover:bg-indigo-100 transition-colors"
              >
                <span>↓</span>
                <span>Ver descrição da publicação</span>
                <span>↓</span>
              </button>
            ) : (
              <div className="bg-indigo-50/50 p-3.5 rounded-xl border border-indigo-100 w-full">
                <p className={`text-sm text-gray-900 leading-relaxed whitespace-pre-wrap ${getFontClassName(postFont)}`}>
                  {cleanDesc}
                </p>
              </div>
            )}
          </div>
        ) : (
          /* Pure text post: Topic/title on top, complete formatted text directly visible */
          <div className="space-y-2 select-text">
            {post.title && (
              <h3 className="font-extrabold text-gray-900 text-base sm:text-lg leading-snug">
                {post.title}
              </h3>
            )}
            <div className="bg-slate-50/80 p-4 rounded-xl border border-slate-100">
              <p className={`text-sm sm:text-base text-gray-800 leading-relaxed whitespace-pre-wrap ${getFontClassName(postFont)}`}>
                {cleanDesc}
              </p>
            </div>
          </div>
        )}

        {/* Long Press Quick Actions bar */}
        {showQuickActions && (
          <div className="mt-3 p-2 bg-indigo-50 rounded-xl flex items-center justify-between text-xs text-indigo-700 font-bold border border-indigo-100 animate-in fade-in duration-200">
            <div className="flex items-center gap-3">
              <button
                onClick={() => {
                  if (onTranslate) onTranslate(post.description);
                  else if (onToast) onToast(`[Tradução] ${post.description}`);
                }}
                className="hover:underline flex items-center gap-1 text-indigo-700 cursor-pointer"
              >
                <Globe className="w-3.5 h-3.5" />
                <span>Traduzir</span>
              </button>

              <button
                onClick={() => {
                  navigator.clipboard.writeText(post.description);
                  if (onToast) onToast('Texto copiado para a área de transferência');
                }}
                className="hover:underline flex items-center gap-1 text-indigo-600 cursor-pointer"
              >
                <Copy className="w-3.5 h-3.5" />
                <span>Copiar</span>
              </button>
            </div>

            <button
              onClick={() => setShowQuickActions(false)}
              className="text-gray-500 hover:text-gray-600 cursor-pointer"
            >
              <X className="w-3.5 h-3.5" />
            </button>
          </div>
        )}
      </div>

      {/* 4. FOOTER ACTIONS BAR */}
      <div className="px-4 py-3 bg-gray-50/50 border-t border-gray-100 flex items-center justify-between text-xs text-gray-600">
        {/* Visualizações */}
        <div className="flex items-center gap-1.5" title="Visualizações">
          <Eye className="w-4 h-4 text-gray-500" />
          <span className="font-medium text-gray-600">{post.viewsCount ?? 0}</span>
        </div>

        {/* Comentários */}
        {post.type !== 'mercado' && (
          <button
            onClick={handleCommentClick}
            className="flex items-center gap-1.5 hover:text-indigo-600 transition-colors cursor-pointer"
            title="Comentários"
          >
            <MessageSquare className="w-4 h-4 text-gray-500" />
            <span className="font-medium text-gray-600">{post.commentsCount ?? 0}</span>
          </button>
        )}

        {/* Reações (Heart + Report flag) */}
        <ReactionPicker
          userReacted={post.userReacted}
          userReaction={post.userReaction}
          reactionsCount={post.reactionsCount}
          onReaction={handleReactionClick}
          onReactionSelect={handleReactionSelect}
          onReport={() => onReportClick(post)}
          currentUser={currentUser}
          showReport={!isOwner}
        />

        {/* Botão Conversar (apenas Mercado e não-seed) */}
        {post.type === 'mercado' && onChatClick && !isSeedUser && (
          <button
            onClick={() => onChatClick(post)}
            className="bg-indigo-500 hover:bg-indigo-600 text-white text-xs font-bold px-4 py-1.5 rounded-full shadow-md shadow-indigo-500/20 active:scale-95 transition-all flex items-center gap-1.5 cursor-pointer"
          >
            <MessageCircle className="w-4 h-4" />
            <span>Conversar</span>
          </button>
        )}

        {/* Engrenagem ⚙️ (Dropdown Menu) */}
        <div className="relative" ref={gearRef}>
          <button
            onClick={(e) => {
              e.stopPropagation();
              setShowGearMenu((prev) => !prev);
            }}
            className="p-1.5 hover:bg-gray-200/60 rounded-full transition-colors text-gray-600 cursor-pointer"
            title="Opções da publicação"
          >
            <Settings className="w-4 h-4" />
          </button>

          {showGearMenu && (
            <div className="absolute right-0 bottom-full mb-2 bg-white rounded-2xl shadow-xl border border-gray-100 p-2 min-w-[140px] z-30 animate-in fade-in duration-150">
              {onShareClick && (
                <button
                  onClick={() => {
                    onShareClick(post);
                    setShowGearMenu(false);
                  }}
                  className="w-full px-3 py-2 text-left hover:bg-gray-50 rounded-xl font-bold text-xs text-gray-700 flex items-center gap-2 cursor-pointer"
                >
                  <Share2 className="w-3.5 h-3.5 text-gray-500" />
                  <span>Partilhar</span>
                </button>
              )}

              {onSaveClick && (
                <button
                  onClick={() => {
                    onSaveClick(post.id);
                    setShowGearMenu(false);
                  }}
                  className="w-full px-3 py-2 text-left hover:bg-gray-50 rounded-xl font-bold text-xs text-gray-700 flex items-center gap-2 cursor-pointer"
                >
                  <Bookmark className="w-3.5 h-3.5 text-gray-500" />
                  <span>{isSaved ? 'Remover' : 'Guardar'}</span>
                </button>
              )}

              <button
                onClick={() => {
                  setShowQuickActions(true);
                  setShowGearMenu(false);
                }}
                className="w-full px-3 py-2 text-left hover:bg-gray-50 rounded-xl font-bold text-xs text-indigo-600 flex items-center gap-2 cursor-pointer"
              >
                <Globe className="w-3.5 h-3.5 text-indigo-500" />
                <span>Traduzir / Copiar</span>
              </button>

              {isOwner ? (
                <>
                  {onEditClick && (
                    <button
                      onClick={() => {
                        onEditClick(post);
                        setShowGearMenu(false);
                      }}
                      className="w-full px-3 py-2 text-left hover:bg-gray-50 rounded-xl font-bold text-xs text-indigo-600 flex items-center gap-2 cursor-pointer"
                    >
                      <Edit3 className="w-3.5 h-3.5 text-indigo-500" />
                      <span>Editar</span>
                    </button>
                  )}
                  {onDeleteClick && (
                    <button
                      onClick={() => {
                        onDeleteClick(post.id);
                        setShowGearMenu(false);
                      }}
                      className="w-full px-3 py-2 text-left hover:bg-red-50 rounded-xl font-bold text-xs text-red-600 flex items-center gap-2 cursor-pointer"
                    >
                      <Trash2 className="w-3.5 h-3.5 text-red-500" />
                      <span>Eliminar</span>
                    </button>
                  )}
                </>
              ) : (
                <button
                  onClick={() => {
                    onReportClick(post);
                    setShowGearMenu(false);
                  }}
                  className="w-full px-3 py-2 text-left hover:bg-red-50 rounded-xl font-bold text-xs text-red-600 flex items-center gap-2 cursor-pointer"
                >
                  <AlertTriangle className="w-3.5 h-3.5 text-red-500" />
                  <span>Denunciar</span>
                </button>
              )}
            </div>
          )}
        </div>
      </div>
    </article>
  );
};
