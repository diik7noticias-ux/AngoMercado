const fs = require('fs');

let code = fs.readFileSync('src/store/index.ts', 'utf8');

// Ensure Conversation, Message types are imported
if (!code.includes('Conversation')) {
  code = code.replace(/import \{ User \} from '\.\.\/types';/, "import { User, Conversation, Message } from '../types';");
}

code = code.replace(/interface AppState \{/, `interface AppState {
  conversations: Conversation[];
  setConversations: (conversations: Conversation[]) => void;
  messages: Message[];
  setMessages: (messages: Message[]) => void;
  activeConversation: Conversation | null;
  setActiveConversation: (conv: Conversation | null) => void;
  updateConversations: (conversations: Conversation[]) => void;
  updateMessages: (messages: Message[]) => void;`);

code = code.replace(/export const useAppStore = create<AppState>\(\(set\) => \(\{/, `export const useAppStore = create<AppState>((set) => ({
  conversations: [],
  setConversations: (conversations) => set({ conversations }),
  messages: [],
  setMessages: (messages) => set({ messages }),
  activeConversation: null,
  setActiveConversation: (conv) => set({ activeConversation: conv }),
  updateConversations: (conversations) => set({ conversations }),
  updateMessages: (messages) => set({ messages }),`);

fs.writeFileSync('src/store/index.ts', code);
