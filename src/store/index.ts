import { create } from 'zustand';
import { persist, createJSONStorage } from 'zustand/middleware';
import { idbStorage } from './idbStorage';
import { User, Conversation, Message, Post, Comment, Connection, Block, Report, Suggestion } from '../types';

import { INITIAL_CONNECTIONS, INITIAL_CONVERSATIONS, INITIAL_MESSAGES } from '../mocks';

interface AppState {
  isHydrated: boolean;
  setIsHydrated: (hydrated: boolean) => void;
  // Common / App properties
  activeConversation: Conversation | null;
  setActiveConversation: (conv: Conversation | null) => void;
  currentUser: User | null;
  setCurrentUser: (user: User | null) => void;
  notifications: any[];
  setNotifications: (notifs: any[]) => void;
  markNotificationRead: (id?: string) => void;
  theme: string;
  setTheme: (theme: string) => void;
  searchQuery: string;
  setSearchQuery: (query: string) => void;
  directChatUser: { id?: string; name: string; avatar: string; phone: string } | null;
  setDirectChatUser: (user: { id?: string; name: string; avatar: string; phone: string } | null) => void;
  openDirectChatWithUser: (user: { id?: string; name: string; avatar: string; phone: string }, navigate?: (path: string) => void) => void;
  loadingTab: 'mercado' | 'comunidade' | 'mundo' | 'conversas' | null;
  setLoadingTab: (tab: 'mercado' | 'comunidade' | 'mundo' | 'conversas' | null) => void;
  isImmersiveMode: boolean;
  setIsImmersiveMode: (value: boolean) => void;

  // Persistent properties (consolidated from useDataStore)
  posts: Post[];
  comments: Comment[];
  savedPosts: string[];
  connections: Connection[];
  conversations: Conversation[];
  messages: Message[];
  blocks: Block[];
  reports: Report[];
  suggestions: Suggestion[];

  setPosts: (posts: Post[] | ((prev: Post[]) => Post[])) => void;
  setComments: (comments: Comment[]) => void;
  setSavedPosts: (savedPosts: string[]) => void;
  setConnections: (connections: Connection[]) => void;
  setConversations: (conversations: Conversation[] | ((prev: Conversation[]) => Conversation[])) => void;
  setMessages: (messages: Message[] | ((prev: Message[]) => Message[])) => void;
  setBlocks: (blocks: Block[]) => void;
  setReports: (reports: Report[]) => void;
  setSuggestions: (suggestions: Suggestion[]) => void;

  // Compatibility / Helpers
  updateConversations: (conversations: Conversation[] | ((prev: Conversation[]) => Conversation[])) => void;
  updateMessages: (messages: Message[] | ((prev: Message[]) => Message[])) => void;
}

export const useAppStore = create<AppState>()(
  persist(
    (set) => ({
      isHydrated: false,
      setIsHydrated: (hydrated) => set({ isHydrated: hydrated }),
      // State defaults
      activeConversation: null,
      setActiveConversation: (conv) => set({ activeConversation: conv }),
      currentUser: null,
      setCurrentUser: (user) => set({ currentUser: user, theme: user?.theme || 'Claro' }),
      notifications: [],
      setNotifications: (notifs) => set({ notifications: notifs }),
      markNotificationRead: (id) => set((state) => ({
        notifications: state.notifications.map((n) =>
          !id || n.id === id ? { ...n, is_read: true } : n
        )
      })),
      theme: 'Claro',
      setTheme: (theme) => set({ theme }),
      searchQuery: '',
      setSearchQuery: (query) => set({ searchQuery: query }),
      directChatUser: null,
      setDirectChatUser: (user) => set({ directChatUser: user }),
      openDirectChatWithUser: (user, navigate) => {
        set({ directChatUser: user });
        if (navigate) {
          navigate('/conversas');
        }
      },
      loadingTab: null,
      setLoadingTab: (tab) => set({ loadingTab: tab }),
      isImmersiveMode: false,
      setIsImmersiveMode: (value) => set({ isImmersiveMode: value }),

      posts: [],
      comments: [],
      savedPosts: [],
      connections: INITIAL_CONNECTIONS,
      conversations: INITIAL_CONVERSATIONS,
      messages: INITIAL_MESSAGES,
      blocks: [],
      reports: [],
      suggestions: [],

      setPosts: (posts) => set((state) => ({ posts: typeof posts === 'function' ? posts(state.posts) : posts })),
      setComments: (comments) => set({ comments }),
      setSavedPosts: (savedPosts) => set({ savedPosts }),
      setConnections: (connections) => set({ connections }),
      setConversations: (conversations) => set((state) => ({ conversations: typeof conversations === 'function' ? conversations(state.conversations) : conversations })),
      setMessages: (messages) => set((state) => ({ messages: typeof messages === 'function' ? messages(state.messages) : messages })),
      setBlocks: (blocks) => set({ blocks }),
      setReports: (reports) => set({ reports }),
      setSuggestions: (suggestions) => set({ suggestions }),

      updateConversations: (conversations) => set((state) => ({ conversations: typeof conversations === 'function' ? conversations(state.conversations) : conversations })),
      updateMessages: (messages) => set((state) => ({ messages: typeof messages === 'function' ? messages(state.messages) : messages })),
    }),
    {
      name: 'konexao-idb-storage',
      storage: createJSONStorage(() => idbStorage),
      onRehydrateStorage: () => (state) => {
        state?.setIsHydrated(true);
      },
      partialize: (state) => ({
        currentUser: state.currentUser,
        comments: state.comments,
        savedPosts: state.savedPosts,
        blocks: state.blocks,
        reports: state.reports,
        suggestions: state.suggestions,
        theme: state.theme,
      }),
    }
  )
);
