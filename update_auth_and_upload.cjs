const fs = require('fs');

// 1. Update server.ts
let serverContent = fs.readFileSync('server.ts', 'utf8');

// Update body limit to 100mb
serverContent = serverContent.replace(
  "const uploadBodyParser = express.json({ limit: '50mb' });",
  "const uploadBodyParser = express.json({ limit: '100mb' });"
);
serverContent = serverContent.replace(
  "app.use(express.json({ limit: '2mb' }));",
  "app.use(express.json({ limit: '100mb' }));"
);
serverContent = serverContent.replace(
  "app.use(express.urlencoded({ limit: '2mb', extended: true }));",
  "app.use(express.urlencoded({ limit: '100mb', extended: true }));"
);

// Update requireAuth with detailed logging
const oldRequireAuth = `const requireAuth = async (req: AuthRequest, res: express.Response, next: express.NextFunction) => {
  let token = req.cookies?.token;
  if (!token) {
    const authHeader = req.headers.authorization;
    if (authHeader && authHeader.startsWith('Bearer ')) {
      token = authHeader.split('Bearer ')[1];
    }
  }

  if (!token) {
    return res.status(401).json({ error: 'Unauthorized: Missing token' });
  }

  try {
    const secret = getJwtSecret();
    const { payload } = await jose.jwtVerify(token, secret);
    req.user = { id: payload.sub as string, token: token, tier: (payload.tier as string) || 'standard' };
    req.token = token;
    next();
  } catch (err) {
    return res.status(401).json({ error: 'Unauthorized: Invalid token' });
  }
};`;

const newRequireAuth = `const requireAuth = async (req: AuthRequest, res: express.Response, next: express.NextFunction) => {
  let token = req.cookies?.token;
  if (!token) {
    const authHeader = req.headers.authorization;
    if (authHeader && authHeader.startsWith('Bearer ')) {
      token = authHeader.split('Bearer ')[1];
    }
  }

  if (!token) {
    console.warn(\`[requireAuth 401] Token em falta na rota: \${req.method} \${req.originalUrl || req.path}\`);
    return res.status(401).json({ error: 'Sessão não autenticada. Por favor, inicie sessão.', code: 'UNAUTHORIZED' });
  }

  try {
    const secret = getJwtSecret();
    const { payload } = await jose.jwtVerify(token, secret);
    req.user = { id: payload.sub as string, token: token, tier: (payload.tier as string) || 'standard' };
    req.token = token;
    next();
  } catch (err: any) {
    console.warn(\`[requireAuth 401] Token inválido ou expirado na rota \${req.method} \${req.originalUrl || req.path}: \${err?.message || err}\`);
    return res.status(401).json({ error: 'Sessão expirada. Por favor, volte a iniciar sessão.', code: 'TOKEN_EXPIRED' });
  }
};`;

serverContent = serverContent.replace(oldRequireAuth, newRequireAuth);

// Replace route 1 presigned-url with consolidated endpoint
const oldRoute1Presigned = `// Presigned URL para upload direto de mídias/sementes no Supabase Storage
app.post('/api/storage/presigned-url', uploadBodyParser, requireAuth, async (req: AuthRequest, res) => {
  try {
    const { bucket, fileName, fileType } = req.body;

    const allowedBuckets = ['posts', 'avatars', 'chat'];
    if (!bucket || !allowedBuckets.includes(bucket)) {
      return res.status(400).json({ error: 'Bucket inválido. Buckets permitidos: posts, avatars, chat.' });
    }

    if (!fileName) {
      return res.status(400).json({ error: 'O nome do ficheiro (fileName) é obrigatório.' });
    }

    const admin = getSupabaseAdmin();
    const cleanFileName = fileName.replace(/[^a-zA-Z0-9.\\-_]/g, '_');
    const filePath = \`\${req.user!.id}/\${Date.now()}_\${cleanFileName}\`;

    // Gerar URL assinada para upload no Supabase Storage (expira em 5 minutos / 300 segundos)
    const { data, error } = await admin.storage
      .from(bucket)
      .createSignedUploadUrl(filePath);

    if (error) {
      console.error('Erro ao gerar presigned URL no Supabase Storage:', error.message);
      return res.status(500).json({ error: \`Erro no Supabase Storage: \${error.message}\` });
    }

    const { data: publicUrlData } = admin.storage.from(bucket).getPublicUrl(filePath);

    res.json({
      signedUrl: data.signedUrl,
      path: filePath,
      token: data.token,
      publicUrl: publicUrlData.publicUrl
    });
  } catch (err: any) {
    console.error('Erro ao processar /api/storage/presigned-url:', err);
    console.error('API Error:', err);
    res.status(500).json({ error: 'Erro interno do servidor' });
  }
});`;

const newConsolidatedPresigned = `// Presigned URL para upload direto de mídias/sementes no Supabase Storage (Consolidado)
app.post('/api/storage/presigned-url', uploadBodyParser, optionalAuth, async (req: AuthRequest, res) => {
  try {
    const { bucket = 'posts', fileName, fileType } = req.body;
    const allowedBuckets = ['posts', 'avatars', 'chat', 'messages'];
    const targetBucket = allowedBuckets.includes(bucket) ? bucket : 'posts';

    if (!fileName) {
      return res.status(400).json({ error: 'O nome do ficheiro (fileName) é obrigatório.' });
    }

    const admin = getSupabaseAdmin();
    if (!admin) {
      return res.status(500).json({ error: 'Supabase admin client indisponível.' });
    }

    const userId = req.user?.id || 'guest';
    const cleanFileName = String(fileName).replace(/[^a-zA-Z0-9.\\-_]/g, '_');
    const cleanPath = \`\${userId}/\${Date.now()}_\${cleanFileName}\`;

    console.log(\`[presigned-url] Pedido de upload para bucket '\${targetBucket}', ficheiro '\${cleanFileName}' (User: \${userId})\`);

    let activeBucket = targetBucket;
    let { data, error } = await admin.storage
      .from(activeBucket)
      .createSignedUploadUrl(cleanPath);

    if (error && activeBucket !== 'posts') {
      console.warn(\`[presigned-url] Falha no bucket '\${activeBucket}' (\${error.message}). A tentar fallback no bucket 'posts'...\`);
      activeBucket = 'posts';
      const fallbackRes = await admin.storage
        .from('posts')
        .createSignedUploadUrl(cleanPath);
      data = fallbackRes.data;
      error = fallbackRes.error;
    }

    if (error || !data) {
      console.error('[presigned-url] Erro ao criar signed upload URL:', error?.message || error);
      return res.status(500).json({ error: error?.message || 'Falha ao gerar URL assinada de upload.' });
    }

    const { data: pubUrl } = admin.storage.from(activeBucket).getPublicUrl(cleanPath);

    return res.json({
      signedUrl: data.signedUrl,
      path: cleanPath,
      token: data.token,
      publicUrl: pubUrl?.publicUrl || ''
    });
  } catch (err: any) {
    console.error('Erro ao processar /api/storage/presigned-url:', err);
    return res.status(500).json({ error: 'Erro interno no servidor ao gerar presigned URL' });
  }
});`;

serverContent = serverContent.replace(oldRoute1Presigned, newConsolidatedPresigned);

// Remove duplicate route 2 presigned-url
const oldRoute2Presigned = `// Endpoint Presigned URL para Supabase Storage
app.post('/api/storage/presigned-url', uploadBodyParser, async (req, res) => {
  try {
    const { bucket = 'messages', fileName, fileType } = req.body;
    const admin = getSupabaseAdmin();
    if (!admin) {
      return res.status(500).json({ error: 'Supabase admin client indisponível.' });
    }

    const cleanFileName = fileName || \`upload_\${Date.now()}\`;
    const cleanPath = \`media/\${Date.now()}_\${cleanFileName}\`;

    let { data, error } = await admin.storage
      .from(bucket)
      .createSignedUploadUrl(cleanPath);

    let activeBucket = bucket;
    if (error && bucket !== 'posts') {
      activeBucket = 'posts';
      const fallbackRes = await admin.storage
        .from('posts')
        .createSignedUploadUrl(cleanPath);
      data = fallbackRes.data;
      error = fallbackRes.error;
    }

    if (error || !data) {
      console.error('Error creating signed upload URL:', error);
      return res.status(500).json({ error: error?.message || 'Falha ao gerar URL assinada de upload.' });
    }

    const { data: pubUrl } = admin.storage.from(activeBucket).getPublicUrl(cleanPath);

    res.json({
      signedUrl: data.signedUrl,
      path: cleanPath,
      publicUrl: pubUrl.publicUrl
    });
  } catch (err: any) {
    console.error('Error in /api/storage/presigned-url:', err);
    console.error('API Error:', err);
    res.status(500).json({ error: 'Erro interno do servidor' });
  }
});`;

serverContent = serverContent.replace(oldRoute2Presigned, '');

fs.writeFileSync('server.ts', serverContent);
console.log('Updated server.ts!');

// 2. Update src/utils/api.ts to send token header and handle 401
let apiContent = fs.readFileSync('src/utils/api.ts', 'utf8');

const newApiCode = `export const apiFetch = async (url: string, options: RequestInit = {}) => {
  const token = typeof window !== 'undefined' ? localStorage.getItem('auth_token') : null;
  const headers = new Headers(options.headers || {});

  if (token && !headers.has('Authorization')) {
    headers.set('Authorization', \`Bearer \${token}\`);
  }

  return fetch(url, {
    ...options,
    headers,
    credentials: 'include',
  });
};

export const parseResponse = async <T = any>(res: Response): Promise<T> => {
  const contentType = res.headers.get('content-type') || '';
  
  if (contentType.includes('application/json')) {
    try {
      const data = await res.json();
      if (!res.ok && res.status === 401) {
        throw new Error(data.error || 'Sessão expirada. Por favor, volte a iniciar sessão.');
      }
      return data;
    } catch (e: any) {
      if (e.message && e.message.includes('Sessão')) throw e;
      // Fallback to text reading below if json() fails
    }
  }

  const text = await res.text().catch(() => '');
  if (text) {
    try {
      return JSON.parse(text);
    } catch {
      // Not a valid JSON string
    }
  }

  // Handle non-JSON error responses (HTML error pages, Vercel 404s/500s, plain text, etc.)
  if (!res.ok) {
    if (res.status === 401) {
      throw new Error('Sessão expirada ou não autorizada. Por favor, inicie sessão.');
    }
    if (res.status === 413) {
      throw new Error('O ficheiro é demasiado grande para ser enviado.');
    }
    if (res.status === 404) {
      throw new Error('Serviço temporariamente indisponível (rota da API não encontrada). Tente novamente mais tarde.');
    }
    if (res.status >= 500) {
      throw new Error('O servidor encontrou um problema temporário. Por favor, tente novamente.');
    }
    if (text && text.length < 200) {
      throw new Error(text);
    }
  }

  throw new Error('Não foi possível comunicar com o servidor. Por favor, tente novamente mais tarde.');
};`;

fs.writeFileSync('src/utils/api.ts', newApiCode);
console.log('Updated src/utils/api.ts!');

// 3. Update LoginPage.tsx and RegisterPage.tsx to store auth_token
let loginContent = fs.readFileSync('src/pages/LoginPage.tsx', 'utf8');
if (!loginContent.includes("localStorage.setItem('auth_token'")) {
  loginContent = loginContent.replace(
    "setStoredCurrentUser(data.user);",
    "if (data.token) { localStorage.setItem('auth_token', data.token); }\n      setStoredCurrentUser(data.user);"
  );
  fs.writeFileSync('src/pages/LoginPage.tsx', loginContent);
  console.log('Updated LoginPage.tsx!');
}

let regContent = fs.readFileSync('src/pages/RegisterPage.tsx', 'utf8');
if (!regContent.includes("localStorage.setItem('auth_token'")) {
  regContent = regContent.replace(
    "setStoredCurrentUser(data.user);",
    "if (data.token) { localStorage.setItem('auth_token', data.token); }\n      setStoredCurrentUser(data.user);"
  );
  fs.writeFileSync('src/pages/RegisterPage.tsx', regContent);
  console.log('Updated RegisterPage.tsx!');
}
