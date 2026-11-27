import { apiFetch } from "../utils/api";
import React, { useState, useEffect, useRef } from 'react';
import { useSearchParams, useNavigate } from 'react-router-dom';
import {
  Search,
  Bookmark,
  Settings,
  Plus,
  Phone,
  Video,
  MoreVertical,
  Paperclip,
  Send,
  X,
  Trash2,
  Star,
  Mic,
  Square,
  FileText,
  Image as ImageIcon,
  Clock,
  ArrowLeft,
  Camera,
  Globe,
  Filter,
  ChevronDown,
  CornerDownRight,
  Edit3,
  Loader2,
  Maximize2,
  Download
} from 'lucide-react';
import { VideoTrimmerModal } from '../components/common/VideoTrimmerModal';
import { AudioTrimmerModal } from '../components/common/AudioTrimmerModal';
import { Conversation, Message, User, Connection, ReactionType } from '../types';

import { compressImage } from '../utils/imageCompressor';
import { uploadMediaFile } from '../utils/mediaUploader';
import { SeedImage } from '../components/common/SeedImage';
import { AudioWaveformPlayer } from '../components/common/AudioWaveformPlayer';
import { getPosterFromSeed } from '../utils/seedGenerator';
import { isSeedProfile } from '../utils/seedProfile';
import { AuthorProfileModal } from '../components/feed/AuthorProfileModal';
import { useAppStore } from '../store';
import { useChat } from '../hooks/useChat';
import { useConnections } from '../hooks/useConnections';

interface ConversasHubPageProps {
  currentUser: User | null;
  onUpdateUser?: (user: User) => void;
  onInitiateVoiceCall: (contact: {
    id: string;
    name: string;
    phone: string;
    location: string;
    avatar?: string;
    callType?: 'voz' | 'video';
  }) => void;
  directChatUser?: { name: string; avatar: string; phone: string } | null;
  onClearDirectChatUser?: () => void;
  showPlusModal?: boolean;
  onClosePlusModal?: () => void;
  externalSearchQuery?: string;
}

export const ConversasHubPage: React.FC<ConversasHubPageProps> = ({
  currentUser,
  onUpdateUser,
  onInitiateVoiceCall,
  directChatUser: propsDirectChatUser,
  onClearDirectChatUser,
  showPlusModal,
  onClosePlusModal,
  externalSearchQuery
}) => {
  const globalSearchQuery = useAppStore((state) => state.searchQuery);
  const storeDirectChatUser = useAppStore((state) => state.directChatUser);
  const setStoreDirectChatUser = useAppStore((state) => state.setDirectChatUser);

  const [searchParams] = useSearchParams();
  const navigate = useNavigate();
  const urlUserId = searchParams.get('userId');

  useEffect(() => {
    if (urlUserId && currentUser) {
      apiFetch(`/api/users/${urlUserId}`)
        .then((res) => res.json())
        .then((data) => {
          if (data && data.id) {
            setStoreDirectChatUser({
              id: data.id,
              name: data.fullName || data.full_name || 'Utilizador',
              avatar: data.profilePhotoUrl || data.profile_photo_url || '',
              phone: data.phone || ''
            });
          } else {
            setStoreDirectChatUser({ id: urlUserId, name: 'Utilizador', avatar: '', phone: '' });
          }
        })
        .catch(() => {
          setStoreDirectChatUser({ id: urlUserId, name: 'Utilizador', avatar: '', phone: '' });
        });
    }
  }, [urlUserId, currentUser, setStoreDirectChatUser]);

  const directChatUser = propsDirectChatUser !== undefined ? propsDirectChatUser : storeDirectChatUser;

  const {
    conversations,
    updateConversations,
    deleteConversation,
    messages,
    activeConversation,
    setActiveConversation,
    sendMessage,
    openDirectChat,
    editMessage,
    deleteMessage,
    reactToMessage,
    isLoading: isChatLoading
  } = useChat({
    currentUser,
    directChatUser,
    onClearDirectChatUser,
    onInitiateVoiceCall
  });

  const { connections } = useConnections();

  // Page menu transition simulator
  const [isTransitioning, setIsTransitioning] = useState(true);

  useEffect(() => {
    setIsTransitioning(true);
    const timer = setTimeout(() => setIsTransitioning(false), 350);
    return () => clearTimeout(timer);
  }, []);

  const loadingTab = useAppStore((state) => state.loadingTab);
  const setLoadingTab = useAppStore((state) => state.setLoadingTab);
  const showSkeleton = (isChatLoading && !activeConversation) || isTransitioning || loadingTab === 'conversas';

  useEffect(() => {
    if (!isChatLoading && !isTransitioning && loadingTab === 'conversas') {
      setLoadingTab(null);
    }
  }, [isChatLoading, isTransitioning, loadingTab, setLoadingTab]);

  // Active Chat Screen
  const [msgInputText, setMsgInputText] = useState('');
  const [chatBgColor, setChatBgColor] = useState('bg-gray-50');

  // Interactive Message States (CRUD, long press reactions, reply)
  const [openMenuMsgId, setOpenMenuMsgId] = useState<string | null>(null);
  const [editingMsgId, setEditingMsgId] = useState<string | null>(null);
  const [replyingToMsg, setReplyingToMsg] = useState<Message | null>(null);
  const [activeReactionPickerMsgId, setActiveReactionPickerMsgId] = useState<string | null>(null);
  const [previewMedia, setPreviewMedia] = useState<{ url: string; isVideo?: boolean; seed?: any } | null>(null);

  // Filters
  const [searchQuery, setSearchQuery] = useState(externalSearchQuery !== undefined ? externalSearchQuery : globalSearchQuery);

  useEffect(() => {
    setSearchQuery(externalSearchQuery !== undefined ? externalSearchQuery : globalSearchQuery);
  }, [externalSearchQuery, globalSearchQuery]);
  const [activeSubTab, setActiveSubTab] = useState<'todos' | 'conexoes' | 'mercado' | 'comunidade'>('todos');
  const [isOnlineOnly, setIsOnlineOnly] = useState(false);
  const [showFilterDropdown, setShowFilterDropdown] = useState(false);
  const [showGearMenu, setShowGearMenu] = useState(false);
  const filterDropdownRef = useRef<HTMLDivElement | null>(null);

  useEffect(() => {
    const handleClickOutside = (event: Event) => {
      const target = event.target as HTMLElement;
      if (!target) return;

      if (filterDropdownRef.current && !filterDropdownRef.current.contains(target)) {
        setShowFilterDropdown(false);
      }

      // Close message reaction picker and 3-dots menu on click/touch outside
      if (!target.closest('.chat-reaction-picker')) {
        setActiveReactionPickerMsgId(null);
      }
      if (!target.closest('.chat-message-menu')) {
        setOpenMenuMsgId(null);
      }
    };
    document.addEventListener('mousedown', handleClickOutside);
    document.addEventListener('touchstart', handleClickOutside);
    return () => {
      document.removeEventListener('mousedown', handleClickOutside);
      document.removeEventListener('touchstart', handleClickOutside);
    };
  }, []);

  const handleSavePreference = async (type: string, value: string) => {
    if (!currentUser) return;
    try {
      const response = await apiFetch('/api/user/preferences', {
        method: 'PUT',
        headers: {
          'Content-Type': 'application/json'
        },
        body: JSON.stringify({
          userId: currentUser?.id,
          phone: currentUser?.phone,
          chat_background_type: type,
          chat_background_value: value
        })
      });
      const data = await response.json();
      if (data.status === 'success' && data.user && onUpdateUser) {
        onUpdateUser(data.user);
      }
    } catch (err) {
      console.error('Error saving chat preference:', err);
    }
  };

  const handleSavePlatformBg = async (value: string) => {
    if (!currentUser) return;
    try {
      const response = await apiFetch('/api/user/preferences', {
        method: 'PUT',
        headers: {
          'Content-Type': 'application/json'
        },
        body: JSON.stringify({
          userId: currentUser?.id,
          phone: currentUser?.phone,
          platform_background: value
        })
      });
      const data = await response.json();
      if (data.status === 'success' && data.user && onUpdateUser) {
        onUpdateUser(data.user);
      }
    } catch (err) {
      console.error('Error saving platform background preference:', err);
    }
  };

  const handleCompressAndUpload = (e: React.ChangeEvent<HTMLInputElement>) => {
    const file = e.target.files?.[0];
    if (!file) return;

    const reader = new FileReader();
    reader.onload = (event) => {
      const img = new Image();
      img.onload = () => {
        const canvas = document.createElement('canvas');
        let width = img.width;
        let height = img.height;

        if (width > 1200) {
          height = Math.round((height * 1200) / width);
          width = 1200;
        }

        canvas.width = width;
        canvas.height = height;
        const ctx = canvas.getContext('2d');
        if (ctx) {
          ctx.drawImage(img, 0, 0, width, height);
          const compressedBase64 = canvas.toDataURL('image/jpeg', 0.8);
          handleSavePreference('image', compressedBase64);
        }
      };
      img.src = event.target?.result as string;
    };
    reader.readAsDataURL(file);
  };

  // New Chat / Call Modal
  const [showNewActionModal, setShowNewActionModal] = useState(false);
  const [actionType, setActionType] = useState<'mensagem' | 'ligar' | null>(null);
  const [selectedCallContact, setSelectedCallContact] = useState<{
    id: string;
    name: string;
    phone: string;
    location: string;
    avatar?: string;
  } | null>(null);
  const [contactSearchQuery, setContactSearchQuery] = useState('');

  const handleCloseModal = () => {
    setShowNewActionModal(false);
    setActionType(null);
    setSelectedCallContact(null);
    setContactSearchQuery('');
    if (onClosePlusModal) onClosePlusModal();
  };

  // 3-Dots Popup
  const [selectedConvForMenu, setSelectedConvForMenu] = useState<Conversation | null>(null);
  const [selectedAuthorModal, setSelectedAuthorModal] = useState<any>(null);

  useEffect(() => {
    
  }, []);

  const unreadConexoesCount = conversations.filter(c => c.type === 'direct').reduce((acc, c) => acc + (c.unreadCount || 0), 0);
  const unreadMercadoCount = conversations.filter(c => c.type === 'market').reduce((acc, c) => acc + (c.unreadCount || 0), 0);
  const unreadComunidadeCount = conversations.filter(c => c.type === 'community').reduce((acc, c) => acc + (c.unreadCount || 0), 0);

  const [activeConvPerTab, setActiveConvPerTab] = useState<Record<'conexoes' | 'mercado' | 'comunidade', Conversation | null>>({
    conexoes: null,
    mercado: null,
    comunidade: null
  });

  useEffect(() => {
    if (activeConversation && activeSubTab !== 'todos') {
      setActiveConvPerTab(prev => ({
        ...prev,
        [activeSubTab]: activeConversation
      }));
    }
  }, [activeConversation, activeSubTab]);

  const handleSelectSubTab = (tab: 'todos' | 'conexoes' | 'mercado' | 'comunidade') => {
    if (activeSubTab !== 'todos') {
      setActiveConvPerTab(prev => ({
        ...prev,
        [activeSubTab]: activeConversation
      }));
    }

    setActiveSubTab(tab);

    if (tab !== 'todos' && activeConvPerTab[tab]) {
      setActiveConversation(activeConvPerTab[tab]);
    } else {
      setActiveConversation(null);
    }

    const updated = conversations.map(c => {
      if (tab === 'conexoes' && c.type === 'direct') return { ...c, unreadCount: 0 };
      if (tab === 'mercado' && c.type === 'market') return { ...c, unreadCount: 0 };
      if (tab === 'comunidade' && c.type === 'community') return { ...c, unreadCount: 0 };
      return c;
    });
    updateConversations(updated);
  };

  const hasActiveInTab = (tab: 'conexoes' | 'mercado' | 'comunidade') => {
    if (activeSubTab === tab) return false;
    if (activeConversation) {
      if (tab === 'conexoes' && activeConversation.type === 'direct') return true;
      if (tab === 'mercado' && activeConversation.type === 'market') return true;
      if (tab === 'comunidade' && activeConversation.type === 'community') return true;
    }
    return activeConvPerTab[tab] !== null;
  };

  const reactionsList: { type: ReactionType; icon: string; label: string }[] = [
    { type: 'adorei', icon: '❤️', label: 'Adorei' },
    { type: 'sorriso', icon: '😊', label: 'Sorriso' },
    { type: 'raiva', icon: '🤬', label: 'Raiva' },
    { type: 'odio', icon: '😠', label: 'Ódio' }
  ];

  const createMessageLongPressHandler = (messageId: string) => {
    let timer: any = null;
    const start = (e: any) => {
      if (!currentUser) return; // Visitors cannot react
      if (timer) clearTimeout(timer);
      timer = setTimeout(() => {
        setActiveReactionPickerMsgId(messageId);
      }, 450); // Slightly faster touch-hold for better responsiveness
    };
    const clear = (e: any) => {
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
      onTouchEnd: clear,
      onContextMenu: (e: React.MouseEvent) => {
        if (currentUser) {
          e.preventDefault();
          setActiveReactionPickerMsgId(messageId);
        }
      }
    };
  };

  // Filter Conversations
  const filteredConversations = conversations.filter((c) => {
    if (searchQuery.trim()) {
      const q = searchQuery.toLowerCase();
      const matchName = Object.values(c.participantNames || {}).some((n) =>
        String(n).toLowerCase().includes(q)
      );
      if (!matchName) return false;
    }

    if (activeSubTab === 'conexoes' && c.type !== 'direct') return false;
    if (activeSubTab === 'comunidade' && c.type !== 'community') return false;
    if (activeSubTab === 'mercado' && c.type !== 'market') return false;

    if (isOnlineOnly) {
      if (c.isOnline === false) return false;
    }

    return true;
  }).sort((a, b) => {
    const timeA = new Date(a.lastMessageTime || 0).getTime();
    const timeB = new Date(b.lastMessageTime || 0).getTime();
    return timeB - timeA;
  });

  // Active Chat Messages
  const activeMessages = activeConversation
    ? messages.filter((m) => m.conversationId === activeConversation.id)
    : [];

  const [isUploadingFile, setIsUploadingFile] = useState(false);
  const [uploadingStatusText, setUploadingStatusText] = useState('A processar...');
  const [pendingVideoFile, setPendingVideoFile] = useState<File | null>(null);
  const [pendingAudioFile, setPendingAudioFile] = useState<File | null>(null);

  // Audio Recording States & Refs
  const [isRecording, setIsRecording] = useState(false);
  const [recordingDuration, setRecordingDuration] = useState(0);
  const mediaRecorderRef = useRef<MediaRecorder | null>(null);
  const audioChunksRef = useRef<Blob[]>([]);
  const recordingIntervalRef = useRef<any>(null);
  const streamRef = useRef<MediaStream | null>(null);

  useEffect(() => {
    return () => {
      if (recordingIntervalRef.current) clearInterval(recordingIntervalRef.current);
      if (streamRef.current) {
        streamRef.current.getTracks().forEach((track) => track.stop());
      }
    };
  }, []);

  const stopAudioRecording = () => {
    if (recordingIntervalRef.current) {
      clearInterval(recordingIntervalRef.current);
      recordingIntervalRef.current = null;
    }
    if (mediaRecorderRef.current && mediaRecorderRef.current.state !== 'inactive') {
      mediaRecorderRef.current.stop();
    }
    setIsRecording(false);
  };

  const startAudioRecording = async () => {
    if (!navigator.mediaDevices || !navigator.mediaDevices.getUserMedia) {
      alert('Gravação de áudio não suportada ou não permitida neste navegador.');
      return;
    }

    try {
      const stream = await navigator.mediaDevices.getUserMedia({ audio: true });
      streamRef.current = stream;
      audioChunksRef.current = [];
      
      // Compress recording by specifying low bits/sec
      const options = { audioBitsPerSecond: 16000 };
      let recorder: MediaRecorder;
      try {
        recorder = new MediaRecorder(stream, options);
      } catch (err) {
        recorder = new MediaRecorder(stream);
      }

      mediaRecorderRef.current = recorder;

      recorder.ondataavailable = (event) => {
        if (event.data && event.data.size > 0) {
          audioChunksRef.current.push(event.data);
        }
      };

      recorder.onstop = async () => {
        const audioBlob = new Blob(audioChunksRef.current, { type: 'audio/webm' });
        // Compression happened in encoding, let's upload the audio file
        const audioFile = new File([audioBlob], `audio_${Date.now()}.webm`, { type: 'audio/webm' });
        
        setUploadingStatusText('A processar gravação de voz...');
        setIsUploadingFile(true);
        try {
          const uploadRes = await uploadMediaFile(audioFile, 'messages');
          if (!uploadRes.url || uploadRes.url.startsWith('data:')) {
            throw new Error('Upload devolveu um formato inválido (Base64).');
          }
          const seedData = uploadRes.seed
            ? [{ seed: uploadRes.seed, width: uploadRes.width, height: uploadRes.height, type: uploadRes.type }]
            : [];
          const storagePath = uploadRes.storagePath ? [uploadRes.storagePath] : [];

          handleSendMessage(undefined, seedData, storagePath, uploadRes.url);
        } catch (uploadErr: any) {
          console.error('Erro ao enviar áudio:', uploadErr);
          alert(uploadErr.message || 'Erro ao carregar gravação. Tente novamente.');
        } finally {
          setIsUploadingFile(false);
        }

        // Clean up media stream tracks
        if (streamRef.current) {
          streamRef.current.getTracks().forEach((track) => track.stop());
          streamRef.current = null;
        }
      };

      recorder.start(200); // 200ms timeslices for stream
      setIsRecording(true);
      setRecordingDuration(0);

      if (recordingIntervalRef.current) clearInterval(recordingIntervalRef.current);
      recordingIntervalRef.current = setInterval(() => {
        setRecordingDuration((prev) => {
          if (prev >= 119) { // Max 2 minutes (120 seconds)
            stopAudioRecording();
            return 120;
          }
          return prev + 1;
        });
      }, 1000);

    } catch (err: any) {
      console.error('Erro ao aceder ao microfone:', err);
      alert('Não foi possível aceder ao microfone. Verifique as permissões.');
    }
  };

  const cancelAudioRecording = () => {
    if (recordingIntervalRef.current) {
      clearInterval(recordingIntervalRef.current);
      recordingIntervalRef.current = null;
    }
    if (mediaRecorderRef.current) {
      // clear standard stop handler so we don't upload
      mediaRecorderRef.current.onstop = () => {
        if (streamRef.current) {
          streamRef.current.getTracks().forEach((track) => track.stop());
          streamRef.current = null;
        }
      };
      if (mediaRecorderRef.current.state !== 'inactive') {
        mediaRecorderRef.current.stop();
      }
    }
    setIsRecording(false);
    setRecordingDuration(0);
  };

  // Send Message in Active Chat
  const handleSendMessage = (imageUrl?: string, mediaSeeds?: any[], storagePaths?: string[], audioUrl?: string) => {
    if (!currentUser) {
      navigate('/login');
      return;
    }
    console.log('Attempting to send message. activeConversation:', activeConversation);
    if (!activeConversation) {
      console.log('handleSendMessage: activeConversation is null, returning.');
      return;
    }
    if (!msgInputText.trim() && !imageUrl && !audioUrl) {
      console.log('handleSendMessage: no text, image, video or audio, returning.');
      return;
    }

    if (editingMsgId) {
      editMessage(editingMsgId, msgInputText.trim());
      setEditingMsgId(null);
    } else {
      let finalMsgText = msgInputText.trim();
      if (replyingToMsg) {
        finalMsgText = `↳ Resposta a @${replyingToMsg.senderName}: "${replyingToMsg.text || '[Anexo de Mídia]'}"\n${finalMsgText}`;
        setReplyingToMsg(null);
      }
      sendMessage(finalMsgText, imageUrl, audioUrl, mediaSeeds, storagePaths);
    }
    setMsgInputText('');
  };

  // Media Attachment Upload (Image, Video, Audio)
  const handleAttachImage = async (e: React.ChangeEvent<HTMLInputElement>) => {
    if (e.target.files && e.target.files[0]) {
      const file = e.target.files[0];
      if (file.type.startsWith('video/')) {
        if (file.size > 50 * 1024 * 1024) {
          alert('O vídeo é demasiado grande (máx 50MB).');
          return;
        }

        setPendingVideoFile(file);
        e.target.value = '';
        return;
      }

      if (file.type.startsWith('audio/')) {
        if (file.size > 50 * 1024 * 1024) {
          alert('O áudio é demasiado grande (máx 50MB).');
          return;
        }

        setPendingAudioFile(file);
        e.target.value = '';
        return;
      }

      setUploadingStatusText('A processar imagem/ficheiro...');
      setIsUploadingFile(true);
      try {
        const uploadRes = await uploadMediaFile(file, 'messages');
        if (!uploadRes.url || uploadRes.url.startsWith('data:')) {
          throw new Error('Upload devolveu um formato inválido (Base64).');
        }

        const seedData = uploadRes.seed
          ? [{ seed: uploadRes.seed, width: uploadRes.width, height: uploadRes.height, type: uploadRes.type }]
          : [];
        const storagePath = uploadRes.storagePath ? [uploadRes.storagePath] : [];

        if (uploadRes.type === 'audio') {
          handleSendMessage(undefined, seedData, storagePath, uploadRes.url);
        } else {
          handleSendMessage(uploadRes.url, seedData, storagePath);
        }
      } catch (err: any) {
        console.error('Erro ao carregar mídia para o chat:', err);
        alert(err.message || 'Sistema em alta demanda. Tente novamente dentro de alguns minutos.');
      } finally {
        setIsUploadingFile(false);
        e.target.value = '';
      }
    }
  };

  const handleConfirmVideoTrim = async (trimmedFile: File, startTime: number, endTime: number) => {
    setPendingVideoFile(null);
    setUploadingStatusText('A processar vídeo...');
    setIsUploadingFile(true);
    try {
      const uploadRes = await uploadMediaFile(trimmedFile, 'messages');
      if (!uploadRes.url || uploadRes.url.startsWith('data:')) {
        throw new Error('Upload devolveu um formato inválido (Base64).');
      }

      const seedData = uploadRes.seed
        ? [{ seed: uploadRes.seed, width: uploadRes.width, height: uploadRes.height, type: uploadRes.type, startTime, endTime }]
        : [{ type: 'video', startTime, endTime }];
      const storagePath = uploadRes.storagePath ? [uploadRes.storagePath] : [];
      handleSendMessage(uploadRes.url, seedData, storagePath);
    } catch (err: any) {
      console.error('Erro ao carregar vídeo cortado:', err);
      alert(err.message || 'Sistema em alta demanda. Tente novamente dentro de alguns minutos.');
    } finally {
      setIsUploadingFile(false);
    }
  };

  const handleConfirmAudioTrim = async (trimmedFile: File, startTime: number, endTime: number) => {
    setPendingAudioFile(null);
    setUploadingStatusText('A processar áudio...');
    setIsUploadingFile(true);
    try {
      const uploadRes = await uploadMediaFile(trimmedFile, 'messages');
      if (!uploadRes.url || uploadRes.url.startsWith('data:')) {
        throw new Error('Upload devolveu um formato inválido (Base64).');
      }

      const seedData = uploadRes.seed
        ? [{ seed: uploadRes.seed, width: uploadRes.width, height: uploadRes.height, type: uploadRes.type, startTime, endTime }]
        : [{ type: 'audio', startTime, endTime }];
      const storagePath = uploadRes.storagePath ? [uploadRes.storagePath] : [];
      handleSendMessage(undefined, seedData, storagePath, uploadRes.url);
    } catch (err: any) {
      console.error('Erro ao carregar áudio cortado:', err);
      alert(err.message || 'Sistema em alta demanda. Tente novamente dentro de alguns minutos.');
    } finally {
      setIsUploadingFile(false);
    }
  };

  // Delete Conversation
  const handleDeleteConversation = async (convId: string) => {
    if (!currentUser) return;
    if (confirm('Desejas eliminar esta conversa?')) {
      await deleteConversation(convId);
      setSelectedConvForMenu(null);
      if (activeConversation?.id === convId) setActiveConversation(null);
    }
  };

  // Toggle Favorite
  const handleToggleFavorite = (convId: string) => {
    const updated = conversations.map((c) =>
      c.id === convId ? { ...c, isFavorite: !c.isFavorite } : c
    );
    updateConversations(updated);
    setSelectedConvForMenu(null);
  };

  // Export as PDF / Summary Text
  const handleExportPDF = (conv: Conversation) => {
    const chatText = activeMessages
      .map((m) => `[${new Date(m.createdAt).toLocaleTimeString()}] ${m.senderName}: ${m.text || '[Imagem]'}`)
      .join('\n');
    alert(`Resumo da Conversa com ${Object.values(conv.participantNames)[0] || 'Contacto'}:\n\n${chatText || 'Sem mensagens.'}`);
    setSelectedConvForMenu(null);
  };

  const chatBgType = currentUser?.chat_background_type || 'default';
  const chatBgValue = currentUser?.chat_background_value || '';

  const getChatBgStyles = (): React.CSSProperties => {
    if (activeConversation) return {};
    
    if (chatBgType === 'color' && chatBgValue) {
      return { backgroundColor: chatBgValue };
    }
    if (chatBgType === 'image' && chatBgValue) {
      return {
        backgroundImage: `url(${chatBgValue})`,
        backgroundSize: 'cover',
        backgroundPosition: 'center',
        backgroundRepeat: 'no-repeat'
      };
    }
    return {};
  };

  return (
    <div 
      style={getChatBgStyles()}
      className={`pb-24 pt-28 max-w-xl mx-auto px-3 min-h-screen relative transition-all duration-200 ${
        !activeConversation && chatBgType !== 'default' ? 'rounded-3xl shadow-xs border border-gray-100/50 mt-4' : ''
      }`}
    >
      {!activeConversation && (
        <div className="fixed top-16 left-0 right-0 z-30 bg-white/80 backdrop-blur-md border-b border-gray-100 shadow-2xs">
          <div className="max-w-xl mx-auto px-4 h-12 flex items-center justify-between relative">
            <button
              onClick={() => {
                setActiveSubTab('todos');
                setIsOnlineOnly(false);
                setShowFilterDropdown(false);
              }}
              className="text-base font-bold text-gray-900 hover:text-indigo-600 transition-colors cursor-pointer text-left flex items-center gap-1 hover:underline"
            >
              <span>Conversas</span>
              <ChevronDown className="w-4 h-4 text-gray-500" />
            </button>
            
            <button
              onClick={() => setIsOnlineOnly(!isOnlineOnly)}
              className={`flex items-center gap-1.5 px-3 py-1.5 rounded-full text-xs font-bold transition-all cursor-pointer ${
                isOnlineOnly
                  ? 'bg-green-100 text-green-700 shadow-xs ring-1 ring-green-300'
                  : 'bg-gray-100 text-gray-600 hover:bg-gray-200'
              }`}
            >
              <span className={`w-2 h-2 rounded-full ${isOnlineOnly ? 'bg-green-600 animate-pulse' : 'bg-gray-400'}`} />
              <span>Online</span>
            </button>

            {/* Filter button and dropdown container */}
            <div ref={filterDropdownRef} className="relative">
              <button
                onClick={() => setShowFilterDropdown(!showFilterDropdown)}
                className={`w-8 h-8 flex items-center justify-center rounded-lg transition-all active:scale-95 cursor-pointer ${
                  activeSubTab !== 'todos' ? 'bg-indigo-50 text-indigo-600' : 'text-gray-500 hover:bg-gray-100 hover:text-indigo-600'
                }`}
                title="Filtrar Conversas"
              >
                <Filter className="w-5 h-5" />
              </button>
              
              {showFilterDropdown && (
                <div className="absolute right-0 mt-2 w-48 bg-white shadow-lg rounded-xl p-2 border border-gray-100 z-50 animate-in fade-in slide-in-from-top-2 duration-150">
                  <div className="flex flex-col gap-1">
                    {[
                      { id: 'conexoes', label: 'Conexões' },
                      { id: 'mercado', label: 'Mercado' },
                      { id: 'comunidade', label: 'Comunidade' }
                    ].map((opt) => {
                      const isSelected = activeSubTab === opt.id;
                      return (
                        <button
                          key={opt.id}
                          onClick={() => {
                            handleSelectSubTab(opt.id as any);
                            setShowFilterDropdown(false);
                          }}
                          className={`w-full text-left px-3 py-2 rounded-lg text-xs font-bold transition-colors cursor-pointer ${
                            isSelected
                              ? 'bg-indigo-50 text-indigo-600'
                              : 'text-gray-600 hover:bg-gray-50'
                          }`}
                        >
                          {opt.label}
                        </button>
                      );
                    })}
                  </div>
                </div>
              )}
            </div>
          </div>
        </div>
      )}
      {!activeConversation && chatBgType === 'logo' && (
        <div className="fixed inset-0 flex items-center justify-center pointer-events-none z-0">
          {chatBgValue === 'multiplo' ? (
            <div 
              className="absolute inset-0 opacity-[0.06]" 
              style={{
                backgroundImage: 'url(/logo.svg)',
                backgroundSize: '80px 80px',
                backgroundRepeat: 'repeat'
              }}
            />
          ) : (
            <img
              src="/logo-192.png"
              alt="Watermark"
              referrerPolicy="no-referrer"
              className={`w-48 h-48 rounded-full object-contain ${chatBgValue === 'suave' ? 'opacity-[0.04]' : 'opacity-[0.1]'}`}
              onError={(e) => { e.currentTarget.src = '/logo.svg'; }}
            />
          )}
        </div>
      )}
      {/* 8.3 INDIVIDUAL CHAT VIEW (IF SELECTED) */}
      {activeConversation ? (
        <div className="fixed inset-0 z-50 bg-white flex flex-col">
          {/* Chat Header */}
          <div className="h-16 px-4 border-b border-gray-100 flex items-center justify-between bg-white/90 backdrop-blur-md sticky top-0 z-10">
            <div className="flex items-center gap-3">
              <button
                onClick={() => setActiveConversation(null)}
                className="w-9 h-9 rounded-full bg-gray-100 flex items-center justify-center text-gray-600"
              >
                <ArrowLeft className="w-5 h-5" />
              </button>

              <div
                className="flex items-center gap-2.5 cursor-pointer group"
                onClick={() => {
                  const targetName =
                    Object.values(activeConversation.participantNames || {})[0] || 'Contacto';
                  const targetAvatar =
                    Object.values(activeConversation.participantAvatars || {})[0] || '';
                  const targetPhone =
                    Object.values(activeConversation.participantPhones || {})[0] || '923456789';
                  const isOwn = Boolean(
                    currentUser &&
                      ((targetName && (currentUser.fullName || (currentUser as any).name) && targetName === (currentUser.fullName || (currentUser as any).name)) ||
                        (targetPhone && currentUser.phone && targetPhone === currentUser.phone))
                  );
                  if (isOwn) {
                    navigate('/perfil');
                  } else {
                    setSelectedAuthorModal({
                      name: targetName,
                      avatar: targetAvatar,
                      phone: targetPhone,
                      location: 'Luanda, Talatona',
                      connectionsCount: 142,
                      isConnected: true
                    });
                  }
                }}
              >
                <img
                  src={
                    Object.values(activeConversation.participantAvatars || {})[0] ||
                    'https://images.unsplash.com/photo-1507003211169-0a1dd7228f2d?w=150'
                  }
                  alt="Avatar"
                  className="w-10 h-10 rounded-full object-cover border group-hover:scale-105 transition-transform"
                />
                <div>
                  <h3 className="font-bold text-sm text-gray-900 leading-tight group-hover:text-indigo-600 transition-colors flex items-center gap-1.5">
                    <span>{Object.values(activeConversation.participantNames || {})[0] || 'Contacto'}</span>
                    {isSeedProfile({ name: Object.values(activeConversation.participantNames || {})[0], id: Object.keys(activeConversation.participantNames || {})[0] }) && (
                      <span className="text-[9px] font-extrabold bg-indigo-50 text-indigo-700 border border-indigo-200 px-1.5 py-0.2 rounded-full">
                        Equipa Konexão
                      </span>
                    )}
                  </h3>
                  {isSeedProfile({ name: Object.values(activeConversation.participantNames || {})[0], id: Object.keys(activeConversation.participantNames || {})[0] }) ? (
                    <span className="text-[10px] text-indigo-600 font-semibold flex items-center gap-1">
                      <span className="w-1.5 h-1.5 rounded-full bg-indigo-500" /> Disponível para apoio
                    </span>
                  ) : activeConversation.isOnline ? (
                    <span className="text-[10px] text-green-600 font-bold flex items-center gap-1">
                      <span className="w-1.5 h-1.5 rounded-full bg-green-500" /> Online
                    </span>
                  ) : (
                    <span className="text-[10px] text-gray-500 font-medium flex items-center gap-1">
                      <span className="w-1.5 h-1.5 rounded-full bg-gray-300" /> Disponível para mensagens
                    </span>
                  )}
                </div>
              </div>
            </div>

            {/* Voice and Video Call Buttons */}
            <div className="flex items-center gap-2">
              <button
                onClick={() => {
                  if (!currentUser) {
                    navigate('/login');
                    return;
                  }
                  const targetName =
                    Object.values(activeConversation.participantNames || {})[0] || 'Contacto';
                  const targetPhone =
                    Object.values(activeConversation.participantPhones || {})[0] || '923456789';
                  const targetAvatar =
                    Object.values(activeConversation.participantAvatars || {})[0] || '';
                  onInitiateVoiceCall({
                    id: activeConversation.id,
                    name: targetName,
                    phone: targetPhone,
                    location: 'Luanda, Talatona',
                    avatar: targetAvatar,
                    callType: 'voz'
                  });
                }}
                className="w-9 h-9 rounded-full bg-indigo-50 hover:bg-indigo-100 text-indigo-600 flex items-center justify-center transition-colors active:scale-95"
                title="Chamada de Voz"
              >
                <Phone className="w-4 h-4" />
              </button>

              <button
                onClick={() => {
                  if (!currentUser) {
                    navigate('/login');
                    return;
                  }
                  const targetName =
                    Object.values(activeConversation.participantNames || {})[0] || 'Contacto';
                  const targetPhone =
                    Object.values(activeConversation.participantPhones || {})[0] || '923456789';
                  const targetAvatar =
                    Object.values(activeConversation.participantAvatars || {})[0] || '';
                  onInitiateVoiceCall({
                    id: activeConversation.id,
                    name: targetName,
                    phone: targetPhone,
                    location: 'Luanda, Talatona',
                    avatar: targetAvatar,
                    callType: 'video'
                  });
                }}
                className="w-9 h-9 rounded-full bg-purple-50 hover:bg-purple-100 text-purple-600 flex items-center justify-center transition-colors active:scale-95"
                title="Chamada de Vídeo"
              >
                <Video className="w-4 h-4" />
              </button>

              {currentUser && (
                <button
                  onClick={() => handleDeleteConversation(activeConversation.id)}
                  className="w-9 h-9 rounded-full bg-red-50 hover:bg-red-100 text-red-600 flex items-center justify-center transition-colors active:scale-95 cursor-pointer"
                  title="Eliminar Conversa"
                >
                  <Trash2 className="w-4 h-4" />
                </button>
              )}
            </div>
          </div>

          {/* Chat Message Thread */}
          <div className={`flex-1 p-4 overflow-y-auto space-y-3 ${chatBgColor}`}>
            {isChatLoading ? (
              <div className="flex flex-col items-center justify-center py-16 gap-2 text-indigo-500">
                <Loader2 className="w-6 h-6 animate-spin" />
                <span className="text-xs font-medium text-gray-500">A carregar mensagens...</span>
              </div>
            ) : activeMessages.length === 0 ? (
              <p className="text-center text-xs text-gray-500 py-12">
                Nenhuma mensagem ainda. Digite algo para iniciar a conversa!
              </p>
            ) : (
              activeMessages.map((msg) => {
                const isMe = msg.senderId === (currentUser?.id || 'u-curr');
                return (
                  <div
                    key={msg.id}
                    className={`flex flex-col ${isMe ? 'items-end' : 'items-start'} relative group mb-1 max-w-full`}
                  >
                    {/* Long Press Reaction Bar Popup */}
                    {activeReactionPickerMsgId === msg.id && currentUser && (
                      <div className="absolute -top-10 left-4 bg-white rounded-full shadow-2xl border border-gray-200 px-3 py-1.5 flex items-center gap-2 z-50 animate-in fade-in zoom-in-95 chat-reaction-picker">
                        {reactionsList.map((r) => (
                          <button
                            key={r.type}
                            onClick={(e) => {
                              e.stopPropagation();
                              reactToMessage(msg.id, r.type);
                              setActiveReactionPickerMsgId(null);
                            }}
                            className="hover:scale-125 transition-transform p-1 cursor-pointer text-lg"
                            title={r.label}
                          >
                            {r.icon}
                          </button>
                        ))}
                      </div>
                    )}

                    {/* The 3-Dots dropdown menu */}
                    {openMenuMsgId === msg.id && currentUser && (
                      <div className={`absolute top-8 ${isMe ? 'right-4' : 'left-4'} w-32 bg-white rounded-xl shadow-lg border border-gray-100 py-1 z-50 text-gray-700 chat-message-menu`}>
                        {isMe && (
                          <>
                            <button
                              onClick={(e) => {
                                e.stopPropagation();
                                setEditingMsgId(msg.id);
                                setMsgInputText(msg.text || '');
                                setOpenMenuMsgId(null);
                              }}
                              className="w-full text-left px-3 py-1.5 text-xs hover:bg-gray-50 flex items-center gap-1.5 cursor-pointer text-gray-700 font-semibold"
                            >
                              <Edit3 className="w-3.5 h-3.5 text-indigo-500" />
                              <span>Editar</span>
                            </button>
                            <button
                              onClick={(e) => {
                                e.stopPropagation();
                                if (confirm('Desejas eliminar esta mensagem?')) {
                                  deleteMessage(msg.id);
                                }
                                setOpenMenuMsgId(null);
                              }}
                              className="w-full text-left px-3 py-1.5 text-xs text-red-600 hover:bg-red-50 flex items-center gap-1.5 cursor-pointer font-semibold"
                            >
                              <Trash2 className="w-3.5 h-3.5" />
                              <span>Eliminar</span>
                            </button>
                          </>
                        )}
                        <button
                          onClick={(e) => {
                            e.stopPropagation();
                            setReplyingToMsg(msg);
                            setOpenMenuMsgId(null);
                          }}
                          className="w-full text-left px-3 py-1.5 text-xs hover:bg-gray-50 flex items-center gap-1.5 cursor-pointer text-gray-700 font-semibold"
                        >
                          <CornerDownRight className="w-3.5 h-3.5 text-green-500" />
                          <span>Responder</span>
                        </button>
                      </div>
                    )}

                    <div
                      {...createMessageLongPressHandler(msg.id)}
                      className={`max-w-[78%] pl-4 ${currentUser ? 'pr-7' : 'pr-4'} py-2.5 rounded-2xl text-xs leading-relaxed shadow-xs relative ${
                        isMe
                          ? 'bg-indigo-500 text-white rounded-br-xs'
                          : 'bg-white border border-gray-100 text-gray-800 rounded-bl-xs'
                      }`}
                    >
                      {/* Three-dots menu icon */}
                      {currentUser && (
                        <button
                          onClick={(e) => {
                            e.stopPropagation();
                            setOpenMenuMsgId(openMenuMsgId === msg.id ? null : msg.id);
                          }}
                          className={`absolute top-1.5 right-1 p-1 rounded-full transition-opacity cursor-pointer ${
                            isMe ? 'text-indigo-200 hover:text-white' : 'text-gray-400 hover:text-gray-600'
                          }`}
                        >
                          <MoreVertical className="w-3.5 h-3.5" />
                        </button>
                      )}

                      {(msg.fileExpired || msg.file_expired) ? (
                        <div className={`mb-2 p-2 rounded-xl text-[10px] font-semibold flex items-center gap-1.5 ${
                          isMe ? 'bg-indigo-600/50 text-indigo-100' : 'bg-gray-100 text-gray-500'
                        }`}>
                          <Clock className="w-3.5 h-3.5 flex-shrink-0" />
                          <span>Ficheiro expirado (retido por 15 dias)</span>
                        </div>
                      ) : msg.audioUrl ? (
                        <div className="mb-2">
                          <AudioWaveformPlayer
                            src={msg.audioUrl}
                            seed={msg.media_seeds && msg.media_seeds[0]}
                            isMe={isMe}
                          />
                          <span
                            className={`text-[9px] font-bold block mt-1 ${
                              isMe ? 'text-indigo-200' : 'text-gray-500'
                            }`}
                          >
                            Expira em 15 dias
                          </span>
                        </div>
                      ) : msg.imageUrl ? (
                        <div
                          className="mb-2 relative group cursor-pointer overflow-hidden rounded-xl"
                          onClick={() => {
                            const isVid = (msg.media_seeds && typeof msg.media_seeds[0] === 'object' && (msg.media_seeds[0] as any)?.type === 'video') ||
                              (/\.(mp4|webm|mov|mkv|avi|ogv)(\?.*)?$/i.test(msg.imageUrl || '')) ||
                              (msg.imageUrl?.includes('video/'));
                            setPreviewMedia({
                              url: msg.imageUrl!,
                              isVideo: Boolean(isVid),
                              seed: msg.media_seeds && msg.media_seeds[0]
                            });
                          }}
                        >
                          <SeedImage
                            src={msg.imageUrl}
                            seed={msg.media_seeds && msg.media_seeds[0]}
                            isVideo={
                              (msg.media_seeds && typeof msg.media_seeds[0] === 'object' && (msg.media_seeds[0] as any)?.type === 'video') ||
                              (/\.(mp4|webm|mov|mkv|avi|ogv)(\?.*)?$/i.test(msg.imageUrl || '')) ||
                              (msg.imageUrl?.includes('video/'))
                            }
                            alt="Anexo de Mídia"
                            className="max-w-full rounded-xl object-cover max-h-56 min-w-[180px]"
                          />
                          <div className="absolute inset-0 bg-black/0 group-hover:bg-black/30 transition-all rounded-xl flex items-center justify-center opacity-0 group-hover:opacity-100 pointer-events-none">
                            <span className="bg-black/75 text-white text-[10px] font-bold px-3 py-1.5 rounded-full flex items-center gap-1.5 shadow-lg backdrop-blur-xs">
                              <Maximize2 className="w-3.5 h-3.5" /> Ver em Tamanho Real
                            </span>
                          </div>
                          <span
                            className={`text-[9px] font-bold block mt-1 ${
                              isMe ? 'text-indigo-200' : 'text-gray-500'
                            }`}
                          >
                            Expira em 15 dias
                          </span>
                        </div>
                      ) : (msg.media_seeds && msg.media_seeds.length > 0) ? (
                        <div className="mb-2">
                          <SeedImage
                            src=""
                            seed={msg.media_seeds[0]}
                            alt="Placeholder"
                            className="max-w-full rounded-xl object-cover max-h-48 opacity-80"
                          />
                          <span
                            className={`text-[9px] font-bold block mt-1 ${
                              isMe ? 'text-indigo-200' : 'text-gray-500'
                            }`}
                          >
                            Expira em 15 dias
                          </span>
                        </div>
                      ) : null}
                      {msg.text && (
                        <p>
                          {msg.text}
                          {msg.isEdited && (
                            <span className="text-[9px] opacity-60 ml-1.5 block text-right font-medium italic">
                              (editada)
                            </span>
                          )}
                        </p>
                      )}
                    </div>

                    {/* Reaction Badge Indicators */}
                    {msg.reactionCounts && Object.values(msg.reactionCounts).some((cnt) => cnt > 0) && (
                      <div className="flex items-center gap-1 mt-1 flex-wrap">
                        {reactionsList.map((r) => {
                          const count = msg.reactionCounts?.[r.type] || 0;
                          if (count === 0) return null;
                          return (
                            <span
                              key={r.type}
                              className="inline-flex items-center gap-1 bg-white border border-gray-100 px-1.5 py-0.5 rounded-full text-[9px] font-medium shadow-2xs"
                            >
                              <span>{r.icon}</span>
                              <span className="text-gray-600 font-bold">{count}</span>
                            </span>
                          );
                        })}
                      </div>
                    )}

                    <span className="text-[9px] text-gray-500 mt-0.5 px-1 font-medium">
                      {new Date(msg.createdAt).toLocaleTimeString([], {
                        hour: '2-digit',
                        minute: '2-digit'
                      })}
                    </span>
                  </div>
                );
              })
            )}
          </div>

          {/* Editing banner */}
          {editingMsgId && (
            <div className="flex items-center justify-between bg-amber-50 px-4 py-2 flex-shrink-0 text-[11px] text-amber-800 border-t border-b border-amber-100 max-w-xl mx-auto w-full animate-in slide-in-from-bottom-2 duration-150">
              <span className="truncate font-semibold">
                A editar mensagem...
              </span>
              <button
                onClick={() => {
                  setEditingMsgId(null);
                  setMsgInputText('');
                }}
                className="text-amber-500 hover:text-amber-700 cursor-pointer p-1 rounded-full hover:bg-amber-100 transition-colors"
              >
                <X className="w-3.5 h-3.5" />
              </button>
            </div>
          )}

          {/* Replying banner */}
          {replyingToMsg && (
            <div className="flex items-center justify-between bg-indigo-50 px-4 py-2 flex-shrink-0 text-[11px] text-indigo-800 border-t border-b border-indigo-100 max-w-xl mx-auto w-full animate-in slide-in-from-bottom-2 duration-150">
              <span className="truncate font-medium">
                A responder a <b className="font-bold">@{replyingToMsg.senderName}</b>:{' '}
                <span className="italic">"{replyingToMsg.text || '[Imagem]'}"</span>
              </span>
              <button
                onClick={() => setReplyingToMsg(null)}
                className="text-indigo-500 hover:text-indigo-700 cursor-pointer p-1 rounded-full hover:bg-indigo-100 transition-colors"
              >
                <X className="w-3.5 h-3.5" />
              </button>
            </div>
          )}

          {/* Uploading File Banner */}
          {isUploadingFile && (
            <div className="flex items-center gap-2 bg-indigo-50 px-4 py-2 flex-shrink-0 text-[11px] text-indigo-800 border-t border-b border-indigo-100 max-w-xl mx-auto w-full animate-in slide-in-from-bottom-2 duration-150">
              <Loader2 className="w-3.5 h-3.5 animate-spin text-indigo-600 flex-shrink-0" />
              <span className="font-semibold text-indigo-700">{uploadingStatusText}</span>
              <div className="flex-1 ml-2 h-1.5 bg-indigo-200 rounded-full overflow-hidden">
                <div className="h-full bg-indigo-600 animate-pulse w-full rounded-full" />
              </div>
            </div>
          )}

          {/* Chat Input Bar */}
          {!currentUser ? (
            <div className="p-3 bg-white border-t border-gray-100 flex items-center justify-between gap-2">
              <span className="text-[11px] font-semibold text-gray-600">
                Modo Visitante — Entre para enviar mensagens e fazer chamadas
              </span>
              <div className="flex items-center gap-1.5 shrink-0">
                <button
                  onClick={() => navigate('/login')}
                  className="px-3 py-1.5 rounded-xl bg-indigo-600 hover:bg-indigo-700 text-white text-[11px] font-bold cursor-pointer"
                >
                  Entrar
                </button>
                <button
                  onClick={() => navigate('/register')}
                  className="px-3 py-1.5 rounded-xl bg-gray-100 hover:bg-gray-200 text-gray-800 text-[11px] font-bold cursor-pointer"
                >
                  Criar Conta
                </button>
              </div>
            </div>
          ) : (
            <div className="p-3 bg-white border-t border-gray-100 flex items-center gap-2">
              <label className="p-2 text-gray-500 hover:text-indigo-600 rounded-full cursor-pointer transition-colors flex-shrink-0">
                {isUploadingFile ? (
                  <Loader2 className="w-5 h-5 animate-spin text-indigo-500" />
                ) : (
                  <Paperclip className="w-5 h-5" />
                )}
                <input
                  type="file"
                  accept="image/*,video/*,audio/*"
                  onChange={handleAttachImage}
                  disabled={isUploadingFile || isRecording}
                  className="hidden"
                />
              </label>

              {isRecording ? (
                <div className="flex items-center gap-1 flex-shrink-0">
                  <button
                    type="button"
                    onClick={cancelAudioRecording}
                    className="p-2 text-red-500 hover:text-red-700 rounded-full hover:bg-red-50 transition-colors"
                    title="Cancelar gravação"
                  >
                    <Trash2 className="w-5 h-5" />
                  </button>
                  <button
                    type="button"
                    onClick={stopAudioRecording}
                    className="p-2 text-red-600 bg-red-100 animate-pulse rounded-full hover:bg-red-200 transition-colors"
                    title="Parar e enviar"
                  >
                    <Square className="w-5 h-5" />
                  </button>
                </div>
              ) : (
                <button
                  type="button"
                  onClick={startAudioRecording}
                  disabled={isUploadingFile}
                  className="p-2 text-gray-500 hover:text-indigo-600 rounded-full transition-colors disabled:opacity-50 flex-shrink-0"
                  title="Gravar áudio (máx 2 min)"
                >
                  <Mic className="w-5 h-5" />
                </button>
              )}

              <input
                type="text"
                maxLength={200}
                value={isRecording ? `A gravar... ${Math.floor(recordingDuration / 60)}:${(recordingDuration % 60).toString().padStart(2, '0')} (Máx 2:00)` : msgInputText}
                onChange={(e) => setMsgInputText(e.target.value)}
                onKeyDown={(e) => e.key === 'Enter' && !isUploadingFile && !isRecording && handleSendMessage()}
                placeholder={isUploadingFile ? "A processar mídia..." : "Mensagem..."}
                disabled={isUploadingFile || isRecording}
                className="flex-1 px-4 py-2.5 rounded-full bg-gray-100 border border-gray-200 text-xs font-medium outline-hidden disabled:opacity-50"
              />

              <button
                onClick={() => handleSendMessage()}
                disabled={isUploadingFile || isRecording || !msgInputText.trim()}
                className="w-10 h-10 rounded-full bg-indigo-500 disabled:opacity-40 text-white flex items-center justify-center shadow-md active:scale-95 transition-transform flex-shrink-0"
              >
                {isUploadingFile ? (
                  <Loader2 className="w-4 h-4 animate-spin" />
                ) : (
                  <Send className="w-4 h-4" />
                )}
              </button>
            </div>
          )}
        </div>
      ) : (
        /* CONVERSATIONS LIST MAIN VIEW */
        <div className="relative z-10 pt-2">
          {!currentUser && (
            <div className="mb-3 bg-white rounded-2xl p-4 border border-indigo-100 shadow-xs flex flex-col sm:flex-row sm:items-center justify-between gap-3">
              <div>
                <h4 className="text-xs font-black text-gray-900">Conversas em Acesso Livre</h4>
                <p className="text-[11px] text-gray-600 mt-0.5">
                  Entre ou crie uma conta para iniciar conversas privadas e chamadas em tempo real.
                </p>
              </div>
              <div className="flex items-center gap-2 shrink-0">
                <button
                  onClick={() => navigate('/login')}
                  className="px-3.5 py-2 rounded-xl bg-indigo-600 hover:bg-indigo-700 text-white text-xs font-bold cursor-pointer"
                >
                  Entrar
                </button>
                <button
                  onClick={() => navigate('/register')}
                  className="px-3.5 py-2 rounded-xl bg-gray-100 hover:bg-gray-200 text-gray-800 text-xs font-bold cursor-pointer"
                >
                  Criar Conta
                </button>
              </div>
            </div>
          )}
          {/* CONVERSATION CARDS LIST */}
          <div className="space-y-2">
            {showSkeleton ? (
              Array.from({ length: 4 }).map((_, i) => (
                <div
                  key={i}
                  className="bg-white rounded-2xl p-3.5 border border-gray-100 flex items-center justify-between animate-pulse"
                >
                  <div className="flex items-center gap-3 flex-1 min-w-0">
                    <div className="w-12 h-12 rounded-full bg-gray-200 dark:bg-gray-750" />
                    <div className="flex-1 min-w-0 space-y-1.5">
                      <div className="w-28 h-3.5 bg-gray-200 dark:bg-gray-700 rounded-md" />
                      <div className="w-40 h-2.5 bg-gray-150 dark:bg-gray-750 rounded-md bg-gray-200/60 dark:bg-gray-700/60 animate-pulse" />
                    </div>
                  </div>
                  <div className="flex flex-col items-end gap-2 ml-2">
                    <div className="w-8 h-2 bg-gray-200 dark:bg-gray-700 rounded-md" />
                    <div className="w-4 h-4 bg-gray-100 dark:bg-gray-800 rounded-full" />
                  </div>
                </div>
              ))
            ) : filteredConversations.length === 0 ? (
              <div className="bg-white rounded-3xl p-8 text-center border border-gray-100">
                <p className="text-xs text-gray-500">Nenhuma conversa encontrada.</p>
              </div>
            ) : (
              filteredConversations.map((conv) => {
                const contactName =
                  Object.values(conv.participantNames || {})[0] || 'Contacto';
                const contactAvatar =
                  Object.values(conv.participantAvatars || {})[0] ||
                  'https://images.unsplash.com/photo-1507003211169-0a1dd7228f2d?w=150';

                return (
                  <div
                    key={conv.id}
                    onClick={() => {
                      const updated = conversations.map(c => c.id === conv.id ? { ...c, unreadCount: 0 } : c);
                      updateConversations(updated);
                      setActiveConversation(conv);
                    }}
                    className="bg-white rounded-2xl p-3.5 border border-gray-100 flex items-center justify-between cursor-pointer hover:shadow-md transition-shadow relative"
                  >
                    <div className="flex items-center gap-3 flex-1 min-w-0">
                      <img
                        src={contactAvatar}
                        alt={contactName}
                        className="w-12 h-12 rounded-full object-cover border"
                      />
                      <div className="flex-1 min-w-0">
                        <h4 className="font-bold text-gray-900 text-sm truncate flex items-center gap-1.5">
                          <span className="truncate">{contactName}</span>
                          {isSeedProfile({ name: contactName, id: Object.keys(conv.participantNames || {})[0] }) && (
                            <span className="text-[8px] font-extrabold bg-indigo-50 text-indigo-700 border border-indigo-200 px-1.5 py-0.2 rounded-full shrink-0">
                              Equipa Konexão
                            </span>
                          )}
                        </h4>
                        <p className="text-xs text-gray-600 truncate mt-0.5">
                          {conv.lastInteractionType === 'call_completed' ? (
                            <span className="text-green-600 font-bold">
                              Chamada de {conv.callDurationMinutes || 3} min
                            </span>
                          ) : conv.lastInteractionType === 'call_missed' ? (
                            <span className="text-red-500 font-bold">Chamada perdida</span>
                          ) : (
                            conv.lastMessageText || 'Toque para conversar'
                          )}
                        </p>
                      </div>
                    </div>

                    <div className="flex flex-col items-end gap-1 ml-2">
                      <span className="text-[10px] text-gray-500 font-bold">
                        {new Date(conv.lastMessageTime || Date.now()).toLocaleTimeString([], {
                          hour: '2-digit',
                          minute: '2-digit'
                        })}
                      </span>

                      {/* 3 Dots Menu Button */}
                      <button
                        onClick={(e) => {
                          e.stopPropagation();
                          setSelectedConvForMenu(conv);
                        }}
                        className="p-1 hover:bg-gray-100 rounded-full text-gray-500"
                      >
                        <MoreVertical className="w-4 h-4" />
                      </button>
                    </div>
                  </div>
                );
              })
            )}
          </div>
        </div>
      )}

      {/* 3-DOTS CONVERSATION MENU MODAL */}
      {selectedConvForMenu && (
        <div className="fixed inset-0 z-50 bg-black/50 backdrop-blur-sm flex items-center justify-center p-4">
          <div className="bg-white rounded-[40px] p-6 max-w-sm w-full shadow-2xl space-y-2">
            <h3 className="font-bold text-sm text-gray-900 mb-3 text-center">Opções da Conversa</h3>

            <button
              onClick={() => handleToggleFavorite(selectedConvForMenu.id)}
              className="w-full py-3 px-4 bg-indigo-50 text-indigo-600 rounded-2xl font-bold text-xs flex items-center gap-3"
            >
              <Star className="w-4 h-4" />
              <span>{selectedConvForMenu.isFavorite ? 'Remover das Favoritas' : 'Adicionar às Favoritas'}</span>
            </button>

            <button
              onClick={() => handleExportPDF(selectedConvForMenu)}
              className="w-full py-3 px-4 bg-gray-100 text-gray-700 rounded-2xl font-bold text-xs flex items-center gap-3"
            >
              <FileText className="w-4 h-4" />
              <span>Exportar como PDF</span>
            </button>

            <button
              onClick={() => handleDeleteConversation(selectedConvForMenu.id)}
              className="w-full py-3 px-4 bg-red-50 text-red-600 rounded-2xl font-bold text-xs flex items-center gap-3"
            >
              <Trash2 className="w-4 h-4" />
              <span>Eliminar conversa</span>
            </button>

            <button
              onClick={() => setSelectedConvForMenu(null)}
              className="w-full py-2.5 text-xs text-gray-500 font-bold hover:text-gray-600 pt-2"
            >
              Cancelar
            </button>
          </div>
        </div>
      )}

      {/* 8.4 NEW CONVERSATION / CALL (+ ICON MODAL) */}
      {(showNewActionModal || showPlusModal) && (
        <div className="fixed inset-0 z-50 bg-black/50 backdrop-blur-xs flex items-center justify-center p-4">
          <div className="bg-white rounded-[32px] p-6 max-w-sm w-full shadow-2xl space-y-4">
            <div className="flex items-center justify-between pb-2 border-b border-gray-100">
              <div className="flex items-center gap-2">
                {selectedCallContact ? (
                  <button
                    onClick={() => setSelectedCallContact(null)}
                    className="p-1 -ml-1 text-gray-500 hover:text-gray-700 rounded-lg transition-colors"
                    title="Voltar"
                  >
                    <ArrowLeft className="w-4 h-4" />
                  </button>
                ) : actionType ? (
                  <button
                    onClick={() => setActionType(null)}
                    className="p-1 -ml-1 text-gray-500 hover:text-gray-700 rounded-lg transition-colors"
                    title="Voltar"
                  >
                    <ArrowLeft className="w-4 h-4" />
                  </button>
                ) : null}
                <h3 className="font-bold text-gray-900 text-base">
                  {selectedCallContact
                    ? 'Modo de Chamada'
                    : !actionType
                    ? 'Nova Conversa / Chamada'
                    : actionType === 'mensagem'
                    ? 'Selecione o Contato'
                    : 'Selecione para Ligar'}
                </h3>
              </div>
              <button
                onClick={handleCloseModal}
                className="w-8 h-8 rounded-full bg-gray-100 flex items-center justify-center text-gray-600 hover:bg-gray-200 transition-colors"
              >
                <X className="w-5 h-5" />
              </button>
            </div>

            {selectedCallContact ? (
              /* VOICE OR VIDEO CHOICE STEP FOR SELECTED CONTACT */
              <div className="space-y-4 text-center">
                <div className="flex flex-col items-center gap-2 py-1">
                  <img
                    src={selectedCallContact.avatar || 'https://images.unsplash.com/photo-1507003211169-0a1dd7228f2d?w=150'}
                    alt={selectedCallContact.name}
                    className="w-16 h-16 rounded-full object-cover border-2 border-indigo-500 shadow-md"
                  />
                  <div>
                    <h4 className="font-black text-sm text-gray-900">{selectedCallContact.name}</h4>
                    <p className="text-xs text-gray-500 font-medium">{selectedCallContact.phone}</p>
                  </div>
                </div>

                <p className="text-xs text-gray-600 font-medium">Como deseja realizar a ligação?</p>

                <div className="grid grid-cols-2 gap-3 pt-1">
                  <button
                    onClick={() => {
                      onInitiateVoiceCall({
                        ...selectedCallContact,
                        callType: 'voz'
                      });
                      setSelectedCallContact(null);
                      setShowNewActionModal(false);
                      setActionType(null);
                      if (onClosePlusModal) onClosePlusModal();
                    }}
                    className="p-4 bg-indigo-50 hover:bg-indigo-100 text-indigo-700 rounded-2xl font-bold text-xs flex flex-col items-center gap-2 border border-indigo-100 transition-colors cursor-pointer active:scale-95"
                  >
                    <Phone className="w-6 h-6 text-indigo-600" />
                    <span>Chamada de Voz</span>
                  </button>

                  <button
                    onClick={() => {
                      onInitiateVoiceCall({
                        ...selectedCallContact,
                        callType: 'video'
                      });
                      setSelectedCallContact(null);
                      setShowNewActionModal(false);
                      setActionType(null);
                      if (onClosePlusModal) onClosePlusModal();
                    }}
                    className="p-4 bg-purple-50 hover:bg-purple-100 text-purple-700 rounded-2xl font-bold text-xs flex flex-col items-center gap-2 border border-purple-100 transition-colors cursor-pointer active:scale-95"
                  >
                    <Video className="w-6 h-6 text-purple-600" />
                    <span>Chamada de Vídeo</span>
                  </button>
                </div>
              </div>
            ) : !actionType ? (
              <div className="grid grid-cols-2 gap-3">
                <button
                  onClick={() => setActionType('mensagem')}
                  className="p-4 bg-indigo-50 hover:bg-indigo-100 text-indigo-600 rounded-2xl font-bold text-xs flex flex-col items-center gap-2 transition-colors"
                >
                  <Send className="w-6 h-6" />
                  <span>Enviar Mensagem</span>
                </button>

                <button
                  onClick={() => setActionType('ligar')}
                  className="p-4 bg-green-50 hover:bg-green-100 text-green-600 rounded-2xl font-bold text-xs flex flex-col items-center gap-2 transition-colors"
                >
                  <Phone className="w-6 h-6" />
                  <span>Ligar</span>
                </button>
              </div>
            ) : (
              <div className="space-y-3">
                <input
                  type="text"
                  value={contactSearchQuery}
                  onChange={(e) => setContactSearchQuery(e.target.value)}
                  placeholder="Pesquisar por nome ou número..."
                  className="w-full px-3.5 py-2.5 bg-gray-50 border border-gray-200 rounded-2xl text-xs font-medium text-gray-800 outline-hidden focus:border-indigo-500"
                />

                <div className="max-h-64 overflow-y-auto space-y-2 pr-1">
                  {connections.filter((conn) => {
                    if (!contactSearchQuery.trim()) return true;
                    const q = contactSearchQuery.toLowerCase();
                    return (
                      conn.connectedUserName.toLowerCase().includes(q) ||
                      conn.connectedUserPhone.includes(q)
                    );
                  }).length === 0 ? (
                    <p className="text-center text-xs text-gray-500 py-6 font-medium">
                      Nenhum contato encontrado.
                    </p>
                  ) : (
                    connections
                      .filter((conn) => {
                        if (!contactSearchQuery.trim()) return true;
                        const q = contactSearchQuery.toLowerCase();
                        return (
                          conn.connectedUserName.toLowerCase().includes(q) ||
                          conn.connectedUserPhone.includes(q)
                        );
                      })
                      .map((conn) => (
                        <button
                          key={conn.id}
                          onClick={() => {
                            if (actionType === 'ligar') {
                              setSelectedCallContact({
                                id: conn.connectedUserId,
                                name: conn.connectedUserName,
                                phone: conn.connectedUserPhone,
                                location: conn.connectedUserLocation,
                                avatar: conn.connectedUserAvatar
                              });
                            } else {
                              openDirectChat({
                                name: conn.connectedUserName,
                                avatar: conn.connectedUserAvatar,
                                phone: conn.connectedUserPhone
                              });
                              setShowNewActionModal(false);
                              setActionType(null);
                              if (onClosePlusModal) onClosePlusModal();
                            }
                          }}
                          className="w-full text-left p-3 bg-gray-50 hover:bg-indigo-50/70 rounded-2xl flex items-center justify-between border border-gray-100 transition-all cursor-pointer group active:scale-[0.99]"
                        >
                          <div className="flex items-center gap-3">
                            <img
                              src={conn.connectedUserAvatar}
                              alt={conn.connectedUserName}
                              className="w-10 h-10 rounded-full border border-gray-200 object-cover"
                            />
                            <div>
                              <h4 className="font-bold text-xs text-gray-900 group-hover:text-indigo-600 transition-colors">
                                {conn.connectedUserName}
                              </h4>
                              <span className="text-[10px] text-gray-500 font-medium">{conn.connectedUserPhone}</span>
                            </div>
                          </div>
                        </button>
                      ))
                  )}
                </div>
              </div>
            )}
          </div>
        </div>
      )}

      {/* AUTHOR PROFILE MODAL */}
      {selectedAuthorModal && (
        <AuthorProfileModal
          author={selectedAuthorModal}
          currentUser={currentUser}
          onClose={() => setSelectedAuthorModal(null)}
          onStartChat={(author) => {
            setSelectedAuthorModal(null);
            openDirectChat(author);
          }}
        />
      )}

      {/* MEDIA PREVIEW LIGHTBOX MODAL */}
      {previewMedia && (
        <div
          className="fixed inset-0 z-50 bg-black/90 backdrop-blur-md flex items-center justify-center p-4 animate-fadeIn"
          onClick={() => setPreviewMedia(null)}
        >
          <div
            className="relative max-w-4xl max-h-[90vh] flex flex-col items-center justify-center w-full"
            onClick={(e) => e.stopPropagation()}
          >
            {/* Action buttons at top right */}
            <div className="absolute -top-12 right-0 flex items-center gap-2">
              <a
                href={previewMedia.url}
                target="_blank"
                rel="noopener noreferrer"
                download
                className="p-2 bg-white/20 hover:bg-white/30 text-white rounded-full transition-colors cursor-pointer"
                title="Descarregar / Abrir noutro separador"
              >
                <Download className="w-5 h-5" />
              </a>
              <button
                onClick={() => setPreviewMedia(null)}
                className="p-2 bg-white/20 hover:bg-white/30 text-white rounded-full transition-colors cursor-pointer"
                title="Fechar"
              >
                <X className="w-5 h-5" />
              </button>
            </div>

            {previewMedia.isVideo ? (
              <video
                src={previewMedia.url}
                controls
                autoPlay
                poster={getPosterFromSeed(previewMedia.seed)}
                className="max-w-full max-h-[80vh] rounded-2xl shadow-2xl object-contain bg-black"
              />
            ) : (
              <img
                src={previewMedia.url}
                alt="Visualização em tamanho real"
                className="max-w-full max-h-[80vh] rounded-2xl shadow-2xl object-contain"
              />
            )}
          </div>
        </div>
      )}

      {/* VIDEO TRIMMER MODAL */}
      {pendingVideoFile && (
        <VideoTrimmerModal
          file={pendingVideoFile}
          maxDurationSeconds={120}
          onConfirm={handleConfirmVideoTrim}
          onCancel={() => setPendingVideoFile(null)}
        />
      )}

      {/* AUDIO TRIMMER MODAL */}
      {pendingAudioFile && (
        <AudioTrimmerModal
          file={pendingAudioFile}
          maxDurationSeconds={120}
          onConfirm={handleConfirmAudioTrim}
          onCancel={() => setPendingAudioFile(null)}
        />
      )}
    </div>
  );
};
