const fs = require('fs');

let content = fs.readFileSync('server.ts', 'utf8');

// 1. JWT Secret: remove default string fallback and create getJwtSecret
content = content.replace(
  "const SUPABASE_JWT_SECRET = process.env.SUPABASE_JWT_SECRET || 'konexao-default-jwt-secret-key-2026';",
  `const SUPABASE_JWT_SECRET = process.env.SUPABASE_JWT_SECRET;
if (!SUPABASE_JWT_SECRET) {
  console.error("❌ ERRO FATAL DE SEGURANÇA: A variável de ambiente SUPABASE_JWT_SECRET não está definida!");
}

const getJwtSecret = () => {
  if (!SUPABASE_JWT_SECRET) {
    throw new Error('SUPABASE_JWT_SECRET não está configurado.');
  }
  return new TextEncoder().encode(SUPABASE_JWT_SECRET);
};`
);

// Replace all instances of `new TextEncoder().encode(SUPABASE_JWT_SECRET)` with `getJwtSecret()`
content = content.replace(/new TextEncoder\(\)\.encode\(SUPABASE_JWT_SECRET\)/g, "getJwtSecret()");

// 2. Restrição de CORS: exact domains matching https://konectado.vercel.app
const oldCorsRegex = /const corsOptions = \{[\s\S]*?\};/m;
const newCorsOptions = `const EXACT_ALLOWED_ORIGINS = new Set<string>([
  'https://konectado.vercel.app',
  'http://localhost:3000',
  'http://localhost:5173',
  'http://127.0.0.1:3000',
  ...(process.env.ALLOWED_ORIGINS ? process.env.ALLOWED_ORIGINS.split(',').map(o => o.trim()) : [])
]);

const corsOptions = {
  origin: (origin: string | undefined, callback: (err: Error | null, allow?: boolean) => void) => {
    if (!origin) {
      return callback(null, true);
    }
    if (EXACT_ALLOWED_ORIGINS.has(origin)) {
      return callback(null, true);
    }
    try {
      const url = new URL(origin);
      const hostname = url.hostname;
      if (hostname === 'localhost' || hostname === '127.0.0.1') {
        return callback(null, true);
      }
      if (hostname.endsWith('.run.app') || hostname.endsWith('.googleusercontent.com')) {
        return callback(null, true);
      }
    } catch {}
    return callback(null, false);
  },
  credentials: true,
};`;

content = content.replace(oldCorsRegex, newCorsOptions);

// 3. Payload optimization: 3mb global, largeBodyParser middleware for uploads
content = content.replace(
  "app.use(express.json({ limit: '50mb' }));\napp.use(express.urlencoded({ limit: '50mb', extended: true }));",
  `const largeBodyParser = express.json({ limit: '50mb' });\napp.use(express.json({ limit: '3mb' }));\napp.use(express.urlencoded({ limit: '3mb', extended: true }));`
);

// Attach largeBodyParser to upload routes
content = content.replace(
  "app.post('/api/users/avatar', requireAuth,",
  "app.post('/api/users/avatar', largeBodyParser, requireAuth,"
);
content = content.replace(
  "app.post('/api/storage/vercel-blob', async (req, res) => {",
  "app.post('/api/storage/vercel-blob', largeBodyParser, async (req, res) => {"
);
content = content.replace(
  "app.post('/api/storage/presigned-url', async (req, res) => {",
  "app.post('/api/storage/presigned-url', largeBodyParser, async (req, res) => {"
);
content = content.replace(
  "app.post('/api/posts', requireAuth, createPostLimiter,",
  "app.post('/api/posts', largeBodyParser, requireAuth, createPostLimiter,"
);

// 4. Sanitize 500 catch error messages
// Replace res.status(500).json({ error: err.message ... }) with console.error and generic message
content = content.replace(/res\.status\(500\)\.json\(\{ error: err\.message \|\| '[^']+' \}\);/g, "console.error('API Error:', err);\n    res.status(500).json({ error: 'Erro interno do servidor' });");
content = content.replace(/res\.status\(500\)\.json\(\{ error: error\.message \|\| '[^']+' \}\);/g, "console.error('API Error:', error);\n    res.status(500).json({ error: 'Erro interno do servidor' });");
content = content.replace(/res\.status\(500\)\.json\(\{ error: err\.message \}\);/g, "console.error('API Error:', err);\n    res.status(500).json({ error: 'Erro interno do servidor' });");
content = content.replace(/res\.status\(500\)\.json\(\{ error: fetchErr\.message \}\);/g, "console.error('API Error:', fetchErr);\n    res.status(500).json({ error: 'Erro interno do servidor' });");

fs.writeFileSync('server.ts', content);
console.log('Phase 1 security edits applied to server.ts!');
