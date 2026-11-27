const fs = require('fs');
const files = ['src/pages/ComunidadeFeed.tsx', 'src/pages/MercadoFeed.tsx', 'src/pages/MundoFeed.tsx'];
for (const file of files) {
  let code = fs.readFileSync(file, 'utf8');
  code = code.replace(/setSavedPostIds\([^)]*\);/g, '');
  fs.writeFileSync(file, code);
}
