import { useState, useEffect, useCallback } from 'react';
import { useAppStore } from '../store';
import { apiFetch } from '../utils/api';
import { supabase } from '../utils/supabase';
import { getStoredConversations } from '../services/chatService';

export const useNotifications = (userId?: string) => {
  const { notifications, setNotifications, markNotificationRead } = useAppStore();
  const [conversations, setConversations] = useState<any[]>(() => getStoredConversations());

  const fetchNotifications = async () => {
    if (!userId) return;
    try {
      const response = await apiFetch(`/api/notifications?userId=${userId}`);
      if (response.ok) {
        const data = await response.json();
        setNotifications(data);
      }
    } catch (error) {
      console.error('Error fetching notifications:', error);
    }
  };

  const refreshConversations = useCallback(() => {
    setConversations(getStoredConversations());
  }, []);

  useEffect(() => {
    const handleConvUpdate = () => {
      refreshConversations();
    };

    window.addEventListener('konexao-conversations-updated', handleConvUpdate);
    window.addEventListener('storage', handleConvUpdate);

    return () => {
      window.removeEventListener('konexao-conversations-updated', handleConvUpdate);
      window.removeEventListener('storage', handleConvUpdate);
    };
  }, [refreshConversations]);

  useEffect(() => {
    if (userId) {
      fetchNotifications();

      let notifChannel: any = null;
      let convChannel: any = null;

      const rawUrl = (import.meta as any).env.VITE_SUPABASE_URL;
      if (rawUrl && !rawUrl.includes('placeholder')) {
        const notifChannelName = `notif-user-${userId}-${Math.random().toString(36).substring(2, 9)}`;
        notifChannel = supabase
          .channel(notifChannelName)
          .on(
            'postgres_changes',
            {
              event: 'INSERT',
              schema: 'public',
              table: 'notifications',
              filter: `user_id=eq.${userId}`
            },
            (payload) => {
              setNotifications([payload.new, ...useAppStore.getState().notifications]);
            }
          )
          .subscribe();

        const convChannelName = `notif-conversations-${userId}-${Math.random().toString(36).substring(2, 9)}`;
        convChannel = supabase
          .channel(convChannelName)
          .on(
            'postgres_changes',
            {
              event: '*',
              schema: 'public',
              table: 'conversations'
            },
            () => {
              refreshConversations();
            }
          )
          .subscribe();
      }

      return () => {
        if (notifChannel) supabase.removeChannel(notifChannel);
        if (convChannel) supabase.removeChannel(convChannel);
      };
    }
  }, [userId, refreshConversations]);

  const markAsRead = async (id?: string) => {
    markNotificationRead(id); // optimistic update
    if (!userId) return;
    try {
      await apiFetch('/api/notifications/mark-read', {
        method: 'POST',
        headers: { 'Content-Type': 'application/json' },
        body: JSON.stringify(id ? { id } : { all: true, userId })
      });
    } catch (error) {
      console.error('Error marking notification read:', error);
    }
  };

  const unreadSystemNotifs = notifications.filter((n) => !n.is_read);
  const unreadNotificationsCount = unreadSystemNotifs.length;

  const unreadConversasCount = conversations.reduce((acc, c) => acc + (c.unreadCount || 0), 0);

  const unreadDirectMsgs = conversations.filter((c) => c.type === 'direct').reduce((acc, c) => acc + (c.unreadCount || 0), 0);
  const unreadMercadoMsgs = conversations.filter((c) => c.type === 'market').reduce((acc, c) => acc + (c.unreadCount || 0), 0);
  const unreadComunidadeMsgs = conversations.filter((c) => c.type === 'community').reduce((acc, c) => acc + (c.unreadCount || 0), 0);

  const unreadMercadoSystem = unreadSystemNotifs.filter((n) => ['market_message', 'market_reaction', 'market_sale'].includes(n.type)).length;
  const unreadMundoSystem = unreadSystemNotifs.filter((n) => ['comment', 'reaction', 'share'].includes(n.type)).length;
  const unreadComunidadeSystem = unreadSystemNotifs.filter((n) => ['community_comment', 'community_reaction', 'community_live'].includes(n.type)).length;

  const getContextualNotificationCount = (tab: string) => {
    if (tab === 'mercado') return unreadMercadoSystem + unreadMercadoMsgs;
    if (tab === 'comunidade') return unreadComunidadeSystem + unreadComunidadeMsgs;
    if (tab === 'mundo') return unreadMundoSystem + unreadDirectMsgs;
    return unreadNotificationsCount + unreadConversasCount;
  };

  return {
    notifications,
    conversations,
    unreadNotificationsCount,
    unreadConversasCount,
    unreadDirectMsgs,
    unreadMercadoMsgs,
    unreadComunidadeMsgs,
    getContextualNotificationCount,
    markAsRead,
    fetchNotifications,
    refreshConversations
  };
};
