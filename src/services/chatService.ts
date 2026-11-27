import { Conversation, Message } from '../types';
import { useAppStore } from '../store';
import { INITIAL_CONVERSATIONS, INITIAL_MESSAGES } from '../mocks';

export const CHAT_STORAGE_KEYS = {
  CONVERSATIONS: 'konexao_conversations',
  MESSAGES: 'konexao_messages',
  CALL_LOGS: 'konexao_call_logs',
  LIVE_STREAMS: 'konexao_live_streams'
};

export function getStoredConversations(): Conversation[] {
  const convs = useAppStore.getState().conversations;
  if (!convs || convs.length === 0) {
    useAppStore.getState().setConversations(INITIAL_CONVERSATIONS);
    return INITIAL_CONVERSATIONS;
  }
  return convs;
}

export function saveStoredConversations(conversations: Conversation[]) {
  useAppStore.getState().setConversations(conversations);
}

export function getStoredMessages(): Message[] {
  const data = useAppStore.getState().messages;
  if (!data || data.length === 0) {
    useAppStore.getState().setMessages(INITIAL_MESSAGES);
    return INITIAL_MESSAGES;
  }
  return data;
}

export function saveStoredMessages(messages: Message[]) {
  useAppStore.getState().setMessages(messages);
}
