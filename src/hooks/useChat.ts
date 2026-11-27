import { useEffect, useCallback, useState, useRef } from 'react';
import { Conversation, Message, User, ReactionType } from '../types';
import { useAppStore } from '../store';
import { apiFetch } from '../utils/api';
import { supabase } from '../utils/supabase';

interface UseChatProps {
  currentUser: User | null;
  directChatUser?: { id?: string; name: string; avatar: string; phone: string } | null;
  onClearDirectChatUser?: () => void;
  onInitiateVoiceCall?: (callData: any) => void;
}

export function useChat({
  currentUser,
  directChatUser,
  onClearDirectChatUser,
  onInitiateVoiceCall
}: UseChatProps) {
  const conversations = useAppStore(state => state.conversations);
  const setConversations = useAppStore(state => state.setConversations);
  const messages = useAppStore(state => state.messages);
  const setMessages = useAppStore(state => state.setMessages);
  const activeConversation = useAppStore(state => state.activeConversation);
  const setActiveConversation = useAppStore(state => state.setActiveConversation);
  const [isLoading, setIsLoading] = useState<boolean>(false);

  const activeConversationRef = useRef(activeConversation);
  useEffect(() => {
    activeConversationRef.current = activeConversation;
  }, [activeConversation]);

  // Fetch all conversations from backend
  const fetchConversations = useCallback(async () => {
    setIsLoading(true);
    try {
      const res = await apiFetch('/api/conversations');
      if (res.ok) {
        const data = await res.json();
        setConversations(data || []);
      }
    } catch (err) {
      console.error('Error fetching conversations:', err);
    } finally {
      setIsLoading(false);
    }
  }, [setConversations]);

  useEffect(() => {
    if (currentUser) {
      fetchConversations();
    }
  }, [currentUser, fetchConversations]);

  useEffect(() => {
    const handleRefresh = (e: Event) => {
      if (!currentUser) return;
      const customEvent = e as CustomEvent<{ tab: string }>;
      const targetTab = customEvent.detail?.tab;
      if (targetTab && targetTab !== 'conversas') {
        return;
      }
      fetchConversations();
    };

    window.addEventListener('konexao-refresh', handleRefresh);
    return () => {
      window.removeEventListener('konexao-refresh', handleRefresh);
    };
  }, [fetchConversations, currentUser]);

  // Fetch messages when activeConversation changes
  const fetchMessages = useCallback(async (convId: string) => {
    if (!currentUser) return;
    setIsLoading(true);
    try {
      const res = await apiFetch(`/api/conversations/${convId}/messages`);
      if (res.ok) {
        const data = await res.json();
        setMessages(data || []);
      }
    } catch (err) {
      console.error('Error fetching messages:', err);
    } finally {
      setIsLoading(false);
    }
  }, [setMessages, currentUser]);

  useEffect(() => {
    if (activeConversation?.id && currentUser) {
      fetchMessages(activeConversation.id);
      apiFetch(`/api/conversations/${activeConversation.id}/read`, { method: 'PUT' }).catch(() => {});
    } else if (!activeConversation?.id) {
      setMessages([]);
    }
  }, [activeConversation?.id, fetchMessages, setMessages, currentUser]);

  // Realtime subscription for incoming messages
  useEffect(() => {
    if (!activeConversation?.id) return;

    const rawUrl = (import.meta as any).env.VITE_SUPABASE_URL;
    if (!rawUrl || rawUrl.includes('placeholder')) return;

    const channelName = `chat-room-${activeConversation.id}-${Math.random().toString(36).substring(2, 9)}`;
    const channel = supabase
      .channel(channelName)
      .on(
        'postgres_changes',
        {
          event: 'INSERT',
          schema: 'public',
          table: 'messages',
          filter: `conversation_id=eq.${activeConversation.id}`
        },
        (payload) => {
          const newMsg = payload.new as any;
          if (newMsg) {
            const formatted: Message = {
              id: newMsg.id,
              conversationId: newMsg.conversation_id,
              senderId: newMsg.sender_id,
              senderName: newMsg.sender_name,
              text: newMsg.text,
              imageUrl: newMsg.image_url,
              audioUrl: newMsg.audio_url,
              createdAt: newMsg.created_at
            };

            setMessages((prevMsgs) => {
              if (prevMsgs.some((m) => m.id === formatted.id)) return prevMsgs;
              return [...prevMsgs, formatted];
            });

            setConversations((prevConvs) => {
              const idx = prevConvs.findIndex(c => c.id === newMsg.conversation_id);
              if (idx === -1) {
                fetchConversations();
                return prevConvs;
              }
              const target = prevConvs[idx];
              const updated = {
                ...target,
                lastMessageText: newMsg.text || (newMsg.image_url ? '📷 Imagem' : newMsg.audio_url ? '🎤 Áudio' : ''),
                lastMessageTime: newMsg.created_at,
                unreadCount: newMsg.sender_id !== currentUser?.id ? (target.unreadCount || 0) + 1 : target.unreadCount
              };
              const filtered = prevConvs.filter(c => c.id !== newMsg.conversation_id);
              return [updated, ...filtered];
            });
          }
        }
      )
      .on(
        'postgres_changes',
        {
          event: 'UPDATE',
          schema: 'public',
          table: 'messages',
          filter: `conversation_id=eq.${activeConversation.id}`
        },
        (payload) => {
          const updatedMsg = payload.new as any;
          if (updatedMsg) {
            const reactions = updatedMsg.reactions || {};
            const reactionCounts: Record<string, number> = {};
            Object.values(reactions).forEach((rType) => {
              reactionCounts[rType as string] = (reactionCounts[rType as string] || 0) + 1;
            });
            const userReaction = currentUser?.id ? reactions[currentUser.id] : undefined;

            setMessages((prevMsgs) =>
              prevMsgs.map((m) => {
                if (m.id !== updatedMsg.id) return m;
                return {
                  ...m,
                  text: updatedMsg.text,
                  isEdited: updatedMsg.is_edited,
                  reactions: reactions,
                  reactionCounts: reactionCounts,
                  userReaction: userReaction
                };
              })
            );
          }
        }
      )
      .on(
        'postgres_changes',
        {
          event: 'DELETE',
          schema: 'public',
          table: 'messages',
          filter: `conversation_id=eq.${activeConversation.id}`
        },
        (payload) => {
          if (payload.old && payload.old.id) {
            const deletedId = payload.old.id;
            setMessages((prevMsgs) => prevMsgs.filter((m) => m.id !== deletedId));
          }
        }
      )
      .subscribe();

    return () => {
      supabase.removeChannel(channel);
    };
  }, [activeConversation?.id, setMessages, setConversations, currentUser?.id, fetchConversations]);

  // Handle direct chat trigger
  useEffect(() => {
    if (directChatUser && currentUser) {
      const handleOpenDirect = async () => {
        try {
          if (directChatUser.id) {
            const res = await apiFetch('/api/conversations', {
              method: 'POST',
              headers: { 'Content-Type': 'application/json' },
              body: JSON.stringify({ participantId: directChatUser.id, type: 'direct' })
            });
            if (res.ok) {
              const conv = await res.json();
              setConversations((prev) => {
                if (prev.some((c) => c.id === conv.id)) return prev;
                return [conv, ...prev];
              });
              setActiveConversation(conv);
            }
          }
        } catch (err) {
          console.error('Error opening direct chat:', err);
        } finally {
          if (onClearDirectChatUser) onClearDirectChatUser();
        }
      };
      handleOpenDirect();
    }
  }, [directChatUser, currentUser, onClearDirectChatUser, setConversations, setActiveConversation]);

  const sendMessage = useCallback(
    async (text: string, imageUrl?: string, audioUrl?: string, mediaSeeds?: any[], storagePaths?: string[]) => {
      if (!activeConversation) return;

      const tempId = `temp-${Date.now()}`;
      const tempMsg: Message = {
        id: tempId,
        conversationId: activeConversation.id,
        senderId: currentUser?.id || 'u-curr',
        senderName: currentUser?.fullName || 'Eu',
        text: text.trim(),
        imageUrl,
        audioUrl,
        media_seeds: mediaSeeds,
        storage_paths: storagePaths,
        createdAt: new Date().toISOString()
      };

      setMessages((prev) => [...prev, tempMsg]);

      setConversations((prevConvs) => {
        const idx = prevConvs.findIndex(c => c.id === activeConversation.id);
        if (idx === -1) return prevConvs;
        const target = prevConvs[idx];
        const updated = {
          ...target,
          lastMessageText: text.trim() || (imageUrl ? '📷 Imagem' : audioUrl ? '🎤 Áudio' : ''),
          lastMessageTime: new Date().toISOString()
        };
        const filtered = prevConvs.filter(c => c.id !== activeConversation.id);
        return [updated, ...filtered];
      });

      try {
        const mediaUrls = imageUrl ? [imageUrl] : audioUrl ? [audioUrl] : [];
        const res = await apiFetch(`/api/conversations/${activeConversation.id}/messages`, {
          method: 'POST',
          headers: { 'Content-Type': 'application/json' },
          body: JSON.stringify({
            text: text.trim(),
            imageUrl,
            audioUrl,
            media_urls: mediaUrls,
            media_seeds: mediaSeeds,
            storage_paths: storagePaths
          })
        });

        if (res.ok) {
          const created: Message = await res.json();
          setMessages((prev) => prev.map((m) => (m.id === tempId ? created : m)));
        } else {
          const errData = await res.json().catch(() => ({}));
          console.error('Error sending message API:', errData);
          setMessages((prev) => prev.filter((m) => m.id !== tempId));
          alert(errData.error || 'Falha ao enviar a mensagem para o servidor.');
        }
      } catch (err: any) {
        console.error('Error sending message:', err);
        setMessages((prev) => prev.filter((m) => m.id !== tempId));
        alert('Erro de conexão ao enviar a mensagem.');
      }
    },
    [activeConversation, currentUser, setMessages]
  );

  const startCall = useCallback(
    (isVideo = false) => {
      if (!activeConversation) return;
      const otherName =
        Object.values(activeConversation.participantNames || {}).find((n) => n !== currentUser?.fullName && n !== 'Eu') ||
        'Contacto';
      const otherAvatar =
        Object.values(activeConversation.participantAvatars || {}).find(
          (a) => a !== currentUser?.profilePhotoUrl
        ) || '';

      if (onInitiateVoiceCall) {
        onInitiateVoiceCall({
          participantName: otherName,
          participantAvatar: otherAvatar,
          isVideo,
          conversationId: activeConversation.id
        });
      }
    },
    [activeConversation, currentUser, onInitiateVoiceCall]
  );

  const openDirectChat = useCallback(
    async (user: { id?: string; name: string; avatar?: string; phone?: string }) => {
      try {
        const storeConvs = useAppStore.getState().conversations;
        const existing = storeConvs.find((c) => {
          if (user.id && c.participantIds?.includes(user.id)) return true;
          if (user.name && Object.values(c.participantNames || {}).includes(user.name)) return true;
          return false;
        });

        if (existing) {
          setActiveConversation(existing);
          return;
        }

        const res = await apiFetch('/api/conversations', {
          method: 'POST',
          headers: { 'Content-Type': 'application/json' },
          body: JSON.stringify({
            participantId: user.id,
            participantName: user.name,
            type: 'direct'
          })
        });

        if (res.ok) {
          const conv = await res.json();
          setConversations((prev) => {
            const exists = prev.some((c) => c.id === conv.id);
            if (exists) {
              return prev.map((c) => (c.id === conv.id ? conv : c));
            }
            return [conv, ...prev];
          });
          setActiveConversation(conv);
        }
      } catch (err) {
        console.error('Error opening direct chat:', err);
      }
    },
    [setConversations, setActiveConversation]
  );

  // Auto-open direct chat when directChatUser prop is present
  useEffect(() => {
    if (directChatUser) {
      const u = {
        id: directChatUser.id,
        name: directChatUser.name || (directChatUser as any).fullName,
        avatar: directChatUser.avatar || (directChatUser as any).profilePhotoUrl,
        phone: directChatUser.phone
      };
      openDirectChat(u).then(() => {
        if (onClearDirectChatUser) {
          onClearDirectChatUser();
        }
      });
    }
  }, [directChatUser, openDirectChat, onClearDirectChatUser]);

  // Global Realtime subscription for ALL incoming messages to update conversations list & unread badge in real time
  useEffect(() => {
    if (!currentUser?.id) return;

    const rawUrl = (import.meta as any).env.VITE_SUPABASE_URL;
    if (!rawUrl || rawUrl.includes('placeholder')) return;

    const channelName = `global-messages-${currentUser.id}-${Math.random().toString(36).substring(2, 9)}`;
    const channel = supabase
      .channel(channelName)
      .on(
        'postgres_changes',
        {
          event: 'INSERT',
          schema: 'public',
          table: 'messages'
        },
        (payload) => {
          const newMsg = payload.new as any;
          if (!newMsg || newMsg.sender_id === currentUser.id) return;

          const storeConvs = useAppStore.getState().conversations;
          const targetConv = storeConvs.find((c) => c.id === newMsg.conversation_id);

          if (targetConv) {
            const isCurrentActive = useAppStore.getState().activeConversation?.id === newMsg.conversation_id;
            const updated = storeConvs.map((c) => {
              if (c.id === newMsg.conversation_id) {
                return {
                  ...c,
                  lastMessageText: newMsg.text || (newMsg.image_url ? '📷 Imagem' : newMsg.audio_url ? '🎤 Áudio' : ''),
                  lastMessageTime: newMsg.created_at,
                  unreadCount: !isCurrentActive ? (c.unreadCount || 0) + 1 : c.unreadCount || 0
                };
              }
              return c;
            });
            setConversations(updated);
          } else {
            apiFetch('/api/conversations')
              .then((res) => res.json())
              .then((data) => {
                if (Array.isArray(data)) setConversations(data);
              })
              .catch(console.error);
          }
        }
      )
      .subscribe();

    return () => {
      supabase.removeChannel(channel);
    };
  }, [currentUser?.id, setConversations]);

  const editMessage = useCallback(async (messageId: string, text: string) => {
    try {
      const res = await apiFetch(`/api/messages/${messageId}`, {
        method: 'PUT',
        headers: { 'Content-Type': 'application/json' },
        body: JSON.stringify({ text })
      });
      if (res.ok) {
        setMessages(prev => prev.map(m => m.id === messageId ? { ...m, text, isEdited: true } : m));
      }
    } catch (err) {
      console.error('Error editing message:', err);
    }
  }, [setMessages]);

  const deleteMessage = useCallback(async (messageId: string) => {
    try {
      const res = await apiFetch(`/api/messages/${messageId}`, {
        method: 'DELETE'
      });
      if (res.ok) {
        setMessages(prev => prev.filter(m => m.id !== messageId));
      }
    } catch (err) {
      console.error('Error deleting message:', err);
    }
  }, [setMessages]);

  const deleteConversation = useCallback(async (convId: string) => {
    try {
      const res = await apiFetch(`/api/conversations/${convId}`, {
        method: 'DELETE'
      });
      if (res.ok) {
        setConversations(prev => prev.filter(c => c.id !== convId));
        if (activeConversation?.id === convId) {
          setActiveConversation(null);
          setMessages([]);
        }
        return true;
      } else {
        const err = await res.json().catch(() => ({}));
        alert(err.error || 'Erro ao eliminar conversa.');
        return false;
      }
    } catch (err) {
      console.error('Error deleting conversation:', err);
      setConversations(prev => prev.filter(c => c.id !== convId));
      if (activeConversation?.id === convId) {
        setActiveConversation(null);
        setMessages([]);
      }
      return true;
    }
  }, [activeConversation, setActiveConversation, setConversations, setMessages]);

  const reactToMessage = useCallback(async (messageId: string, reactionType: ReactionType) => {
    try {
      const res = await apiFetch(`/api/messages/${messageId}/react`, {
        method: 'POST',
        headers: { 'Content-Type': 'application/json' },
        body: JSON.stringify({ type: reactionType })
      });
      if (res.ok) {
        const data = await res.json();
        setMessages(prev => prev.map(m => m.id === messageId ? {
          ...m,
          reactions: data.reactions,
          reactionCounts: data.reactionCounts,
          userReaction: data.userReaction
        } : m));
      }
    } catch (err) {
      console.error('Error reacting to message:', err);
    }
  }, [setMessages]);

  return {
    conversations,
    setConversations,
    updateConversations: setConversations,
    messages,
    setMessages,
    updateMessages: setMessages,
    activeConversation,
    setActiveConversation,
    sendMessage,
    startCall,
    openDirectChat,
    editMessage,
    deleteMessage,
    deleteConversation,
    reactToMessage,
    isLoading
  };
}
