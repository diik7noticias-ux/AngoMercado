import { apiFetch } from "../utils/api";
import React, { useState, useEffect } from 'react';
import { useNavigate } from 'react-router-dom';
import {
  Search,
  Bookmark,
  Settings,
  ShoppingBag,
  MessageCircle,
  Eye,
  Heart,
  Plus,
  Tag,
  DollarSign,
  X,
  Check,
  Send,
  Share2,
  Trash2,
  AlertTriangle,
  Flag,
  Globe,
  Copy,
  Camera
} from 'lucide-react';
import { FeedSkeletonLoader } from '../components/feed/FeedSkeletonLoader';
import { Post, User, Conversation, Message } from '../types';
import {
  } from '../services/store';
import { compressImage } from '../utils/imageCompressor';
import { CATEGORIES } from '../data/geoData';
import { AuthorProfileModal } from '../components/feed/AuthorProfileModal';
import { FullscreenGalleryModal } from '../components/feed/FullscreenGalleryModal';
import { PostCard } from '../components/feed/PostCard';
import { BaseFeedLayout } from '../components/feed/BaseFeedLayout';
import { PublishingProgressBar } from '../components/common/PublishingProgressBar';
import { usePosts } from '../hooks/usePosts';
import { useConnections } from '../hooks/useConnections';
import { useSavedPosts } from '../hooks/useSavedPosts';
import { useChat } from '../hooks/useChat';
import { useAppStore } from '../store';

interface MercadoFeedPageProps {
  currentUser: User | null;
  showPlusModal: boolean;
  onClosePlusModal: () => void;
  onOpenDirectChatWithUser?: (user: { name: string; avatar: string; phone: string }) => void;
  externalSearchQuery?: string;
}

export const MercadoFeedPage: React.FC<MercadoFeedPageProps> = ({
  currentUser,
  showPlusModal,
  onClosePlusModal,
  onOpenDirectChatWithUser
}) => {
  const { connections } = useConnections();
  const { savedPostIds, toggleSavedPost } = useSavedPosts();
  const { conversations, updateConversations, messages, updateMessages } = useChat({ currentUser: undefined });

  const navigate = useNavigate();
  const globalOpenDirectChat = useAppStore((state) => state.openDirectChatWithUser);

  const handleDirectChat = async (user: { id?: string; name: string; avatar: string; phone: string }) => {
    if (!currentUser) {
      if (onOpenDirectChatWithUser) {
        onOpenDirectChatWithUser(user);
      } else {
        globalOpenDirectChat(user, navigate);
      }
      return;
    }
    try {
      const response = await apiFetch('/api/conversations', {
        method: 'POST',
        headers: { 'Content-Type': 'application/json' },
        body: JSON.stringify({ participantId: user.id })
      });
      const conversation = await response.json();
      navigate(`/conversas?convId=${conversation.id}`);
    } catch (e) {
      console.error('Failed to initiate conversation', e);
      // Fallback
      if (onOpenDirectChatWithUser) {
        onOpenDirectChatWithUser(user);
      } else {
        globalOpenDirectChat(user, navigate);
      }
    }
  };

  const [selectedCategory, setSelectedCategory] = useState<string | null>(null);
  const [conditionFilter, setConditionFilter] = useState<'todos' | 'Novo' | 'Usado' | 'Antigo'>('todos');

  const {
    posts: filteredProducts,
    addPost,
    toggleReaction,
    deletePost,
    isLoading,
    hasMore,
    loadMore
  } = usePosts({
    type: 'mercado',
    categoryFilter: selectedCategory || undefined,
    conditionFilter: conditionFilter !== 'todos' ? conditionFilter : undefined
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
  const showSkeleton = isLoading || isTransitioning || loadingTab === 'mercado';

  useEffect(() => {
    if (!isLoading && !isTransitioning && loadingTab === 'mercado') {
      setLoadingTab(null);
    }
  }, [isLoading, isTransitioning, loadingTab, setLoadingTab]);

  const [toastMsg, setToastMsg] = useState<string | null>(null);
  

  useEffect(() => {
    
  }, []);

  // Author Profile & Fullscreen Gallery Modal
  const [expandedPostIds, setExpandedPostIds] = useState<Set<string>>(new Set());
  const [longPressPostIds, setLongPressPostIds] = useState<Set<string>>(new Set());
  const [openGearPostId, setOpenGearPostId] = useState<string | null>(null);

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

  // Search & Filter
  const [sortBy, setSortBy] = useState<'recentes' | 'menor_preco' | 'maior_preco'>('recentes');
  const [negotiableFilter, setNegotiableFilter] = useState(false);

  // Toolbar toggles
  const [showCategoryFilter, setShowCategoryFilter] = useState(false);
  const [showGearFilter, setShowGearFilter] = useState(false);

  // Quick Chat Modal
  const [activeChatProduct, setActiveChatProduct] = useState<Post | null>(null);
  const [quickMsgText, setQuickMsgText] = useState('');

  // Sell Modal State
  const [showSellModal, setShowSellModal] = useState(false);
  const [productName, setProductName] = useState('');
  const [productImages, setProductImages] = useState<string[]>([]);
  const [productCondition, setProductCondition] = useState<'Novo' | 'Usado' | 'Antigo'>('Usado');
  const [productPrice, setProductPrice] = useState('');
  const [isNegotiable, setIsNegotiable] = useState(true);
  const [productDesc, setProductDesc] = useState('');
  const [isPreviewMode, setIsPreviewMode] = useState(false);
  const [isSubmitting, setIsSubmitting] = useState(false);
  const [isSuccess, setIsSuccess] = useState(false);
  const [publishProgress, setPublishProgress] = useState(0);
  const [publishStageText, setPublishStageText] = useState('A registar produto...');

  const showToast = (msg: string) => {
    setToastMsg(msg);
    setTimeout(() => setToastMsg(null), 3000);
  };



  // Handle Photo Uploads for Sell
  const handlePhotoUpload = async (e: React.ChangeEvent<HTMLInputElement>) => {
    if (e.target.files && e.target.files[0] && (productImages || []).length < 4) {
      const compressed = await compressImage(e.target.files[0]);
      setProductImages((prev) => [...(prev || []), compressed]);
    }
  };

  // Submit Product Sale
  const handlePublishProduct = (e: React.FormEvent) => {
    e.preventDefault();
    if (!productName || !productPrice || !productDesc || isSubmitting) return;

    setIsSubmitting(true);
    setIsSuccess(false);
    setPublishProgress(25);
    setPublishStageText('A registar produto no Mercado...');

    const t1 = setTimeout(() => {
      setPublishProgress(70);
      setPublishStageText('A indexar fotos e detalhes...');
    }, 400);

    addPost({
      userId: currentUser?.id || 'u-curr',
      authorName: currentUser?.fullName || 'Vendedor',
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
      type: 'mercado',
      title: productName.substring(0, 20),
      description: productDesc.substring(0, 300),
      mediaUrls:
        (productImages || []).length > 0
          ? (productImages || [])
          : ['https://images.unsplash.com/photo-1632661674596-df8be070a5c5?w=800'],
      price: Number(productPrice),
      currency: 'Kz',
      condition: productCondition,
      negotiable: isNegotiable,
      expiresAt: new Date(Date.now() + 72 * 3600 * 1000).toISOString()
    })
    .then(() => {
      clearTimeout(t1);
      setPublishProgress(100);
      setPublishStageText('Produto publicado com sucesso!');
      setIsSuccess(true);
      setTimeout(() => {
        showToast('Produto publicado com sucesso no Mercado!');
        setShowSellModal(false);
        setProductName('');
        setProductImages([]);
        setProductPrice('');
        setProductDesc('');
        setIsSubmitting(false);
        setIsSuccess(false);
      }, 1200);
    })
    .catch((err: any) => {
      clearTimeout(t1);
      setIsSubmitting(false);
      setIsSuccess(false);
      showToast(err.message || 'Erro ao publicar produto.');
    });
  };

  // Handle Send Quick Chat Message
  const handleSendQuickMessage = (e: React.FormEvent) => {
    e.preventDefault();
    if (!quickMsgText.trim() || !activeChatProduct) return;

    
    

    // Check if conversation already exists with this author
    const existingConv = conversations.find((c) => {
      if (c.participantIds && c.participantIds.includes(activeChatProduct.userId)) return true;
      if (c.participantNames && Object.values(c.participantNames).includes(activeChatProduct.authorName)) return true;
      return false;
    });

    let targetConvId = existingConv ? existingConv.id : `conv-m-${Date.now()}`;
    const msgText = `${activeChatProduct.title}: ${quickMsgText.trim()}`;

    // Create the message entry so it appears in chat history
    const newMsg: Message = {
      id: `msg-${Date.now()}`,
      conversationId: targetConvId,
      senderId: currentUser?.id || 'u-curr',
      senderName: currentUser?.fullName || 'Eu',
      text: msgText,
      createdAt: new Date().toISOString()
    };

    updateMessages([...messages, newMsg]);

    if (existingConv) {
      updateConversations(conversations.map((c) => {
        if (c.id === existingConv.id) {
          return {
            ...c,
            lastMessageText: msgText,
            lastMessageTime: new Date().toISOString()
          };
        }
        return c;
      }));
    } else {
      const newConv: Conversation = {
        id: targetConvId,
        type: 'market',
        participantIds: [currentUser?.id || 'u-curr', activeChatProduct.userId],
        participantNames: {
          [currentUser?.id || 'u-curr']: currentUser?.fullName || 'Eu',
          [activeChatProduct.userId]: activeChatProduct.authorName
        },
        participantAvatars: {
          [currentUser?.id || 'u-curr']:
            currentUser?.profilePhotoUrl ||
            'https://images.unsplash.com/photo-1534528741775-53994a69daeb?w=150',
          [activeChatProduct.userId]: activeChatProduct.authorAvatar
        },
        participantPhones: {
          [activeChatProduct.userId]: activeChatProduct.authorPhone
        },
        lastMessageText: msgText,
        lastMessageTime: new Date().toISOString(),
        lastInteractionType: 'message',
        unreadCount: 0,
        isFavorite: false
      };
      updateConversations([newConv, ...conversations]);
    }

    showToast('Mensagem enviada! A redirecionar para Conversas...');
    const targetUserId = activeChatProduct.userId;
    setActiveChatProduct(null);
    setQuickMsgText('');

    setTimeout(() => {
      navigate(`/conversas?userId=${targetUserId}`);
    }, 400);
  };

  return (
    <div className="pb-24 pt-28 max-w-xl mx-auto px-3">
      {/* Toast Notification */}
      {toastMsg && (
        <div className="fixed top-20 left-1/2 -translate-x-1/2 z-50 bg-gray-900 text-white text-xs font-bold px-4 py-2.5 rounded-full shadow-xl animate-in fade-in duration-200">
          {toastMsg}
        </div>
      )}

      {/* Global Mercado Header */}
      <div className="bg-slate-50 border border-slate-100 rounded-2xl px-4 py-3 mb-4 flex items-center justify-between">
        <div className="flex items-center gap-2.5">
          <div className="w-8 h-8 rounded-xl bg-indigo-50 flex items-center justify-center">
            <ShoppingBag className="w-4.5 h-4.5 text-indigo-600" />
          </div>
          <div>
            <span className="text-[10px] uppercase font-bold tracking-widest text-indigo-600 block leading-none mb-0.5">
              Mercado
            </span>
            <h2 className="font-bold text-xs text-gray-700">
              Explora anúncios e ofertas locais
            </h2>
          </div>
        </div>
      </div>

      {/* 7.2 PRODUCT CARDS LIST */}
      {showSkeleton ? (
        <FeedSkeletonLoader label="A processar anúncios do Mercado com a base de dados..." />
      ) : (
        <BaseFeedLayout 
          posts={filteredProducts}
          hasMore={hasMore}
          onLoadMore={loadMore}
          onShareClick={() => setToastMsg('Link do anúncio copiado!')}
          onDeleteClick={(postId) => {
            deletePost(postId);
            setToastMsg('Anúncio eliminado');
          }}
          onChatClick={(p) => setActiveChatProduct(p)}
          onToast={(msg) => setToastMsg(msg)}
          hideComments={false}
        />
      )}
  {/* QUICK CHAT MODAL FROM MERCADO */}
      {activeChatProduct && (
        <div className="fixed inset-0 z-50 bg-black/50 backdrop-blur-sm flex items-center justify-center p-4">
          <div className="bg-white rounded-[40px] p-6 max-w-sm w-full shadow-2xl animate-in zoom-in-95">
            <div className="flex items-center justify-between mb-3 pb-3 border-b border-gray-100">
              <div className="flex items-center gap-2">
                <img
                  src={activeChatProduct.authorAvatar}
                  alt={activeChatProduct.authorName}
                  className="w-8 h-8 rounded-full border"
                />
                <div>
                  <h4 className="font-bold text-xs text-gray-900">{activeChatProduct.authorName}</h4>
                  <span className="text-[10px] text-gray-500">{activeChatProduct.title}</span>
                </div>
              </div>
              <button
                onClick={() => setActiveChatProduct(null)}
                className="w-7 h-7 rounded-full bg-gray-100 flex items-center justify-center text-gray-600"
              >
                <X className="w-4 h-4" />
              </button>
            </div>

            {/* Quick Chips */}
            <div className="space-y-1.5 mb-3">
              <span className="text-[10px] font-bold uppercase text-gray-500">Sugestões rápidas:</span>
              <div className="flex flex-wrap gap-1.5">
                {[
                  'Ainda está disponível?',
                  'Qual o valor mínimo?',
                  'Posso ver mais fotos?'
                ].map((chip) => (
                  <button
                    key={chip}
                    type="button"
                    onClick={() => setQuickMsgText(chip)}
                    className="px-2.5 py-1 bg-indigo-50 text-indigo-600 rounded-lg text-[10px] font-bold hover:bg-indigo-100"
                  >
                    {chip}
                  </button>
                ))}
              </div>
            </div>

            <form onSubmit={handleSendQuickMessage} className="space-y-3">
              <textarea
                maxLength={150}
                value={quickMsgText}
                onChange={(e) => setQuickMsgText(e.target.value)}
                placeholder="Escreva a sua mensagem sobre o produto..."
                rows={3}
                className="w-full p-3 border border-gray-200 rounded-2xl text-xs font-medium outline-hidden"
                required
              />

              <button
                type="submit"
                className="w-full py-3 bg-indigo-500 hover:bg-indigo-600 text-white rounded-full font-bold text-xs shadow-md"
              >
                Enviar Mensagem
              </button>
            </form>
          </div>
        </div>
      )}

      {/* CENTRAL PLUS BUTTON MODAL IN MERCADO */}
      {showPlusModal && (
        <div className="fixed inset-0 z-50 bg-black/50 backdrop-blur-sm flex items-end justify-center">
          <div className="bg-white rounded-t-[40px] w-full max-w-lg p-6 shadow-2xl animate-in slide-in-from-bottom duration-300">
            <div className="flex items-center justify-between pb-4 border-b border-gray-100 mb-4">
              <h3 className="font-bold text-gray-900 text-base">O que deseja no Mercado?</h3>
              <button
                onClick={onClosePlusModal}
                className="w-8 h-8 rounded-full bg-gray-100 flex items-center justify-center text-gray-600"
              >
                <X className="w-5 h-5" />
              </button>
            </div>

            <div className="grid grid-cols-2 gap-4">
              <button
                onClick={() => {
                  onClosePlusModal();
                  setShowSellModal(true);
                }}
                className="p-5 bg-indigo-50 hover:bg-indigo-100 text-indigo-600 rounded-3xl flex flex-col items-center text-center gap-2 transition-colors"
              >
                <Tag className="w-8 h-8" />
                <span className="text-sm font-bold">Vender</span>
                <span className="text-[10px] text-indigo-400">Publicar um produto para venda</span>
              </button>

              <button
                onClick={() => {
                  onClosePlusModal();
                  const input = document.querySelector('input[type="text"]') as HTMLInputElement;
                  if (input) input.focus();
                }}
                className="p-5 bg-gray-100 hover:bg-gray-200 text-gray-800 rounded-3xl flex flex-col items-center text-center gap-2 transition-colors"
              >
                <Search className="w-8 h-8" />
                <span className="text-sm font-bold">Procurar</span>
                <span className="text-[10px] text-gray-500">Pesquisar ofertas disponíveis</span>
              </button>
            </div>
          </div>
        </div>
      )}

      {/* SELL MODAL (VENDER) */}
      {showSellModal && (
        <div className="fixed inset-0 z-50 bg-black/50 backdrop-blur-sm flex items-center justify-center p-4">
          <div className="bg-white rounded-[40px] p-6 max-w-md w-full shadow-2xl max-h-[90vh] overflow-y-auto relative overflow-hidden">
            {/* Publishing & Upload Progress Overlay */}
            <PublishingProgressBar
              isSubmitting={isSubmitting}
              progress={publishProgress}
              stageText={publishStageText}
              isSuccess={isSuccess}
              asOverlay={true}
            />
            <div className="flex items-center justify-between mb-4 pb-2 border-b border-gray-100">
              <h3 className="font-bold text-gray-900 text-lg">O que desejas Vender?</h3>
              <button
                onClick={() => setShowSellModal(false)}
                className="w-8 h-8 rounded-full bg-gray-100 flex items-center justify-center text-gray-600"
              >
                <X className="w-5 h-5" />
              </button>
            </div>

            {isPreviewMode ? (
              <div className="space-y-4">
                <div className="bg-gray-900 rounded-2xl overflow-hidden aspect-4/3 relative">
                  <img
                    src={
                      productImages[0] ||
                      'https://images.unsplash.com/photo-1632661674596-df8be070a5c5?w=800'
                    }
                    alt="Preview"
                    className="w-full h-full object-cover"
                  />
                  <div className="absolute bottom-0 inset-x-0 bg-gradient-to-t from-black p-4 flex justify-between text-white">
                    <div>
                      <span className="text-[10px] font-bold text-indigo-300">Pré-visualização</span>
                      <h4 className="font-bold">{productName || 'Nome do produto'}</h4>
                    </div>
                    <span className="font-black text-lg">{productPrice || '0'} Kz</span>
                  </div>
                </div>

                <p className="text-xs text-gray-600 p-3 bg-gray-50 rounded-xl">{productDesc}</p>

                <div className="flex gap-2">
                  <button
                    onClick={() => setIsPreviewMode(false)}
                    className="flex-1 py-3 bg-gray-100 text-gray-700 font-bold text-xs rounded-xl"
                  >
                    Voltar a Editar
                  </button>
                  <button
                    onClick={handlePublishProduct}
                    className="flex-1 py-3 bg-indigo-500 text-white font-bold text-xs rounded-xl shadow-md"
                  >
                    Publicar
                  </button>
                </div>
              </div>
            ) : (
              <form onSubmit={handlePublishProduct} className="space-y-4">
                <div>
                  <label className="block text-xs font-bold uppercase text-gray-700 mb-1">
                    Nome do produto <span className="text-red-500">*</span>
                  </label>
                  <input
                    type="text"
                    maxLength={20}
                    value={productName}
                    onChange={(e) => {
                      const val = e.target.value;
                      if (val.length >= 20 && productName.length < 20) {
                        showToast('Atingiu o limite máximo de caracteres para o nome do produto!');
                      }
                      setProductName(val);
                    }}
                    placeholder="Ex: iPhone 13 Pro"
                    className="w-full px-3 py-2.5 border rounded-xl text-xs font-medium"
                    required
                  />
                </div>

                <div>
                  <label className="block text-xs font-bold uppercase text-gray-700 mb-1">
                    Fotos do Produto (até 4)
                  </label>
                  <label className={`w-full py-2.5 rounded-xl text-xs font-bold flex items-center justify-center gap-2 transition-colors ${(productImages || []).length >= 4 ? 'bg-gray-200 text-gray-500 cursor-not-allowed' : 'bg-indigo-50 hover:bg-indigo-100 text-indigo-600 cursor-pointer'}`}>
                    <Camera className="w-4 h-4" />
                    <span>Carregar Fotos ({(productImages || []).length}/4)</span>
                    <input
                      type="file"
                      accept="image/*"
                      disabled={(productImages || []).length >= 4}
                      onChange={handlePhotoUpload}
                      className="hidden"
                    />
                  </label>

                  {(productImages || []).length > 0 && (
                    <div className="grid grid-cols-4 gap-2 mt-2">
                      {(productImages || []).map((img, i) => (
                        <div key={i} className="relative group">
                          <img
                            src={img}
                            alt="preview"
                            className="w-full h-16 object-cover rounded-lg border"
                          />
                          <button
                            type="button"
                            onClick={() => {
                              setProductImages(productImages.filter((_, idx) => idx !== i));
                            }}
                            className="absolute -top-1.5 -right-1.5 bg-red-500 text-white rounded-full p-1 shadow hover:bg-red-600 transition-colors"
                            title="Remover imagem"
                          >
                            <X className="w-3 h-3" />
                          </button>
                        </div>
                      ))}
                    </div>
                  )}
                </div>

                <div>
                  <label className="block text-xs font-bold uppercase text-gray-700 mb-1">
                    Estado do produto
                  </label>
                  <div className="grid grid-cols-3 gap-2">
                    {(['Novo', 'Usado', 'Antigo'] as const).map((cond) => (
                      <button
                        key={cond}
                        type="button"
                        onClick={() => setProductCondition(cond)}
                        className={`py-2 rounded-xl text-xs font-bold ${
                          productCondition === cond
                            ? 'bg-indigo-500 text-white'
                            : 'bg-gray-100 text-gray-700'
                        }`}
                      >
                        {cond}
                      </button>
                    ))}
                  </div>
                </div>

                <div>
                  <label className="block text-xs font-bold uppercase text-gray-700 mb-1">
                    Preço (Kz) <span className="text-red-500">*</span>
                  </label>
                  <input
                    type="number"
                    value={productPrice}
                    onChange={(e) => setProductPrice(e.target.value)}
                    placeholder="Ex: 350000"
                    className="w-full px-3 py-2.5 border rounded-xl text-xs font-medium"
                    required
                  />

                  <div className="mt-3">
                    <label className="block text-xs font-bold uppercase text-gray-700 mb-1">
                      Negociável?
                    </label>
                    <div className="flex gap-2">
                      <button
                        type="button"
                        onClick={() => setIsNegotiable(true)}
                        className={`flex-1 py-2 rounded-xl text-xs font-bold transition-colors ${
                          isNegotiable
                            ? 'bg-indigo-500 text-white shadow-sm'
                            : 'bg-gray-100 text-gray-600 hover:bg-gray-200'
                        }`}
                      >
                        Sim
                      </button>
                      <button
                        type="button"
                        onClick={() => setIsNegotiable(false)}
                        className={`flex-1 py-2 rounded-xl text-xs font-bold transition-colors ${
                          !isNegotiable
                            ? 'bg-indigo-500 text-white shadow-sm'
                            : 'bg-gray-100 text-gray-600 hover:bg-gray-200'
                        }`}
                      >
                        Não
                      </button>
                    </div>
                  </div>
                </div>

                <div>
                  <label className="block text-xs font-bold uppercase text-gray-700 mb-1">
                    Descrição <span className="text-red-500">*</span>
                  </label>
                  <textarea
                    maxLength={300}
                    value={productDesc}
                    onChange={(e) => {
                      const val = e.target.value;
                      if (val.length >= 300 && productDesc.length < 300) {
                        showToast('Atingiu o limite máximo de caracteres para a descrição!');
                      }
                      setProductDesc(val);
                    }}
                    placeholder="Descreva o estado, acessórios e motivo da venda..."
                    rows={3}
                    className="w-full p-3 border rounded-xl text-xs font-medium"
                    required
                  />
                </div>

                <div className="flex gap-2 pt-2">
                  <button
                    type="button"
                    onClick={() => setIsPreviewMode(true)}
                    className="flex-1 py-3 bg-gray-100 hover:bg-gray-200 text-gray-800 font-bold text-xs rounded-2xl"
                  >
                    Visualizar
                  </button>
                  <button
                    type="submit"
                    className="flex-1 py-3 bg-indigo-500 hover:bg-indigo-600 text-white font-bold text-xs rounded-2xl shadow-md"
                  >
                    Publicar
                  </button>
                </div>
              </form>
            )}
          </div>
        </div>
      )}

      

      

      
    </div>
  );
};
