const fs = require('fs');
let code = fs.readFileSync('src/pages/ConversasHub.tsx', 'utf8');

// replace getStoredConnections
code = code.replace(
  /import \{\s*getStoredConversations,\s*saveStoredConversations,\s*getStoredMessages,\s*saveStoredMessages,\s*getStoredConnections\s*\} from '\.\.\/services\/store';/,
  ''
);

code = code.replace(
  /import \{ useChat \} from '\.\.\/hooks\/useChat';/,
  "import { useChat } from '../hooks/useChat';\nimport { useConnections } from '../hooks/useConnections';"
);

code = code.replace(
  /const \[connections, setConnections\] = useState<Connection\[\]>\(\[\]\);/,
  "const { connections } = useConnections();"
);

code = code.replace(
  /const loadedConns = getStoredConnections\(\);\s*setConnections\(loadedConns\);/,
  ""
);

code = code.replace(/setConnections\(loadedConns\);/g, "");

// find other saveStoredConversations manually using useChat's functions
// e.g., pin, mute, delete, mark as read

fs.writeFileSync('src/pages/ConversasHub.tsx', code);
