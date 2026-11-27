import { useState, useCallback, useEffect } from 'react';
import { getStoredSavedPostIds, saveStoredSavedPostIds } from '../services/store';
import { apiFetch } from '../utils/api';
import { useAppStore } from '../store';

export const useSavedPosts = () => {
  const [savedPostIds, setSavedPostIds] = useState<string[]>([]);

  const refreshSaved = useCallback(() => {
    setSavedPostIds(getStoredSavedPostIds());
  }, []);

  useEffect(() => {
    refreshSaved();
    window.addEventListener('konexao-saved-posts-updated', refreshSaved);
    return () => {
      window.removeEventListener('konexao-saved-posts-updated', refreshSaved);
    };
  }, [refreshSaved]);

  const toggleSavedPost = useCallback(async (postId: string) => {
    const all = getStoredSavedPostIds();
    let updated: string[];
    if (all.includes(postId)) {
      updated = all.filter(id => id !== postId);
    } else {
      updated = [...all, postId];
    }
    saveStoredSavedPostIds(updated);

    if (!useAppStore.getState().currentUser) return;

    try {
      await apiFetch(`/api/posts/${postId}/save`, { method: 'POST' });
    } catch (err) {
      console.error('Error toggling saved post on backend:', err);
    }
  }, []);

  return {
    savedPostIds,
    refreshSaved,
    toggleSavedPost,
  };
};
