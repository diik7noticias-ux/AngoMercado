const fs = require('fs');
const files = ['src/pages/MundoFeed.tsx', 'src/pages/MercadoFeed.tsx', 'src/pages/ComunidadeFeed.tsx'];
for (const file of files) {
  let code = fs.readFileSync(file, 'utf8');
  code = code.replace(/const \[connections,\s*setConnections\] = useState<Connection\[\]>\(\[\]\);/g, '');
  code = code.replace(/setConnections\([^)]*\);/g, '');
  fs.writeFileSync(file, code);
}
