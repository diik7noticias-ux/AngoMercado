const fs = require('fs');
let code = fs.readFileSync('src/store/index.ts', 'utf8');

if (!code.includes('getStoredConversations')) {
  code = code.replace(
    /import \{ User, Conversation, Message \} from '\.\.\/types';/,
    "import { User, Conversation, Message } from '../types';\nimport { getStoredConversations, getStoredMessages, saveStoredConversations, saveStoredMessages } from '../services/chatService';"
  );
}

// Update create<AppState>...
code = code.replace(
  /export const useAppStore = create<AppState>\(\(set\) => \(\{\n  conversations: \[\],\n  setConversations: \(conversations\) => set\(\{ conversations \}\),\n  messages: \[\],\n  setMessages: \(messages\) => set\(\{ messages \}\),\n  activeConversation: null,\n  setActiveConversation: \(conv\) => set\(\{ activeConversation: conv \}\),\n  updateConversations: \(conversations\) => set\(\{ conversations \}\),\n  updateMessages: \(messages\) => set\(\{ messages \}\),/,
  `export const useAppStore = create<AppState>((set) => ({
  conversations: getStoredConversations(),
  setConversations: (conversations) => {
    saveStoredConversations(conversations);
    set({ conversations });
  },
  messages: getStoredMessages(),
  setMessages: (messages) => {
    saveStoredMessages(messages);
    set({ messages });
  },
  activeConversation: null,
  setActiveConversation: (conv) => set({ activeConversation: conv }),
  updateConversations: (conversations) => {
    saveStoredConversations(conversations);
    set({ conversations });
  },
  updateMessages: (messages) => {
    saveStoredMessages(messages);
    set({ messages });
  },`
);

fs.writeFileSync('src/store/index.ts', code);
