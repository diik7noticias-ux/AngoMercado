const fs = require('fs');

const files = ['src/pages/MundoFeed.tsx', 'src/pages/MercadoFeed.tsx', 'src/pages/ComunidadeFeed.tsx', 'src/pages/ConversasHub.tsx'];

for (const file of files) {
  let code = fs.readFileSync(file, 'utf8');
  code = code.replace(/,\s*,/g, ',');
  code = code.replace(/\{\s*,/g, '{');
  code = code.replace(/,\s*\}/g, '}');
  fs.writeFileSync(file, code);
}
