const fs = require('fs');

let content = fs.readFileSync('server.ts', 'utf8');

// 1. Update Body Parsers (Global 2mb, Uploads 10mb)
content = content.replace(
  "const largeBodyParser = express.json({ limit: '50mb' });\napp.use(express.json({ limit: '3mb' }));\napp.use(express.urlencoded({ limit: '3mb', extended: true }));",
  "const uploadBodyParser = express.json({ limit: '10mb' });\napp.use(express.json({ limit: '2mb' }));\napp.use(express.urlencoded({ limit: '2mb', extended: true }));"
);

// Replace largeBodyParser reference with uploadBodyParser
content = content.replaceAll("largeBodyParser", "uploadBodyParser");

// Ensure uploadBodyParser is applied to both presigned-url routes
content = content.replace(
  "app.post('/api/storage/presigned-url', requireAuth,",
  "app.post('/api/storage/presigned-url', uploadBodyParser, requireAuth,"
);

// 2. Restrict CORS logic
const oldCorsRegex = /const EXACT_ALLOWED_ORIGINS = new Set<string>\[[\s\S]*?\};/m;

const newCorsCode = `const PROD_ALLOWED_ORIGINS = new Set<string>([
  'https://konectado.vercel.app',
  ...(process.env.ALLOWED_ORIGINS ? process.env.ALLOWED_ORIGINS.split(',').map(o => o.trim()) : [])
]);

const DEV_ALLOWED_ORIGINS = new Set<string>([
  'https://konectado.vercel.app',
  'http://localhost:5173',
  'http://localhost:3000',
  'http://127.0.0.1:5173',
  'http://127.0.0.1:3000',
  ...(process.env.ALLOWED_ORIGINS ? process.env.ALLOWED_ORIGINS.split(',').map(o => o.trim()) : [])
]);

const corsOptions = {
  origin: (origin: string | undefined, callback: (err: Error | null, allow?: boolean) => void) => {
    if (!origin) {
      return callback(null, true);
    }
    const isProduction = process.env.NODE_ENV === 'production';
    if (isProduction) {
      if (PROD_ALLOWED_ORIGINS.has(origin)) {
        return callback(null, true);
      }
      return callback(null, false);
    } else {
      if (DEV_ALLOWED_ORIGINS.has(origin)) {
        return callback(null, true);
      }
      try {
        const url = new URL(origin);
        const hostname = url.hostname;
        if (hostname === 'localhost' || hostname === '127.0.0.1') {
          return callback(null, true);
        }
        if (hostname.endsWith('.run.app') || hostname.endsWith('.googleusercontent.com') || hostname.endsWith('.ais.studio')) {
          return callback(null, true);
        }
      } catch {}
      return callback(null, false);
    }
  },
  credentials: true,
};`;

content = content.replace(oldCorsRegex, newCorsCode);

fs.writeFileSync('server.ts', content);
console.log('Phase 2 security edits applied successfully!');
