const fs = require('fs');

const files = ['src/pages/MundoFeed.tsx', 'src/pages/MercadoFeed.tsx', 'src/pages/ComunidadeFeed.tsx'];

for (const file of files) {
  let code = fs.readFileSync(file, 'utf8');

  // Remove old imports
  code = code.replace(/getStoredComments,?\s*/g, '');
  code = code.replace(/saveStoredComments,?\s*/g, '');
  code = code.replace(/getStoredSavedPostIds,?\s*/g, '');
  code = code.replace(/saveStoredSavedPostIds,?\s*/g, '');
  code = code.replace(/getStoredConnections,?\s*/g, '');
  code = code.replace(/getStoredConversations,?\s*/g, '');
  code = code.replace(/saveStoredConversations,?\s*/g, '');
  code = code.replace(/getStoredMessages,?\s*/g, '');
  code = code.replace(/saveStoredMessages,?\s*/g, '');

  // Add new hooks imports
  if (!code.includes('useComments')) {
    code = code.replace(
      /import \{ usePosts \} from '\.\.\/hooks\/usePosts';/,
      "import { usePosts } from '../hooks/usePosts';\nimport { useComments } from '../hooks/useComments';\nimport { useConnections } from '../hooks/useConnections';\nimport { useSavedPosts } from '../hooks/useSavedPosts';\nimport { useChat } from '../hooks/useChat';"
    );
  }

  // Inject hooks inside component
  const componentMatch = code.match(/export function (MundoFeed|MercadoFeed|ComunidadeFeed)\(\) \{\n/);
  if (componentMatch) {
    code = code.replace(
      componentMatch[0],
      `${componentMatch[0]}  const { comments, addComment } = useComments();\n  const { connections } = useConnections();\n  const { savedPostIds, toggleSavedPost } = useSavedPosts();\n  const { conversations, updateConversations, messages, updateMessages } = useChat({ currentUser: undefined });\n`
    );
  }

  // Replace usages:
  // getStoredSavedPostIds() is now savedPostIds
  // setSavedPostIds(getStoredSavedPostIds()) can be removed, wait, state might exist.
  code = code.replace(/const \[savedPostIds, setSavedPostIds\] = useState<string\[\]>\(\[\]\);/g, '');
  code = code.replace(/setSavedPostIds\(getStoredSavedPostIds\(\)\);/g, '');
  
  // saveStoredSavedPostIds(...) -> toggleSavedPost
  // The toggle logic usually does: const updated = ... setSavedPostIds(updated); saveStored...
  // Let's just use toggleSavedPost
  code = code.replace(
    /const updatedSaved = savedPostIds\.includes\(postId\)\s*\?\s*savedPostIds\.filter\(\(id\) => id !== postId\)\s*:\s*\[\.\.\.savedPostIds, postId\];\s*setSavedPostIds\(updatedSaved\);\s*saveStoredSavedPostIds\(updatedSaved\);/g,
    'toggleSavedPost(postId);'
  );

  // comments
  code = code.replace(/const allComments = getStoredComments\(\)\.filter\(\(c\) => c\.postId === post\.id\);/g, 'const allComments = comments.filter((c) => c.postId === post.id);');
  code = code.replace(/const allStored = getStoredComments\(\);\s*saveStoredComments\(\[newComment, \.\.\.allStored\]\);/g, 'addComment(newComment);');

  // connections
  code = code.replace(/const loadedConnections = getStoredConnections\(\);/g, '');
  // sometimes it is 'loadedConnections' and sometimes 'connections'. The hook provides 'connections'.
  code = code.replace(/loadedConnections/g, 'connections');

  // chat
  code = code.replace(/const loadedConvs = getStoredConversations\(\);/g, '');
  code = code.replace(/const loadedMsgs = getStoredMessages\(\);/g, '');
  
  code = code.replace(/const existingConvs = getStoredConversations\(\);/g, '');
  code = code.replace(/const existingMsgs = getStoredMessages\(\);/g, '');
  code = code.replace(/existingConvs/g, 'conversations');
  code = code.replace(/existingMsgs/g, 'messages');
  code = code.replace(/loadedConvs/g, 'conversations');
  code = code.replace(/loadedMsgs/g, 'messages');

  code = code.replace(/saveStoredConversations\(([^)]+)\);/g, 'updateConversations($1);');
  code = code.replace(/saveStoredMessages\(([^)]+)\);/g, 'updateMessages($1);');

  fs.writeFileSync(file, code);
}
