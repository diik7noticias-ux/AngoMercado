const fs = require('fs');

const feeds = [
  'src/pages/MundoFeed.tsx',
  'src/pages/ComunidadeFeed.tsx',
  'src/pages/MercadoFeed.tsx'
];

for (const file of feeds) {
  let code = fs.readFileSync(file, 'utf8');

  // Remove handleOpenComments
  code = code.replace(/const handleOpenComments = \([\s\S]*?setCommentsList\(allComments\);\s*\};/g, '');

  fs.writeFileSync(file, code);
}
