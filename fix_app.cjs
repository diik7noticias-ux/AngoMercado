const fs = require('fs');

let code = fs.readFileSync('src/App.tsx', 'utf8');

// The storage listener was probably to sync tabs. 
// We can redefine handleUpdate to fetch from storage and update store.
if (!code.includes('import { getStoredConversations } from \'./services/chatService\';')) {
  code = code.replace(
    /import \{ User, Contact \} from '\.\/types';/,
    "import { User, Contact } from './types';\nimport { getStoredConversations } from './services/chatService';"
  );
}

// Add setConversations to store picking
code = code.replace(
  /const conversations = useAppStore\(state => state\.conversations\);/,
  "const conversations = useAppStore(state => state.conversations);\n  const setConversations = useAppStore(state => state.setConversations);"
);

// Define handleUpdate before useEffect
code = code.replace(
  /useEffect\(\(\) => \{/,
  `const handleUpdate = () => {
    setConversations(getStoredConversations());
  };
  useEffect(() => {`
);

fs.writeFileSync('src/App.tsx', code);
