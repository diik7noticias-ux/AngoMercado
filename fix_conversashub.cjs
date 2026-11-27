const fs = require('fs');
let code = fs.readFileSync('src/pages/ConversasHub.tsx', 'utf8');

code = code.replace(/setConversations\(([^)]+)\);\s*saveStoredConversations\([^)]+\);/g, 'updateConversations($1);');
code = code.replace(/saveStoredConversations\(([^)]+)\);/g, 'updateConversations($1);');

code = code.replace(
  /const \{\s*conversations,\s*setConversations,\s*messages,\s*activeConversation,\s*setActiveConversation,\s*sendMessage,\s*openDirectChat\s*\} = useChat\(/g,
  "const { conversations, updateConversations, messages, activeConversation, setActiveConversation, sendMessage, openDirectChat } = useChat("
);

fs.writeFileSync('src/pages/ConversasHub.tsx', code);
