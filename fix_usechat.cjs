const fs = require('fs');
let code = fs.readFileSync('src/hooks/useChat.ts', 'utf8');

if (!code.includes('useAppStore')) {
  code = code.replace(/import \{ Conversation, Message, User \} from '\.\.\/types';/, "import { Conversation, Message, User } from '../types';\nimport { useAppStore } from '../store';");
}

code = code.replace(/const \[conversations, setConversations\] = useState<Conversation\[\]>\(\[\]\);/, 'const conversations = useAppStore(state => state.conversations);\n  const setConversations = useAppStore(state => state.setConversations);');
code = code.replace(/const \[messages, setMessages\] = useState<Message\[\]>\(\[\]\);/, 'const messages = useAppStore(state => state.messages);\n  const setMessages = useAppStore(state => state.setMessages);');
code = code.replace(/const \[activeConversation, setActiveConversation\] = useState<Conversation \| null>\(null\);/, 'const activeConversation = useAppStore(state => state.activeConversation);\n  const setActiveConversation = useAppStore(state => state.setActiveConversation);');

fs.writeFileSync('src/hooks/useChat.ts', code);
