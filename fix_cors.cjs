const fs = require('fs');

let content = fs.readFileSync('server.ts', 'utf8');

const startIdx = content.indexOf("const EXACT_ALLOWED_ORIGINS =");
const endIdx = content.indexOf("app.use(cors(corsOptions));");

if (startIdx !== -1 && endIdx !== -1) {
  const replacement = `const PROD_ALLOWED_ORIGINS = new Set<string>([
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
};\n`;

  content = content.slice(0, startIdx) + replacement + content.slice(endIdx);
  fs.writeFileSync('server.ts', content);
  console.log('CORS replaced successfully!');
} else {
  console.error('Start or end index not found');
}
