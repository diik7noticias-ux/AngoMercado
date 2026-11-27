import { useEffect, useState } from 'react';
import { useAppStore } from '../store';
import { idbStorage } from '../store/idbStorage';
import { User } from '../types';
import { apiFetch } from '../utils/api';

export const useAuth = () => {
  const { currentUser, setCurrentUser, isHydrated } = useAppStore();
  const [forceReady, setForceReady] = useState(false);
  const [isLoggingIn, setIsLoggingIn] = useState(false);

  useEffect(() => {
    const timer = setTimeout(() => {
      setForceReady(true);
    }, 1500);
    return () => clearTimeout(timer);
  }, []);

  const isInitializing = !isHydrated && !forceReady;

  const login = (user: User) => {
    setIsLoggingIn(true);
    setCurrentUser(user);
    setTimeout(() => {
      setIsLoggingIn(false);
    }, 700);
  };

  const logout = async () => {
    try {
      await apiFetch('/api/auth/logout', { method: 'POST' });
    } catch (e) {
      console.error('Logout API call error:', e);
    }

    useAppStore.setState({
      currentUser: null,
      activeConversation: null,
      notifications: [],
      searchQuery: '',
      directChatUser: null,
      posts: [],
      comments: [],
      savedPosts: [],
      connections: [],
      conversations: [],
      messages: [],
      blocks: [],
      reports: [],
      suggestions: [],
    });

    if (typeof window !== 'undefined') {
      try {
        localStorage.clear();
        sessionStorage.clear();
        await idbStorage.removeItem('konexao-idb-storage');
      } catch (e) {
        console.error('Storage clear error:', e);
      }
      window.location.href = '/';
    }
  };

  const updateUser = (user: User) => {
    setCurrentUser(user);
  };

  return {
    currentUser,
    isInitializing,
    isLoggingIn,
    login,
    logout,
    updateUser
  };
};
