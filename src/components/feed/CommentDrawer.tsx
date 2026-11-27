import React, { useState, useEffect } from 'react';
import { useNavigate } from 'react-router-dom';
import { X, Send, MoreVertical, CornerDownRight, Edit3, Trash2, Loader2, MessageSquare, ChevronUp, ChevronDown } from 'lucide-react';
import { Comment, ReactionType, User } from '../../types';
import { motion } from 'motion/react';

interface CommentDrawerProps {
  isOpen: boolean;
  onClose: () => void;
  comments: Comment[];
  isLoading?: boolean;
  onAddComment: (commentData: { text: string; parentCommentId?: string }) => void | Promise<any>;
  onEditComment?: (commentId: string, newText: string) => void | Promise<any>;
  onDeleteComment?: (commentId: string) => void | Promise<any>;
  onReactionComment?: (commentId: string, reactionType: ReactionType) => void;
  currentUser?: User | null;
}

export const CommentDrawer: React.FC<CommentDrawerProps> = ({
  isOpen,
  onClose,
  comments,
  isLoading,
  onAddComment,
  onEditComment,
  onDeleteComment,
  onReactionComment,
  currentUser
}) => {
  const navigate = useNavigate();
  const [newCommentText, setNewCommentText] = useState('');
  const [replyingTo, setReplyingTo] = useState<Comment | null>(null);
  const [editingCommentId, setEditingCommentId] = useState<string | null>(null);
  const [openMenuCommentId, setOpenMenuCommentId] = useState<string | null>(null);
  const [activeReactionPickerId, setActiveReactionPickerId] = useState<string | null>(null);
  const [expandedParentIds, setExpandedParentIds] = useState<Record<string, boolean>>({});
  const [isSending, setIsSending] = useState(false);
  const [commentIdToDelete, setCommentIdToDelete] = useState<string | null>(null);
  const [isExpanded, setIsExpanded] = useState(false);
  const [touchStartY, setTouchStartY] = useState<number | null>(null);

  const handleTouchStart = (e: React.TouchEvent) => {
    setTouchStartY(e.touches[0].clientY);
  };

  const handleTouchMove = (e: React.TouchEvent) => {
    if (touchStartY === null) return;
    const currentY = e.touches[0].clientY;
    const diffY = touchStartY - currentY;
    if (diffY > 40) {
      setIsExpanded(true);
    } else if (diffY < -40) {
      setIsExpanded(false);
    }
  };

  // Close menus and reaction pickers when clicking/touching outside
  useEffect(() => {
    function handleClickOutside(event: Event) {
      const target = event.target as HTMLElement;
      if (!target) return;
      
      if (!target.closest('.comment-menu-container')) {
        setOpenMenuCommentId(null);
      }
      if (!target.closest('.comment-reaction-picker')) {
        setActiveReactionPickerId(null);
      }
    }
    document.addEventListener('mousedown', handleClickOutside);
    document.addEventListener('touchstart', handleClickOutside);
    return () => {
      document.removeEventListener('mousedown', handleClickOutside);
      document.removeEventListener('touchstart', handleClickOutside);
    };
  }, []);

  if (!isOpen) return null;

  const handleSubmit = async (e: React.FormEvent) => {
    e.preventDefault();
    if (!newCommentText.trim() || isSending) return;

    setIsSending(true);
    try {
      if (editingCommentId && onEditComment) {
        await onEditComment(editingCommentId, newCommentText.trim());
        setEditingCommentId(null);
      } else {
        const parentId = replyingTo?.id;
        await onAddComment({ text: newCommentText.trim(), parentCommentId: parentId || undefined });
        if (parentId) {
          setExpandedParentIds(prev => ({ ...prev, [parentId]: true }));
        }
      }
      setNewCommentText('');
      setReplyingTo(null);
    } catch (err) {
      console.error('Failed to submit comment:', err);
    } finally {
      setIsSending(false);
    }
  };

  const reactionsList: { type: ReactionType; label: string; icon: string }[] = [
    { type: 'adorei', label: 'Adorei', icon: '❤️' },
    { type: 'sorriso', label: 'Sorriso', icon: '😊' },
    { type: 'odio', label: 'Ódio', icon: '😠' },
    { type: 'raiva', label: 'Raiva', icon: '🤬' }
  ];

  // Long press handler
  const createLongPressHandler = (commentId: string) => {
    let timer: NodeJS.Timeout | null = null;
    const start = () => {
      if (!currentUser) return; // Visitors cannot react
      timer = setTimeout(() => {
        setActiveReactionPickerId(commentId);
      }, 500);
    };
    const clear = () => {
      if (timer) {
        clearTimeout(timer);
        timer = null;
      }
    };
    return {
      onMouseDown: start,
      onMouseUp: clear,
      onMouseLeave: clear,
      onTouchStart: start,
      onTouchEnd: clear
    };
  };

  // Separate top-level parent comments and nested replies
  const parentComments = comments.filter((c) => !c.parentCommentId);
  const repliesByParentId: Record<string, Comment[]> = comments.reduce((acc: Record<string, Comment[]>, c) => {
    if (c.parentCommentId) {
      if (!acc[c.parentCommentId]) {
        acc[c.parentCommentId] = [];
      }
      acc[c.parentCommentId].push(c);
    }
    return acc;
  }, {});

  const renderCommentTree = (c: Comment, depth = 0) => {
    const isAuthor = currentUser?.id === c.userId;
    const isMenuOpen = openMenuCommentId === c.id;
    const isPickerOpen = activeReactionPickerId === c.id;
    const repliesListForC = repliesByParentId[c.id] || [];
    const repliesCount = repliesListForC.length;
    const isExpanded = !!expandedParentIds[c.id];

    return (
      <div key={c.id} className="space-y-2 w-full">
        <div
          {...createLongPressHandler(c.id)}
          className={`relative flex gap-3 p-3 rounded-2xl transition-all border border-emerald-800/40 ${
            depth > 0 ? 'bg-emerald-900/60 p-2.5' : 'bg-emerald-900/90'
          }`}
        >
          <img
            src={c.userAvatar || 'https://images.unsplash.com/photo-1535713875002-d1d0cf377fde?w=100&auto=format&fit=crop'}
            alt={c.userName}
            onClick={() => {
              if (currentUser && (c.userId === currentUser.id || c.userName === currentUser.name)) {
                onClose();
                navigate('/perfil');
              }
            }}
            className={`w-8 h-8 rounded-full object-cover border border-emerald-400/30 shrink-0 ${
              currentUser && (c.userId === currentUser.id || c.userName === currentUser.name)
                ? 'cursor-pointer hover:opacity-80'
                : ''
            }`}
          />
          <div className="flex-1 min-w-0 text-left">
            <div className="flex items-start justify-between">
              <div className="min-w-0 flex-1">
                <span
                  onClick={() => {
                    if (currentUser && (c.userId === currentUser.id || c.userName === currentUser.name)) {
                      onClose();
                      navigate('/perfil');
                    }
                  }}
                  className={`font-extrabold text-xs text-emerald-200 truncate block ${
                    currentUser && (c.userId === currentUser.id || c.userName === currentUser.name)
                      ? 'cursor-pointer hover:text-emerald-400 hover:underline'
                      : ''
                  }`}
                >
                  {c.userName}
                </span>
                <p className="text-xs text-emerald-50 mt-1 whitespace-pre-wrap">{c.text}</p>
              </div>
              
              <div className="flex flex-col items-end gap-1.5 shrink-0 ml-2">
                <div className="flex items-center gap-1.5">
                  <span className="text-[10px] text-emerald-300/70">
                    {new Date(c.createdAt).toLocaleTimeString([], {
                      hour: '2-digit',
                      minute: '2-digit'
                    })}
                  </span>
                  {c.isEdited && (
                    <span className="text-[9px] text-gray-400 italic font-normal" title="Comentário editado">
                      (editado)
                    </span>
                  )}

                  {/* Small Heart/Reaction Button for Comment */}
                  {currentUser && (
                    <div className="relative">
                      <button
                        onClick={(e) => {
                          e.stopPropagation();
                          if (onReactionComment) {
                            if (c.userReaction) {
                              onReactionComment(c.id, c.userReaction); // Toggle off
                            } else {
                              onReactionComment(c.id, 'adorei'); // Toggle on with default
                            }
                          }
                        }}
                        onContextMenu={(e) => {
                          e.preventDefault();
                          setActiveReactionPickerId(c.id);
                        }}
                        className={`w-6 h-6 rounded-full flex items-center justify-center cursor-pointer transition-colors ${
                          c.userReaction 
                            ? 'bg-red-50 text-red-500 font-bold' 
                            : 'hover:bg-gray-200 text-gray-400 hover:text-red-500'
                        }`}
                        title="Reagir ao comentário (Pressione e segure o comentário para mais reações)"
                      >
                        <span className="text-[11px]">
                          {c.userReaction === 'adorei' ? '❤️' :
                           c.userReaction === 'sorriso' ? '😊' :
                           c.userReaction === 'odio' ? '😠' :
                           c.userReaction === 'raiva' ? '🤬' : '🤍'}
                        </span>
                      </button>
                    </div>
                  )}

                  {/* Three Dots Menu (Only for logged in users) */}
                  {currentUser && (
                    <div className="relative comment-menu-container">
                      <button
                        onClick={(e) => {
                          e.stopPropagation();
                          setOpenMenuCommentId(isMenuOpen ? null : c.id);
                        }}
                        className="w-6 h-6 rounded-full hover:bg-gray-200 flex items-center justify-center text-gray-500 cursor-pointer"
                        title="Opções"
                      >
                        <MoreVertical className="w-3.5 h-3.5" />
                      </button>

                      {isMenuOpen && (
                        <div className="absolute right-0 mt-1 w-32 bg-white rounded-xl shadow-lg border border-gray-100 py-1 z-30">
                          {/* 1. Responder (Reply) - First Option */}
                          <button
                            onClick={() => {
                              setReplyingTo(c);
                              setEditingCommentId(null); // Clear editing mode when replying
                              setOpenMenuCommentId(null);
                            }}
                            className="w-full text-left px-3 py-1.5 text-xs text-gray-700 hover:bg-gray-50 flex items-center gap-1.5 cursor-pointer"
                          >
                            <CornerDownRight className="w-3.5 h-3.5 text-green-500" />
                            <span>Responder</span>
                          </button>

                          {/* 2. Editar (Edit) - Second Option */}
                          {isAuthor && (
                            <button
                              onClick={() => {
                                setEditingCommentId(c.id);
                                setNewCommentText(c.text);
                                setReplyingTo(null); // Clear replying mode when editing
                                setOpenMenuCommentId(null);
                              }}
                              className="w-full text-left px-3 py-1.5 text-xs text-gray-700 hover:bg-gray-50 flex items-center gap-1.5 cursor-pointer"
                            >
                              <Edit3 className="w-3.5 h-3.5 text-indigo-500" />
                              <span>Editar</span>
                            </button>
                          )}

                          {/* 3. Eliminar (Delete) - Third Option */}
                          {isAuthor && (
                            <button
                              onClick={() => {
                                setCommentIdToDelete(c.id);
                                setOpenMenuCommentId(null);
                              }}
                              className="w-full text-left px-3 py-1.5 text-xs text-red-600 hover:bg-red-50 flex items-center gap-1.5 cursor-pointer"
                            >
                              <Trash2 className="w-3.5 h-3.5" />
                              <span>Eliminar</span>
                            </button>
                          )}
                        </div>
                      )}
                    </div>
                  )}
                </div>

                {/* Replies Toggle Button - Underneath time/dots, on the right side of the card */}
                {repliesCount > 0 && (
                  <button
                    onClick={(e) => {
                      e.stopPropagation();
                      setExpandedParentIds(prev => ({ ...prev, [c.id]: !prev[c.id] }));
                    }}
                    className={`flex items-center gap-1 px-2 py-0.5 rounded-full transition-all text-[10px] font-bold cursor-pointer select-none border ${
                      isExpanded 
                        ? 'bg-indigo-600 border-indigo-600 text-white shadow-xs' 
                        : 'bg-indigo-50 border-indigo-100 text-indigo-600 hover:bg-indigo-100'
                    }`}
                  >
                    <MessageSquare className="w-3 h-3 shrink-0" />
                    <span>{repliesCount} {repliesCount === 1 ? 'resposta' : 'respostas'}</span>
                  </button>
                )}
              </div>
            </div>

            {/* Reactions Badges / Indicators */}
            {c.reactionCounts && Object.values(c.reactionCounts).some((cnt: any) => Number(cnt || 0) > 0) && (
              <div className="flex items-center gap-1.5 mt-2 flex-wrap">
                {reactionsList.map((r) => {
                  const count = Number(c.reactionCounts?.[r.type] || 0);
                  if (count === 0) return null;
                  return (
                    <span
                      key={r.type}
                      className="inline-flex items-center gap-1 bg-white border border-gray-200 px-2 py-0.5 rounded-full text-[10px] font-medium shadow-2xs"
                    >
                      <span>{r.icon}</span>
                      <span className="text-gray-700">{count}</span>
                    </span>
                  );
                })}
              </div>
            )}

            {/* Long Press Reaction Bar Popup */}
            {isPickerOpen && currentUser && (
              <div className="absolute -top-12 left-4 bg-white rounded-full shadow-2xl border border-gray-200 px-3 py-1.5 flex items-center gap-2 z-40 animate-in fade-in zoom-in-95 comment-reaction-picker">
                {reactionsList.map((r) => (
                  <button
                    key={r.type}
                    onClick={(e) => {
                      e.stopPropagation();
                      if (onReactionComment) onReactionComment(c.id, r.type);
                      setActiveReactionPickerId(null);
                    }}
                    className="hover:scale-125 transition-transform p-1 cursor-pointer text-lg"
                    title={r.label}
                  >
                    {r.icon}
                  </button>
                ))}
              </div>
            )}
          </div>
        </div>

        {/* Nested Replies with Connection Thread Line */}
        {repliesCount > 0 && isExpanded && (
          <div className="pl-6 relative space-y-2 mt-1 mb-3">
            {/* Vertical Thread Connector Line */}
            <div className="absolute left-3 top-0 bottom-6 w-0.5 bg-gray-200" />

            {repliesListForC.map((reply) => (
              <div key={reply.id} className="relative">
                {/* Horizontal Connection Tick */}
                <div className="absolute -left-[14px] top-4 w-3.5 h-0.5 bg-gray-200 rounded-r-md" />
                {renderCommentTree(reply, depth + 1)}
              </div>
            ))}
          </div>
        )}
      </div>
    );
  };

  return (
    <div
      className="fixed inset-0 z-50 bg-black/30 backdrop-blur-[2px] flex items-end justify-center"
      onClick={onClose}
    >
      <div
        onClick={(e) => e.stopPropagation()}
        className={`bg-emerald-950/95 text-white border-t border-x border-emerald-500/40 rounded-t-[32px] w-full max-w-lg p-4 pt-1 flex flex-col shadow-2xl transition-all duration-300 ease-out relative backdrop-blur-xl ${
          isExpanded ? 'h-[70vh]' : 'h-[40vh]'
        }`}
      >
        {/* Top Drag Handle / Pull Bar */}
        <div
          className="w-full pt-1 pb-1.5 flex flex-col items-center justify-center cursor-pointer select-none"
          onClick={() => setIsExpanded(!isExpanded)}
          onTouchStart={handleTouchStart}
          onTouchMove={handleTouchMove}
        >
          <div className="w-12 h-1.5 bg-emerald-400/50 rounded-full mb-1 hover:bg-emerald-300 transition-colors" />
          <span className="text-[9px] font-bold text-emerald-300/80 flex items-center gap-1 uppercase tracking-wider">
            {isExpanded ? (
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

        <div className="flex items-center justify-between pb-2.5 border-b border-emerald-800/60">
          <div className="flex items-center gap-2">
            <MessageSquare className="w-5 h-5 text-emerald-400" />
            <h3 className="font-extrabold text-white text-sm sm:text-base">Comentários da Publicação</h3>
            <span className="px-2 py-0.5 rounded-full bg-emerald-900/80 text-emerald-300 text-xs font-bold border border-emerald-700/60">
              {comments.length}
            </span>
          </div>
          <button
            onClick={onClose}
            className="w-8 h-8 rounded-full bg-emerald-900/80 hover:bg-emerald-800 text-emerald-200 flex items-center justify-center transition-colors cursor-pointer"
            aria-label="Fechar Comentários"
          >
            <X className="w-5 h-5" />
          </button>
        </div>

        {/* Comments List */}
        <div className="flex-1 overflow-y-auto py-3 space-y-3">
          {isLoading ? (
            <div className="flex flex-col items-center justify-center py-12 gap-2 text-emerald-400">
              <Loader2 className="w-6 h-6 animate-spin" />
              <span className="text-xs font-medium text-emerald-200">A carregar comentários...</span>
            </div>
          ) : comments.length === 0 ? (
            <p className="text-center text-xs text-emerald-300/80 py-8">
              Nenhum comentário ainda. Seja o primeiro a comentar nesta publicação!
            </p>
          ) : (
            parentComments.map((parent) => renderCommentTree(parent, 0))
          )}
        </div>

        {/* Editing banner */}
        {editingCommentId && (
          <div className="flex items-center justify-between bg-amber-50 px-3 py-2 rounded-xl mb-2 text-xs text-amber-800">
            <span className="truncate">A editar o seu comentário</span>
            <button
              onClick={() => {
                setEditingCommentId(null);
                setNewCommentText('');
              }}
              className="text-amber-600 hover:text-amber-800 cursor-pointer"
            >
              <X className="w-3.5 h-3.5" />
            </button>
          </div>
        )}

        {/* Replying banner */}
        {replyingTo && (
          <div className="flex items-center justify-between bg-indigo-50 px-3 py-2 rounded-xl mb-2 text-xs text-indigo-700">
            <span className="truncate">Responder a <b>{replyingTo.userName}</b>: "{replyingTo.text}"</span>
            <button
              onClick={() => setReplyingTo(null)}
              className="text-indigo-500 hover:text-indigo-700 cursor-pointer"
            >
              <X className="w-3.5 h-3.5" />
            </button>
          </div>
        )}

        {/* Input Bar (Only if logged in, or prompt to login if visitor) */}
        {currentUser ? (
          <form onSubmit={handleSubmit} className="pt-3 border-t border-gray-100 flex gap-2">
            <input
              type="text"
              maxLength={200}
              value={newCommentText}
              onChange={(e) => setNewCommentText(e.target.value)}
              placeholder={replyingTo ? "Escreva a sua resposta..." : editingCommentId ? "Edite o seu comentário..." : "Escreva um comentário..."}
              className="flex-1 px-4 py-2.5 rounded-full bg-gray-100 text-xs font-medium outline-hidden focus:bg-white border focus:border-indigo-500"
            />
            <button
              type="submit"
              disabled={isSending}
              className="w-10 h-10 rounded-full bg-indigo-500 text-white flex items-center justify-center hover:bg-indigo-600 transition-colors cursor-pointer shrink-0 disabled:opacity-50"
              aria-label="Enviar comentário"
            >
              {isSending ? (
                <motion.div
                  animate={{ rotate: 360 }}
                  transition={{ repeat: Infinity, duration: 1, ease: 'linear' }}
                >
                  <Loader2 className="w-4 h-4" />
                </motion.div>
              ) : (
                <motion.div
                  whileHover={{ scale: 1.1, x: 1 }}
                  whileTap={{ scale: 0.9, x: -2 }}
                  transition={{ type: 'spring', stiffness: 400, damping: 17 }}
                >
                  <Send className="w-4 h-4" />
                </motion.div>
              )}
            </button>
          </form>
        ) : (
          <div className="pt-3 border-t border-gray-100 flex items-center justify-between gap-2 py-2">
            <span className="text-xs text-gray-500">Entre para comentar</span>
            <div className="flex items-center gap-2 shrink-0">
              <button
                type="button"
                onClick={() => {
                  onClose();
                  navigate('/login');
                }}
                className="px-3 py-1.5 rounded-full bg-indigo-600 hover:bg-indigo-700 text-white text-xs font-bold cursor-pointer"
              >
                Entrar
              </button>
              <button
                type="button"
                onClick={() => {
                  onClose();
                  navigate('/register');
                }}
                className="px-3 py-1.5 rounded-full bg-gray-100 hover:bg-gray-200 text-gray-800 text-xs font-bold cursor-pointer"
              >
                Criar Conta
              </button>
            </div>
          </div>
        )}

        {/* Delete Confirmation Overlay inside Drawer */}
        {commentIdToDelete && (
          <div className="absolute inset-0 bg-black/40 backdrop-blur-xs flex items-center justify-center p-6 z-50 animate-in fade-in duration-200 rounded-t-[40px]">
            <div className="bg-white rounded-3xl p-5 max-w-xs w-full shadow-2xl border border-gray-100 text-center animate-in zoom-in-95 duration-250">
              <div className="w-12 h-12 rounded-full bg-red-50 text-red-500 flex items-center justify-center mx-auto mb-3.5 animate-bounce">
                <Trash2 className="w-6 h-6" />
              </div>
              <h4 className="font-bold text-gray-900 text-sm mb-1">Eliminar Comentário</h4>
              <p className="text-xs text-gray-500 mb-5 leading-relaxed">
                Tem a certeza de que deseja eliminar este comentário? Esta ação não pode ser desfeita.
              </p>
              <div className="flex gap-2.5">
                <button
                  onClick={() => setCommentIdToDelete(null)}
                  className="flex-1 py-2 rounded-full bg-gray-100 hover:bg-gray-200 text-xs font-bold text-gray-700 transition-colors cursor-pointer"
                >
                  Cancelar
                </button>
                <button
                  onClick={async () => {
                    if (onDeleteComment && commentIdToDelete) {
                      await onDeleteComment(commentIdToDelete);
                    }
                    setCommentIdToDelete(null);
                  }}
                  className="flex-1 py-2 rounded-full bg-red-500 hover:bg-red-600 text-xs font-bold text-white transition-colors cursor-pointer shadow-md shadow-red-500/15"
                >
                  Eliminar
                </button>
              </div>
            </div>
          </div>
        )}
      </div>
    </div>
  );
};
