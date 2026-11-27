const fs = require('fs');
let code = fs.readFileSync('server.ts', 'utf8');
code = code.replace(
  /const requireAuth = async [\s\S]*?\} catch \(err\) \{[\s\S]*?return res\.status\(401\)\.json\(\{ error: 'Unauthorized: Invalid token' \}\);\n  \}\n\};/,
`const requireAuth = async (req: AuthRequest, res: express.Response, next: express.NextFunction) => {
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
    const secret = new TextEncoder().encode(SUPABASE_JWT_SECRET);
    const { payload } = await jose.jwtVerify(token, secret);
    req.user = { id: payload.sub as string };
    req.token = token;
    next();
  } catch (err) {
    return res.status(401).json({ error: 'Unauthorized: Invalid token' });
  }
};`
);
fs.writeFileSync('server.ts', code);
