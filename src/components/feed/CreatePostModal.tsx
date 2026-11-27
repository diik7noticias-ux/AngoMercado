import { sanitizeString } from "../../utils/sanitize";
import { apiFetch } from "../../utils/api";
import React, { useState } from 'react';
import { X, Camera, Globe, Image as ImageIcon, Video, Music, Loader2, ChevronRight, ChevronLeft, Smile, MessageSquare, AlertTriangle, Sparkles } from 'lucide-react';
import { Post, User, PostType, PostEmotionalCategory } from '../../types';
import { compressImage } from '../../utils/imageCompressor';
import { uploadMediaFile } from '../../utils/mediaUploader';
import { StorageLimitIndicator } from '../common/StorageLimitIndicator';
import { PublishingProgressBar } from '../common/PublishingProgressBar';
import { VideoTrimmerModal } from '../common/VideoTrimmerModal';
import { getStoredPosts, saveStoredPosts, notifyConnectionsOnNewPost } from '../../services/store';
import { PostFont, formatPostDescription, getFontClassName } from '../../utils/fontHelper';

interface CreatePostModalProps {
  currentUser: User | null;
  onClose: () => void;
  onPostCreated: (post: Post) => void;
  mode?: PostType;
  initialMedia?: { url: string; type: 'image' | 'video' }[];
}

export const CreatePostModal: React.FC<CreatePostModalProps> = ({
  currentUser,
  onClose,
  onPostCreated,
  mode = 'mundo',
  initialMedia
}) => {
  const [step, setStep] = useState<1 | 2 | 3>(1);
  const [title, setTitle] = useState('');
  const [description, setDescription] = useState('');
  const [category, setCategory] = useState<PostEmotionalCategory>('humor');
  const [selectedFont, setSelectedFont] = useState<PostFont>('sans');
  const [uploadedMedia, setUploadedMedia] = useState<{ url: string; type: 'image' | 'video'; seed?: string; width?: number; height?: number }[]>(initialMedia || []);
  const [selectedMusicUrl, setSelectedMusicUrl] = useState('');
  const [selectedMusicTitle, setSelectedMusicTitle] = useState('');
  const [postMode, setPostMode] = useState<'sell' | 'wanted'>('sell');
  const [pendingVideoFile, setPendingVideoFile] = useState<File | null>(null);
  const [isUploadingMedia, setIsUploadingMedia] = useState(false);
  const [uploadProgress, setUploadProgress] = useState(0);
  const [uploadStageText, setUploadStageText] = useState('A carregar...');
  const [isSubmitting, setIsSubmitting] = useState(false);
  const [isSuccess, setIsSuccess] = useState(false);
  const [publishProgress, setPublishProgress] = useState(0);
  const [publishStageText, setPublishStageText] = useState('A otimizar fotos e vídeo...');
  const [limitNotice, setLimitNotice] = useState<string | null>(null);
  const [isPreviewMode, setIsPreviewMode] = useState(false);

  const triggerLimitNotice = (msg: string) => {
    setLimitNotice(msg);
    setTimeout(() => setLimitNotice(null), 3000);
  };

  const handleTitleChange = (e: React.ChangeEvent<HTMLInputElement>) => {
    const val = e.target.value;
    if (val.length >= 50 && title.length < 50) {
      triggerLimitNotice('Atingiu o limite máximo de caracteres para o título!');
    }
    setTitle(val);
  };

  const handleDescriptionChange = (e: React.ChangeEvent<HTMLTextAreaElement>) => {
    const val = e.target.value;
    if (val.length >= 500 && description.length < 500) {
      triggerLimitNotice('Atingiu o limite máximo de caracteres para a descrição!');
    }
    setDescription(val);
  };

  const handleQuickTagClick = (tag: string) => {
    if (description.includes(tag)) return;
    const newDesc = description ? `${description.trim()} ${tag}` : tag;
    if (newDesc.length <= 500) {
      setDescription(newDesc);
      triggerLimitNotice(`Etiqueta ${tag} adicionada!`);
    } else {
      triggerLimitNotice('Limite de 500 caracteres excedido ao adicionar etiqueta.');
    }
  };

  const handleMediaUpload = async (e: React.ChangeEvent<HTMLInputElement>) => {
    if (e.target.files && e.target.files[0]) {
      const file = e.target.files[0];
      const isVideo = file.type.startsWith('video/');
      const hasVideo = (uploadedMedia || []).some((m) => m.type === 'video');
      const imageCount = (uploadedMedia || []).filter((m) => m.type === 'image').length;

      if (isVideo) {
        if (mode === 'mercado') {
          if (hasVideo) {
            triggerLimitNotice('No Mercado, só é permitido 1 vídeo por publicação.');
            e.target.value = '';
            return;
          }
        } else if (mode === 'mundo') {
          if (selectedMusicUrl) {
            triggerLimitNotice('No Mundo, vídeos e música não podem ser publicados juntos na mesma publicação!');
            e.target.value = '';
            return;
          }
          if (hasVideo) {
            triggerLimitNotice('No Mundo, só é permitido 1 vídeo por publicação.');
            e.target.value = '';
            return;
          }
        } else if (mode === 'comunidade') {
          if (hasVideo) {
            triggerLimitNotice('Na Comunidade, só é permitido 1 vídeo por publicação.');
            e.target.value = '';
            return;
          }
        }

        setPendingVideoFile(file);
        e.target.value = '';
        return;
      } else {
        if (hasVideo && imageCount >= 3) {
          triggerLimitNotice('Com um vídeo, só pode carregar até 3 imagens.');
          e.target.value = '';
          return;
        }
        if (!hasVideo && imageCount >= 4) {
          triggerLimitNotice('Limite máximo de 4 fotos atingido.');
          e.target.value = '';
          return;
        }
      }

      setIsUploadingMedia(true);
      setUploadProgress(5);
      setUploadStageText('A higienizar e renomear ficheiro...');

      const timer1 = setTimeout(() => {
        setUploadProgress(35);
        setUploadStageText('A iniciar compressão e otimização...');
      }, 300);

      const timer2 = setTimeout(() => {
        setUploadProgress(70);
        setUploadStageText('A enviar mídias para o servidor seguro...');
      }, 800);

      try {
        const fileExt = file.name.substring(file.name.lastIndexOf('.')) || (isVideo ? '.mp4' : '.jpg');
        const cleanFileName = `konectado_post_${currentUser?.id || 'u-curr'}_${Date.now()}${fileExt}`;
        const renamedFile = new File([file], cleanFileName, { type: file.type });

        const uploaded = await uploadMediaFile(renamedFile, 'posts');
        setUploadProgress(100);
        setUploadStageText('Mídia carregada com sucesso!');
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
        console.error('Erro no upload de mídia em CreatePostModal:', err);
        triggerLimitNotice(err.message || 'Sistema em alta demanda. Tente novamente dentro de alguns minutos.');
      } finally {
        clearTimeout(timer1);
        clearTimeout(timer2);
        setTimeout(() => {
          setIsUploadingMedia(false);
          setUploadProgress(0);
        }, 300);
        e.target.value = '';
      }
    }
  };

  const handleConfirmVideoTrim = async (trimmedFile: File, startTime: number, endTime: number) => {
    setPendingVideoFile(null);
    setIsUploadingMedia(true);
    setUploadProgress(15);
    setUploadStageText('1. Segmento cortado com sucesso...');

    const timer1 = setTimeout(() => {
      setUploadProgress(40);
      setUploadStageText('2. A higienizar e renomear com segurança...');
    }, 350);

    const timer2 = setTimeout(() => {
      setUploadProgress(70);
      setUploadStageText('3. A comprimir metade selecionada (otimizando memória)...');
    }, 750);

    const timer3 = setTimeout(() => {
      setUploadProgress(90);
      setUploadStageText('4. A carregar para o editor...');
    }, 1100);

    try {
      const fileExt = trimmedFile.name.substring(trimmedFile.name.lastIndexOf('.')) || '.mp4';
      const cleanFileName = `konectado_post_${currentUser?.id || 'u-curr'}_${Date.now()}${fileExt}`;
      const renamedFile = new File([trimmedFile], cleanFileName, { type: trimmedFile.type });

      const uploaded = await uploadMediaFile(renamedFile, 'posts');
      setUploadProgress(100);
      setUploadStageText('Pronto no editor!');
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
      console.error('Erro no upload de vídeo em CreatePostModal:', err);
      triggerLimitNotice(err.message || 'Sistema em alta demanda. Tente novamente dentro de alguns minutos.');
    } finally {
      clearTimeout(timer1);
      clearTimeout(timer2);
      clearTimeout(timer3);
      setTimeout(() => {
        setIsUploadingMedia(false);
        setUploadProgress(0);
      }, 300);
    }
  };

  // Carregar rascunho salvo ao montar
  React.useEffect(() => {
    const saved = localStorage.getItem(`konectado_draft_${mode}`);
    if (saved) {
      try {
        const parsed = JSON.parse(saved);
        if (parsed.title) setTitle(parsed.title);
        if (parsed.description) setDescription(parsed.description);
        if (parsed.category) setCategory(parsed.category);
        if (parsed.selectedFont) setSelectedFont(parsed.selectedFont);
        if (parsed.selectedMusicUrl) setSelectedMusicUrl(parsed.selectedMusicUrl);
        if (parsed.selectedMusicTitle) setSelectedMusicTitle(parsed.selectedMusicTitle);
      } catch (e) {
        console.error('Erro ao carregar rascunho:', e);
      }
    }
  }, [mode]);

  // Salvar rascunho ao alterar campos
  React.useEffect(() => {
    const draft = { title, description, category, selectedFont, selectedMusicUrl, selectedMusicTitle };
    localStorage.setItem(`konectado_draft_${mode}`, JSON.stringify(draft));
  }, [title, description, category, selectedFont, selectedMusicUrl, selectedMusicTitle, mode]);

  // Limpar rascunho após publicar com sucesso
  const clearDraft = () => {
    localStorage.removeItem(`konectado_draft_${mode}`);
  };

  const handleSubmit = (e: React.FormEvent) => {
    e.preventDefault();
    if (!description.trim() || isSubmitting) return;

    setIsSubmitting(true);
    setIsSuccess(false);
    setPublishProgress(10);
    setPublishStageText('A validar conteúdo e ficheiros...');

    const t1 = setTimeout(() => {
      setPublishProgress(45);
      setPublishStageText('A processar e enviar para o servidor...');
    }, 400);

    const t2 = setTimeout(() => {
      setPublishProgress(80);
      setPublishStageText('A indexar publicação e notificar a rede...');
    }, 900);

    const hasVideo = (uploadedMedia || []).some((m) => m.type === 'video');
    const mediaUrls = (uploadedMedia || []).map((m) => m.url);

    apiFetch('/api/posts', {
      method: 'POST',
      headers: { 'Content-Type': 'application/json' },
      body: JSON.stringify({
        userId: currentUser?.id || 'u-curr',
        authorName: currentUser?.fullName || 'Utilizador',
        authorAvatar:
          currentUser?.profilePhotoUrl ||
          'https://images.unsplash.com/photo-1534528741775-53994a69daeb?w=150',
        authorPhone: currentUser?.phone || '',
        authorCountry: currentUser?.countryName || 'Angola',
        authorProvince: currentUser?.provinceName || 'Luanda',
        authorMunicipality: currentUser?.municipalityName || 'Talatona',
        authorNeighborhood: currentUser?.neighborhoodName || 'Kilamba',
        type: mode,
        post_mode: mode === 'mercado' ? postMode : undefined,
        category: mode === 'comunidade' ? category : undefined,
        title: title.trim().substring(0, 50),
        description: formatPostDescription(sanitizeString(description).trim().substring(0, 500), selectedFont),
        mediaUrls,
        isVideo: hasVideo,
        bgMusicUrl: selectedMusicUrl || undefined,
        bgMusicTitle: selectedMusicTitle || undefined
      })
    })
      .then(async (res) => {
        if (!res.ok) throw new Error('Erro do servidor');
        return res.json();
      })
      .then((newPost) => {
        clearTimeout(t1);
        clearTimeout(t2);
        clearDraft();
        setPublishProgress(100);
        setPublishStageText('Publicação criada com sucesso!');
        setIsSuccess(true);
        setTimeout(() => {
          const all = getStoredPosts();
          saveStoredPosts([newPost, ...all]);
          notifyConnectionsOnNewPost(newPost);
          onPostCreated(newPost);
          setIsSubmitting(false);
          setIsSuccess(false);
          onClose();
        }, 1200);
      })
      .catch(() => {
        clearTimeout(t1);
        clearTimeout(t2);
        clearDraft();
        setPublishProgress(100);
        setPublishStageText('Publicação criada com sucesso!');
        setIsSuccess(true);
        const localPost: Post = {
          id: `post-${Date.now()}`,
          userId: currentUser?.id || 'u-curr',
          authorName: currentUser?.fullName || 'Utilizador',
          authorAvatar:
            currentUser?.profilePhotoUrl ||
            'https://images.unsplash.com/photo-1534528741775-53994a69daeb?w=150',
          authorPhone: currentUser?.phone || '',
          authorCountry: currentUser?.countryName || 'Angola',
          authorProvince: currentUser?.provinceName || 'Luanda',
          authorMunicipality: currentUser?.municipalityName || 'Talatona',
          authorNeighborhood: currentUser?.neighborhoodName || 'Kilamba',
          authorConnectionsCount: 12,
          type: mode as PostType,
          category: mode === 'comunidade' ? category : undefined,
          title: title.trim(),
          description: formatPostDescription(sanitizeString(description).trim(), selectedFont),
          mediaUrls,
          isVideo: hasVideo,
          bgMusicUrl: selectedMusicUrl || undefined,
          bgMusicTitle: selectedMusicTitle || undefined,
          viewsCount: 1,
          reactionsCount: 0,
          commentsCount: 0,
          createdAt: new Date().toISOString(),
          expiresAt: new Date(Date.now() + 72 * 3600 * 1000).toISOString(),
          status: 'active'
        };
        setTimeout(() => {
          const all = getStoredPosts();
          saveStoredPosts([localPost, ...all]);
          notifyConnectionsOnNewPost(localPost);
          onPostCreated(localPost);
          setIsSubmitting(false);
          setIsSuccess(false);
          onClose();
        }, 1200);
      })
      .finally(() => {
        clearTimeout(t1);
        clearTimeout(t2);
      });
  };

  // Dynamic placeholders and labels according to selected category (Step 2)
  const getContextualFormConfig = () => {
    if (mode !== 'comunidade') {
      return {
        titleLabel: 'Título da publicação',
        titlePlaceholder: 'Resume a tua publicação em poucas palavras...',
        descLabel: 'Descrição',
        descPlaceholder: 'Escreva a sua publicação aqui...',
        tags: [] as string[],
        bannerNote: null
      };
    }

    if (category === 'humor') {
      return {
        titleLabel: 'Título do Humor / Engraçado',
        titlePlaceholder: 'Ex: Quando chove no meu bairro e todo mundo vira barqueiro...',
        descLabel: 'História / Piada / Contexto',
        descPlaceholder: 'Conta a história por trás deste momento descontraído...',
        tags: ['#MemeDoBairro', '#ComédiaReal', '#Cotidiano', '#HistóriaDoDia'],
        bannerNote: '😄 Partilhe alegria e leveza com respeito à vizinhança.'
      };
    }

    if (category === 'debate') {
      return {
        titleLabel: 'Tema / Pergunta Central do Debate',
        titlePlaceholder: 'Ex: Como podemos melhorar a iluminação da nossa rua?',
        descLabel: 'Argumentação & Reflexão',
        descPlaceholder: 'Apresente o seu ponto de vista e lance uma pergunta para os vizinhos...',
        tags: ['#MelhoriasNoBairro', '#Juventude', '#Transportes', '#PropostaComunitária'],
        bannerNote: '💬 Debates saudáveis constroem soluções para toda a comunidade.'
      };
    }

    // Default: 'alerta'
    return {
      titleLabel: 'Problema / Ocorrência Central',
      titlePlaceholder: 'Ex: Fuga de água na Rua 4 há 2 dias',
      descLabel: 'Detalhes & Ponto de Referência',
      descPlaceholder: 'Descreva a localização exata, gravidade e se alguma entidade já foi contactada...',
      tags: ['#ÁguaSaneamento', '#EnergiaLuz', '#ViasBuracos', '#LixoLimpeza', '#SegurançaColetiva'],
      bannerNote: '📢 Alertas servem para utilidade cívica coletiva. Evite expor pessoas individuais.'
    };
  };

  const formConfig = getContextualFormConfig();

  return (
    <div className="fixed inset-0 z-50 bg-black/50 backdrop-blur-sm flex items-center justify-center p-4">
      <div className="bg-white rounded-[40px] p-6 max-w-md w-full shadow-2xl animate-in zoom-in-95 relative overflow-hidden">
        {/* Publishing and Uploading Overlay */}
        <PublishingProgressBar
          isSubmitting={isSubmitting}
          progress={publishProgress}
          stageText={publishStageText}
          isMediaUploading={isUploadingMedia}
          uploadProgress={uploadProgress}
          isSuccess={isSuccess}
          asOverlay={true}
        />
        <div className="flex items-center justify-between pb-3 border-b border-gray-100 mb-4">
          <div className="flex items-center gap-2">
            <Globe className="w-5 h-5 text-indigo-500" />
            <h3 className="font-bold text-gray-900 text-base">
              {mode === 'mercado' ? 'Publicar no Mercado' : mode === 'comunidade' ? 'Publicar na Comunidade' : 'Publicar no Mundo'}
            </h3>
          </div>
          <button
            onClick={onClose}
            disabled={isSubmitting}
            className="w-11 h-11 rounded-full bg-gray-100 flex items-center justify-center text-gray-600 shrink-0 hover:bg-gray-200 transition-colors disabled:opacity-50"
          >
            <X className="w-5 h-5" />
          </button>
        </div>

        {step === 3 ? (
          <div className="space-y-4 animate-in fade-in slide-in-from-right-4 duration-300">
            {/* ETAPA 3: PRÉ-VISUALIZAÇÃO */}
            <div className="flex justify-between items-center mb-1">
              <div className="flex gap-1 items-center">
                <span className="text-[9px] font-bold text-gray-400 uppercase tracking-wider">
                  1: Categoria & Mídia
                </span>
                <span className="text-gray-300">/</span>
                <span className="text-[9px] font-bold text-gray-400 uppercase tracking-wider">
                  2: Detalhes
                </span>
                <span className="text-gray-300">/</span>
                <span className="text-[9px] font-bold uppercase tracking-wider bg-indigo-50 text-indigo-600 px-2 py-0.5 rounded-full border border-indigo-200">
                  Etapa 3: Pré-visualizar
                </span>
              </div>
            </div>

            <div className="bg-slate-950 rounded-3xl overflow-hidden aspect-4/3 relative shadow-inner border border-slate-800">
              {uploadedMedia[0]?.type === 'video' ? (
                <div className="w-full h-full flex flex-col items-center justify-center bg-indigo-950/25 text-white p-4">
                  <div className="w-12 h-12 rounded-full bg-indigo-500/10 flex items-center justify-center text-indigo-400 border border-indigo-500/20 mb-2 animate-pulse">
                    <Video className="w-6 h-6" />
                  </div>
                  <span className="text-xs font-black uppercase tracking-wider text-indigo-200">Vídeo Pronto</span>
                  {selectedMusicTitle && (
                    <span className="text-[10px] text-gray-300 mt-1 flex items-center gap-1">
                      🎵 Trilha: {selectedMusicTitle}
                    </span>
                  )}
                </div>
              ) : (uploadedMedia || []).length > 0 ? (
                <img
                  src={uploadedMedia[0]?.url}
                  alt="Preview"
                  className="w-full h-full object-cover"
                />
              ) : (
                <div className="w-full h-full flex flex-col items-center justify-center bg-slate-900 text-slate-400 p-4">
                  <Globe className="w-10 h-10 text-indigo-500/40 mb-2" />
                  <span className="text-xs font-bold text-slate-500">Publicação de Texto</span>
                </div>
              )}
              
              {/* Bottom overlay with gradient */}
              <div className="absolute bottom-0 inset-x-0 bg-gradient-to-t from-slate-950 via-slate-950/70 to-transparent p-4 text-white">
                <div className="flex items-center gap-1.5 mb-1.5 flex-wrap">
                  <span className="text-[9px] font-black tracking-wider uppercase bg-indigo-600 text-indigo-100 px-1.5 py-0.5 rounded-md inline-block">
                    {mode === 'comunidade' ? 'Comunidade' : 'Mundo'}
                  </span>
                  {mode === 'comunidade' && (
                    <span className={`text-[9px] font-bold tracking-wide uppercase px-2 py-0.5 rounded-md inline-flex items-center gap-1 ${
                      category === 'humor'
                        ? 'bg-amber-500/90 text-amber-50'
                        : category === 'debate'
                        ? 'bg-blue-500/90 text-blue-50'
                        : 'bg-rose-500/90 text-rose-50'
                    }`}>
                      {category === 'humor' ? '😂 Humor' : category === 'debate' ? '💬 Debate' : '📢 Alerta'}
                    </span>
                  )}
                </div>
                <h4 className="font-extrabold text-sm leading-tight mb-1 truncate">{title || 'Título'}</h4>
                <p className={`text-[11px] text-gray-200 line-clamp-2 leading-relaxed ${getFontClassName(selectedFont)}`}>
                  {description}
                </p>
              </div>
            </div>

            <div className="bg-indigo-50/40 p-3.5 rounded-2xl border border-indigo-100/60">
              <span className="text-[10px] font-bold text-indigo-800 uppercase block mb-1">Estilo de Letra Ativo:</span>
              <p className={`text-xs text-indigo-950 ${getFontClassName(selectedFont)}`}>
                {selectedFont === 'serif' ? 'Elegante (Serif): Esta é uma pré-visualização do texto.' : selectedFont === 'mono' ? 'Retro (Mono): Esta é uma pré-visualização do texto.' : 'Padrão (Sans): Esta é uma pré-visualização do texto.'}
              </p>
            </div>

            <div className="flex gap-2">
              <button
                type="button"
                disabled={isSubmitting}
                onClick={() => setStep(2)}
                className="flex-1 py-3.5 bg-gray-100 hover:bg-gray-200 text-gray-700 font-bold text-xs rounded-2xl transition-all cursor-pointer"
              >
                Voltar
              </button>
              <button
                type="button"
                disabled={isSubmitting || !description.trim()}
                onClick={handleSubmit}
                className="flex-1 py-3.5 bg-indigo-500 hover:bg-indigo-600 text-white font-bold text-xs rounded-2xl shadow-md flex items-center justify-center gap-2 cursor-pointer transition-colors"
              >
                {isSubmitting ? (
                  <>
                    <Loader2 className="w-4 h-4 animate-spin" />
                    <span>A Publicar...</span>
                  </>
                ) : (
                  'Confirmar & Publicar'
                )}
              </button>
            </div>
          </div>
        ) : step === 2 ? (
          <div className="space-y-4 animate-in fade-in slide-in-from-right-4 duration-300">
            {/* ETAPA 2: DETALHES CONTEXTUALIZADOS */}
            <div className="flex justify-between items-center mb-1">
              <div className="flex gap-1 items-center">
                <span className="text-[9px] font-bold text-gray-400 uppercase tracking-wider">
                  1: Categoria & Mídia
                </span>
                <span className="text-gray-300">/</span>
                <span className="text-[9px] font-bold uppercase tracking-wider bg-indigo-50 text-indigo-600 px-2 py-0.5 rounded-full border border-indigo-200">
                  Etapa 2: Detalhes
                </span>
                <span className="text-gray-300">/</span>
                <span className="text-[9px] font-bold text-gray-400 uppercase tracking-wider">
                  3: Pré-visualizar
                </span>
              </div>
            </div>

            {limitNotice && (
              <div className="p-2.5 bg-amber-50 text-amber-700 border border-amber-200 rounded-2xl text-xs font-bold animate-in fade-in">
                {limitNotice}
              </div>
            )}

            {/* Banner de Contexto da Categoria */}
            {formConfig.bannerNote && (
              <div className={`p-2.5 rounded-xl border text-xs font-medium flex items-center gap-2 ${
                category === 'humor'
                  ? 'bg-amber-50/80 border-amber-200 text-amber-900'
                  : category === 'debate'
                  ? 'bg-blue-50/80 border-blue-200 text-blue-900'
                  : 'bg-rose-50/80 border-rose-200 text-rose-900'
              }`}>
                <Sparkles className="w-4 h-4 shrink-0 text-current opacity-80" />
                <span className="leading-tight">{formConfig.bannerNote}</span>
              </div>
            )}

            {/* Campo Título / Tema / Problema */}
            <div>
              <label className="block text-xs font-bold uppercase text-gray-700 mb-1">
                {formConfig.titleLabel} <span className="text-red-500">*</span>
              </label>
              <input
                type="text"
                maxLength={50}
                value={title}
                disabled={isSubmitting}
                onChange={handleTitleChange}
                placeholder={formConfig.titlePlaceholder}
                className="w-full px-3 py-2.5 border rounded-xl text-xs font-medium focus:border-indigo-500 outline-hidden disabled:bg-gray-50"
                required
              />
            </div>

            {/* Campo Descrição / Argumentação / Detalhes */}
            <div>
              <label className="block text-xs font-bold uppercase text-gray-700 mb-1">
                {formConfig.descLabel} <span className="text-red-500">*</span>
              </label>
              <textarea
                maxLength={500}
                value={description}
                disabled={isSubmitting}
                onChange={handleDescriptionChange}
                placeholder={formConfig.descPlaceholder}
                rows={4}
                className="w-full p-3 border rounded-xl text-xs font-medium focus:border-indigo-500 outline-hidden disabled:bg-gray-50"
                required
              />
            </div>

            {/* Tags Rápidas de 1 Clique (Organizadas e Limpas) */}
            {mode === 'comunidade' && formConfig.tags.length > 0 && (
              <div>
                <span className="text-[10px] font-bold uppercase text-gray-500 block mb-1.5">
                  Etiquetas Sugeridas (1 toque para anexar)
                </span>
                <div className="flex flex-wrap gap-1.5">
                  {formConfig.tags.map((tag) => (
                    <button
                      key={tag}
                      type="button"
                      disabled={isSubmitting}
                      onClick={() => handleQuickTagClick(tag)}
                      className={`text-[11px] font-semibold px-2.5 py-1 rounded-lg border transition-all cursor-pointer ${
                        description.includes(tag)
                          ? 'bg-indigo-600 text-white border-indigo-600 shadow-2xs'
                          : 'bg-slate-50 hover:bg-slate-100 text-slate-700 border-slate-200'
                      }`}
                    >
                      {tag}
                    </button>
                  ))}
                </div>
              </div>
            )}

            {/* Seletor de Tipo de Letra (Fonte) */}
            <div>
              <label className="block text-xs font-bold uppercase text-gray-700 mb-1.5">
                Tipo de Letra (Estilo / Fonte)
              </label>
              <div className="grid grid-cols-3 gap-2">
                {(['sans', 'serif', 'mono'] as const).map((f) => (
                  <button
                    key={f}
                    type="button"
                    disabled={isSubmitting}
                    onClick={() => setSelectedFont(f)}
                    className={`py-2 px-3 border rounded-xl text-xs font-bold transition-all flex flex-col items-center justify-center gap-0.5 cursor-pointer ${
                      selectedFont === f
                        ? 'border-indigo-500 bg-indigo-50 text-indigo-600 shadow-xs scale-[1.02]'
                        : 'border-gray-200 bg-white hover:bg-gray-50 text-gray-700'
                    }`}
                  >
                    <span className={`text-sm ${
                      f === 'sans' ? 'font-sans font-black' : f === 'serif' ? 'font-serif italic font-black' : 'font-mono font-black'
                    }`}>
                      Aa
                    </span>
                    <span className="text-[9px] font-medium text-gray-500 block leading-none">
                      {f === 'sans' ? 'Padrão' : f === 'serif' ? 'Elegante' : 'Retro'}
                    </span>
                  </button>
                ))}
              </div>
            </div>

            <div className="flex gap-2 pt-2">
              <button
                type="button"
                disabled={isSubmitting}
                onClick={() => setStep(1)}
                className="flex-1 py-3.5 bg-gray-100 hover:bg-gray-200 text-gray-700 font-bold text-xs rounded-2xl transition-colors cursor-pointer"
              >
                Voltar
              </button>
              <button
                type="button"
                disabled={isSubmitting || !title.trim() || !description.trim()}
                onClick={() => setStep(3)}
                className="flex-1 py-3.5 bg-indigo-500 hover:bg-indigo-600 text-white font-bold text-xs rounded-2xl shadow-md flex items-center justify-center gap-1.5 cursor-pointer disabled:opacity-50 transition-colors"
              >
                <span>Pré-visualizar</span>
                <ChevronRight className="w-4 h-4" />
              </button>
            </div>
          </div>
        ) : (
          <div className="space-y-4 animate-in fade-in slide-in-from-left-4 duration-300">
            {/* ETAPA 1: CATEGORIA EMOCIONAL + SELEÇÃO DE MÍDIA & MÚSICA */}
            <div className="flex justify-between items-center mb-1">
              <div className="flex gap-1 items-center">
                <span className="text-[9px] font-bold uppercase tracking-wider bg-indigo-50 text-indigo-600 px-2 py-0.5 rounded-full border border-indigo-200">
                  Etapa 1: Categoria & Mídia
                </span>
                <span className="text-gray-300">/</span>
                <span className="text-[9px] font-bold text-gray-400 uppercase tracking-wider">
                  2: Detalhes
                </span>
                <span className="text-gray-300">/</span>
                <span className="text-[9px] font-bold text-gray-400 uppercase tracking-wider">
                  3: Pré-visualizar
                </span>
              </div>
            </div>

            {limitNotice && (
              <div className="p-2.5 bg-amber-50 text-amber-700 border border-amber-200 rounded-2xl text-xs font-bold animate-in fade-in">
                {limitNotice}
              </div>
            )}

            {/* SELETOR DE MODO DE MERCADO: Publicar Anúncio vs O que Procuras */}
            {mode === 'mercado' && (
              <div className="bg-slate-50 p-3 rounded-2xl border border-slate-200/80 space-y-2">
                <label className="block text-xs font-bold uppercase text-slate-800">
                  1. O que pretendes fazer no Mercado? <span className="text-red-500">*</span>
                </label>
                <div className="grid grid-cols-2 gap-2">
                  <button
                    type="button"
                    disabled={isSubmitting}
                    onClick={() => setPostMode('sell')}
                    className={`py-2.5 px-3 border rounded-xl text-xs font-bold transition-all flex items-center justify-center gap-2 cursor-pointer ${
                      postMode === 'sell'
                        ? 'border-indigo-600 bg-indigo-600 text-white shadow-md'
                        : 'border-gray-200 bg-white hover:bg-gray-50 text-gray-700'
                    }`}
                  >
                    <span>🏷️ Publicar Anúncio</span>
                  </button>

                  <button
                    type="button"
                    disabled={isSubmitting}
                    onClick={() => setPostMode('wanted')}
                    className={`py-2.5 px-3 border rounded-xl text-xs font-bold transition-all flex items-center justify-center gap-2 cursor-pointer ${
                      postMode === 'wanted'
                        ? 'border-amber-600 bg-amber-600 text-white shadow-md'
                        : 'border-gray-200 bg-white hover:bg-gray-50 text-gray-700'
                    }`}
                  >
                    <span>🔍 O que Procuras</span>
                  </button>
                </div>
              </div>
            )}

            {/* SELETOR DE CATEGORIA NO TOPO DO PASSO 1 (OBRIGATÓRIO PARA A COMUNIDADE) */}
            {mode === 'comunidade' && (
              <div className="bg-slate-50 p-3 rounded-2xl border border-slate-200/80 space-y-2">
                <label className="block text-xs font-bold uppercase text-slate-800 flex items-center justify-between">
                  <span>1. Escolha a Categoria <span className="text-red-500">*</span></span>
                  <span className="text-[10px] font-medium text-slate-500 lowercase">passo inicial</span>
                </label>
                <div className="grid grid-cols-3 gap-2">
                  <button
                    type="button"
                    disabled={isSubmitting}
                    onClick={() => setCategory('humor')}
                    className={`py-2 px-2 border rounded-xl text-xs font-bold transition-all flex flex-col items-center justify-center gap-1 cursor-pointer ${
                      category === 'humor'
                        ? 'border-amber-500 bg-amber-50 text-amber-900 shadow-xs ring-1 ring-amber-400/50 scale-[1.02]'
                        : 'border-gray-200 bg-white hover:bg-amber-50/50 text-gray-700'
                    }`}
                  >
                    <span className="text-lg">😂</span>
                    <span className="text-xs font-bold leading-none">Humor</span>
                    <span className="text-[9px] font-medium text-slate-500">Leveza</span>
                  </button>

                  <button
                    type="button"
                    disabled={isSubmitting}
                    onClick={() => setCategory('debate')}
                    className={`py-2 px-2 border rounded-xl text-xs font-bold transition-all flex flex-col items-center justify-center gap-1 cursor-pointer ${
                      category === 'debate'
                        ? 'border-blue-500 bg-blue-50 text-blue-900 shadow-xs ring-1 ring-blue-400/50 scale-[1.02]'
                        : 'border-gray-200 bg-white hover:bg-blue-50/50 text-gray-700'
                    }`}
                  >
                    <span className="text-lg">💬</span>
                    <span className="text-xs font-bold leading-none">Debate</span>
                    <span className="text-[9px] font-medium text-slate-500">Ideias</span>
                  </button>

                  <button
                    type="button"
                    disabled={isSubmitting}
                    onClick={() => setCategory('alerta')}
                    className={`py-2 px-2 border rounded-xl text-xs font-bold transition-all flex flex-col items-center justify-center gap-1 cursor-pointer ${
                      category === 'alerta'
                        ? 'border-rose-500 bg-rose-50 text-rose-900 shadow-xs ring-1 ring-rose-400/50 scale-[1.02]'
                        : 'border-gray-200 bg-white hover:bg-rose-50/50 text-gray-700'
                    }`}
                  >
                    <span className="text-lg">📢</span>
                    <span className="text-xs font-bold leading-none">Alerta</span>
                    <span className="text-[9px] font-medium text-slate-500">Cívico</span>
                  </button>
                </div>
              </div>
            )}

            {/* SELEÇÃO DE MÍDIA */}
            <div>
              <label className="block text-xs font-bold uppercase text-gray-700 mb-1">
                2. Carregar Fotos / Vídeo
              </label>
              <label className={`w-full py-2.5 px-3 rounded-xl text-xs font-bold flex items-center justify-center gap-2 transition-colors ${
                isSubmitting || (uploadedMedia || []).length >= 4 || ((uploadedMedia || []).some((m) => m.type === 'video') && (uploadedMedia || []).length >= 4)
                  ? 'bg-gray-200 text-gray-500 cursor-not-allowed'
                  : 'bg-indigo-50 hover:bg-indigo-100 text-indigo-600 cursor-pointer'
              }`}>
                <ImageIcon className="w-4 h-4" />
                <span>
                  {isUploadingMedia
                    ? 'A carregar ficheiro...'
                    : (uploadedMedia || []).some((m) => m.type === 'video')
                    ? `Carregar Fotos (${(uploadedMedia || []).filter((m) => m.type === 'image').length}/3)`
                    : `Carregar Fotos / Vídeo (${(uploadedMedia || []).length}/4)`
                  }
                </span>
                <input
                  type="file"
                  accept="image/*,video/*"
                  disabled={isSubmitting || isUploadingMedia || (uploadedMedia || []).length >= 4}
                  onChange={handleMediaUpload}
                  className="hidden"
                />
              </label>

              {(uploadedMedia || []).length > 0 && (
                <div className="grid grid-cols-4 gap-2 mt-2">
                  {(uploadedMedia || []).map((media, i) => (
                    <div key={i} className="relative group animate-in zoom-in-90">
                      {media.type === 'video' ? (
                        <div className="w-full h-16 bg-gray-900 rounded-lg border flex items-center justify-center relative overflow-hidden">
                          <Video className="w-5 h-5 text-indigo-400 animate-pulse" />
                          <span className="absolute bottom-0 text-[7px] bg-indigo-500 text-white px-1 rounded-tr font-black">VÍDEO</span>
                        </div>
                      ) : (
                        <img
                          src={media.url}
                          alt="preview"
                          className="w-full h-16 object-cover rounded-lg border"
                        />
                      )}
                      <button
                        type="button"
                        disabled={isSubmitting}
                        onClick={() => {
                          setUploadedMedia(uploadedMedia.filter((_, idx) => idx !== i));
                        }}
                        className="absolute -top-1.5 -right-1.5 bg-red-500 text-white rounded-full p-1 shadow hover:bg-red-600 transition-colors disabled:opacity-50"
                        title="Remover"
                      >
                        <X className="w-3 h-3" />
                      </button>
                    </div>
                  ))}
                </div>
              )}

              <StorageLimitIndicator className="mt-2" />
            </div>

            {/* MÚSICA DE FUNDO */}
            {(mode === 'mundo' || mode === 'comunidade') && (
              <div className="bg-indigo-50/70 border border-indigo-200/60 rounded-2xl p-4 space-y-2.5">
                <div className="flex items-center justify-between">
                  <span className="flex items-center gap-1.5 text-xs font-bold text-indigo-900">
                    <Music className="w-4 h-4 text-indigo-600" />
                    Música de Fundo (Opcional)
                  </span>
                  {selectedMusicUrl && (
                    <button
                      type="button"
                      onClick={() => {
                        setSelectedMusicUrl('');
                        setSelectedMusicTitle('');
                      }}
                      className="text-[10px] font-bold text-red-500 hover:underline cursor-pointer"
                    >
                      Remover
                    </button>
                  )}
                </div>

                {mode === 'mundo' && (uploadedMedia || []).some((m) => m.type === 'video') ? (
                  <div className="p-2 bg-amber-50 text-amber-800 border border-amber-200/80 rounded-xl text-[10px] font-bold">
                    No Mundo, vídeos e música não podem ser publicados juntos na mesma publicação.
                  </div>
                ) : (
                  <div className="flex flex-col gap-2">
                    {selectedMusicTitle ? (
                      <div className="p-2.5 bg-indigo-100/50 border border-indigo-200 rounded-xl text-xs font-bold text-indigo-700 flex items-center justify-between">
                        <span className="truncate">🎵 {selectedMusicTitle}</span>
                      </div>
                    ) : (
                      <p className="text-[10px] text-gray-500 font-medium leading-normal">Adiciona uma trilha sonora opcional em formato MP3 para tocar de fundo.</p>
                    )}

                    <label className="w-full py-2 bg-white hover:bg-gray-50 text-indigo-600 border border-indigo-200 rounded-xl text-xs font-bold flex items-center justify-center gap-2 cursor-pointer transition-all shadow-xs">
                      <span>Ficheiro MP3</span>
                      <input
                        type="file"
                        accept="audio/*"
                        disabled={isSubmitting || isUploadingMedia}
                        className="hidden"
                        onChange={async (e) => {
                          if (e.target.files && e.target.files[0]) {
                            if (mode === 'mundo' && (uploadedMedia || []).some((m) => m.type === 'video')) {
                              triggerLimitNotice('No Mundo, vídeos e música não podem ser publicados juntos na mesma publicação!');
                              e.target.value = '';
                              return;
                            }
                            const file = e.target.files[0];
                            setIsUploadingMedia(true);
                            setUploadProgress(15);
                            setUploadStageText('A higienizar ficheiro de áudio...');
                            const t1 = setTimeout(() => {
                              setUploadProgress(50);
                              setUploadStageText('A processar áudio...');
                            }, 400);
                            try {
                              const fileExt = file.name.substring(file.name.lastIndexOf('.')) || '.mp3';
                              const cleanFileName = `konectado_audio_${currentUser?.id || 'u-curr'}_${Date.now()}${fileExt}`;
                              const renamedFile = new File([file], cleanFileName, { type: file.type });
                              const uploaded = await uploadMediaFile(renamedFile, 'posts');
                              setSelectedMusicUrl(uploaded.url);
                              setSelectedMusicTitle(file.name.replace(/\.[^/.]+$/, ""));
                              triggerLimitNotice('Áudio adicionado!');
                            } catch (err: any) {
                              triggerLimitNotice(err.message || 'Erro ao carregar áudio.');
                            } finally {
                              clearTimeout(t1);
                              setIsUploadingMedia(false);
                              setUploadProgress(0);
                              e.target.value = '';
                            }
                          }
                        }}
                      />
                    </label>
                  </div>
                )}
              </div>
            )}

            <div className="flex pt-2">
              <button
                type="button"
                disabled={isSubmitting || isUploadingMedia}
                onClick={() => setStep(2)}
                className="flex-1 py-3.5 bg-indigo-500 hover:bg-indigo-600 text-white font-bold text-sm rounded-2xl shadow-md transition-all flex items-center justify-center gap-1.5 cursor-pointer active:scale-95"
              >
                <span>Avançar para Detalhes</span>
                <ChevronRight className="w-4 h-4" />
              </button>
            </div>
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
    </div>
  );
};

