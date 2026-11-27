const fs = require('fs');

const files = ['src/pages/MundoFeed.tsx', 'src/pages/ComunidadeFeed.tsx'];

for (const file of files) {
  let code = fs.readFileSync(file, 'utf8');
  code = code.replace(/addComment\n\s*\(\[newComment, \.\.\.allStored\]\);/g, 'addComment(newComment);');
  code = code.replace(/addComment\(\n\s*\[newComment, \.\.\.allStored\]\n\s*\);/g, 'addComment(newComment);');
  code = code.replace(/addComment\(\s*\[newComment, \.\.\.allStored\]\s*\);/g, 'addComment(newComment);');
  fs.writeFileSync(file, code);
}
