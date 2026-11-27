const fs = require('fs');
let code = fs.readFileSync('src/hooks/useChat.ts', 'utf8');

code = code.replace(/return \{\n    conversations,/, `
  const updateConversations = useCallback((newConvs: Conversation[]) => {
    setConversations(newConvs);
    saveStoredConversations(newConvs);
  }, []);

  const updateMessages = useCallback((newMsgs: Message[]) => {
    setMessages(newMsgs);
    saveStoredMessages(newMsgs);
  }, []);

  return {
    updateConversations,
    updateMessages,
    conversations,`);
fs.writeFileSync('src/hooks/useChat.ts', code);
