const fs = require('fs');

const files = ['src/pages/MundoFeed.tsx', 'src/pages/MercadoFeed.tsx', 'src/pages/ComunidadeFeed.tsx'];

for (const file of files) {
  let code = fs.readFileSync(file, 'utf8');

  code = code.replace(/const connections = \(\);/g, '');
  code = code.replace(/const loadedSaved = \(\);/g, '');
  code = code.replace(/setConnections\(connections\);/g, '');
  code = code.replace(/setSavedPostIds\(loadedSaved\);/g, '');
  code = code.replace(/const allComments = \(\)\.filter\(\(c\) => c\.postId === post\.id\);/g, 'const allComments = comments.filter((c) => c.postId === post.id);');
  code = code.replace(/const allStored = \(\);/g, '');
  code = code.replace(/addComment\(\[newComment, \.\.\.allStored\]\);/g, 'addComment(newComment);');
  
  // also getStoredConversations replaced by empty
  code = code.replace(/const conversations = \(\);/g, '');
  code = code.replace(/const messages = \(\);/g, '');

  fs.writeFileSync(file, code);
}
