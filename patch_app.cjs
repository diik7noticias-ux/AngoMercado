const fs = require('fs');

let code = fs.readFileSync('src/App.tsx', 'utf8');

// Replace local state with zustand selection
code = code.replace(
  /const \[conversations, setConversations\] = useState<any\[\]>\(getStoredConversations\(\)\);/,
  'const conversations = useAppStore(state => state.conversations);'
);

// Remove the getStoredConversations import if it exists
code = code.replace(/import \{ getStoredConversations \} from '\.\/services\/store';/, '');

// Remove the event listener setup for konexao-conversations-updated
code = code.replace(/window\.addEventListener\('konexao-conversations-updated', handleUpdate\);/, '');
code = code.replace(/window\.removeEventListener\('konexao-conversations-updated', handleUpdate\);/, '');

// The handleUpdate function is now empty or just for other things, but let's see where it's defined
code = code.replace(/const handleUpdate = \(\) => \{\n\s*setConversations\(getStoredConversations\(\)\);\n\s*\};/g, '');

fs.writeFileSync('src/App.tsx', code);
