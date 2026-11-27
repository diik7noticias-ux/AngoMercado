const fs = require('fs');
let code = fs.readFileSync('src/services/chatService.ts', 'utf8');

code = code.replace(/localStorage\.getItem\([^)]+\)/g, '(undefined as any)');
code = code.replace(/localStorage\.setItem\([^)]+\)/g, 'undefined');

code = `import { Conversation, Message, CallLog, LiveStream } from '../types';
import { useDataStore } from '../store/dataStore';

export const CHAT_STORAGE_KEYS = {
  CONVERSATIONS: 'konexao_conversations',
  MESSAGES: 'konexao_messages',
  CALL_LOGS: 'konexao_call_logs',
  LIVE_STREAMS: 'konexao_live_streams'
};

const INITIAL_CONVERSATIONS: Conversation[] = [
  {
    id: 'conv-1',
    type: 'market',
    participantIds: ['u-curr', 'u-mateus'],
    participantNames: { 'u-curr': 'Eu', 'u-mateus': 'Mateus Manuel' },
    participantAvatars: {
      'u-curr': 'https://images.unsplash.com/photo-1534528741775-53994a69daeb?w=150',
      'u-mateus': 'https://images.unsplash.com/photo-1507003211169-0a1dd7228f2d?w=150'
    },
    participantPhones: { 'u-mateus': '912345678' },
    lastMessageText: 'Olá! O iPhone 13 Pro ainda está disponível?',
    lastMessageTime: new Date(Date.now() - 1800 * 1000).toISOString(),
    lastInteractionType: 'message',
    unreadCount: 1,
    isFavorite: true
  }
];

const INITIAL_MESSAGES: Message[] = [
  {
    id: 'msg-1',
    conversationId: 'conv-1',
    senderId: 'u-curr',
    senderName: 'Eu',
    text: 'Olá! O iPhone 13 Pro ainda está disponível?',
    createdAt: new Date(Date.now() - 1800 * 1000).toISOString()
  }
];

export function getStoredConversations(): Conversation[] {
  const convs = useDataStore.getState().conversations;
  if (!convs || convs.length === 0) {
    useDataStore.getState().setConversations(INITIAL_CONVERSATIONS);
    return INITIAL_CONVERSATIONS;
  }
  return convs;
}

export function saveStoredConversations(conversations: Conversation[]) {
  useDataStore.getState().setConversations(conversations);
  if (typeof window !== 'undefined') {
    window.dispatchEvent(new Event('konexao-conversations-updated'));
  }
}

export function getStoredMessages(): Message[] {
  const data = useDataStore.getState().messages;
  if (!data || data.length === 0) {
    useDataStore.getState().setMessages(INITIAL_MESSAGES);
    return INITIAL_MESSAGES;
  }
  
  const now = Date.now();
  const cleaned = data.filter(m => {
    if (m.imageUrl || m.audioUrl) {
      if (m.expiresAt) {
        return now < new Date(m.expiresAt).getTime();
      }
      return true;
    }
    return true;
  });

  if (cleaned.length !== data.length) {
    useDataStore.getState().setMessages(cleaned);
  }

  return cleaned;
}

export function saveStoredMessages(messages: Message[]) {
  useDataStore.getState().setMessages(messages);
}
`;

fs.writeFileSync('src/services/chatService.ts', code);
