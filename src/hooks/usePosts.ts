import { useCallback, useMemo, useState, useEffect } from 'react';
import { Post, User, ReactionType } from '../types';
import {
  getHierarchicalSortedPosts,
  getStoredConnections,
  notifyConnectionsOnNewPost
} from '../services/store';
import { useAppStore } from '../store';
import { apiFetch } from '../utils/api';
import { supabase } from '../utils/supabase';

export interface UsePostsOptions {
  type?: 'mundo' | 'comunidade' | 'mercado';
  searchQuery?: string;
  categoryFilter?: string;
  provinceFilter?: string;
  municipalityFilter?: string;
  neighborhoodFilter?: string;
  conditionFilter?: string;
  currentUser?: User | null;
}

export const usePosts = (options: UsePostsOptions = {}) => {
  const globalSearchQuery = useAppStore((state) => state.searchQuery);
  const globalCurrentUser = useAppStore((state) => state.currentUser);

  // Directly consume and modify Zustand store state!
  const rawPosts = useAppStore((state) => state.posts);
  const setPosts = useAppStore((state) => state.setPosts);

  const activeUser = options.currentUser !== undefined ? options.currentUser : globalCurrentUser;
  const activeSearchQuery = options.searchQuery !== undefined ? options.searchQuery : globalSearchQuery;
  const postType = options.type;

  const [isLoading, setIsLoading] = useState(true);
  const [limit, setLimit] = useState(15);

  // Fetch posts from backend on mount or type change
  useEffect(() => {
    let active = true;
    const fetchPosts = async () => {
      setIsLoading(true);
      try {
        let url = postType ? `/api/posts?type=${postType}` : '/api/posts';
        if (postType === 'comunidade' && activeUser?.municipalityId) {
          url += `&municipalityId=${encodeURIComponent(activeUser.municipalityId)}`;
        }
        const res = await apiFetch(url);
        if (res.ok) {
          const data = await res.json();
          if (active) {
            setPosts((prevPosts) => {
              const otherPosts = postType ? prevPosts.filter(p => p.type !== postType) : [];
              return [...otherPosts, ...data];
            });
          }
        }
      } catch (err) {
        console.error('Error fetching posts:', err);
      } finally {
        if (active) {
          setIsLoading(false);
        }
      }
    };
    fetchPosts();
    return () => {
      active = false;
    };
  }, [postType, activeUser?.municipalityId, setPosts]);

  // Realtime subscription para atualizações de visualizações e reações da tabela 'posts'
  useEffect(() => {
    const rawUrl = (import.meta as any).env.VITE_SUPABASE_URL;
    if (!rawUrl || rawUrl.includes('placeholder')) {
      return;
    }
    const channelName = `posts-realtime-views-${Math.random().toString(36).substring(2, 9)}`;
    const channel = supabase
      .channel(channelName)
      .on(
        'postgres_changes',
        {
          event: 'UPDATE',
          schema: 'public',
          table: 'posts'
        },
        (payload) => {
          if (payload.new && payload.new.id) {
            const updatedId = payload.new.id;
            const updatedViews = payload.new.views_count;
            const updatedReactions = payload.new.reactions_count;
            const updatedComments = payload.new.comments_count;
            setPosts((prev) =>
              prev.map((p) => {
                if (p.id !== updatedId) return p;
                return {
                  ...p,
                  viewsCount: typeof updatedViews === 'number' ? updatedViews : p.viewsCount,
                  reactionsCount: typeof updatedReactions === 'number' ? updatedReactions : p.reactionsCount,
                  commentsCount: typeof updatedComments === 'number' ? updatedComments : p.commentsCount,
                };
              })
            );
          }
        }
      )
      .on(
        'postgres_changes',
        {
          event: 'INSERT',
          schema: 'public',
          table: 'posts'
        },
        (payload) => {
          if (payload.new && payload.new.id) {
            const newPost = payload.new;
            const mappedNewPost: Post = {
              id: newPost.id,
              userId: newPost.user_id,
              authorName: newPost.author_name,
              authorAvatar: newPost.author_avatar,
              authorPhone: newPost.author_phone,
              authorCountry: newPost.author_country,
              authorProvince: newPost.author_province,
              authorMunicipality: newPost.author_municipality,
              authorMunicipalityId: newPost.author_municipality_id || '',
              authorNeighborhood: newPost.author_neighborhood,
              authorConnectionsCount: newPost.author_connections_count || 0,
              type: newPost.type,
              title: newPost.title,
              description: newPost.description || newPost.content,
              mediaUrls: newPost.media_urls || [],
              category: newPost.category,
              status: newPost.status,
              viewsCount: newPost.views_count || 0,
              reactionsCount: newPost.reactions_count || 0,
              commentsCount: newPost.comments_count || 0,
              createdAt: newPost.created_at,
              expiresAt: newPost.expires_at,
              userSaved: false,
              userReacted: false,
              isSeed: newPost.is_seed || newPost.isSeed || false
            };
            setPosts((prev) => {
              if (prev.some(p => p.id === mappedNewPost.id)) return prev;
              return [mappedNewPost, ...prev];
            });
          }
        }
      )
      .on(
        'postgres_changes',
        {
          event: 'DELETE',
          schema: 'public',
          table: 'posts'
        },
        (payload) => {
          if (payload.old && payload.old.id) {
            const deletedId = payload.old.id;
            setPosts((prev) => prev.filter((p) => p.id !== deletedId));
          }
        }
      )
      .subscribe();

    return () => {
      supabase.removeChannel(channel);
    };
  }, [setPosts]);

  // Reset limit when option filters change
  useEffect(() => {
    setLimit(15);
  }, [
    postType,
    options.provinceFilter,
    options.municipalityFilter,
    options.neighborhoodFilter,
    options.categoryFilter,
    options.conditionFilter,
    activeSearchQuery
  ]);

  const refreshPosts = useCallback(() => {
    const fetchPosts = async () => {
      setIsLoading(true);
      try {
        let url = postType ? `/api/posts?type=${postType}` : '/api/posts';
        if (postType === 'comunidade' && activeUser?.municipalityId) {
          url += `&municipalityId=${encodeURIComponent(activeUser.municipalityId)}`;
        }
        const res = await apiFetch(url);
        if (res.ok) {
          const data = await res.json();
          setPosts((prevPosts) => {
            const otherPosts = postType ? prevPosts.filter(p => p.type !== postType) : [];
            return [...otherPosts, ...data];
          });
        }
      } catch (err) {
        console.error('Error fetching posts:', err);
      } finally {
        setIsLoading(false);
      }
    };
    fetchPosts();
  }, [postType, activeUser?.municipalityId, setPosts]);

  useEffect(() => {
    const handleRefresh = (e: Event) => {
      const customEvent = e as CustomEvent<{ tab: string }>;
      const targetTab = customEvent.detail?.tab;
      if (targetTab && targetTab !== postType) {
        return;
      }
      refreshPosts();
    };

    window.addEventListener('konexao-refresh', handleRefresh);
    return () => {
      window.removeEventListener('konexao-refresh', handleRefresh);
    };
  }, [refreshPosts, postType]);

  const filteredPosts = useMemo(() => {
    let list = rawPosts;

    const now = Date.now();
    list = list.filter((p) => {
      if (p.status === 'expired') return false;
      if (p.expiresAt) {
        return new Date(p.expiresAt).getTime() > now;
      }
      return true;
    });

    if (postType) {
      list = list.filter((p) => p.type === postType);
    }

    if (postType === 'comunidade') {
      const userMunicipalityId = activeUser?.municipalityId;
      if (userMunicipalityId) {
        list = list.filter((p) => p.isSeed || (p as any).is_seed || p.userId?.startsWith('seed-') || p.authorBadge === 'Equipa Konexão' || p.authorMunicipalityId === userMunicipalityId || !p.authorMunicipalityId);
      }
    } else {
      if (options.provinceFilter) {
        list = list.filter((p) => p.isSeed || (p as any).is_seed || p.userId?.startsWith('seed-') || p.authorBadge === 'Equipa Konexão' || p.authorProvince === options.provinceFilter);
      }
      if (options.municipalityFilter) {
        list = list.filter((p) => p.isSeed || (p as any).is_seed || p.userId?.startsWith('seed-') || p.authorBadge === 'Equipa Konexão' || p.authorMunicipality === options.municipalityFilter);
      }
      if (options.neighborhoodFilter) {
        list = list.filter((p) => p.isSeed || (p as any).is_seed || p.userId?.startsWith('seed-') || p.authorBadge === 'Equipa Konexão' || p.authorNeighborhood === options.neighborhoodFilter);
      }
      if (options.categoryFilter) {
        list = list.filter((p) => p.categoryId === options.categoryFilter);
      }
      if (options.conditionFilter) {
        list = list.filter((p) => p.condition === options.conditionFilter);
      }
    }

    const connections = getStoredConnections();
    return getHierarchicalSortedPosts(
      list,
      activeUser,
      connections,
      postType || 'mundo',
      activeSearchQuery
    );
  }, [
    rawPosts,
    postType,
    options.provinceFilter,
    options.municipalityFilter,
    options.neighborhoodFilter,
    options.categoryFilter,
    options.conditionFilter,
    activeUser,
    activeSearchQuery
  ]);

  // Paginated list in batches of 15
  const paginatedPosts = useMemo(() => {
    if (postType === 'comunidade') {
      return filteredPosts;
    }
    return filteredPosts.slice(0, limit);
  }, [filteredPosts, limit, postType]);

  const hasMore = postType === 'comunidade' ? false : filteredPosts.length > limit;

  const loadMore = useCallback(() => {
    setLimit((prev) => prev + 15);
  }, []);

  const addPost = useCallback(
    async (newPostData: Omit<Post, 'id' | 'createdAt' | 'status' | 'viewsCount' | 'reactionsCount' | 'commentsCount'> & { id?: string }) => {
      try {
        const res = await apiFetch('/api/posts', {
          method: 'POST',
          headers: { 'Content-Type': 'application/json' },
          body: JSON.stringify(newPostData)
        });

        if (!res.ok) {
          const errData = await res.json().catch(() => ({}));
          throw new Error(errData.error || 'Erro ao criar publicação.');
        }

        const createdPost = await res.json();
        
        const mappedPost: Post = {
          ...createdPost,
          id: createdPost.id,
          userId: createdPost.user_id || createdPost.userId,
          authorName: createdPost.author_name || createdPost.authorName,
          authorAvatar: createdPost.author_avatar || createdPost.authorAvatar,
          authorPhone: createdPost.author_phone || createdPost.authorPhone,
          authorCountry: createdPost.author_country || createdPost.authorCountry,
          authorProvince: createdPost.author_province || createdPost.authorProvince,
          authorMunicipality: createdPost.author_municipality || createdPost.authorMunicipality,
          authorMunicipalityId: createdPost.author_municipality_id || createdPost.authorMunicipalityId || newPostData.authorMunicipalityId || activeUser?.municipalityId || '',
          authorNeighborhood: createdPost.author_neighborhood || createdPost.authorNeighborhood,
          mediaUrls: createdPost.media_urls || createdPost.mediaUrls || [],
          categoryId: createdPost.category_id || createdPost.categoryId,
          categoryName: createdPost.category_name || createdPost.categoryName,
          viewsCount: createdPost.views_count || createdPost.viewsCount || 0,
          reactionsCount: createdPost.reactions_count || createdPost.reactionsCount || 0,
          commentsCount: createdPost.comments_count || createdPost.commentsCount || 0,
          createdAt: createdPost.created_at || createdPost.createdAt,
          expiresAt: createdPost.expires_at || createdPost.expiresAt,
          status: createdPost.status || 'active'
        };

        const updated = [mappedPost, ...rawPosts];
        setPosts(updated);
        notifyConnectionsOnNewPost(mappedPost);
        return mappedPost;
      } catch (err: any) {
        console.error('Error in addPost:', err);
        throw err;
      }
    },
    [rawPosts, setPosts]
  );

  const toggleReaction = useCallback(async (postId: string, reactionType?: ReactionType) => {
    // Optimistic update
    setPosts(prev => prev.map((p) => {
      if (p.id !== postId) return p;

      const isCurrentlyReacted = p.userReacted;
      const sameTypeSelected = isCurrentlyReacted && p.userReaction === reactionType;

      let nextUserReacted = true;
      let nextReactionType = reactionType || 'adorei';
      let countDiff = 0;

      if (isCurrentlyReacted) {
        if (!reactionType || sameTypeSelected) {
          // Toggle off
          nextUserReacted = false;
          nextReactionType = undefined as any;
          countDiff = -1;
        } else {
          // Just change type
          nextUserReacted = true;
          nextReactionType = reactionType;
          countDiff = 0; // count stays same, just type changes
        }
      } else {
        // Toggle on
        nextUserReacted = true;
        nextReactionType = reactionType || 'adorei';
        countDiff = 1;
      }

      return {
        ...p,
        userReacted: nextUserReacted,
        userReaction: nextReactionType,
        reactionsCount: Math.max(0, p.reactionsCount + countDiff)
      };
    }));

    if (!activeUser) return;

    try {
      const res = await apiFetch(`/api/posts/${postId}/react`, {
        method: 'POST',
        headers: { 'Content-Type': 'application/json' },
        body: JSON.stringify({ type: reactionType })
      });
      if (res.ok) {
        const data = await res.json();
        setPosts(prev => prev.map((p) =>
          p.id === postId
            ? {
                ...p,
                userReacted: data.userReacted,
                userReaction: data.userReaction,
                reactionsCount: data.reactionsCount
              }
            : p
        ));
      }
    } catch (err) {
      console.error('Error toggling reaction:', err);
    }
  }, [setPosts, activeUser]);

  const deletePost = useCallback(async (postId: string) => {
    // Optimistic update
    setPosts(prev => prev.filter((p) => p.id !== postId));

    try {
      const res = await apiFetch(`/api/posts/${postId}`, {
        method: 'DELETE'
      });
      if (!res.ok) {
        const data = await res.json().catch(() => ({}));
        console.error('Failed to delete post on server:', data.error);
      }
    } catch (err) {
      console.error('Error deleting post on server:', err);
    }
  }, [setPosts]);

  const updatePost = useCallback(async (postId: string, updatedFields: Partial<Post>) => {
    const updated = rawPosts.map((p) => (p.id === postId ? { ...p, ...updatedFields } : p));
    setPosts(updated);

    try {
      await apiFetch(`/api/posts/${postId}`, {
        method: 'PUT',
        body: JSON.stringify({
          title: updatedFields.title,
          description: updatedFields.description,
          content: updatedFields.description,
          price: updatedFields.price
        })
      });
    } catch (err) {
      console.error('Error updating post on backend:', err);
    }
  }, [rawPosts, setPosts]);

  return {
    posts: paginatedPosts,
    allFilteredPosts: filteredPosts,
    rawPosts,
    refreshPosts,
    addPost,
    toggleReaction,
    deletePost,
    updatePost,
    isLoading,
    hasMore,
    loadMore
  };
};
