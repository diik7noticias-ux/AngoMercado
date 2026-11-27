import React, { useState, useEffect } from 'react';
import { useNavigate, useLocation } from 'react-router-dom';
import { PostCard } from './PostCard';
import { ComunidadePostCard } from './ComunidadePostCard';
import { AuthorProfileModal } from './AuthorProfileModal';
import { FullscreenGalleryModal } from './FullscreenGalleryModal';
import { CommentDrawer } from './CommentDrawer';
import { Post, Comment, User, ReactionType } from '../../types';
import { useAuth } from '../../hooks/useAuth';
import { useSavedPosts } from '../../hooks/useSavedPosts';
import { useComments } from '../../hooks/useComments';
import { usePosts } from '../../hooks/usePosts';
import { useConnections } from '../../hooks/useConnections';
import { DenunciaPage } from '../../pages/DenunciaPage';
import { apiFetch } from '../../utils/api';
import { EditPostModal } from './EditPostModal';
import { StorageLimitIndicator } from '../common/StorageLimitIndicator';
import { Trash2 } from 'lucide-react';
import { useAppStore } from '../../store';

export interface BaseFeedLayoutProps {
  posts: Post[];
  onShareClick?: (post: Post) => void;
  onEditClick?: (post: Post) => void;
  onDeleteClick?: (postId: string) => void;
  onChatClick?: (post: Post) => void;
  onToast?: (msg: string) => void;
  hideComments?: boolean;
  hasMore?: boolean;
  onLoadMore?: () => void;
  onUpdatePost?: (postId: string, updatedFields: Partial<Post>) => void;
  onToggleReaction?: (postId: string, reactionType?: ReactionType) => void;
  useComunidadeCard?: boolean;
}

export const BaseFeedLayout: React.FC<BaseFeedLayoutProps> = ({
  posts,
  onShareClick,
  onEditClick,
  onDeleteClick,
  onChatClick,
  onToast,
  hideComments,
  hasMore,
  onLoadMore,
  onUpdatePost,
  onToggleReaction,
  useComunidadeCard
}) => {
  const navigate = useNavigate();
  const location = useLocation();
  const isImmersiveMode = useAppStore(state => state.isImmersiveMode);
  // Modals state
  const [selectedAuthorModal, setSelectedAuthorModal] = useState<any>(null);
  const [activeGalleryPost, setActiveGalleryPost] = useState<Post | null>(null);
  const [activeReportPost, setActiveReportPost] = useState<Post | null>(null);
  const [activeCommentPost, setActiveCommentPost] = useState<Post | null>(null);
  const [editingPost, setEditingPost] = useState<Post | null>(null);
  const [postToDeleteId, setPostToDeleteId] = useState<string | null>(null);

  // Auto-open comment drawer and scroll to post when postId query parameter is present in URL
  useEffect(() => {
    const searchParams = new URLSearchParams(location.search);
    const targetPostId = searchParams.get('postId');
    const openComments = searchParams.get('openComments') === 'true';
    if (targetPostId && posts.length > 0) {
      const match = posts.find((p) => p.id === targetPostId);
      if (match) {
        if (openComments) {
          setActiveCommentPost(match);
        }
        setTimeout(() => {
          const el = document.getElementById(`post-${targetPostId}`);
          if (el) {
            el.scrollIntoView({ behavior: 'smooth', block: 'center' });
          }
        }, 300);
      }
    }
  }, [posts, location.search]);
  const [editTitle, setEditTitle] = useState('');
  const [editDescription, setEditDescription] = useState('');
  const [editPrice, setEditPrice] = useState<string>('');

  const handleStartEdit = (p: Post) => {
    if (onEditClick) {
      onEditClick(p);
    } else {
      setEditingPost(p);
      setEditTitle(p.title || '');
      setEditDescription(p.description || '');
      setEditPrice(p.price ? String(p.price) : '');
    }
  };

  const handleSaveEditPost = async () => {
    if (!editingPost) return;
    const priceNum = editPrice ? Number(editPrice) : undefined;
    await updatePost(editingPost.id, {
      title: editTitle,
      description: editDescription,
      price: priceNum
    });
    setEditingPost(null);
    if (onToast) onToast('Publicação atualizada com sucesso');
  };

  const { currentUser } = useAuth();
  const { savedPostIds, toggleSavedPost } = useSavedPosts();
  const { toggleReaction, updatePost } = usePosts();
  const { connections, addConnection, removeConnection, updateConnectionStatus } = useConnections();
  const { comments, isLoading: isLoadingComments, addComment, editComment, deleteComment, reactToComment } = useComments(activeCommentPost?.id);

  const handleAddComment = async (commentData: { text: string; parentCommentId?: string }) => {
    const created = await addComment(commentData);
    if (created && activeCommentPost) {
      const newCount = (activeCommentPost.commentsCount || 0) + 1;
      updatePost(activeCommentPost.id, { commentsCount: newCount });
      setActiveCommentPost((prev) => (prev ? { ...prev, commentsCount: newCount } : null));
    }
    return created;
  };

  const handleDeleteComment = async (commentId: string) => {
    // Recursively count loaded comments that will be deleted
    const idsToDelete = new Set<string>([commentId]);
    let added = true;
    while (added) {
      added = false;
      for (const c of comments) {
        if (c.parentCommentId && idsToDelete.has(c.parentCommentId) && !idsToDelete.has(c.id)) {
          idsToDelete.add(c.id);
          added = true;
        }
      }
    }
    const countDeleted = idsToDelete.size;

    const success = await deleteComment(commentId);
    if (success && activeCommentPost) {
      const newCount = Math.max(0, (activeCommentPost.commentsCount || 0) - countDeleted);
      updatePost(activeCommentPost.id, { commentsCount: newCount });
      setActiveCommentPost((prev) => (prev ? { ...prev, commentsCount: newCount } : null));
    }
  };

  const loaderRef = React.useRef<HTMLDivElement | null>(null);

  React.useEffect(() => {
    if (!onLoadMore || !hasMore) return;

    const observer = new IntersectionObserver((entries) => {
      if (entries[0].isIntersecting) {
        onLoadMore();
      }
    }, {
      rootMargin: '100px', // trigger a bit before reaching the exact bottom
    });

    if (loaderRef.current) {
      observer.observe(loaderRef.current);
    }

    return () => {
      if (loaderRef.current) {
        observer.unobserve(loaderRef.current);
      }
    };
  }, [onLoadMore, hasMore]);

  const handleTranslate = async (text: string) => {
    try {
      const res = await apiFetch('/api/translate', {
        method: 'POST',
        headers: { 'Content-Type': 'application/json' },
        body: JSON.stringify({ text, targetLang: currentUser?.countryId === 'angola' ? 'Português' : 'Français' })
      });
      const data = await res.json();
      return data.translatedText || text;
    } catch (e) {
      console.error(e);
      return text;
    }
  };

  const handleToast = (msg: string) => {
    if (onToast) onToast(msg);
  };

  const handleReaction = (post: Post, type?: ReactionType) => {
    if (onToggleReaction) {
      onToggleReaction(post.id, type);
    }
  };

  return (
    <>
      <div className={
        useComunidadeCard && isImmersiveMode
          ? "h-[78vh] sm:h-[82vh] overflow-y-auto snap-y snap-mandatory scrollbar-none rounded-[24px] bg-slate-950/20 p-0 border border-slate-800/20"
          : useComunidadeCard
            ? "space-y-6"
            : "space-y-4"
      }>
        <StorageLimitIndicator compact className="px-1" />
        {posts.length === 0 ? (
          <div className="text-center py-12 text-gray-500 dark:text-gray-400 font-bold text-sm">
            Nenhuma publicação encontrada na comunidade.
          </div>
        ) : (
          posts.map((post) => {
            const handleAuthorClick = (author: any) => {
              const isOwn = Boolean(
                currentUser &&
                  ((author?.id && currentUser.id && author.id === currentUser.id) ||
                    (author?.name && (currentUser.fullName || (currentUser as any).name) && author.name === (currentUser.fullName || (currentUser as any).name)) ||
                    (author?.phone && currentUser.phone && author.phone === currentUser.phone))
              );
              if (isOwn) {
                navigate('/perfil');
              } else {
                setSelectedAuthorModal(author);
              }
            };

            if (useComunidadeCard || post.type === 'comunidade') {
              return (
                <ComunidadePostCard
                  key={post.id}
                  post={post}
                  currentUser={currentUser}
                  savedPostIds={savedPostIds}
                  onAuthorClick={handleAuthorClick}
                  onReactionClick={handleReaction}
                  onCommentClick={hideComments ? undefined : (p) => setActiveCommentPost(p)}
                  onReportClick={(p) => setActiveReportPost(p)}
                  onShareClick={onShareClick}
                  onSaveClick={toggleSavedPost}
                  onEditClick={handleStartEdit}
                  onDeleteClick={onDeleteClick ? (id) => setPostToDeleteId(id) : undefined}
                  onToast={handleToast}
                />
              );
            }

            return (
              <PostCard
                key={post.id}
                post={post}
                currentUser={currentUser}
                savedPostIds={savedPostIds}
                onAuthorClick={handleAuthorClick}
                onMediaClick={(p) => setActiveGalleryPost(p)}
                onReactionClick={handleReaction}
                onCommentClick={hideComments ? undefined : (p) => setActiveCommentPost(p)}
                onReportClick={(p) => setActiveReportPost(p)}
                onShareClick={onShareClick}
                onSaveClick={toggleSavedPost}
                onEditClick={handleStartEdit}
                onDeleteClick={onDeleteClick ? (id) => setPostToDeleteId(id) : undefined}
                onChatClick={onChatClick}
                onTranslate={handleTranslate}
                onToast={handleToast}
              />
            );
          })
        )}
      </div>

      {hasMore && (
        <div ref={loaderRef} className="py-6 flex flex-col items-center justify-center gap-2 text-indigo-500 text-xs font-bold">
          <div className="flex items-center gap-2">
            <span className="w-2 h-2 rounded-full bg-indigo-500 animate-bounce" />
            <span>A carregar mais publicações...</span>
          </div>
          <div className="w-36 h-1 bg-gray-200 dark:bg-gray-700 rounded-full overflow-hidden">
            <div className="h-full bg-indigo-500 rounded-full animate-pulse w-3/4" />
          </div>
        </div>
      )}

      {/* Modals */}
      {selectedAuthorModal && (() => {
        const authorUserId = selectedAuthorModal.id;
        const conn = connections.find(c => 
          (c.userId === authorUserId || c.connectedUserId === authorUserId)
        );
        const connectionStatus = conn?.status;
        const isConnected = connectionStatus === 'accepted';

        const connectionDirection = conn ? (conn.userId === currentUser?.id ? 'sent' : 'received') : undefined;
        const connectionId = conn?.id;

        return (
          <AuthorProfileModal
            author={{
              ...selectedAuthorModal,
              isConnected,
              connectionStatus,
              connectionDirection,
              connectionId
            }}
            currentUser={currentUser}
            onClose={() => setSelectedAuthorModal(null)}
            onEditProfile={() => {
              setSelectedAuthorModal(null);
              navigate('/perfil');
            }}
            onAcceptConnection={(connId) => {
              updateConnectionStatus(connId, 'accepted');
            }}
            onRejectConnection={(connId) => {
              updateConnectionStatus(connId, 'rejected');
            }}
            onStartChat={(author) => {
              setSelectedAuthorModal(null);
              if (author?.id) {
                navigate(`/conversas?userId=${author.id}`);
              }
            }}
            onConnect={(author) => {
              if (author?.id) {
                addConnection(author.id);
              }
            }}
            onDisconnect={(author) => {
              if (conn?.id) {
                removeConnection(conn.id);
              } else if (author?.id) {
                const found = connections.find(c => c.userId === author.id || c.connectedUserId === author.id);
                if (found) removeConnection(found.id);
              }
            }}
          />
        );
      })()}

      {activeGalleryPost && (
        <FullscreenGalleryModal
          mediaUrls={activeGalleryPost.mediaUrls}
          mediaSeeds={activeGalleryPost.mediaSeeds}
          isVideo={activeGalleryPost.isVideo}
          initialIndex={0}
          onClose={() => setActiveGalleryPost(null)}
        />
      )}

      {!hideComments && activeCommentPost && (
        <CommentDrawer
          isOpen={!!activeCommentPost}
          isLoading={isLoadingComments}
          comments={comments}
          currentUser={currentUser}
          onClose={() => setActiveCommentPost(null)}
          onAddComment={handleAddComment}
          onEditComment={editComment}
          onDeleteComment={handleDeleteComment}
          onReactionComment={reactToComment}
        />
      )}

      {activeReportPost && (
        <DenunciaPage
          targetId={activeReportPost.id}
          targetType="post"
          onClose={() => setActiveReportPost(null)}
        />
      )}

      <EditPostModal
        post={editingPost}
        onClose={() => setEditingPost(null)}
        onSave={async (updatedData) => {
          if (!editingPost) return;
          await updatePost(editingPost.id, updatedData);
          if (onToast) onToast('Publicação atualizada com sucesso');
        }}
      />

      {/* Custom responsive delete post confirmation modal */}
      {postToDeleteId && (
        <div className="fixed inset-0 z-[100] bg-black/40 backdrop-blur-xs flex items-center justify-center p-4">
          <div className="bg-white rounded-3xl p-5 max-w-xs w-full shadow-2xl border border-gray-100 text-center animate-in zoom-in-95 duration-200">
            <div className="w-12 h-12 rounded-full bg-red-50 text-red-500 flex items-center justify-center mx-auto mb-3">
              <Trash2 className="w-5 h-5" />
            </div>
            <h4 className="font-bold text-gray-900 text-sm mb-1">Eliminar Publicação</h4>
            <p className="text-xs text-gray-500 mb-4 leading-relaxed">
              Tem a certeza de que deseja eliminar esta publicação? Esta ação é irreversível.
            </p>
            <div className="flex gap-2.5">
              <button
                onClick={() => setPostToDeleteId(null)}
                className="flex-1 py-2.5 rounded-full bg-gray-100 hover:bg-gray-200 text-xs font-bold text-gray-700 transition-colors cursor-pointer"
              >
                Cancelar
              </button>
              <button
                onClick={() => {
                  if (onDeleteClick && postToDeleteId) {
                    onDeleteClick(postToDeleteId);
                  }
                  setPostToDeleteId(null);
                }}
                className="flex-1 py-2.5 rounded-full bg-red-500 hover:bg-red-600 text-xs font-bold text-white transition-colors cursor-pointer shadow-md shadow-red-500/15"
              >
                Eliminar
              </button>
            </div>
          </div>
        </div>
      )}
    </>
  );
};
