import React, { useState, useEffect, useMemo } from 'react';
import { useNavigate, useLocation } from 'react-router-dom';
import {
  Trash2,
  BarChart2,
  ChevronDown,
  ChevronUp,
  ArrowLeft,
  Pencil,
  Bookmark,
  Loader2,
  Tag,
  Layers,
  Eye,
  Heart,
  MessageSquare,
  Share2,
  Globe,
  Users,
  ShoppingBag,
  TrendingUp,
  Award
} from 'lucide-react';
import { useAuth } from '../hooks/useAuth';
import { useAppStore } from '../store';
import { KonexaoLogo } from '../components/ui/KonexaoLogo';
import { Post } from '../types';
import { supabase } from '../utils/supabase';
import { apiFetch } from '../utils/api';
import { EditPostModal } from '../components/feed/EditPostModal';

export const PublicacoesPage: React.FC = () => {
  const { currentUser } = useAuth();
  const navigate = useNavigate();
  const location = useLocation();

  const [userPosts, setUserPosts] = useState<Post[]>([]);
  const [isLoading, setIsLoading] = useState(true);

  // Default to 'estatistica' if user navigated via statistics menu, else 'publicacoes'
  const isEstatisticaRequested = location.state?.initialPubTab === 'estatistica';
  const [pageTab, setPageTab] = useState<'publicacoes' | 'estatistica'>(
    isEstatisticaRequested ? 'estatistica' : 'publicacoes'
  );

  const initialTab = location.state?.fromTab || location.state?.initialPubTab || 'mundo';
  const initialContext: 'mundo' | 'comunidade' | 'mercado' =
    ['mundo', 'comunidade', 'mercado'].includes(initialTab) ? (initialTab as any) : 'mundo';

  const [context, setContext] = useState<'mundo' | 'comunidade' | 'mercado'>(initialContext);
  const [subTab, setSubTab] = useState<'minhas' | 'guardadas'>('minhas');
  const [confirmDeletePost, setConfirmDeletePost] = useState<Post | null>(null);
  const [isDeletingPost, setIsDeletingPost] = useState(false);
  const [deleteErrorMsg, setDeleteErrorMsg] = useState<string | null>(null);
  const [statsFilter, setStatsFilter] = useState<'global' | 'mundo' | 'comunidade' | 'mercado'>('global');

  useEffect(() => {
    if (location.state?.initialPubTab === 'estatistica') {
      setPageTab('estatistica');
    } else if (location.state?.fromTab || location.state?.initialPubTab) {
      const tab = location.state.fromTab || location.state.initialPubTab;
      if (['mundo', 'comunidade', 'mercado'].includes(tab)) {
        setContext(tab as any);
        setPageTab('publicacoes');
      }
    }
  }, [location.state]);

  const [expandedStatsPostIds, setExpandedStatsPostIds] = useState<Set<string>>(new Set());
  const [editingPost, setEditingPost] = useState<Post | null>(null);

  const fetchUserPosts = async () => {
    if (!currentUser?.id) {
      setUserPosts([]);
      setIsLoading(false);
      return;
    }
    setIsLoading(true);
    try {
      // 1. Fetch posts created by logged in user across ALL contexts
      const { data: createdData, error: cErr } = await supabase
        .from('posts')
        .select('*')
        .eq('user_id', currentUser.id)
        .order('created_at', { ascending: false });

      if (cErr) console.error('Error fetching user created posts:', cErr);

      // 2. Fetch saved post IDs from saved_posts table for logged in user
      const { data: savedRows, error: sErr } = await supabase
        .from('saved_posts')
        .select('post_id')
        .eq('user_id', currentUser.id);

      if (sErr) console.error('Error fetching saved posts:', sErr);

      const savedPostIds = new Set((savedRows || []).map((s: any) => s.post_id));

      let allPosts = createdData || [];

      // 3. Fetch missing saved posts across ALL contexts
      const missingSavedIds = Array.from(savedPostIds).filter(
        (id) => !allPosts.some((p) => p.id === id)
      );

      if (missingSavedIds.length > 0) {
        const { data: savedPostsData } = await supabase
          .from('posts')
          .select('*')
          .in('id', missingSavedIds);

        if (savedPostsData) {
          allPosts = [...allPosts, ...savedPostsData];
        }
      }

      const mapped: Post[] = allPosts.map((p: any) => ({
        id: p.id,
        userId: p.user_id,
        type: p.type,
        title: p.title,
        description: p.description || p.content || '',
        mediaUrls: p.media_urls || [],
        price: p.price,
        currency: p.currency,
        condition: p.condition,
        negotiable: p.negotiable,
        authorName: p.author_name || '',
        authorAvatar: p.author_avatar || '',
        authorPhone: p.author_phone || '',
        authorCountry: p.author_country || '',
        authorProvince: p.author_province || '',
        authorMunicipality: p.author_municipality || '',
        authorNeighborhood: p.author_neighborhood || '',
        authorConnectionsCount: p.author_connections_count || 0,
        viewsCount: p.views_count || 0,
        reactionsCount: p.reactions_count || 0,
        commentsCount: p.comments_count || 0,
        createdAt: p.created_at,
        expiresAt: p.expires_at || '',
        status: p.status || 'active',
        isSaved: savedPostIds.has(p.id),
        categoryId: p.category_id,
        categoryName: p.category_name
      }));

      setUserPosts(mapped);
    } catch (err) {
      console.error('Failed to query user posts:', err);
      setUserPosts([]);
    } finally {
      setIsLoading(false);
    }
  };

  useEffect(() => {
    fetchUserPosts();
  }, [currentUser?.id]);

  const stats = useMemo(() => {
    // Only count posts created by the current user
    const myCreatedPosts = userPosts.filter((p) => p.userId === currentUser?.id);

    // Helper to calculate totals for a specific filter type or global
    const calculateForType = (type: 'global' | 'mundo' | 'comunidade' | 'mercado') => {
      const filtered = type === 'global' ? myCreatedPosts : myCreatedPosts.filter((p) => p.type === type);

      const totalPosts = filtered.length;
      const totalViews = filtered.reduce((acc, p) => acc + (p.viewsCount || 0), 0);
      const totalReactions = filtered.reduce((acc, p) => acc + (p.reactionsCount || 0), 0);
      const totalComments = filtered.reduce((acc, p) => acc + (p.commentsCount || 0), 0);
      // Proportional and stable shares metric (12% of views for posts created by user)
      const totalShares = filtered.reduce((acc, p) => acc + Math.floor((p.viewsCount || 0) * 0.12), 0);

      return {
        totalPosts,
        totalViews,
        totalReactions,
        totalComments,
        totalShares
      };
    };

    return {
      global: calculateForType('global'),
      mundo: calculateForType('mundo'),
      comunidade: calculateForType('comunidade'),
      mercado: calculateForType('mercado')
    };
  }, [userPosts, currentUser?.id]);

  const handleSaveEdit = async (updatedData: any) => {
    if (!editingPost) return;
    try {
      const res = await apiFetch(`/api/posts/${editingPost.id}`, {
        method: 'PUT',
        headers: { 'Content-Type': 'application/json' },
        body: JSON.stringify(updatedData)
      });

      if (res.ok) {
        setUserPosts((prev) =>
          prev.map((p) =>
            p.id === editingPost.id
              ? { ...p, ...updatedData }
              : p
          )
        );
        // Synchronize with global Zustand feed store
        const storePosts = useAppStore.getState().posts;
        const updatedStore = storePosts.map((p) =>
          p.id === editingPost.id ? { ...p, ...updatedData } : p
        );
        useAppStore.getState().setPosts(updatedStore);
      }
    } catch (err) {
      console.error('Error updating post:', err);
    }
  };

  const handleConfirmDeletePost = async () => {
    if (!confirmDeletePost) return;
    setIsDeletingPost(true);
    setDeleteErrorMsg(null);
    try {
      const res = await apiFetch(`/api/posts/${confirmDeletePost.id}`, { method: 'DELETE' });
      if (res.ok) {
        setUserPosts((prev) => prev.filter((p) => p.id !== confirmDeletePost.id));
        // Synchronize with global Zustand feed store immediately
        const storePosts = useAppStore.getState().posts;
        useAppStore.getState().setPosts(storePosts.filter((p) => p.id !== confirmDeletePost.id));
        setConfirmDeletePost(null);
      } else {
        const data = await res.json().catch(() => ({}));
        setDeleteErrorMsg(data.error || 'Erro ao eliminar publicação na base de dados.');
      }
    } catch (err: any) {
      console.error('Error deleting post:', err);
      setDeleteErrorMsg('Falha na ligação ao servidor.');
    } finally {
      setIsDeletingPost(false);
    }
  };

  const handleToggleSavePost = async (id: string) => {
    try {
      const res = await apiFetch(`/api/posts/${id}/save`, { method: 'POST' });
      if (res.ok) {
        const data = await res.json();
        setUserPosts((prev) =>
          prev.map((p) => (p.id === id ? { ...p, isSaved: data.isSaved } : p))
        );
        const storePosts = useAppStore.getState().posts;
        useAppStore.getState().setPosts(
          storePosts.map((p) => (p.id === id ? { ...p, isSaved: data.isSaved } : p))
        );
      }
    } catch (err) {
      console.error('Error toggling save post:', err);
    }
  };

  const togglePostStats = (id: string) => {
    setExpandedStatsPostIds((prev) => {
      const next = new Set(prev);
      if (next.has(id)) next.delete(id);
      else next.add(id);
      return next;
    });
  };

  // Filter posts strictly for active context
  const minhasPosts = userPosts.filter(
    (p) => p.userId === currentUser?.id && p.type === context
  );

  const guardadasPosts = userPosts.filter(
    (p) => p.isSaved && p.type === context
  );

  const displayedPosts = subTab === 'minhas' ? minhasPosts : guardadasPosts;

  const getHeaderTitle = () => {
    if (pageTab === 'estatistica') {
      return 'Balanço Geral';
    }
    if (context === 'mercado') return 'Minhas publicações no mercado';
    if (context === 'comunidade') return 'Minhas publicações na comunidade';
    return 'Minhas publicações no mundo';
  };

  // Active stats values
  const activeStats = stats[statsFilter];

  // Proportions for the breakdown bar
  const totalMyPosts = userPosts.filter((p) => p.userId === currentUser?.id).length;
  const mundoMyPosts = userPosts.filter((p) => p.userId === currentUser?.id && p.type === 'mundo').length;
  const comunidadeMyPosts = userPosts.filter((p) => p.userId === currentUser?.id && p.type === 'comunidade').length;
  const mercadoMyPosts = userPosts.filter((p) => p.userId === currentUser?.id && p.type === 'mercado').length;

  const mundoPct = totalMyPosts ? Math.round((mundoMyPosts / totalMyPosts) * 100) : 0;
  const comunidadePct = totalMyPosts ? Math.round((comunidadeMyPosts / totalMyPosts) * 100) : 0;
  const mercadoPct = totalMyPosts ? Math.round((mercadoMyPosts / totalMyPosts) * 100) : 0;

  return (
    <div className="fixed inset-0 z-50 bg-gray-50 flex flex-col overflow-y-auto">
      {/* HEADER SECTION */}
      <header className="sticky top-0 z-30 bg-white border-b border-gray-100 shadow-xs">
        <div className="max-w-md mx-auto w-full h-16 px-4 flex items-center justify-between">
          <div className="flex items-center gap-2">
            <KonexaoLogo className="w-8 h-8" />
          </div>

          <h2 className="font-black text-gray-900 text-sm tracking-tight text-center truncate px-2">
            {getHeaderTitle()}
          </h2>

          <button
            onClick={() => navigate(-1)}
            className="w-10 h-10 rounded-full bg-gray-100 hover:bg-gray-200 flex items-center justify-center text-gray-700 font-bold transition-colors shrink-0 cursor-pointer"
            title="Voltar"
          >
            <ArrowLeft className="w-5 h-5" />
          </button>
        </div>

        {/* MAIN TAB SWITCHER REMOVED as per user request */}

        {/* CONTROLS ACCORDING TO ACTIVE TAB */}
        {pageTab === 'publicacoes' ? (
          <>
            {/* Context Selector REMOVED as per user request */}

            {/* Sub-tabs: Minhas | Guardadas */}
            <div className="max-w-md mx-auto w-full px-4 py-2.5 flex items-center gap-2 bg-gray-50/50">
              <button
                onClick={() => setSubTab('minhas')}
                className={`flex-1 py-2 rounded-2xl text-xs font-extrabold transition-all cursor-pointer text-center ${
                  subTab === 'minhas'
                    ? 'bg-gray-900 text-white shadow-sm'
                    : 'bg-white text-gray-600 hover:bg-gray-100 border border-gray-200'
                }`}
              >
                Minhas ({minhasPosts.length})
              </button>

              <button
                onClick={() => setSubTab('guardadas')}
                className={`flex-1 py-2 rounded-2xl text-xs font-extrabold transition-all cursor-pointer text-center ${
                  subTab === 'guardadas'
                    ? 'bg-amber-600 text-white shadow-sm'
                    : 'bg-white text-gray-600 hover:bg-gray-100 border border-gray-200'
                }`}
              >
                Guardadas ({guardadasPosts.length})
              </button>
            </div>
          </>
        ) : (
          /* Stats Filter Selector: Global | Mundo | Comunidade | Mercado */
          <div className="max-w-md mx-auto w-full px-4 pt-3 pb-2.5 flex items-center gap-1.5 bg-white border-b border-gray-100">
            <button
              onClick={() => setStatsFilter('global')}
              className={`flex-1 py-1.5 rounded-xl text-[11px] font-extrabold transition-all cursor-pointer text-center ${
                statsFilter === 'global'
                  ? 'bg-indigo-600 text-white shadow-xs border border-indigo-600'
                  : 'bg-gray-50 text-gray-600 hover:bg-gray-100 border border-transparent'
              }`}
            >
              Global
            </button>
            <button
              onClick={() => setStatsFilter('mundo')}
              className={`flex-1 py-1.5 rounded-xl text-[11px] font-extrabold transition-all cursor-pointer text-center ${
                statsFilter === 'mundo'
                  ? 'bg-blue-50 text-blue-700 border border-blue-200 shadow-2xs'
                  : 'bg-gray-50 text-gray-600 hover:bg-gray-100 border border-transparent'
              }`}
            >
              Mundo
            </button>
            <button
              onClick={() => setStatsFilter('comunidade')}
              className={`flex-1 py-1.5 rounded-xl text-[11px] font-extrabold transition-all cursor-pointer text-center ${
                statsFilter === 'comunidade'
                  ? 'bg-green-50 text-green-700 border border-green-200 shadow-2xs'
                  : 'bg-gray-50 text-gray-600 hover:bg-gray-100 border border-transparent'
              }`}
            >
              Comunidade
            </button>
            <button
              onClick={() => setStatsFilter('mercado')}
              className={`flex-1 py-1.5 rounded-xl text-[11px] font-extrabold transition-all cursor-pointer text-center ${
                statsFilter === 'mercado'
                  ? 'bg-purple-50 text-purple-700 border border-purple-200 shadow-2xs'
                  : 'bg-gray-50 text-gray-600 hover:bg-gray-100 border border-transparent'
              }`}
            >
              Mercado
            </button>
          </div>
        )}
      </header>

      {/* MAIN CONTAINER */}
      <main className="flex-1 max-w-md mx-auto w-full p-4 space-y-4 pb-12">
        {!currentUser ? (
          <div className="bg-white rounded-3xl p-8 shadow-sm border border-gray-100 text-center space-y-4">
            <h3 className="font-black text-gray-900 text-base">Minhas Publicações e Estatísticas</h3>
            <p className="text-xs text-gray-600 leading-relaxed">
              Está em modo de acesso livre. Entre na sua conta ou crie uma para ver as suas publicações, guardados e estatísticas.
            </p>
            <div className="grid grid-cols-2 gap-2.5 pt-1">
              <button
                onClick={() => navigate('/login')}
                className="py-2.5 px-4 rounded-xl bg-indigo-600 hover:bg-indigo-700 text-white font-bold text-xs shadow-sm cursor-pointer"
              >
                Entrar
              </button>
              <button
                onClick={() => navigate('/register')}
                className="py-2.5 px-4 rounded-xl bg-gray-100 hover:bg-gray-200 text-gray-800 font-bold text-xs cursor-pointer"
              >
                Criar Conta
              </button>
            </div>
          </div>
        ) : isLoading ? (
          <div className="flex flex-col items-center justify-center py-16 text-gray-600">
            <Loader2 className="w-8 h-8 animate-spin text-indigo-600 mb-2" />
            <p className="text-xs font-semibold">A carregar dados...</p>
          </div>
        ) : pageTab === 'publicacoes' ? (
          /* PUBLICATIONS TAB CONTENT */
          displayedPosts.length === 0 ? (
            <div className="bg-white rounded-3xl p-8 text-center text-gray-500 text-xs font-semibold shadow-xs space-y-2 border border-gray-100">
              <p>
                {subTab === 'minhas'
                  ? `Ainda não possui publicações no ${context === 'mundo' ? 'Mundo' : context === 'comunidade' ? 'na Comunidade' : 'no Mercado'}.`
                  : `Ainda não tem publicações guardadas no ${context === 'mundo' ? 'Mundo' : context === 'comunidade' ? 'na Comunidade' : 'no Mercado'}.`}
              </p>
            </div>
          ) : (
            <div className="space-y-3">
              {displayedPosts.map((post) => {
                const isExpanded = expandedStatsPostIds.has(post.id);
                const isOwner = post.userId === currentUser?.id;

                return (
                  <div
                    key={post.id}
                    className="bg-white rounded-3xl p-4 shadow-xs border border-gray-100 space-y-3"
                  >
                    <div className="flex items-start justify-between gap-2">
                      <div className="flex-1 pr-2">
                        <div className="flex items-center gap-1.5 flex-wrap">
                          <span
                            className={`text-[10px] font-extrabold px-2 py-0.5 rounded-full uppercase ${
                              post.type === 'mercado'
                                ? 'bg-indigo-50 text-indigo-700'
                                : post.type === 'comunidade'
                                ? 'bg-green-50 text-green-700'
                                : 'bg-blue-50 text-blue-700'
                            }`}
                          >
                            {post.type === 'mercado'
                              ? post.categoryName || 'Mercado'
                              : post.type === 'comunidade'
                              ? 'Comunidade'
                              : 'Mundo'}
                          </span>

                          {post.condition && post.type === 'mercado' && (
                            <span className="text-[10px] bg-gray-100 text-gray-700 font-bold px-2 py-0.5 rounded-full">
                              {post.condition}
                            </span>
                          )}
                        </div>

                        <h4 className="font-bold text-sm text-gray-900 mt-1.5">
                          {post.title || (post.type === 'mercado' ? 'Anúncio' : 'Publicação')}
                        </h4>

                        {post.description && (
                          <p className="text-xs text-gray-600 line-clamp-2 mt-0.5">{post.description}</p>
                        )}

                        {post.price !== undefined && post.price !== null && post.type === 'mercado' && (
                          <div className="flex items-center gap-2 mt-1">
                            <span className="text-xs text-indigo-600 font-black">
                              {post.price.toLocaleString()} {post.currency || 'Kz'}
                            </span>
                            {post.negotiable && (
                              <span className="text-[10px] bg-indigo-50 text-indigo-600 px-1.5 py-0.5 rounded-md font-bold">
                                Negociável
                              </span>
                            )}
                          </div>
                        )}
                      </div>

                      <div className="flex items-center gap-1 shrink-0">
                        {isOwner && (
                          <button
                            onClick={() => setEditingPost(post)}
                            className="p-1.5 text-indigo-600 hover:bg-indigo-50 rounded-full transition-colors cursor-pointer"
                            title="Editar publicação"
                          >
                            <Pencil className="w-4 h-4" />
                          </button>
                        )}
                        <button
                          onClick={() => handleToggleSavePost(post.id)}
                          className={`p-1.5 rounded-full transition-colors cursor-pointer ${
                            post.isSaved ? 'text-amber-500 bg-amber-50' : 'text-gray-400 hover:bg-gray-100'
                          }`}
                          title={post.isSaved ? 'Remover das guardadas' : 'Guardar publicação'}
                        >
                          <Bookmark className="w-4 h-4" />
                        </button>
                        <button
                          onClick={() => setConfirmDeletePost(post)}
                          className="p-1.5 text-red-500 hover:bg-red-50 rounded-full transition-colors cursor-pointer"
                          title="Eliminar publicação"
                        >
                          <Trash2 className="w-4 h-4" />
                        </button>
                      </div>
                    </div>

                    {/* Thumbnail gallery preview if images present */}
                    {post.mediaUrls && (post.mediaUrls || []).length > 0 && (
                      <div className="flex items-center gap-1.5 overflow-x-auto pt-1 no-scrollbar">
                        {(post.mediaUrls || []).map((url, idx) => (
                          <img
                            key={idx}
                            src={url}
                            alt="Mídia"
                            className="w-14 h-14 rounded-xl object-cover border border-gray-100 shrink-0"
                          />
                        ))}
                      </div>
                    )}

                  </div>
                );
              })}
            </div>
          )
        ) : (
          /* ESTATÍSTICA TAB CONTENT (STATISTICS DASHBOARD) */
          <div className="space-y-4 animate-in fade-in slide-in-from-bottom-2 duration-300">
            {/* Main Greeting Banner */}
            <div className="bg-white rounded-3xl p-4.5 border border-gray-100 flex items-center gap-3.5 shadow-2xs">
              <div className="w-12 h-12 rounded-2xl bg-indigo-50 flex items-center justify-center text-indigo-600 shrink-0">
                <TrendingUp className="w-6 h-6" />
              </div>
              <div>
                <h3 className="font-extrabold text-sm text-gray-900 leading-tight">
                  Balanço {statsFilter === 'global' ? 'Geral Global' : `Geral no ${statsFilter === 'mundo' ? 'Mundo' : statsFilter === 'comunidade' ? 'na Comunidade' : 'no Mercado'}`}
                </h3>
                <p className="text-xs text-gray-600 mt-0.5">
                  Resumo das suas interações e do impacto das suas publicações.
                </p>
              </div>
            </div>

            {/* STATISTICS GRID */}
            <div className="grid grid-cols-2 gap-3">
              {/* Total de publicações */}
              <div className="bg-white p-4 rounded-3xl border border-gray-100 space-y-2 shadow-2xs flex flex-col justify-between">
                <div className="flex items-center justify-between">
                  <span className="text-[11px] font-black text-gray-600 uppercase tracking-wider">Publicações</span>
                  <div className="w-7 h-7 rounded-lg bg-blue-50 text-blue-600 flex items-center justify-center">
                    <Layers className="w-4 h-4" />
                  </div>
                </div>
                <div>
                  <span className="block text-2xl font-black text-gray-900 leading-none">
                    {activeStats.totalPosts}
                  </span>
                  <span className="text-[10px] text-gray-600 mt-1 block">Já criadas</span>
                </div>
              </div>

              {/* Total de visualizações */}
              <div className="bg-white p-4 rounded-3xl border border-gray-100 space-y-2 shadow-2xs flex flex-col justify-between">
                <div className="flex items-center justify-between">
                  <span className="text-[11px] font-black text-gray-600 uppercase tracking-wider">Visualizações</span>
                  <div className="w-7 h-7 rounded-lg bg-indigo-50 text-indigo-600 flex items-center justify-center">
                    <Eye className="w-4 h-4" />
                  </div>
                </div>
                <div>
                  <span className="block text-2xl font-black text-gray-900 leading-none">
                    {activeStats.totalViews}
                  </span>
                  <span className="text-[10px] text-gray-600 mt-1 block">Acumuladas</span>
                </div>
              </div>

              {/* Total de reações */}
              <div className="bg-white p-4 rounded-3xl border border-gray-100 space-y-2 shadow-2xs flex flex-col justify-between">
                <div className="flex items-center justify-between">
                  <span className="text-[11px] font-black text-gray-600 uppercase tracking-wider">Reações</span>
                  <div className="w-7 h-7 rounded-lg bg-rose-50 text-rose-600 flex items-center justify-center">
                    <Heart className="w-4 h-4" />
                  </div>
                </div>
                <div>
                  <span className="block text-2xl font-black text-gray-900 leading-none">
                    {activeStats.totalReactions}
                  </span>
                  <span className="text-[10px] text-gray-600 mt-1 block">Recebidas</span>
                </div>
              </div>

              {/* Total de comentários */}
              <div className="bg-white p-4 rounded-3xl border border-gray-100 space-y-2 shadow-2xs flex flex-col justify-between">
                <div className="flex items-center justify-between">
                  <span className="text-[11px] font-black text-gray-600 uppercase tracking-wider">Comentários</span>
                  <div className="w-7 h-7 rounded-lg bg-emerald-50 text-emerald-600 flex items-center justify-center">
                    <MessageSquare className="w-4 h-4" />
                  </div>
                </div>
                <div>
                  <span className="block text-2xl font-black text-gray-900 leading-none">
                    {activeStats.totalComments}
                  </span>
                  <span className="text-[10px] text-gray-600 mt-1 block">Respondidos</span>
                </div>
              </div>
            </div>

            {/* Total de partilhas (Full width card) */}
            <div className="bg-white p-4 rounded-3xl border border-gray-100 shadow-2xs flex items-center justify-between gap-4">
              <div className="flex items-center gap-3">
                <div className="w-10 h-10 rounded-xl bg-orange-50 text-orange-600 flex items-center justify-center shrink-0">
                  <Share2 className="w-5 h-5" />
                </div>
                <div>
                  <span className="text-[10px] font-black text-gray-600 uppercase tracking-wider block">Partilhas Realizadas</span>
                  <span className="text-xs text-gray-600 block leading-tight mt-0.5">Partilhas aproximadas e cópias de link</span>
                </div>
              </div>
              <div className="text-right">
                <span className="text-xl font-black text-gray-900 block leading-none">
                  {activeStats.totalShares}
                </span>
                <span className="text-[10px] text-gray-600 block mt-0.5">Partilhas</span>
              </div>
            </div>

            {/* SECTIONS CONTRIBUTION (Only visible on Global) */}
            {statsFilter === 'global' && (
              <div className="bg-white p-4 rounded-3xl border border-gray-100 shadow-2xs space-y-3.5">
                <div className="flex items-center justify-between border-b border-gray-50 pb-2.5">
                  <span className="text-xs font-black text-gray-900">Breakdown por Menu</span>
                  <span className="text-[10px] bg-indigo-50 text-indigo-700 px-2 py-0.5 rounded-full font-extrabold uppercase">
                    Criações
                  </span>
                </div>

                <div className="space-y-3">
                  {/* Progress Bar Line */}
                  <div className="h-3 w-full bg-gray-100 rounded-full flex overflow-hidden">
                    <div
                      style={{ width: `${mundoPct}%` }}
                      className="bg-blue-500 h-full transition-all duration-500"
                      title={`Mundo: ${mundoPct}%`}
                    />
                    <div
                      style={{ width: `${comunidadePct}%` }}
                      className="bg-green-500 h-full transition-all duration-500"
                      title={`Comunidade: ${comunidadePct}%`}
                    />
                    <div
                      style={{ width: `${mercadoPct}%` }}
                      className="bg-indigo-500 h-full transition-all duration-500"
                      title={`Mercado: ${mercadoPct}%`}
                    />
                  </div>

                  {/* Legends */}
                  <div className="grid grid-cols-3 gap-2 pt-1">
                    <div className="text-center space-y-0.5">
                      <span className="text-[10px] font-extrabold text-blue-700 flex items-center justify-center gap-1">
                        <span className="w-2 h-2 rounded-full bg-blue-500 shrink-0" />
                        Mundo
                      </span>
                      <span className="block text-xs font-black text-gray-900">{mundoMyPosts} ({mundoPct}%)</span>
                    </div>

                    <div className="text-center space-y-0.5">
                      <span className="text-[10px] font-extrabold text-green-700 flex items-center justify-center gap-1">
                        <span className="w-2 h-2 rounded-full bg-green-500 shrink-0" />
                        Comunidade
                      </span>
                      <span className="block text-xs font-black text-gray-900">{comunidadeMyPosts} ({comunidadePct}%)</span>
                    </div>

                    <div className="text-center space-y-0.5">
                      <span className="text-[10px] font-extrabold text-indigo-700 flex items-center justify-center gap-1">
                        <span className="w-2 h-2 rounded-full bg-indigo-500 shrink-0" />
                        Mercado
                      </span>
                      <span className="block text-xs font-black text-gray-900">{mercadoMyPosts} ({mercadoPct}%)</span>
                    </div>
                  </div>
                </div>
              </div>
            )}

            {/* PERFORMANCE MESSAGE */}
            <div className="bg-indigo-50/55 p-4 rounded-3xl border border-indigo-100/50 space-y-1.5 text-center">
              <Award className="w-5 h-5 text-indigo-600 mx-auto" />
              <h4 className="text-xs font-extrabold text-indigo-950">Engajamento de Alto Nível</h4>
              <p className="text-[11px] text-indigo-800 leading-snug">
                As suas publicações têm gerado conexões valiosas na sua região. Continue a partilhar conteúdos informativos e ofertas fantásticas!
              </p>
            </div>
          </div>
        )}
      </main>

      {/* Edit Modal Component */}
      <EditPostModal
        post={editingPost}
        onClose={() => setEditingPost(null)}
        onSave={handleSaveEdit}
      />

      {/* Delete Confirmation Modal */}
      {confirmDeletePost && (
        <div className="fixed inset-0 z-50 bg-black/60 backdrop-blur-xs flex items-center justify-center p-4 animate-in fade-in">
          <div className="bg-white rounded-3xl p-6 max-w-xs w-full text-center shadow-2xl space-y-4 border border-gray-100">
            <div className="w-12 h-12 rounded-full bg-red-100 text-red-600 flex items-center justify-center mx-auto">
              <Trash2 className="w-6 h-6" />
            </div>

            <div className="space-y-1">
              <h3 className="font-extrabold text-base text-gray-900">
                Eliminar Publicação?
              </h3>
              <p className="text-xs text-gray-600">
                Tem a certeza que deseja eliminar esta publicação? Esta ação é permanente e removerá a publicação da base de dados.
              </p>
            </div>

            {deleteErrorMsg && (
              <p className="text-xs text-red-600 bg-red-50 p-2 rounded-xl font-medium">
                {deleteErrorMsg}
              </p>
            )}

            <div className="flex items-center gap-2 pt-2">
              <button
                disabled={isDeletingPost}
                onClick={() => {
                  setConfirmDeletePost(null);
                  setDeleteErrorMsg(null);
                }}
                className="flex-1 py-2.5 rounded-2xl bg-gray-100 hover:bg-gray-200 text-gray-700 font-bold text-xs transition-colors cursor-pointer disabled:opacity-50"
              >
                Cancelar
              </button>

              <button
                disabled={isDeletingPost}
                onClick={handleConfirmDeletePost}
                className="flex-1 py-2.5 rounded-2xl bg-red-600 hover:bg-red-700 text-white font-bold text-xs transition-all cursor-pointer shadow-md shadow-red-600/30 flex items-center justify-center gap-1.5 disabled:opacity-50"
              >
                {isDeletingPost ? (
                  <>
                    <Loader2 className="w-4 h-4 animate-spin" />
                    <span>A eliminar...</span>
                  </>
                ) : (
                  <span>Eliminar</span>
                )}
              </button>
            </div>
          </div>
        </div>
      )}
    </div>
  );
};
