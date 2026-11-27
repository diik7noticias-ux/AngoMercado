import { useState, useEffect, useCallback } from 'react';
import { Comment } from '../types';
import { apiFetch } from '../utils/api';
import { registerView } from '../services/postViews';

export const useComments = (postId?: string) => {
  const [comments, setComments] = useState<Comment[]>([]);
  const [isLoading, setIsLoading] = useState<boolean>(false);

  const fetchComments = useCallback(async () => {
    if (!postId) return;
    setIsLoading(true);
    try {
      const res = await apiFetch(`/api/posts/${postId}/comments`);
      if (res.ok) {
        const data = await res.json();
        const mapped: Comment[] = data.map((c: any) => ({
          id: c.id,
          postId: c.postId,
          userId: c.userId,
          userName: c.userFullName || 'Utilizador',
          userAvatar: c.userAvatar || '',
          text: c.text,
          createdAt: c.createdAt,
          parentCommentId: c.parentCommentId,
          isEdited: c.isEdited,
          reactions: c.reactions || {},
          reactionCounts: (c.reactionCounts || {}) as any,
          userReaction: c.userReaction
        }));
        setComments(mapped);
      }
    } catch (err) {
      console.error('Error loading comments:', err);
    } finally {
      setIsLoading(false);
    }
  }, [postId]);

  useEffect(() => {
    if (!postId) {
      setComments([]);
    } else {
      fetchComments();
    }
  }, [postId, fetchComments]);

  const addComment = useCallback(async (newComment: { text: string; parentCommentId?: string }) => {
    if (!postId) return null;
    registerView(postId);
    try {
      const res = await apiFetch(`/api/posts/${postId}/comments`, {
        method: 'POST',
        headers: { 'Content-Type': 'application/json' },
        body: JSON.stringify({
          text: newComment.text,
          parentCommentId: newComment.parentCommentId
        })
      });

      if (res.ok) {
        const c = await res.json();
        const created: Comment = {
          id: c.id,
          postId: c.postId,
          userId: c.userId,
          userName: c.userFullName || 'Utilizador',
          userAvatar: c.userAvatar || '',
          text: c.text,
          createdAt: c.createdAt,
          parentCommentId: c.parentCommentId,
          isEdited: c.isEdited,
          reactions: {},
          reactionCounts: {} as any,
          userReaction: undefined
        };
        setComments(prev => [...prev, created]);
        return created;
      }
    } catch (err) {
      console.error('Error adding comment:', err);
    }
    return null;
  }, [postId]);

  const editComment = useCallback(async (commentId: string, text: string) => {
    try {
      const res = await apiFetch(`/api/comments/${commentId}`, {
        method: 'PUT',
        headers: { 'Content-Type': 'application/json' },
        body: JSON.stringify({ text })
      });
      if (res.ok) {
        setComments(prev => prev.map(c => c.id === commentId ? { ...c, text, isEdited: true } : c));
      }
    } catch (err) {
      console.error('Error editing comment:', err);
    }
  }, []);

  const deleteComment = useCallback(async (commentId: string) => {
    try {
      const res = await apiFetch(`/api/comments/${commentId}`, {
        method: 'DELETE'
      });
      if (res.ok) {
        setComments(prev => {
          const idsToDelete = new Set<string>([commentId]);
          let added = true;
          while (added) {
            added = false;
            for (const c of prev) {
              if (c.parentCommentId && idsToDelete.has(c.parentCommentId) && !idsToDelete.has(c.id)) {
                idsToDelete.add(c.id);
                added = true;
              }
            }
          }
          return prev.filter(c => !idsToDelete.has(c.id));
        });
        return true;
      }
      return false;
    } catch (err) {
      console.error('Error deleting comment:', err);
      return false;
    }
  }, []);

  const reactToComment = useCallback(async (commentId: string, type: string) => {
    try {
      const res = await apiFetch(`/api/comments/${commentId}/react`, {
        method: 'POST',
        headers: { 'Content-Type': 'application/json' },
        body: JSON.stringify({ type })
      });
      if (res.ok) {
        const data = await res.json();
        setComments(prev => prev.map(c => c.id === commentId ? {
          ...c,
          reactions: data.reactions,
          reactionCounts: data.reactionCounts,
          userReaction: data.userReaction
        } : c));
      }
    } catch (err) {
      console.error('Error reacting to comment:', err);
    }
  }, []);

  return {
    comments,
    isLoading,
    refreshComments: fetchComments,
    addComment,
    editComment,
    deleteComment,
    reactToComment
  };
};
