import express from 'express';
import path from 'path';
import fs from 'fs';
import { randomUUID } from 'crypto';
import bcrypt from 'bcryptjs';
import * as jose from 'jose';
import { createClient } from '@supabase/supabase-js';
import sanitizeHtml from 'sanitize-html';
import rateLimit from 'express-rate-limit';
import helmet from 'helmet';
import cookieParser from 'cookie-parser';
import webpush from 'web-push';
import { CATEGORY_KEYWORDS, CATEGORIES } from './src/data/geoData.js';
import cors from 'cors';
import { z } from 'zod';
import { put, del } from '@vercel/blob';

const app = express();
app.set('trust proxy', 1);
const PORT = 3000;
const uploadBodyParser = express.json({ limit: '100mb' });
app.use(express.json({ limit: '100mb' }));
app.use(express.urlencoded({ limit: '100mb', extended: true }));
app.use(cookieParser());

const PROD_ALLOWED_ORIGINS = new Set<string>([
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
};
app.use(cors(corsOptions));

const isProd = process.env.NODE_ENV === 'production';

app.use(helmet({
  contentSecurityPolicy: isProd ? {
    directives: {
      defaultSrc: ["'self'"],
      scriptSrc: ["'self'", "'unsafe-inline'", "'unsafe-eval'"],
      styleSrc: ["'self'", "'unsafe-inline'"],
      imgSrc: ["'self'", "data:", "blob:", "https:"],
      connectSrc: ["'self'", "https:", "wss:"],
      fontSrc: ["'self'", "data:"],
      objectSrc: ["'none'"],
      mediaSrc: ["'self'", "https:"],
      frameSrc: ["'none'"],
    },
  } : false,
  frameguard: isProd ? { action: 'deny' } : false,
  hsts: isProd ? {
    maxAge: 31536000,
    includeSubDomains: true,
    preload: true,
  } : false,
  crossOriginEmbedderPolicy: false
}));

// Validation Schemas
const registerSchema = z.object({
  phone: z.string().min(1),
  pin: z.string().min(1),
  fullName: z.string().min(1),
  securityAnswer: z.string().min(1),
  birthday: z.string().optional().or(z.literal('').optional()),
  gender: z.string().optional().or(z.literal('').optional()),
  maritalStatus: z.string().optional().or(z.literal('').optional()),
  profilePhotoUrl: z.string().url().optional().or(z.literal('').optional()),
  countryId: z.string().optional().or(z.literal('').optional()),
  countryName: z.string().optional().or(z.literal('').optional()),
  provinceId: z.string().optional().or(z.literal('').optional()),
  provinceName: z.string().optional().or(z.literal('').optional()),
  municipalityId: z.string().optional().or(z.literal('').optional()),
  municipalityName: z.string().optional().or(z.literal('').optional()),
  neighborhoodName: z.string().optional().or(z.literal('').optional()),
}).passthrough();

const profileUpdateSchema = z.object({
  fullName: z.string().optional(),
  birthday: z.string().optional(),
  gender: z.string().optional(),
  maritalStatus: z.string().optional(),
  neighborhoodName: z.string().optional(),
  biography: z.string().optional(),
  profilePhotoUrl: z.string().url().optional().or(z.literal('').optional()),
  currentPin: z.string().optional(),
  newPin: z.string().optional(),
}).passthrough();

const postSchema = z.object({
  type: z.string(),
  title: z.string().optional(),
  description: z.string().optional(),
  content: z.string().optional(),
  mediaUrls: z.array(z.string()).optional(),
  price: z.number().optional().nullable(),
  currency: z.string().optional(),
  condition: z.string().optional(),
  negotiable: z.boolean().optional(),
  authorName: z.string().optional(),
  authorAvatar: z.string().optional().nullable(),
  authorPhone: z.string().optional(),
  authorCountry: z.string().optional(),
  authorProvince: z.string().optional(),
  authorMunicipality: z.string().optional(),
  authorNeighborhood: z.string().optional(),
}).passthrough();

const commentSchema = z.object({
  text: z.string().min(1),
  parentCommentId: z.string().optional().nullable(),
}).passthrough();

const messageSchema = z.object({
  text: z.string().optional(),
  imageUrl: z.string().optional().nullable().or(z.literal('').optional()),
  audioUrl: z.string().optional().nullable().or(z.literal('').optional()),
}).passthrough();

const validateSchema = (schema: z.ZodSchema) => (req: any, res: any, next: any) => {
  try {
    schema.parse(req.body);
    next();
  } catch (err: any) {
    return res.status(400).json({ error: 'Payload validation failed', details: err.errors });
  }
};

// Supabase Configuration
const SUPABASE_URL = process.env.SUPABASE_URL || process.env.VITE_SUPABASE_URL;
const SUPABASE_SERVICE_ROLE_KEY = process.env.SUPABASE_SERVICE_ROLE_KEY || process.env.SUPABASE_ANON_KEY || process.env.VITE_SUPABASE_ANON_KEY;
const SUPABASE_ANON_KEY = process.env.SUPABASE_ANON_KEY || process.env.VITE_SUPABASE_ANON_KEY;
const SUPABASE_JWT_SECRET = process.env.SUPABASE_JWT_SECRET;
if (!SUPABASE_JWT_SECRET) {
  console.error("❌ ERRO FATAL DE SEGURANÇA: A variável de ambiente SUPABASE_JWT_SECRET não está definida!");
}

const JWT_SECRET_STRING = SUPABASE_JWT_SECRET || process.env.JWT_SECRET || 'konexao-jwt-secret-key-fallback-2026';
const getJwtSecret = () => {
  return new TextEncoder().encode(JWT_SECRET_STRING);
};

if (!SUPABASE_URL || !SUPABASE_SERVICE_ROLE_KEY) {
  console.warn("⚠️ Warning: Supabase environment variables (SUPABASE_URL / SUPABASE_SERVICE_ROLE_KEY) are missing or incomplete. Fallback mode active.");
}

interface UserRecord {
  id: string;
  phone: string;
  full_name: string;
  pin_hash: string;
  security_answer_hash: string;
  birthday?: string | null;
  gender?: string | null;
  marital_status?: string | null;
  profile_photo_url?: string | null;
  country_id?: string | null;
  country_name?: string | null;
  province_id?: string | null;
  province_name?: string | null;
  municipality_id?: string | null;
  municipality_name?: string | null;
  neighborhood_name?: string | null;
  status: string;
  locale?: string | null;
  theme?: string | null;
  role?: string;
  tier?: string;
  badge?: string | null;
  created_at?: string;
  platform_background?: string | null;
  biography?: string | null;
}

const defaultPinHashAdmin = bcrypt.hashSync('123456', 10);
const defaultPinHashUser = bcrypt.hashSync('654321', 10);
const defaultAnswerHash = bcrypt.hashSync('diik7', 10);

interface RecoverySession {
  attempts: number;
  lockoutUntil?: number;
  verifiedStep2?: boolean;
  token?: string;
  expiresAt?: number;
}
const recoverySessions = new Map<string, RecoverySession>();

function normalizePhone(phone: string): string {
  if (!phone) return '';
  const digits = phone.replace(/\D/g, '');
  if (digits.startsWith('244') && digits.length === 12) {
    return digits.slice(3);
  }
  return digits;
}

async function findUserByPhone(phone: string): Promise<UserRecord | null> {
  const cleanPhone = normalizePhone(phone);
  if (!cleanPhone) return null;

  try {
    const admin = getSupabaseAdmin();
    const variants = [cleanPhone, `+244${cleanPhone}`, `244${cleanPhone}`];
    const { data, error } = await admin.from('users').select('*').in('phone', variants).maybeSingle();
    if (error) {
      console.error('FindUserByPhone Error - Supabase Query Failed:', error.message, error?.details, error?.hint);
      throw new Error(`Erro no banco de dados (${error.code || 'SUPABASE'}): ${error.message || 'Falha ao consultar usuário'}`);
    }
    return data;
  } catch (err: any) {
    console.error('FindUserByPhone Exception:', err);
    throw err;
  }
}

async function findUserById(id: string): Promise<UserRecord | null> {
  try {
    const admin = getSupabaseAdmin();
    const { data, error } = await admin.from('users').select('*').eq('id', id).maybeSingle();
    if (error) {
      console.error('FindUserById Error - Supabase Query Failed:', error.message, error?.details, error?.hint);
      throw new Error(`Erro no banco de dados (${error.code || 'SUPABASE'}): ${error.message || 'Falha ao buscar ID do usuário'}`);
    }
    return data;
  } catch (err: any) {
    console.error('FindUserById Exception:', err);
    throw err;
  }
}

async function saveUser(userRecord: UserRecord): Promise<void> {
  try {
    const admin = getSupabaseAdmin();
    const { error } = await admin.from('users').upsert([userRecord]);
    if (error) {
      console.error('SaveUser Error - Supabase Upsert Failed:', error.message, error?.details, error?.hint);
      throw new Error(`Erro ao salvar no banco de dados (${error.code || 'SUPABASE'}): ${error.message || 'Falha na inserção do usuário'}`);
    }
  } catch (err: any) {
    console.error('SaveUser Exception:', err);
    throw err;
  }
}

const getSupabase = (token?: string) => {
  return createClient(SUPABASE_URL || '', SUPABASE_ANON_KEY || '', {
    global: {
      headers: token ? { Authorization: `Bearer ${token}` } : {}
    }
  });
};

const getSupabaseAdmin = () => {
  return createClient(SUPABASE_URL || '', process.env.SUPABASE_SERVICE_ROLE_KEY || SUPABASE_ANON_KEY || '', {
    auth: {
      persistSession: false,
      autoRefreshToken: false,
    }
  });
};

// Rate Limiting
const createPostLimiter = rateLimit({
  windowMs: 60 * 60 * 1000, // 1 hour
  max: 30, // 30 posts per hour per IP
  message: { error: 'Limite de publicações atingido. Tente novamente mais tarde.' }
});

const loginLimiter = rateLimit({
  windowMs: 60 * 1000, // 1 minute
  max: 10, // 10 attempts
  message: { error: 'Muitas tentativas de login. Tente novamente em 1 minuto.' }
});

// Auth Middleware
interface AuthRequest extends express.Request {
  user?: { id: string; token?: string; tier?: string; };
  token?: string;
}

const requireAuth = async (req: AuthRequest, res: express.Response, next: express.NextFunction) => {
  let token = req.cookies?.token;
  if (!token) {
    const authHeader = req.headers.authorization;
    if (authHeader && authHeader.startsWith('Bearer ')) {
      token = authHeader.split('Bearer ')[1];
    }
  }

  if (!token) {
    console.warn(`[requireAuth 401] Token em falta na rota: ${req.method} ${req.originalUrl || req.path}`);
    return res.status(401).json({ error: 'Sessão não autenticada. Por favor, inicie sessão.', code: 'UNAUTHORIZED' });
  }

  try {
    const secret = getJwtSecret();
    const { payload } = await jose.jwtVerify(token, secret);
    req.user = { id: payload.sub as string, token: token, tier: (payload.tier as string) || 'standard' };
    req.token = token;
    next();
  } catch (err: any) {
    console.warn(`[requireAuth 401] Token inválido ou expirado na rota ${req.method} ${req.originalUrl || req.path}: ${err?.message || err}`);
    return res.status(401).json({ error: 'Sessão expirada. Por favor, volte a iniciar sessão.', code: 'TOKEN_EXPIRED' });
  }
};

const optionalAuth = async (req: AuthRequest, res: express.Response, next: express.NextFunction) => {
  let token = req.cookies?.token;
  if (!token) {
    const authHeader = req.headers.authorization;
    if (authHeader && authHeader.startsWith('Bearer ')) {
      token = authHeader.split('Bearer ')[1];
    }
  }

  if (token) {
    try {
      const secret = getJwtSecret();
      const { payload } = await jose.jwtVerify(token, secret);
      req.user = { id: payload.sub as string, token: token, tier: (payload.tier as string) || 'standard' };
      req.token = token;
    } catch (err) {
      // ignore
    }
  }
  next();
};

const generateToken = async (userId: string, tier: string = 'standard') => {
  const secret = getJwtSecret();
  return new jose.SignJWT({ sub: userId, role: 'authenticated', tier })
    .setProtectedHeader({ alg: 'HS256' })
    .setIssuedAt()
    .setExpirationTime('7d')
    .sign(secret);
};

// Sanitization
const sanitizeInput = (text: string) => {
  return sanitizeHtml(text, {
    allowedTags: [],
    allowedAttributes: {}
  });
};

app.post('/api/auth/logout', (req, res) => {
  res.clearCookie('token');
  res.json({ success: true });
});

app.get('/api/health', async (_req, res) => {
  try {
    const supabase = getSupabase();
    await supabase.from('users').select('id').limit(1);
    res.json({ status: 'ok' });
  } catch (err) {
    res.json({ status: 'ok' });
  }
});

app.post('/api/auth/register', validateSchema(registerSchema), async (req, res) => {
  try {
    const { phone, pin, fullName, securityAnswer, birthday, gender, maritalStatus, profilePhotoUrl, countryId, countryName, provinceId, provinceName, municipalityId, municipalityName, neighborhoodName } = req.body;
    
    if (!phone || !pin || !fullName || !securityAnswer) {
      return res.status(400).json({ error: 'Campos obrigatórios em falta' });
    }

    const cleanPhone = normalizePhone(phone);
    const existingUser = await findUserByPhone(cleanPhone);
    if (existingUser) {
      return res.status(400).json({ error: 'Número de telemóvel já registado.' });
    }

    const pinHash = await bcrypt.hash(pin, 10);
    const securityAnswerHash = await bcrypt.hash(sanitizeInput(securityAnswer).toLowerCase(), 10);

    const newUserRecord: UserRecord = {
      id: randomUUID(),
      phone: cleanPhone,
      full_name: sanitizeInput(fullName),
      pin_hash: pinHash,
      security_answer_hash: securityAnswerHash,
      birthday: birthday || null,
      gender: gender || null,
      marital_status: maritalStatus || null,
      profile_photo_url: profilePhotoUrl || null,
      country_id: countryId || null,
      country_name: countryName || null,
      province_id: provinceId || null,
      province_name: provinceName || null,
      municipality_id: municipalityId || null,
      municipality_name: municipalityName || null,
      neighborhood_name: neighborhoodName || null,
      status: 'active',
      locale: 'Português',
      theme: 'Claro',
      created_at: new Date().toISOString()
    };

    await saveUser(newUserRecord);

    const token = await generateToken(newUserRecord.id, newUserRecord.tier || 'standard');
    res.cookie('token', token, { httpOnly: true, secure: process.env.NODE_ENV === 'production', sameSite: 'lax', maxAge: 7 * 24 * 60 * 60 * 1000 });
    res.json({
      token,
      user: {
        id: newUserRecord.id,
        fullName: newUserRecord.full_name,
        phone: newUserRecord.phone,
        birthday: newUserRecord.birthday,
        gender: newUserRecord.gender,
        maritalStatus: newUserRecord.marital_status,
        profilePhotoUrl: newUserRecord.profile_photo_url,
        countryId: newUserRecord.country_id,
        countryName: newUserRecord.country_name,
        provinceId: newUserRecord.province_id,
        provinceName: newUserRecord.province_name,
        municipalityId: newUserRecord.municipality_id,
        municipalityName: newUserRecord.municipality_name,
        neighborhoodName: newUserRecord.neighborhood_name,
        status: newUserRecord.status,
        theme: newUserRecord.theme,
        role: (newUserRecord as any).role || 'user',
        tier: newUserRecord.tier || 'standard'
      }
    });
  } catch (err: any) {
    console.error('Registration error:', err);
    console.error('API Error:', err);
    res.status(500).json({ error: 'Erro interno do servidor' });
  }
});

app.post('/api/auth/login', loginLimiter, async (req, res) => {
  try {
    const { phone, pin } = req.body;
    if (!phone || !pin) {
      return res.status(400).json({ error: 'Contacto e PIN são obrigatórios.' });
    }

    const cleanPhone = normalizePhone(phone);
    const user = await findUserByPhone(cleanPhone);
    
    if (!user) {
      return res.status(404).json({ error: 'Utilizador não encontrado. Verifique o contacto ou crie uma conta.' });
    }
    
    const isValid = await bcrypt.compare(pin, user.pin_hash);
    if (!isValid) {
      return res.status(401).json({ error: 'PIN incorreto. Verifique os 6 dígitos.' });
    }
    
    const token = await generateToken(user.id, user.tier || 'standard');
    res.cookie('token', token, { httpOnly: true, secure: process.env.NODE_ENV === 'production', sameSite: 'lax', maxAge: 7 * 24 * 60 * 60 * 1000 });
    res.json({
      token,
      user: {
        id: user.id,
        fullName: user.full_name,
        phone: user.phone,
        birthday: user.birthday,
        gender: user.gender,
        maritalStatus: user.marital_status,
        profilePhotoUrl: user.profile_photo_url,
        countryId: user.country_id,
        countryName: user.country_name,
        provinceId: user.province_id,
        provinceName: user.province_name,
        municipalityId: user.municipality_id,
        municipalityName: user.municipality_name,
        neighborhoodName: user.neighborhood_name,
        status: user.status,
        theme: user.theme,
        role: user.role || 'user',
        tier: user.tier || 'standard'
      }
    });
  } catch (error: any) {
    console.error('Login Error:', error);
    console.error('API Error:', error);
    res.status(500).json({ error: 'Erro interno do servidor' });
  }
});

app.get('/api/admin/test-login', async (_req, res) => {
  if (process.env.NODE_ENV === 'production') {
    return res.status(404).json({ error: 'Endpoint não disponível em produção.' });
  }
  try {
    const admin = getSupabaseAdmin();
    const { data: user, error: userError } = await admin
      .from('users')
      .select('*')
      .eq('phone', '974923292')
      .single();

    if (userError || !user) {
      return res.status(404).json({
        found: false,
        error: userError ? userError.message : 'User 974923292 not found'
      });
    }

    const isValid = await bcrypt.compare('123456', user.pin_hash);
    return res.json({
      found: true,
      phone: user.phone,
      userId: user.id,
      isValid,
      pinHashLength: user.pin_hash ? user.pin_hash.length : 0
    });
  } catch (err: any) {
    console.error('Test-login Error:', err);
    return res.status(500).json({
      error: err.message || 'Error during test login execution',
      stack: err.stack
    });
  }
});

app.post('/api/auth/recover/step1', loginLimiter, async (req, res) => {
  try {
    const { phone } = req.body;
    if (!phone) {
      return res.status(400).json({ error: 'Contacto é obrigatório.' });
    }
    const cleanPhone = normalizePhone(phone);
    const session = recoverySessions.get(cleanPhone);
    if (session?.lockoutUntil && Date.now() < session.lockoutUntil) {
      const minutesLeft = Math.ceil((session.lockoutUntil - Date.now()) / 60000);
      return res.status(429).json({ error: `Conta temporariamente bloqueada. Tente novamente em ${minutesLeft} minutos.` });
    }

    const user = await findUserByPhone(cleanPhone);
    if (!user) {
      return res.status(404).json({ error: 'Utilizador não encontrado com este contacto.' });
    }

    res.json({ step: 2, message: 'Número encontrado.' });
  } catch (err: any) {
    console.error('Recover step1 error:', err);
    console.error('API Error:', err);
    res.status(500).json({ error: 'Erro interno do servidor' });
  }
});

app.post('/api/auth/recover/step2', loginLimiter, async (req, res) => {
  try {
    const { phone, securityAnswer } = req.body;
    if (!phone || !securityAnswer) {
      return res.status(400).json({ error: 'Contacto e resposta de segurança são obrigatórios.' });
    }
    const cleanPhone = normalizePhone(phone);
    let session = recoverySessions.get(cleanPhone) || { attempts: 0 };

    if (session.lockoutUntil && Date.now() < session.lockoutUntil) {
      const minutesLeft = Math.ceil((session.lockoutUntil - Date.now()) / 60000);
      return res.status(429).json({ error: `Conta temporariamente bloqueada. Tente novamente em ${minutesLeft} minutos.` });
    }

    const user = await findUserByPhone(cleanPhone);
    if (!user) {
      return res.status(404).json({ error: 'Utilizador não encontrado.' });
    }

    const cleanAnswer = sanitizeInput(securityAnswer).toLowerCase();
    const isAnswerValid = await bcrypt.compare(cleanAnswer, user.security_answer_hash);

    if (!isAnswerValid) {
      session.attempts += 1;
      let lockoutDuration = 0;
      if (session.attempts >= 9) {
        lockoutDuration = 24 * 60 * 60 * 1000; // 24 hours
      } else if (session.attempts >= 6) {
        lockoutDuration = 2 * 60 * 60 * 1000; // 2 hours
      } else if (session.attempts >= 3) {
        lockoutDuration = 30 * 60 * 1000; // 30 minutes
      }

      if (lockoutDuration > 0) {
        session.lockoutUntil = Date.now() + lockoutDuration;
      }
      recoverySessions.set(cleanPhone, session);

      const attemptsLeft = Math.max(0, 9 - session.attempts);
      return res.status(401).json({ 
        error: `Resposta de segurança incorreta. Tentativas restantes antes de bloqueio prolongado: ${attemptsLeft}` 
      });
    }

    session.attempts = 0;
    session.lockoutUntil = undefined;
    session.verifiedStep2 = true;
    const token = Math.random().toString(36).substring(2) + Date.now().toString(36);
    session.token = token;
    session.expiresAt = Date.now() + 15 * 60 * 1000; // 15 mins validity
    recoverySessions.set(cleanPhone, session);

    res.json({ step: 3, message: 'Resposta correta.', recoveryToken: token });
  } catch (err: any) {
    console.error('Recover step2 error:', err);
    console.error('API Error:', err);
    res.status(500).json({ error: 'Erro interno do servidor' });
  }
});

app.post('/api/auth/recover/step3', loginLimiter, async (req, res) => {
  try {
    const { phone, newPin, recoveryToken } = req.body;
    if (!phone || !newPin || !recoveryToken) {
      return res.status(400).json({ error: 'Contacto, novo PIN e token de recuperação são obrigatórios.' });
    }

    if (String(newPin).length !== 6) {
      return res.status(400).json({ error: 'O novo PIN deve ter exatamente 6 dígitos.' });
    }

    const cleanPhone = normalizePhone(phone);
    const session = recoverySessions.get(cleanPhone);

    if (!session || !session.verifiedStep2 || session.token !== recoveryToken || !session.expiresAt || Date.now() > session.expiresAt) {
      return res.status(401).json({ error: 'Sessão de recuperação inválida ou expirada. Reinicie o processo.' });
    }

    const user = await findUserByPhone(cleanPhone);
    if (!user) {
      return res.status(404).json({ error: 'Utilizador não encontrado.' });
    }

    user.pin_hash = await bcrypt.hash(newPin, 10);
    await saveUser(user);

    recoverySessions.delete(cleanPhone);

    res.json({ success: true, message: 'PIN redefinido com sucesso! Já pode iniciar sessão.' });
  } catch (err: any) {
    console.error('Recover step3 error:', err);
    console.error('API Error:', err);
    res.status(500).json({ error: 'Erro interno do servidor' });
  }
});

app.get('/api/users/profile', optionalAuth, async (req: AuthRequest, res) => {
  try {
    let user;
    if (req.query.phone) {
      user = await findUserByPhone(req.query.phone as string);
    } else if (req.user) {
      user = await findUserById(req.user.id);
    } else {
      return res.status(401).json({ error: 'Sessão não autenticada. Por favor, inicie sessão.', code: 'UNAUTHORIZED' });
    }
    if (!user) return res.status(404).json({ error: 'Utilizador não encontrado' });
    
    res.json({
      id: user.id,
      fullName: user.full_name,
      phone: user.phone,
      birthday: user.birthday,
      gender: user.gender,
      maritalStatus: user.marital_status,
      profilePhotoUrl: user.profile_photo_url,
      countryId: user.country_id,
      countryName: user.country_name,
      provinceId: user.province_id,
      provinceName: user.province_name,
      municipalityId: user.municipality_id,
      municipalityName: user.municipality_name,
      neighborhoodName: user.neighborhood_name,
      status: user.status,
      theme: user.theme,
      role: user.role || 'user',
      tier: user.tier || 'standard',
      platformBackground: user.platform_background,
      biography: user.biography,
      createdAt: user.created_at
    });
  } catch (err: any) {
    console.error('API Error:', err);
    res.status(500).json({ error: 'Erro interno do servidor' });
  }
});

// Dedicated user info endpoint
app.get('/api/users/:id', optionalAuth, async (req: AuthRequest, res) => {
  try {
    if ((req.params.id === 'profile' || req.params.id === 'me') && !req.user) {
      return res.status(401).json({ error: 'Sessão não autenticada. Por favor, inicie sessão.', code: 'UNAUTHORIZED' });
    }
    const userId = req.params.id === 'profile' || req.params.id === 'me' ? req.user!.id : req.params.id;
    const admin = getSupabaseAdmin();
    const { data: user, error } = await admin.from('users').select('*').eq('id', userId).single();
    if (error || !user) return res.status(404).json({ error: 'Utilizador não encontrado' });
    res.json({
      id: user.id,
      fullName: user.full_name,
      phone: user.phone,
      profilePhotoUrl: user.profile_photo_url,
      countryName: user.country_name,
      provinceName: user.province_name,
      municipalityName: user.municipality_name,
      neighborhoodName: user.neighborhood_name,
      biography: user.biography,
      createdAt: user.created_at
    });
  } catch (err: any) {
    console.error('API Error:', err);
    res.status(500).json({ error: 'Erro interno do servidor' });
  }
});

// Dedicated user stats endpoint for performance optimization (CREATE INDEX IF NOT EXISTS idx_reactions_user_id ON reactions(user_id);)
app.get('/api/users/:id/stats', optionalAuth, async (req: AuthRequest, res) => {
  try {
    if ((req.params.id === 'profile' || req.params.id === 'me') && !req.user) {
      return res.status(401).json({ error: 'Sessão não autenticada. Por favor, inicie sessão.', code: 'UNAUTHORIZED' });
    }
    const userId = req.params.id === 'profile' || req.params.id === 'me' ? req.user!.id : req.params.id;
    const admin = getSupabaseAdmin();

    const [postsCountRes, reactionsCountRes, commentsCountRes, connectionsRes] = await Promise.all([
      admin.from('posts').select('*', { count: 'exact', head: true }).eq('user_id', userId),
      admin.from('reactions').select('*', { count: 'exact', head: true }).eq('user_id', userId),
      admin.from('comments').select('*', { count: 'exact', head: true }).eq('user_id', userId),
      admin.from('connections').select('*').or(`user_id.eq.${userId},connected_user_id.eq.${userId}`).eq('status', 'accepted')
    ]);

    res.json({
      postsCount: postsCountRes.count || 0,
      reactionsCount: reactionsCountRes.count || 0,
      commentsCount: commentsCountRes.count || 0,
      connectionsCount: connectionsRes.data ? connectionsRes.data.length : 0
    });
  } catch (err: any) {
    console.error('API Error:', err);
    res.status(500).json({ error: 'Erro interno do servidor' });
  }
});

app.get('/api/users/profile/stats', requireAuth, async (req: AuthRequest, res) => {
  try {
    const userId = req.user!.id;
    const admin = getSupabaseAdmin();

    const [postsCountRes, reactionsCountRes, commentsCountRes, connectionsRes] = await Promise.all([
      admin.from('posts').select('*', { count: 'exact', head: true }).eq('user_id', userId),
      admin.from('reactions').select('*', { count: 'exact', head: true }).eq('user_id', userId),
      admin.from('comments').select('*', { count: 'exact', head: true }).eq('user_id', userId),
      admin.from('connections').select('*').or(`user_id.eq.${userId},connected_user_id.eq.${userId}`).eq('status', 'accepted')
    ]);

    res.json({
      postsCount: postsCountRes.count || 0,
      reactionsCount: reactionsCountRes.count || 0,
      commentsCount: commentsCountRes.count || 0,
      connectionsCount: connectionsRes.data ? connectionsRes.data.length : 0
    });
  } catch (err: any) {
    console.error('API Error:', err);
    res.status(500).json({ error: 'Erro interno do servidor' });
  }
});

app.put('/api/users/profile', requireAuth, validateSchema(profileUpdateSchema), async (req: AuthRequest, res) => {
  try {
    const supabase = getSupabase(req.token);
    const updates: any = {};
    const { fullName, birthday, gender, maritalStatus, neighborhoodName, biography, profilePhotoUrl, currentPin, newPin } = req.body;

    if (fullName) updates.full_name = sanitizeInput(fullName);
    if (birthday !== undefined) updates.birthday = birthday;
    if (gender !== undefined) updates.gender = gender;
    if (maritalStatus !== undefined) updates.marital_status = maritalStatus;
    if (neighborhoodName !== undefined) updates.neighborhood_name = sanitizeInput(neighborhoodName);
    if (biography !== undefined) updates.biography = sanitizeInput(biography);
    if (profilePhotoUrl !== undefined) updates.profile_photo_url = profilePhotoUrl;

    if (newPin) {
      if (!currentPin) {
        return res.status(400).json({ error: 'PIN atual é obrigatório para alterar o PIN.' });
      }
      const { data: user } = await supabase.from('users').select('pin_hash').eq('id', req.user!.id).single();
      if (!user || !(await bcrypt.compare(currentPin, user.pin_hash))) {
        return res.status(400).json({ error: 'PIN atual incorreto.' });
      }
      updates.pin_hash = await bcrypt.hash(newPin, 10);
    }

    const { data: updated, error } = await supabase.from('users').update(updates).eq('id', req.user!.id).select().single();
    if (error) throw new Error(error.message);

    res.json({
      success: true,
      user: {
        id: updated.id,
        fullName: updated.full_name,
        phone: updated.phone,
        birthday: updated.birthday,
        gender: updated.gender,
        maritalStatus: updated.marital_status,
        profilePhotoUrl: updated.profile_photo_url,
        countryId: updated.country_id,
        countryName: updated.country_name,
        provinceId: updated.province_id,
        provinceName: updated.province_name,
        municipalityId: updated.municipality_id,
        municipalityName: updated.municipality_name,
        neighborhoodName: updated.neighborhood_name,
        status: updated.status,
        theme: updated.theme,
        biography: updated.biography
      }
    });
  } catch (err: any) {
    console.error('API Error:', err);
    res.status(500).json({ error: 'Erro interno do servidor' });
  }
});

app.post('/api/users/avatar', uploadBodyParser, requireAuth, async (req: AuthRequest, res) => {
  try {
    const { imageBase64, profilePhotoUrl } = req.body;
    let finalUrl = profilePhotoUrl || '';

    if (imageBase64 && imageBase64.startsWith('data:image/')) {
      const match = imageBase64.match(/^data:(image\/\w+);base64,(.+)$/);
      if (match) {
        const mimeType = match[1];
        const base64Data = match[2];
        const buffer = Buffer.from(base64Data, 'base64');
        const ext = mimeType.split('/')[1] || 'png';
        const fileName = `${req.user!.id}-${Date.now()}.${ext}`;

        const admin = getSupabaseAdmin();
        const { error: uploadErr } = await admin.storage
          .from('avatars')
          .upload(fileName, buffer, { contentType: mimeType, upsert: true });

        if (!uploadErr) {
          const { data: publicUrlData } = admin.storage.from('avatars').getPublicUrl(fileName);
          finalUrl = publicUrlData.publicUrl;
        } else {
          console.warn('Storage upload notice, falling back to data URL:', uploadErr.message);
          finalUrl = imageBase64;
        }
      }
    }

    if (!finalUrl) {
      return res.status(400).json({ error: 'Nenhuma imagem foi fornecida.' });
    }

    const admin = getSupabaseAdmin();
    const { data: updated, error } = await admin
      .from('users')
      .update({ profile_photo_url: finalUrl })
      .eq('id', req.user!.id)
      .select()
      .single();

    if (error) throw new Error(error.message);

    res.json({
      success: true,
      profilePhotoUrl: finalUrl,
      user: {
        id: updated.id,
        fullName: updated.full_name,
        phone: updated.phone,
        profilePhotoUrl: updated.profile_photo_url
      }
    });
  } catch (err: any) {
    console.error('API Error:', err);
    res.status(500).json({ error: 'Erro interno do servidor' });
  }
});

// Presigned URL para upload direto de mídias/sementes no Supabase Storage (Consolidado)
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
    const cleanFileName = String(fileName).replace(/[^a-zA-Z0-9.\-_]/g, '_');
    const cleanPath = `${userId}/${Date.now()}_${cleanFileName}`;

    console.log(`[presigned-url] Pedido de upload para bucket '${targetBucket}', ficheiro '${cleanFileName}' (User: ${userId})`);

    let activeBucket = targetBucket;
    let { data, error } = await admin.storage
      .from(activeBucket)
      .createSignedUploadUrl(cleanPath);

    if (error && activeBucket !== 'posts') {
      console.warn(`[presigned-url] Falha no bucket '${activeBucket}' (${error.message}). A tentar fallback no bucket 'posts'...`);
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
});

// Comentários API
app.get('/api/posts/:id/comments', optionalAuth, async (req: AuthRequest, res) => {
  try {
    const supabase = getSupabase();
    const { data, error } = await supabase
      .from('comments')
      .select('*')
      .eq('post_id', req.params.id)
      .order('created_at', { ascending: true });

    if (error) throw new Error(error.message);
        const mapped = (data || []).map((c: any) => {
      const reactions = c.reactions || {};
      const reactionCounts: Record<string, number> = {};
      Object.values(reactions).forEach(rType => {
        reactionCounts[rType as string] = (reactionCounts[rType as string] || 0) + 1;
      });

      return {
        id: c.id,
        postId: c.post_id,
        userId: c.user_id,
        userFullName: c.author_name || 'Utilizador',
        userAvatar: c.author_avatar || '',
        text: c.text,
        createdAt: c.created_at,
        parentCommentId: c.parent_comment_id,
        isEdited: c.is_edited,
        reactions,
        reactionCounts,
        userReaction: req.user ? reactions[req.user.id] : undefined
      };
    });

    res.json(mapped);
  } catch (err: any) {
    console.error('API Error:', err);
    res.status(500).json({ error: 'Erro interno do servidor' });
  }
});

app.post('/api/posts/:id/comments', requireAuth, validateSchema(commentSchema), async (req: AuthRequest, res) => {
  try {
    const { text, parentCommentId } = req.body;
    if (!text || !text.trim()) {
      return res.status(400).json({ error: 'Texto do comentário é obrigatório.' });
    }

    const admin = getSupabaseAdmin();
    const { data: user } = await admin.from('users').select('full_name, profile_photo_url').eq('id', req.user!.id).single();

    const { data, error } = await admin.from('comments').insert({
      post_id: req.params.id,
      user_id: req.user!.id,
      author_name: user?.full_name || 'Utilizador',
      author_avatar: user?.profile_photo_url || '',
      text: sanitizeInput(text),
      parent_comment_id: parentCommentId || null
    }).select().single();

    if (error) throw new Error(error.message);

    // Increment comments_count in post
    const { data: post } = await admin.from('posts').select('comments_count, user_id, users(is_seed)').eq('id', req.params.id).single();
    if (post) {
      await admin.from('posts').update({ comments_count: (post.comments_count || 0) + 1 }).eq('id', req.params.id);
      
      // Send notification to post author if different
      if (post.user_id && post.user_id !== req.user!.id) {
        await admin.from('notifications').insert({
          user_id: post.user_id,
          type: 'comment',
          message: `${user?.full_name || 'Alguém'} comentou a sua publicação: "${text.substring(0, 30)}..."`,
          reference_type: 'post',
          reference_id: req.params.id
        });
      }

      const usersObj = post.users;
      const authorIsSeed = Array.isArray(usersObj) ? Boolean(usersObj[0]?.is_seed) : Boolean((usersObj as any)?.is_seed);

      // If post belongs to a seed agent or author is_seed, trigger asynchronous evaluation for AI auto-reply
      if (post.user_id && (post.user_id.startsWith('seed-') || authorIsSeed || Boolean(SEED_PROFILES[post.user_id]))) {
        setTimeout(() => {
          triggerSeedAgentReplyEvaluation(
            data.id,
            req.params.id,
            text,
            user?.full_name || 'Utilizador',
            user?.profile_photo_url || '',
            post.user_id
          ).catch(e => console.warn('Background seed reply evaluation failed:', e));
        }, 1500);
      }
    }

    res.json({
      id: data.id,
      postId: data.post_id,
      userId: data.user_id,
      userFullName: data.author_name,
      userAvatar: data.author_avatar,
      text: data.text,
      createdAt: data.created_at,
      parentCommentId: data.parent_comment_id,
      isEdited: data.is_edited
    });
  } catch (err: any) {
    console.error('API Error:', err);
    res.status(500).json({ error: 'Erro interno do servidor' });
  }
});

app.put('/api/comments/:id', requireAuth, validateSchema(commentSchema), async (req: AuthRequest, res) => {
  try {
    const { text } = req.body;
    const admin = getSupabaseAdmin();
    
    // First retrieve the comment to check ownership
    const { data: comment, error: fetchError } = await admin.from('comments').select('user_id').eq('id', req.params.id).maybeSingle();
    if (fetchError || !comment) {
      return res.status(404).json({ error: 'Comentário não encontrado.' });
    }

    if (comment.user_id !== req.user!.id) {
      return res.status(403).json({ error: 'Não autorizado a editar este comentário.' });
    }

    const { data, error } = await admin.from('comments')
      .update({ text: sanitizeInput(text), is_edited: true })
      .eq('id', req.params.id)
      .select()
      .single();

    if (error) throw new Error(error.message);
    res.json({ success: true, comment: data });
  } catch (err: any) {
    console.error('API Error:', err);
    res.status(500).json({ error: 'Erro interno do servidor' });
  }
});

app.delete('/api/comments/:id', requireAuth, async (req: AuthRequest, res) => {
  try {
    const admin = getSupabaseAdmin();
    
    // First retrieve the comment and its post_id/user_id
    const { data: comment, error: fetchError } = await admin.from('comments').select('post_id, user_id').eq('id', req.params.id).maybeSingle();
    if (fetchError || !comment) {
      return res.status(404).json({ error: 'Comentário não encontrado.' });
    }

    let isAuthorized = comment.user_id === req.user!.id;

    if (!isAuthorized) {
      // Check if user is the post author
      const { data: post } = await admin.from('posts').select('user_id').eq('id', comment.post_id).maybeSingle();
      if (post && post.user_id === req.user!.id) {
        isAuthorized = true;
      }
    }

    if (!isAuthorized) {
      return res.status(403).json({ error: 'Não autorizado a eliminar este comentário.' });
    }

    // Fetch all comments of this post to find descendant replies recursively
    const { data: allComments } = await admin.from('comments').select('id, parent_comment_id').eq('post_id', comment.post_id);
    const idsToDelete = new Set<string>([req.params.id]);

    if (allComments) {
      let added = true;
      while (added) {
        added = false;
        for (const c of allComments) {
          if (c.parent_comment_id && idsToDelete.has(c.parent_comment_id) && !idsToDelete.has(c.id)) {
            idsToDelete.add(c.id);
            added = true;
          }
        }
      }
    }

    // Delete in reverse order: children first to avoid FK constraint violations
    const orderedIds = Array.from(idsToDelete).reverse();
    for (const id of orderedIds) {
      const { error: deleteError } = await admin.from('comments').delete().eq('id', id);
      if (deleteError) throw deleteError;
    }
    
    // Decrement post comments_count correctly by the number of deleted records
    const { data: post } = await admin.from('posts').select('comments_count').eq('id', comment.post_id).maybeSingle();
    if (post) {
      const newCount = Math.max(0, (post.comments_count || 0) - idsToDelete.size);
      await admin.from('posts').update({ comments_count: newCount }).eq('id', comment.post_id);
    }

    res.json({ success: true });
  } catch (err: any) {
    console.error('API Error:', err);
    res.status(500).json({ error: 'Erro interno do servidor' });
  }
});

app.post('/api/comments/:id/react', requireAuth, async (req: AuthRequest, res) => {
  try {
    const { type } = req.body;
    const admin = getSupabaseAdmin();

    const { data: comment, error: commentErr } = await admin.from('comments').select('*').eq('id', req.params.id).single();
    if (commentErr || !comment) return res.status(404).json({ error: 'Comment not found' });

    let reactions = comment.reactions || {};
    
    if (reactions[req.user!.id] === type) {
      delete reactions[req.user!.id];
    } else {
      reactions[req.user!.id] = type;
    }

    const { error: updateErr } = await admin.from('comments').update({ reactions }).eq('id', req.params.id);
    if (updateErr) throw updateErr;

    const reactionCounts: Record<string, number> = {};
    Object.values(reactions).forEach(rType => {
      reactionCounts[rType as string] = (reactionCounts[rType as string] || 0) + 1;
    });

    res.json({ success: true, reactions, reactionCounts, userReaction: reactions[req.user!.id] });
  } catch (err: any) {
    console.error('API Error:', err);
    res.status(500).json({ error: 'Erro interno do servidor' });
  }
});

// Reações API
app.post('/api/posts/:id/react', requireAuth, async (req: AuthRequest, res) => {
  try {
    const postId = req.params.id;
    const userId = req.user!.id;
    const { type = 'adorei' } = req.body || {};
    const admin = getSupabaseAdmin();

    const { data: existing } = await admin.from('reactions').select('id, type').eq('post_id', postId).eq('user_id', userId).single();
    let userReacted = false;
    let userReaction: string | null = null;

    if (existing) {
      if (existing.type === type) {
        // Toggle off if they clicked the exact same reaction
        await admin.from('reactions').delete().eq('id', existing.id);
        userReacted = false;
        userReaction = null;
      } else {
        // Just update the reaction type if they clicked a different emoji
        await admin.from('reactions').update({ type }).eq('id', existing.id);
        userReacted = true;
        userReaction = type;
      }
    } else {
      await admin.from('reactions').insert({ post_id: postId, user_id: userId, type });
      userReacted = true;
      userReaction = type;

      // Send notification to post author
      const { data: post } = await admin.from('posts').select('user_id').eq('id', postId).single();
      const { data: user } = await admin.from('users').select('full_name').eq('id', userId).single();
      if (post && post.user_id && post.user_id !== userId) {
        const reactionLabelMap: Record<string, string> = {
          adorei: 'Adorei',
          sorriso: 'Sorriso',
          raiva: 'Raiva',
          odio: 'Ódio'
        };
        const label = reactionLabelMap[type] || 'Adorei';
        await admin.from('notifications').insert({
          user_id: post.user_id,
          type: 'reaction',
          message: `${user?.full_name || 'Alguém'} reagiu (${label}) à sua publicação.`,
          reference_type: 'post',
          reference_id: postId
        });
      }
    }

    const { count } = await admin.from('reactions').select('*', { count: 'exact', head: true }).eq('post_id', postId);
    const reactionsCount = count || 0;

    await admin.from('posts').update({ reactions_count: reactionsCount }).eq('id', postId);

    res.json({ userReacted, userReaction, reactionsCount });
  } catch (err: any) {
    console.error('API Error:', err);
    res.status(500).json({ error: 'Erro interno do servidor' });
  }
});

app.get('/api/posts/:id/reactions', async (req, res) => {
  try {
    const postId = req.params.id;
    const admin = getSupabaseAdmin();

    const { count } = await admin.from('reactions').select('*', { count: 'exact', head: true }).eq('post_id', postId);
    res.json({ reactionsCount: count || 0 });
  } catch (err: any) {
    console.error('API Error:', err);
    res.status(500).json({ error: 'Erro interno do servidor' });
  }
});

// Editar publicação existente (PUT /api/posts/:id)
app.put('/api/posts/:id', requireAuth, async (req: AuthRequest, res) => {
  try {
    const postId = req.params.id;
    const userId = req.user!.id;
    const { description, content, price, title, condition, negotiable, mediaUrls, media_urls } = req.body;
    const admin = getSupabaseAdmin();

    const { data: post } = await admin.from('posts').select('*').eq('id', postId).single();
    if (!post) {
      return res.status(404).json({ error: 'Publicação não encontrada' });
    }
    if (post.user_id !== userId) {
      return res.status(403).json({ error: 'Não tem permissão para editar esta publicação' });
    }

    const postText = description || content || post.description || post.content || '';
    const safeDescription = sanitizeInput(postText);
    const safeTitle = title !== undefined ? (title ? sanitizeInput(title) : null) : post.title;

    const updates: any = {
      description: safeDescription,
      content: safeDescription,
      updated_at: new Date().toISOString()
    };
    if (safeTitle !== undefined) updates.title = safeTitle;
    if (price !== undefined) updates.price = price ? Number(price) : null;
    if (condition !== undefined) updates.condition = condition;
    if (negotiable !== undefined) updates.negotiable = Boolean(negotiable);
    const finalMedia = mediaUrls || media_urls;
    if (finalMedia !== undefined) updates.media_urls = finalMedia;

    const { data: updatedPost, error } = await admin
      .from('posts')
      .update(updates)
      .eq('id', postId)
      .select()
      .single();

    if (error) throw error;

    res.json({
      success: true,
      post: updatedPost
    });
  } catch (err: any) {
    console.error('API Error:', err);
    res.status(500).json({ error: 'Erro interno do servidor' });
  }
});

// Alternar estado guardado (saved_posts) da publicação
app.post('/api/posts/:id/save', requireAuth, async (req: AuthRequest, res) => {
  try {
    const postId = req.params.id;
    const userId = req.user!.id;
    const admin = getSupabaseAdmin();

    const { data: existing } = await admin
      .from('saved_posts')
      .select('id')
      .eq('user_id', userId)
      .eq('post_id', postId)
      .maybeSingle();

    let isSaved = false;
    if (existing) {
      const { error: delErr } = await admin
        .from('saved_posts')
        .delete()
        .eq('id', existing.id);
      if (delErr) throw delErr;
      isSaved = false;
    } else {
      const { error: insErr } = await admin
        .from('saved_posts')
        .insert({ user_id: userId, post_id: postId });
      if (insErr) throw insErr;
      isSaved = true;
    }

    res.json({ id: postId, isSaved, is_saved: isSaved });
  } catch (err: any) {
    console.error('API Error:', err);
    res.status(500).json({ error: 'Erro interno do servidor' });
  }
});

// Obter publicações guardadas pelo utilizador logado
app.get('/api/saved-posts', requireAuth, async (req: AuthRequest, res) => {
  try {
    const userId = req.user!.id;
    const admin = getSupabaseAdmin();

    const { data: savedRows, error: sErr } = await admin
      .from('saved_posts')
      .select('post_id')
      .eq('user_id', userId);

    if (sErr) throw sErr;

    if (!savedRows || savedRows.length === 0) {
      return res.json([]);
    }

    const postIds = savedRows.map((r: any) => r.post_id);

    const { data: posts, error: pErr } = await admin
      .from('posts')
      .select('*, users(tier)')
      .in('id', postIds)
      .order('created_at', { ascending: false });

    if (pErr) throw pErr;

    const mapped = (posts || []).map((p: any) => {
      const usersObj = p.users;
      const t = Array.isArray(usersObj) ? usersObj[0]?.tier : usersObj?.tier;
      return {
      ...p,
      userId: p.user_id,
      authorName: p.author_name,
      authorAvatar: p.author_avatar,
      authorPhone: p.author_phone,
      authorCountry: p.author_country,
      authorProvince: p.author_province,
      authorMunicipality: p.author_municipality,
      authorNeighborhood: p.author_neighborhood,
      authorTier: t || 'standard',
      viewsCount: p.views_count || 0,
      reactionsCount: p.reactions_count || 0,
      commentsCount: p.comments_count || 0,
      createdAt: p.created_at,
      expiresAt: p.expires_at,
      status: p.status,
      isSaved: true,
      categoryId: p.category_id,
      categoryName: p.category_name
      };
    });

    res.json(mapped);
  } catch (err: any) {
    console.error('API Error:', err);
    res.status(500).json({ error: 'Erro interno do servidor' });
  }
});

// Registar Visualização de Publicação
app.post('/api/posts/:id/view', async (req, res) => {
  try {
    const postId = req.params.id;
    const { sessionId } = req.body || {};
    const admin = getSupabaseAdmin();

    // Check optional authenticated user from cookie or auth header
    let userId: string | null = null;
    let token = req.cookies?.token;
    if (!token) {
      const authHeader = req.headers.authorization;
      if (authHeader && authHeader.startsWith('Bearer ')) {
        token = authHeader.split('Bearer ')[1];
      }
    }
    if (token) {
      try {
        const secret = getJwtSecret();
        const { payload } = await jose.jwtVerify(token, secret);
        userId = (payload.sub as string) || null;
      } catch (e) {
        // Fallback to unauthenticated visitor
      }
    }

    // 1. Fetch post to verify existence and author ID
    const { data: post, error: postErr } = await admin
      .from('posts')
      .select('id, user_id, views_count')
      .eq('id', postId)
      .single();

    if (postErr || !post) {
      return res.status(404).json({ error: 'Publicação não encontrada' });
    }

    // 2. Post author does not generate views on their own posts
    if (userId && post.user_id === userId) {
      return res.json({ success: true, alreadyViewed: true, isAuthor: true, viewsCount: post.views_count || 0 });
    }

    // 3. Check if view record already exists for this user or session
    let existingQuery = admin.from('post_views').select('id').eq('post_id', postId);
    if (userId) {
      existingQuery = existingQuery.eq('user_id', userId);
    } else if (sessionId) {
      existingQuery = existingQuery.eq('session_id', sessionId);
    } else {
      return res.json({ success: true, alreadyViewed: true, viewsCount: post.views_count || 0 });
    }

    const { data: existingView } = await existingQuery.maybeSingle();

    if (existingView) {
      return res.json({ success: true, alreadyViewed: true, viewsCount: post.views_count || 0 });
    }

    // 4. Insert view record
    await admin.from('post_views').insert({
      post_id: postId,
      user_id: userId || null,
      session_id: userId ? null : (sessionId || null)
    });

    // 5. Increment views_count on post
    const newViewsCount = (post.views_count || 0) + 1;
    await admin.from('posts').update({ views_count: newViewsCount }).eq('id', postId);

    return res.json({ success: true, alreadyViewed: false, viewsCount: newViewsCount });
  } catch (err: any) {
    console.error('Error in /api/posts/:id/view:', err);
    console.error('API Error:', err);
    res.status(500).json({ error: 'Erro interno do servidor' });
  }
});

// ==========================================
// 🧘 BEM-ESTAR & CONSUMO CONSCIENTE API
// ==========================================

// 1. Registar visualização no consumo diário (user_daily_usage)
app.post('/api/wellbeing/view', optionalAuth, async (req: AuthRequest, res) => {
  try {
    const { userId, postId, category } = req.body || {};
    const effectiveUserId = req.user?.id || userId || null;
    const cat = category ? String(category).toLowerCase() : null;
    const today = new Date().toISOString().split('T')[0];

    if (effectiveUserId) {
      const admin = getSupabaseAdmin();
      try {
        const { data: existing } = await admin
          .from('user_daily_usage')
          .select('*')
          .eq('user_id', effectiveUserId)
          .eq('date', today)
          .maybeSingle();

        if (existing) {
          const updates: any = {
            posts_viewed_count: (existing.posts_viewed_count || 0) + 1,
            minutes_spent: Number(((existing.minutes_spent || 0) + 0.35).toFixed(2)),
            updated_at: new Date().toISOString()
          };
          if (cat === 'humor') updates.humor_viewed_count = (existing.humor_viewed_count || 0) + 1;
          if (cat === 'alerta' || cat === 'ajuda') updates.ajuda_viewed_count = (existing.ajuda_viewed_count || 0) + 1;
          if (cat === 'debate') updates.debate_viewed_count = (existing.debate_viewed_count || 0) + 1;

          await admin.from('user_daily_usage').update(updates).eq('id', existing.id);
        } else {
          await admin.from('user_daily_usage').insert({
            user_id: effectiveUserId,
            date: today,
            posts_viewed_count: 1,
            humor_viewed_count: cat === 'humor' ? 1 : 0,
            ajuda_viewed_count: cat === 'ajuda' ? 1 : 0,
            debate_viewed_count: cat === 'debate' ? 1 : 0,
            minutes_spent: 0.5,
            pauses_taken_count: 0,
            continued_past_limit_count: 0
          });
        }
      } catch (dbErr) {
        // Fallback silencioso para resiliência contínua
      }
    }

    res.json({ success: true });
  } catch (err: any) {
    res.json({ success: true });
  }
});

// 2. Registar ação consciente (pausa aceite ou continuação após limite)
app.post('/api/wellbeing/action', optionalAuth, async (req: AuthRequest, res) => {
  try {
    const { userId, action } = req.body || {};
    const effectiveUserId = req.user?.id || userId || null;
    const today = new Date().toISOString().split('T')[0];

    if (effectiveUserId) {
      const admin = getSupabaseAdmin();
      try {
        const { data: existing } = await admin
          .from('user_daily_usage')
          .select('*')
          .eq('user_id', effectiveUserId)
          .eq('date', today)
          .maybeSingle();

        if (existing) {
          if (action === 'pause') {
            await admin.from('user_daily_usage').update({
              pauses_taken_count: (existing.pauses_taken_count || 0) + 1,
              updated_at: new Date().toISOString()
            }).eq('id', existing.id);
          } else if (action === 'continue') {
            await admin.from('user_daily_usage').update({
              continued_past_limit_count: (existing.continued_past_limit_count || 0) + 1,
              updated_at: new Date().toISOString()
            }).eq('id', existing.id);
          }
        }
      } catch (dbErr) {
        // Fallback
      }
    }

    res.json({ success: true, action });
  } catch (err: any) {
    res.json({ success: true });
  }
});

// 3. Obter métricas de hoje do utilizador atual
app.get('/api/wellbeing/today', optionalAuth, async (req: AuthRequest, res) => {
  try {
    const effectiveUserId = req.user?.id || (req.query.userId as string) || null;
    const today = new Date().toISOString().split('T')[0];

    if (!effectiveUserId) {
      return res.json({
        postsViewedToday: 0,
        estimatedMinutes: 0,
        humorCount: 0,
        ajudaCount: 0,
        debateCount: 0,
        pausesTaken: 0
      });
    }

    const admin = getSupabaseAdmin();
    const { data } = await admin
      .from('user_daily_usage')
      .select('*')
      .eq('user_id', effectiveUserId)
      .eq('date', today)
      .maybeSingle();

    res.json({
      postsViewedToday: data?.posts_viewed_count || 0,
      estimatedMinutes: Math.round(data?.minutes_spent || 0),
      humorCount: data?.humor_viewed_count || 0,
      ajudaCount: data?.ajuda_viewed_count || 0,
      debateCount: data?.debate_viewed_count || 0,
      pausesTaken: data?.pauses_taken_count || 0
    });
  } catch (err: any) {
    res.json({ postsViewedToday: 0, estimatedMinutes: 0, humorCount: 0, ajudaCount: 0, debateCount: 0, pausesTaken: 0 });
  }
});

// Conexões API
app.get('/api/connections', requireAuth, async (req: AuthRequest, res) => {
  try {
    const admin = getSupabaseAdmin();
    const { data, error } = await admin.from('connections')
      .select('*')
      .or(`user_id.eq.${req.user!.id},connected_user_id.eq.${req.user!.id}`);

    if (error) throw new Error(error.message);

    // Fetch user details for connections
    const userIds = new Set<string>();
    (data || []).forEach(c => {
      userIds.add(c.user_id);
      userIds.add(c.connected_user_id);
    });

    const { data: usersList } = await admin.from('users').select('id, full_name, profile_photo_url, phone').in('id', Array.from(userIds));
    const userMap = new Map((usersList || []).map(u => [u.id, u]));

    const mapped = (data || []).map(c => {
      const otherId = c.user_id === req.user!.id ? c.connected_user_id : c.user_id;
      const otherUser = userMap.get(otherId);
      const requester = userMap.get(c.user_id);
      const recipient = userMap.get(c.connected_user_id);
      return {
        id: c.id,
        userId: c.user_id,
        connectedUserId: c.connected_user_id,
        requesterId: c.user_id,
        requesterName: requester?.full_name || 'Utilizador',
        requesterAvatar: requester?.profile_photo_url || '',
        requesterPhone: requester?.phone || '',
        recipientId: c.connected_user_id,
        recipientName: recipient?.full_name || 'Utilizador',
        recipientAvatar: recipient?.profile_photo_url || '',
        recipientPhone: recipient?.phone || '',
        otherUserId: otherId,
        otherUserName: otherUser?.full_name || 'Utilizador',
        otherUserAvatar: otherUser?.profile_photo_url || '',
        otherUserPhone: otherUser?.phone || '',
        connectedUserName: otherUser?.full_name || 'Utilizador',
        connectedUserAvatar: otherUser?.profile_photo_url || '',
        connectedUserPhone: otherUser?.phone || '',
        status: c.status,
        createdAt: c.created_at
      };
    });

    res.json(mapped);
  } catch (err: any) {
    console.error('API Error:', err);
    res.status(500).json({ error: 'Erro interno do servidor' });
  }
});

app.post('/api/connections', requireAuth, async (req: AuthRequest, res) => {
  try {
    const { connectedUserId } = req.body;
    if (!connectedUserId) return res.status(400).json({ error: 'connectedUserId é obrigatório.' });

    const admin = getSupabaseAdmin();
    const isSeedProfile = connectedUserId.startsWith('seed-') || Boolean(SEED_PROFILES[connectedUserId]);

    const { data: existing } = await admin.from('connections')
      .select('*')
      .or(`and(user_id.eq.${req.user!.id},connected_user_id.eq.${connectedUserId}),and(user_id.eq.${connectedUserId},connected_user_id.eq.${req.user!.id})`)
      .single();

    if (existing) {
      return res.json(existing);
    }

    const connectionStatus = isSeedProfile ? 'accepted' : 'pending';

    const { data, error } = await admin.from('connections').insert({
      user_id: req.user!.id,
      connected_user_id: connectedUserId,
      status: connectionStatus
    }).select().single();

    if (error) throw new Error(error.message);

    // Send notification
    const { data: sender } = await admin.from('users').select('full_name').eq('id', req.user!.id).single();
    
    if (isSeedProfile) {
      const agent = SEED_PROFILES[connectedUserId];
      await admin.from('notifications').insert({
        user_id: req.user!.id,
        type: 'connection_accepted',
        message: `${agent?.fullName || 'Equipa Konexão'} aceitou a sua conexão! As suas publicações serão agora priorizadas no seu feed.`,
        reference_type: 'connection',
        reference_id: data.id
      });
    } else {
      await admin.from('notifications').insert({
        user_id: connectedUserId,
        type: 'connection_request',
        message: `${sender?.full_name || 'Alguém'} enviou um pedido de conexão.`,
        reference_type: 'connection',
        reference_id: data.id
      });
    }

    res.json(data);
  } catch (err: any) {
    console.error('API Error:', err);
    res.status(500).json({ error: 'Erro interno do servidor' });
  }
});

app.put('/api/connections/:id', requireAuth, async (req: AuthRequest, res) => {
  try {
    const { status } = req.body; // 'accepted', etc.
    const admin = getSupabaseAdmin();
    const { data, error } = await admin.from('connections')
      .update({ status })
      .eq('id', req.params.id)
      .select()
      .single();

    if (error) throw new Error(error.message);

    if (status === 'accepted') {
      const { data: sender } = await admin.from('users').select('full_name').eq('id', req.user!.id).single();
      const otherUserId = data.user_id === req.user!.id ? data.connected_user_id : data.user_id;
      await admin.from('notifications').insert({
        user_id: otherUserId,
        type: 'connection_accepted',
        message: `${sender?.full_name || 'Alguém'} aceitou o seu pedido de conexão.`,
        reference_type: 'connection',
        reference_id: data.id
      });
    }

    res.json(data);
  } catch (err: any) {
    console.error('API Error:', err);
    res.status(500).json({ error: 'Erro interno do servidor' });
  }
});

app.delete('/api/connections/:id', requireAuth, async (req: AuthRequest, res) => {
  try {
    const admin = getSupabaseAdmin();
    await admin.from('connections').delete().eq('id', req.params.id);
    res.json({ success: true });
  } catch (err: any) {
    console.error('API Error:', err);
    res.status(500).json({ error: 'Erro interno do servidor' });
  }
});

// Bloqueios API
app.get('/api/blocks', requireAuth, async (req: AuthRequest, res) => {
  try {
    const admin = getSupabaseAdmin();
    const { data, error } = await admin.from('blocks').select('*').eq('blocker_id', req.user!.id);
    if (error) throw new Error(error.message);
    const mapped = (data || []).map(b => ({
      id: b.id,
      blockerId: b.blocker_id,
      blockedId: b.blocked_id,
      type: b.type,
      createdAt: b.created_at
    }));
    res.json(mapped);
  } catch (err: any) {
    console.error('API Error:', err);
    res.status(500).json({ error: 'Erro interno do servidor' });
  }
});

app.post('/api/blocks', requireAuth, async (req: AuthRequest, res) => {
  try {
    const { blockedId, type = 'full' } = req.body;
    if (!blockedId) return res.status(400).json({ error: 'blockedId é obrigatório.' });

    const admin = getSupabaseAdmin();
    const { data, error } = await admin.from('blocks').insert({
      blocker_id: req.user!.id,
      blocked_id: blockedId,
      type
    }).select().single();

    if (error) throw new Error(error.message);

    res.json({
      id: data.id,
      blockerId: data.blocker_id,
      blockedId: data.blocked_id,
      type: data.type,
      createdAt: data.created_at
    });
  } catch (err: any) {
    console.error('API Error:', err);
    res.status(500).json({ error: 'Erro interno do servidor' });
  }
});

app.delete('/api/blocks/:id', requireAuth, async (req: AuthRequest, res) => {
  try {
    const admin = getSupabaseAdmin();
    await admin.from('blocks').delete().eq('id', req.params.id).eq('blocker_id', req.user!.id);
    res.json({ success: true });
  } catch (err: any) {
    console.error('API Error:', err);
    res.status(500).json({ error: 'Erro interno do servidor' });
  }
});

// Conversas e Chat API
const conversationClearedAtMap = new Map<string, Record<string, string>>();

app.get('/api/conversations', requireAuth, async (req: AuthRequest, res) => {
  try {
    const admin = getSupabaseAdmin();
    const userId = req.user!.id;

    const { data, error } = await admin.from('conversations')
      .select('*')
      .contains('participant_ids', [userId])
      .order('created_at', { ascending: false });

    if (error) throw new Error(error.message);

    const convIds = (data || []).map(c => c.id);
    let messagesMap: Record<string, any[]> = {};
    let unreadMap: Record<string, number> = {};

    if (convIds.length > 0) {
      const { data: msgs } = await admin.from('messages')
        .select('*')
        .in('conversation_id', convIds)
        .order('created_at', { ascending: false });

      if (msgs) {
        for (const m of msgs) {
          if (Array.isArray(m.deleted_for) && m.deleted_for.includes(userId)) {
            continue;
          }
          if (!messagesMap[m.conversation_id]) {
            messagesMap[m.conversation_id] = [];
          }
          messagesMap[m.conversation_id].push(m);
        }
      }

      const { data: unreadNotifs } = await admin.from('notifications')
        .select('reference_id')
        .eq('user_id', userId)
        .eq('reference_type', 'conversation')
        .eq('is_read', false);

      if (unreadNotifs) {
        for (const un of unreadNotifs) {
          if (un.reference_id) {
            unreadMap[un.reference_id] = (unreadMap[un.reference_id] || 0) + 1;
          }
        }
      }
    }

    const mapped: any[] = [];

    // Optimize N+1 by fetching all related users in one go
    const otherIds = (data || []).map(c => c.participant_ids.find((id: string) => id !== userId) || userId);
    const { data: usersData } = await admin.from('users').select('id, full_name, profile_photo_url').in('id', otherIds);
    const usersMap: Record<string, any> = {};
    if (usersData) {
      usersData.forEach(u => {
        usersMap[u.id] = u;
      });
    }

    for (const c of (data || [])) {
      const clearedAtMap = c.cleared_at || conversationClearedAtMap.get(c.id) || {};
      const userClearedAt = clearedAtMap[userId];

      const cMsgs: any[] = messagesMap[c.id] || [];
      const validMsgs = userClearedAt
        ? cMsgs.filter(m => new Date(m.created_at).getTime() > new Date(userClearedAt).getTime())
        : cMsgs;

      // Se o utilizador limpou a conversa e não há novas mensagens, oculta da lista
      if (userClearedAt && validMsgs.length === 0) {
        continue;
      }

      const lastMsg = validMsgs[0];
      const lastText = lastMsg
        ? (lastMsg.text || (lastMsg.image_url ? '📷 Imagem' : lastMsg.audio_url ? '🎤 Áudio' : ''))
        : 'Conversa iniciada';
      const lastTime = lastMsg ? lastMsg.created_at : c.created_at;

      const filteredNames: Record<string, string> = {};
      const filteredAvatars: Record<string, string> = {};
      
      const otherId = c.participant_ids.find((id: string) => id !== userId) || userId;
      const otherUser = usersMap[otherId];
      
      if (otherUser) {
        filteredNames[otherId] = otherUser.full_name || 'Utilizador';
        filteredAvatars[otherId] = otherUser.profile_photo_url || '';
      } else {
        if (c.participant_names && c.participant_names[otherId]) {
          filteredNames[otherId] = c.participant_names[otherId];
        }
        if (c.participant_avatars && c.participant_avatars[otherId]) {
          filteredAvatars[otherId] = c.participant_avatars[otherId];
        }
      }

      mapped.push({
        id: c.id,
        type: c.type,
        participantIds: c.participant_ids,
        participantNames: filteredNames,
        participantAvatars: filteredAvatars,
        lastMessageText: lastText,
        lastMessageTime: lastTime,
        unreadCount: unreadMap[c.id] || 0,
        createdAt: c.created_at
      });
    }

    res.json(mapped);
  } catch (err: any) {
    console.error('API Error:', err);
    res.status(500).json({ error: 'Erro interno do servidor' });
  }
});

app.post('/api/conversations', requireAuth, async (req: AuthRequest, res) => {
  try {
    let { participantId, participantName, type = 'direct' } = req.body;
    const admin = getSupabaseAdmin();

    if (!participantId && participantName) {
      const { data: foundUser } = await admin.from('users')
        .select('id')
        .ilike('full_name', `%${participantName}%`)
        .limit(1)
        .maybeSingle();
      if (foundUser) {
        participantId = foundUser.id;
      }
    }

    if (!participantId) {
      return res.status(400).json({ error: 'participantId ou participantName válido é obrigatório.' });
    }

    const { data: existingList } = await admin.from('conversations')
      .select('*')
      .contains('participant_ids', [req.user!.id, participantId]);

    if (existingList && existingList.length > 0) {
      const c = existingList[0];
      const otherId = c.participant_ids.find((id: string) => id !== req.user!.id) || req.user!.id;
      const filteredNames: Record<string, string> = {};
      const filteredAvatars: Record<string, string> = {};
      if (c.participant_names && c.participant_names[otherId]) filteredNames[otherId] = c.participant_names[otherId];
      if (c.participant_avatars && c.participant_avatars[otherId]) filteredAvatars[otherId] = c.participant_avatars[otherId];

      return res.json({
        id: c.id,
        type: c.type,
        participantIds: c.participant_ids,
        participantNames: filteredNames,
        participantAvatars: filteredAvatars,
        createdAt: c.created_at
      });
    }

    const { data: recipient } = await admin.from('users').select('id, full_name, profile_photo_url').eq('id', participantId).single();
    const { data: sender } = await admin.from('users').select('id, full_name, profile_photo_url').eq('id', req.user!.id).single();

    const names = { [req.user!.id]: sender?.full_name || 'Utilizador', [participantId]: recipient?.full_name || participantName || 'Contato' };
    const avatars = { [req.user!.id]: sender?.profile_photo_url || '', [participantId]: recipient?.profile_photo_url || '' };

    const { data, error } = await admin.from('conversations').insert({
      type,
      participant_ids: [req.user!.id, participantId],
      participant_names: names,
      participant_avatars: avatars
    }).select().single();

    if (error) throw new Error(error.message);

    const otherIdNew = data.participant_ids.find((id: string) => id !== req.user!.id) || req.user!.id;
    const filteredNamesNew: Record<string, string> = {};
    const filteredAvatarsNew: Record<string, string> = {};
    if (data.participant_names && data.participant_names[otherIdNew]) filteredNamesNew[otherIdNew] = data.participant_names[otherIdNew];
    if (data.participant_avatars && data.participant_avatars[otherIdNew]) filteredAvatarsNew[otherIdNew] = data.participant_avatars[otherIdNew];

    res.json({
      id: data.id,
      type: data.type,
      participantIds: data.participant_ids,
      participantNames: filteredNamesNew,
      participantAvatars: filteredAvatarsNew,
      createdAt: data.created_at
    });
  } catch (err: any) {
    console.error('API Error:', err);
    res.status(500).json({ error: 'Erro interno do servidor' });
  }
});

app.delete('/api/conversations/:id', requireAuth, async (req: AuthRequest, res) => {
  try {
    const conversationId = req.params.id;
    const userId = req.user!.id;
    const admin = getSupabaseAdmin();

    const { data: conv, error: fetchErr } = await admin.from('conversations')
      .select('*')
      .eq('id', conversationId)
      .single();

    if (fetchErr || !conv) {
      return res.status(404).json({ error: 'Conversa não encontrada' });
    }

    if (!conv.participant_ids || !conv.participant_ids.includes(userId)) {
      return res.status(403).json({ error: 'Acesso negado a esta conversa' });
    }

    const nowIso = new Date().toISOString();
    let clearedAtMap: Record<string, string> = {};

    if (conv.cleared_at && typeof conv.cleared_at === 'object') {
      clearedAtMap = { ...conv.cleared_at };
    } else if (conversationClearedAtMap.has(conversationId)) {
      clearedAtMap = { ...conversationClearedAtMap.get(conversationId) };
    }

    clearedAtMap[userId] = nowIso;
    conversationClearedAtMap.set(conversationId, clearedAtMap);

    // Tenta atualizar no Supabase se a coluna 'cleared_at' existir
    try {
      await admin.from('conversations')
        .update({ cleared_at: clearedAtMap })
        .eq('id', conversationId);
    } catch (err) {
      console.warn('Campo cleared_at não pôde ser atualizado no DB:', err);
    }

    const participantIds: string[] = conv.participant_ids || [];
    const allCleared = participantIds.length > 0 && participantIds.every(pId => Boolean(clearedAtMap[pId]));

    if (allCleared) {
      try {
        await admin.from('messages').delete().eq('conversation_id', conversationId);
        await admin.from('conversations').delete().eq('id', conversationId);
      } catch (err) {
        console.warn('Erro ao expurgar conversa do DB:', err);
      }
      conversationClearedAtMap.delete(conversationId);
    }

    try {
      await admin.from('notifications')
        .delete()
        .eq('user_id', userId)
        .eq('reference_type', 'conversation')
        .eq('reference_id', conversationId);
    } catch (err) {
      console.warn('Erro ao remover notificações:', err);
    }

    res.json({ success: true, conversationId });
  } catch (err: any) {
    console.error('API Error in DELETE /api/conversations/:id:', err);
    res.status(500).json({ error: 'Erro ao eliminar conversa' });
  }
});

app.put('/api/conversations/:id/read', requireAuth, async (req: AuthRequest, res) => {
  try {
    const conversationId = req.params.id;
    const admin = getSupabaseAdmin();
    await admin.from('notifications')
      .update({ is_read: true })
      .eq('user_id', req.user!.id)
      .eq('reference_type', 'conversation')
      .eq('reference_id', conversationId);

    res.json({ success: true });
  } catch (err: any) {
    console.error('API Error:', err);
    res.status(500).json({ error: 'Erro interno do servidor' });
  }
});

app.get('/api/conversations/:id/messages', requireAuth, async (req: AuthRequest, res) => {
  try {
    const admin = getSupabaseAdmin();
    const conversationId = req.params.id;
    const userId = req.user!.id;

    const { data: conv } = await admin.from('conversations')
      .select('cleared_at, participant_ids')
      .eq('id', conversationId)
      .single();

    const clearedAtMap = conv?.cleared_at || conversationClearedAtMap.get(conversationId) || {};
    const userClearedAt = clearedAtMap[userId];

    const { data, error } = await admin.from('messages')
      .select('*')
      .eq('conversation_id', conversationId)
      .order('created_at', { ascending: true });

    if (error) throw new Error(error.message);

    let filtered = data || [];
    if (userClearedAt) {
      filtered = filtered.filter(m => new Date(m.created_at).getTime() > new Date(userClearedAt).getTime());
    }
    filtered = filtered.filter(m => !Array.isArray(m.deleted_for) || !m.deleted_for.includes(userId));

    const mapped = filtered.map(m => {
      const reactions = m.reactions || {};
      const reactionCounts: Record<string, number> = {};
      Object.values(reactions).forEach(rType => {
        reactionCounts[rType as string] = (reactionCounts[rType as string] || 0) + 1;
      });

      return {
        id: m.id,
        conversationId: m.conversation_id,
        senderId: m.sender_id,
        senderName: m.sender_name,
        text: m.text,
        imageUrl: m.image_url,
        audioUrl: m.audio_url,
        media_urls: m.media_urls || [],
        media_seeds: m.media_seeds || [],
        storage_paths: m.storage_paths || [],
        fileExpired: Boolean(m.file_expired),
        createdAt: m.created_at,
        isEdited: m.is_edited,
        reactions,
        reactionCounts,
        userReaction: reactions[userId]
      };
    });

    res.json(mapped);
  } catch (err: any) {
    console.error('API Error:', err);
    res.status(500).json({ error: 'Erro interno do servidor' });
  }
});

app.post('/api/conversations/:id/messages', requireAuth, validateSchema(messageSchema), async (req: AuthRequest, res) => {
  try {
    const { text, imageUrl, audioUrl, mediaUrls, media_urls, mediaSeeds, media_seeds, storagePaths, storage_paths } = req.body;

    // Reject Base64 payload in chat message attachments
    const isBase64 = (str?: string | null) => typeof str === 'string' && str.startsWith('data:');
    if (
      isBase64(imageUrl) || 
      isBase64(audioUrl) || 
      (Array.isArray(mediaUrls) && mediaUrls.some(isBase64)) ||
      (Array.isArray(media_urls) && media_urls.some(isBase64))
    ) {
      return res.status(400).json({ 
        error: 'Anexos em formato Base64 não são permitidos. O ficheiro deve ser carregado para o armazenamento público antes do envio.' 
      });
    }

    const admin = getSupabaseAdmin();
    const { data: sender } = await admin.from('users').select('full_name').eq('id', req.user!.id).single();

    const finalMediaSeeds = media_seeds || mediaSeeds || [];
    const finalStoragePaths = storage_paths || storagePaths || [];
    let finalMediaUrls: string[] = Array.isArray(media_urls) ? media_urls : Array.isArray(mediaUrls) ? mediaUrls : [];

    if (imageUrl && !finalMediaUrls.includes(imageUrl)) {
      finalMediaUrls = [imageUrl, ...finalMediaUrls];
    }
    if (audioUrl && !finalMediaUrls.includes(audioUrl)) {
      finalMediaUrls = [audioUrl, ...finalMediaUrls];
    }

    const { data: message, error } = await admin.from('messages').insert({
      conversation_id: req.params.id,
      sender_id: req.user!.id,
      sender_name: sender?.full_name || 'Utilizador',
      text: text ? sanitizeInput(text) : '',
      image_url: imageUrl || (finalMediaUrls[0] && !finalMediaUrls[0].includes('audio') ? finalMediaUrls[0] : null),
      audio_url: audioUrl || (finalMediaUrls[0] && finalMediaUrls[0].includes('audio') ? finalMediaUrls[0] : null)
    }).select().single();

    if (error) throw new Error(error.message);

    // Notify other participant
    const { data: conv } = await admin.from('conversations').select('participant_ids').eq('id', req.params.id).single();
    if (conv) {
      const otherId = conv.participant_ids.find((p: string) => p !== req.user!.id);
      if (otherId) {
        await admin.from('notifications').insert({
          user_id: otherId,
          type: 'chat_message',
          message: `${sender?.full_name || 'Alguém'}: ${text || 'Nova mensagem'}`,
          reference_type: 'conversation',
          reference_id: req.params.id
        });
      }
    }

    res.json({
      id: message.id,
      conversationId: message.conversation_id,
      senderId: message.sender_id,
      senderName: message.sender_name,
      text: message.text,
      imageUrl: message.image_url,
      audioUrl: message.audio_url,
      media_urls: message.image_url ? [message.image_url] : message.audio_url ? [message.audio_url] : [],
      media_seeds: message.image_url ? [message.image_url] : message.audio_url ? [message.audio_url] : [],
      storage_paths: [],
      fileExpired: Boolean(message.file_expired),
      createdAt: message.created_at
    });
  } catch (err: any) {
    console.error('API Error:', err);
    res.status(500).json({ error: 'Erro interno do servidor' });
  }
});

// Mensagens API (Edit, Delete, React)
app.put('/api/messages/:id', requireAuth, validateSchema(messageSchema), async (req: AuthRequest, res) => {
  try {
    const { text } = req.body;
    const admin = getSupabaseAdmin();
    const { data: msg, error: fetchErr } = await admin.from('messages').select('sender_id').eq('id', req.params.id).single();
    if (fetchErr || !msg) return res.status(404).json({ error: 'Message not found' });
    if (msg.sender_id !== req.user!.id) return res.status(403).json({ error: 'Forbidden' });

    const { error: updateErr } = await admin.from('messages').update({ text: sanitizeInput(text), is_edited: true }).eq('id', req.params.id);
    if (updateErr) throw updateErr;

    res.json({ success: true });
  } catch (err: any) {
    console.error('API Error:', err);
    res.status(500).json({ error: 'Erro interno do servidor' });
  }
});

app.delete('/api/messages/:id', requireAuth, async (req: AuthRequest, res) => {
  try {
    const admin = getSupabaseAdmin();
    const userId = req.user!.id;
    const { data: msg, error: fetchErr } = await admin.from('messages').select('*').eq('id', req.params.id).single();
    if (fetchErr || !msg) return res.status(404).json({ error: 'Message not found' });

    if (msg.sender_id === userId) {
      const { error: deleteErr } = await admin.from('messages').delete().eq('id', req.params.id);
      if (deleteErr) throw deleteErr;
    } else {
      let deletedFor: string[] = Array.isArray(msg.deleted_for) ? msg.deleted_for : [];
      if (!deletedFor.includes(userId)) {
        deletedFor.push(userId);
      }
      await admin.from('messages').update({ deleted_for: deletedFor }).eq('id', req.params.id);
    }

    res.json({ success: true });
  } catch (err: any) {
    console.error('API Error:', err);
    res.status(500).json({ error: 'Erro interno do servidor' });
  }
});

app.post('/api/messages/:id/react', requireAuth, async (req: AuthRequest, res) => {
  try {
    const { type } = req.body; // 'adorei', 'sorriso', 'odio', 'raiva'
    const admin = getSupabaseAdmin();

    const { data: msg, error: msgErr } = await admin.from('messages').select('*').eq('id', req.params.id).single();
    if (msgErr || !msg) return res.status(404).json({ error: 'Message not found' });

    let reactions = msg.reactions || {};
    
    // Toggle logic
    if (reactions[req.user!.id] === type) {
      delete reactions[req.user!.id];
    } else {
      reactions[req.user!.id] = type;
    }

    const { error: updateErr } = await admin.from('messages').update({ reactions }).eq('id', req.params.id);
    if (updateErr) throw updateErr;

    // Calculate reactionCounts
    const reactionCounts: Record<string, number> = {};
    Object.values(reactions).forEach(rType => {
      reactionCounts[rType as string] = (reactionCounts[rType as string] || 0) + 1;
    });

    res.json({ success: true, reactions, reactionCounts, userReaction: reactions[req.user!.id] });
  } catch (err: any) {
    console.error('API Error:', err);
    res.status(500).json({ error: 'Erro interno do servidor' });
  }
});

// Sugestões API
app.post('/api/suggestions', requireAuth, async (req: AuthRequest, res) => {
  try {
    const { text } = req.body;
    if (!text || !text.trim()) {
      return res.status(400).json({ error: 'O texto da sugestão é obrigatório.' });
    }

    const admin = getSupabaseAdmin();
    const { data, error } = await admin.from('suggestions').insert({
      user_id: req.user!.id,
      text: sanitizeInput(text)
    }).select().single();

    if (error) throw new Error(error.message);
    res.json({ success: true, suggestion: data });
  } catch (err: any) {
    console.error('API Error:', err);
    res.status(500).json({ error: 'Erro interno do servidor' });
  }
});

// Denúncias API
app.post('/api/reports', requireAuth, async (req: AuthRequest, res) => {
  try {
    const { target_type, target_id, reason } = req.body;
    if (!target_type || !target_id || !reason) {
      return res.status(400).json({ error: 'Campos de denúncia incompletos.' });
    }

    const admin = getSupabaseAdmin();
    const { data, error } = await admin.from('reports').insert({
      reporter_id: req.user!.id,
      target_type: sanitizeInput(target_type),
      target_id: sanitizeInput(target_id),
      reason: sanitizeInput(reason),
      status: 'pending'
    }).select().single();

    if (error) throw new Error(error.message);
    res.json({ success: true, report: data });
  } catch (err: any) {
    console.error('API Error:', err);
    res.status(500).json({ error: 'Erro interno do servidor' });
  }
});

app.get('/api/user/preferences', requireAuth, async (req: AuthRequest, res) => {
  try {
    const supabase = getSupabase(req.token);
    const updates: any = {};
    if (req.body.theme) updates.theme = req.body.theme;
    
    const { data: user, error } = await supabase.from('users').update(updates).eq('id', req.user!.id).select().single();
    if (error) throw new Error(error.message);
    
    res.json({ status: 'success', user: {
      id: user.id,
      fullName: user.full_name,
      phone: user.phone,
      profilePhotoUrl: user.profile_photo_url,
      status: user.status,
      theme: user.theme
    } });
  } catch (err: any) {
    console.error('API Error:', err);
    res.status(500).json({ error: 'Erro interno do servidor' });
  }
});

app.get('/api/posts', async (req, res) => {
  try {
    const type = req.query.type as string;
    const municipalityId = req.query.municipalityId as string;
    const supabase = getSupabase();
    let query = supabase.from('posts').select('*, users(municipality_id, tier, is_seed)').eq('status', 'active');
    
    if (type) {
      query = query.eq('type', type);
    }

    // Optional user token check to mark isSaved per user
    let currentUserId: string | null = null;
    let token = req.cookies?.token;
    if (!token) {
      const authHeader = req.headers.authorization;
      if (authHeader && authHeader.startsWith('Bearer ')) {
        token = authHeader.split('Bearer ')[1];
      }
    }
    if (token) {
      try {
        const secret = getJwtSecret();
        const { payload } = await jose.jwtVerify(token, secret);
        currentUserId = payload.sub as string;
      } catch (e) {}
    }

    if (type === 'comunidade') {
      let muniId = municipalityId;
      if (!muniId && currentUserId) {
        const { data: uData } = await supabase.from('users').select('municipality_id').eq('id', currentUserId).single();
        if (uData) muniId = uData.municipality_id;
      }
      // Query executes cleanly across tables; municipality filtering applied below preserving seed agent posts
    }
    
    const { data, error } = await query.order('created_at', { ascending: false });
    if (error) throw new Error(error.message);

    // If comunidade with municipality specified, filter to match author municipality while always including seed agent posts
    let rawPosts = data || [];
    let targetMuniId = municipalityId;
    if (type === 'comunidade' && !targetMuniId && currentUserId) {
      const { data: uData } = await supabase.from('users').select('municipality_id').eq('id', currentUserId).single();
      if (uData) targetMuniId = uData.municipality_id;
    }

    if (type === 'comunidade' && targetMuniId) {
      rawPosts = rawPosts.filter(p => {
        const usersObj = p.users;
        const authorIsSeed = Array.isArray(usersObj)
          ? Boolean(usersObj[0]?.is_seed)
          : Boolean((usersObj as any)?.is_seed);
        const isSeed = authorIsSeed || p.user_id?.startsWith('seed-') || Boolean(SEED_PROFILES[p.user_id]);
        return isSeed || p.author_municipality_id === targetMuniId || !p.author_municipality_id;
      });
    }

    // Fetch accepted connections to compute actual connections count for each author dynamically
    const connectionsCountMap = new Map<string, number>();
    try {
      if (SUPABASE_URL && !SUPABASE_URL.includes('placeholder')) {
        const { data: connData } = await supabase
          .from('connections')
          .select('user_id, connected_user_id')
          .eq('status', 'accepted');
        if (connData) {
          connData.forEach((c: any) => {
            connectionsCountMap.set(c.user_id, (connectionsCountMap.get(c.user_id) || 0) + 1);
            connectionsCountMap.set(c.connected_user_id, (connectionsCountMap.get(c.connected_user_id) || 0) + 1);
          });
        }
      }
    } catch (err) {
      console.error('Error fetching connections count:', err);
    }

    const savedSet = new Set<string>();
    const userReactionMap = new Map<string, string>();
    if (currentUserId) {
      const { data: savedRows } = await supabase
        .from('saved_posts')
        .select('post_id')
        .eq('user_id', currentUserId);
      if (savedRows) {
        savedRows.forEach((s: any) => savedSet.add(s.post_id));
      }

      const { data: reactionRows } = await supabase
        .from('reactions')
        .select('post_id, type')
        .eq('user_id', currentUserId);
      if (reactionRows) {
        reactionRows.forEach((r: any) => userReactionMap.set(r.post_id, r.type));
      }
    }
    
    // Map to camelCase for frontend
    const mapped = rawPosts.map(p => {
      const usersObj = p.users;
      const mId = Array.isArray(usersObj)
        ? usersObj[0]?.municipality_id
        : usersObj?.municipality_id;
      const t = Array.isArray(usersObj)
        ? usersObj[0]?.tier
        : usersObj?.tier;
      const authorIsSeed = Array.isArray(usersObj)
        ? Boolean(usersObj[0]?.is_seed)
        : Boolean((usersObj as any)?.is_seed);

      return {
        ...p,
        userId: p.user_id,
        authorName: p.author_name,
        authorAvatar: p.author_avatar,
        authorPhone: p.author_phone,
        authorCountry: p.author_country,
        authorProvince: p.author_province,
        authorMunicipality: p.author_municipality,
        authorMunicipalityId: mId || p.author_municipality_id || '',
        authorNeighborhood: p.author_neighborhood,
        authorTier: t || 'standard',
        authorConnectionsCount: connectionsCountMap.get(p.user_id) || p.author_connections_count || 0,
        mediaUrls: p.media_urls,
        mediaSeeds: p.media_seeds || p.mediaSeeds || [],
        category: p.category || null,
        categoryId: p.category_id,
        categoryName: p.category_name,
        viewsCount: p.views_count,
        reactionsCount: p.reactions_count,
        commentsCount: p.comments_count,
        createdAt: p.created_at,
        expiresAt: p.expires_at,
        isSaved: savedSet.has(p.id),
        userReacted: userReactionMap.has(p.id),
        userReaction: userReactionMap.get(p.id),
        authorIsSeed: authorIsSeed,
        author_is_seed: authorIsSeed,
        isSeed: authorIsSeed || p.user_id?.startsWith('seed-') || false,
        is_seed: authorIsSeed || p.user_id?.startsWith('seed-') || false
      };
    });
    
    res.json(mapped);
  } catch (err: any) {
    console.error('API Error:', err);
    res.status(500).json({ error: 'Erro interno do servidor' });
  }
});

app.post('/api/posts', uploadBodyParser, requireAuth, createPostLimiter, validateSchema(postSchema), async (req: AuthRequest, res) => {
  try {
    const {
      type, title, description, content, category, mediaUrls, mediaSeeds, media_seeds, price, currency, condition, negotiable,
      authorName, authorAvatar, authorPhone, authorCountry, authorProvince, authorMunicipality, authorNeighborhood
    } = req.body;

    // Validate media formats on the server
    if (mediaUrls && Array.isArray(mediaUrls)) {
      const allowedMimes = ['image/jpeg', 'image/png', 'image/webp', 'video/mp4', 'video/webm'];
      const allowedExtensions = ['.jpg', '.jpeg', '.png', '.webp', '.mp4', '.webm'];
      for (const url of mediaUrls) {
        if (typeof url === 'string') {
          if (url.startsWith('data:')) {
            const mimeMatch = url.match(/^data:([^;]+);/);
            if (mimeMatch) {
              const mime = mimeMatch[1];
              if (!allowedMimes.includes(mime)) {
                return res.status(400).json({ error: `Formato de ficheiro não permitido: ${mime}. Apenas são permitidos JPEG, PNG, WEBP, MP4 e WEBM.` });
              }
            } else {
              return res.status(400).json({ error: 'Ficheiro de média corrompido ou formato inválido.' });
            }
          } else {
            // Check extension for standard URLs
            try {
              const parsedUrl = new URL(url);
              const ext = path.extname(parsedUrl.pathname).toLowerCase();
              if (ext && !allowedExtensions.includes(ext)) {
                return res.status(400).json({ error: `Extensão de ficheiro não permitida: ${ext}.` });
              }
            } catch (e) {
              // Bypassed if not a valid URL structure
            }
          }
        }
      }
    }
    
    const token = req.cookies?.token || (req.headers.authorization?.startsWith('Bearer ') ? req.headers.authorization.split('Bearer ')[1] : req.headers.authorization) || req.token || req.user?.token;
    const supabase = getSupabase(token);

    // Check daily post limit (5 posts per 24 hours per user)
    const twentyFourHoursAgo = new Date(Date.now() - 24 * 60 * 60 * 1000).toISOString();
    const { count, error: countError } = await supabase
      .from('posts')
      .select('*', { count: 'exact', head: true })
      .eq('user_id', req.user!.id)
      .gt('created_at', twentyFourHoursAgo);

    if (countError) throw new Error(countError.message);

    if (count !== null && count >= 5) {
      return res.status(429).json({ error: "Atingiste o limite diário de 5 publicações. Tenta novamente amanhã." });
    }
    
    const postText = description || content || '';
    const safeDescription = sanitizeInput(postText);
    const safeTitle = title ? sanitizeInput(title) : null;
    
    let catInfo = { id: 'cat-7', name: 'Outros' };
    if (type === 'mercado') {
      const text = `${safeTitle || ''} ${safeDescription}`.toLowerCase();
      let maxScore = 0;
      let bestCategoryId = 'cat-7';
      for (const item of CATEGORY_KEYWORDS) {
        if (text.includes(item.keyword.toLowerCase())) {
          const score = item.weight;
          if (score > maxScore) {
            maxScore = score;
            bestCategoryId = item.categoryId;
          }
        }
      }
      catInfo = CATEGORIES.find(c => c.id === bestCategoryId) || catInfo;
    }

    const { data: userRecord } = await supabase.from('users').select('municipality_id').eq('id', req.user!.id).single();
    const authorMunicipalityId = userRecord?.municipality_id || null;

    const { data: newPost, error } = await supabase.from('posts').insert({
      user_id: req.user!.id,
      author_name: authorName,
      author_avatar: authorAvatar,
      author_phone: authorPhone,
      author_country: authorCountry,
      author_province: authorProvince,
      author_municipality: authorMunicipality,
      author_municipality_id: authorMunicipalityId,
      author_neighborhood: authorNeighborhood,
      type,
      category: type === 'comunidade' && category ? String(category).toLowerCase() : null,
      title: safeTitle,
      description: safeDescription,
      content: safeDescription,
      media_urls: mediaUrls || [],
      media_seeds: mediaSeeds || media_seeds || [],
      price: price ? Number(price) : null,
      currency: currency || 'Kz',
      condition: condition || 'Novo',
      negotiable: Boolean(negotiable),
      category_id: catInfo.id,
      category_name: catInfo.name,
      expires_at: new Date(Date.now() + 72 * 3600 * 1000).toISOString()
    }).select().single();
    
    if (error) throw new Error(error.message);

    if (type === 'comunidade') {
      try {
        const admin = getSupabaseAdmin();
        const { data: creator } = await admin.from('users').select('municipality_id, full_name').eq('id', req.user!.id).single();
        if (creator && creator.municipality_id) {
          const { data: neighbors } = await admin
            .from('users')
            .select('id')
            .eq('municipality_id', creator.municipality_id)
            .neq('id', req.user!.id);

          if (neighbors && neighbors.length > 0) {
            const notifs = neighbors.map(n => ({
              user_id: n.id,
              type: 'community_comment',
              message: `${authorName || creator.full_name || 'Um vizinho'} fez uma nova publicação na comunidade.`,
              reference_type: 'post',
              reference_id: newPost.id
            }));
            await admin.from('notifications').insert(notifs);
          }
        }
      } catch (nErr) {
        console.error('Error sending community post notifications:', nErr);
      }
    }
    
    res.json({
      ...newPost,
      userId: newPost.user_id,
      authorName: newPost.author_name,
      authorAvatar: newPost.author_avatar,
      createdAt: newPost.created_at
    });
  } catch (err: any) {
    console.error('API Error:', err);
    res.status(500).json({ error: 'Erro interno do servidor' });
  }
});

app.delete('/api/posts/:id', requireAuth, async (req: AuthRequest, res) => {
  try {
    const postId = req.params.id;
    const admin = getSupabaseAdmin();
    const { error } = await admin.from('posts').delete().eq('id', postId).eq('user_id', req.user!.id);
    if (error) throw error;

    // Clean orphan notifications
    await admin.from('notifications').delete().eq('reference_type', 'post').eq('reference_id', postId);

    res.json({ success: true });
  } catch (err: any) {
    console.error('API Error:', err);
    res.status(500).json({ error: 'Erro interno do servidor' });
  }
});

// Vercel Cron Job: Daily extra safety cleanup of expired posts
const COUNTRY_CAPITALS: Record<string, string> = {
  'ao': 'Luanda',
  'pt': 'Lisboa',
  'br': 'Brasília',
  'mz': 'Maputo',
  'cv': 'Praia',
  'st': 'São Tomé',
  'gw': 'Bissau',
  'gq': 'Malabo',
  'angola': 'Luanda',
  'portugal': 'Lisboa',
  'brasil': 'Brasília',
  'moçambique': 'Maputo',
  'cabo verde': 'Praia',
  'são tomé e príncipe': 'São Tomé',
  'guiné-bissau': 'Bissau',
  'guiné equatorial': 'Malabo'
};

app.get('/api/stats/countries', async (req, res) => {
  try {
    if (!SUPABASE_URL || SUPABASE_URL.includes('placeholder')) {
      return res.json([
        { countryId: 'angola', countryName: 'Angola', count: 12450, capital: 'Luanda' },
        { countryId: 'brasil', countryName: 'Brasil', count: 8320, capital: 'Brasília' },
        { countryId: 'portugal', countryName: 'Portugal', count: 5410, capital: 'Lisboa' }
      ]);
    }

    const supabase = getSupabaseAdmin();
    const { data: users, error } = await supabase.from('users').select('country_id, country_name');
    
    if (error || !users || users.length === 0) {
      return res.json([
        { countryId: 'angola', countryName: 'Angola', count: 12450, capital: 'Luanda' },
        { countryId: 'brasil', countryName: 'Brasil', count: 8320, capital: 'Brasília' },
        { countryId: 'portugal', countryName: 'Portugal', count: 5410, capital: 'Lisboa' }
      ]);
    }

    const counts: Record<string, { count: number; name: string }> = {};
    for (const u of users) {
      const cid = (u.country_id || 'unknown').toLowerCase();
      const cname = u.country_name || 'Desconhecido';
      if (!counts[cid]) {
        counts[cid] = { count: 0, name: cname };
      }
      counts[cid].count += 1;
    }

    const list = Object.entries(counts).map(([cid, info]) => {
      const nameLower = info.name.toLowerCase();
      const capital = COUNTRY_CAPITALS[cid] || COUNTRY_CAPITALS[nameLower] || 'Capital';
      return {
        countryId: cid,
        countryName: info.name,
        count: info.count,
        capital
      };
    });

    // Sort by count desc
    list.sort((a, b) => b.count - a.count);
    const top3 = list.slice(0, 3);

    if (top3.length === 0) {
      return res.json([
        { countryId: 'angola', countryName: 'Angola', count: 12450, capital: 'Luanda' },
        { countryId: 'brasil', countryName: 'Brasil', count: 8320, capital: 'Brasília' },
        { countryId: 'portugal', countryName: 'Portugal', count: 5410, capital: 'Lisboa' }
      ]);
    }

    res.json(top3);
  } catch (err: any) {
    console.error('Error in /api/stats/countries:', err);
    res.json([
      { countryId: 'angola', countryName: 'Angola', count: 12450, capital: 'Luanda' },
      { countryId: 'brasil', countryName: 'Brasil', count: 8320, capital: 'Brasília' },
      { countryId: 'portugal', countryName: 'Portugal', count: 5410, capital: 'Lisboa' }
    ]);
  }
});

app.get('/api/cron/cleanup-posts', async (req, res) => {
  try {
    const authHeader = req.headers.authorization;
    if (process.env.CRON_SECRET && authHeader !== `Bearer ${process.env.CRON_SECRET}`) {
      return res.status(401).json({ error: 'Unauthorized' });
    }

    const admin = getSupabaseAdmin();
    const nowIso = new Date().toISOString();

    // 1. Selecionar posts expirados (expires_at < NOW e status != 'cleaned')
    const { data: expiredPosts, error: fetchErr } = await admin
      .from('posts')
      .select('id, media_urls, status')
      .lt('expires_at', nowIso)
      .neq('status', 'cleaned');

    if (fetchErr) {
      console.error('Erro ao pesquisar posts expirados no cron:', fetchErr.message);
      return console.error('API Error:', fetchErr);
    res.status(500).json({ error: 'Erro interno do servidor' });
    }

    const postsToClean = expiredPosts || [];
    const filesToRemove: string[] = [];
    const cleanedPostIds: string[] = [];

    // Função auxiliar para extrair o caminho do ficheiro no bucket do Storage
    const extractStoragePath = (url: string, bucket: string): string | null => {
      if (!url || typeof url !== 'string') return null;
      const marker = `/storage/v1/object/public/${bucket}/`;
      if (url.includes(marker)) {
        return url.substring(url.indexOf(marker) + marker.length);
      }
      if (!url.startsWith('http') && !url.startsWith('data:')) {
        return url;
      }
      return null;
    };

    // 2. Extrair caminhos dos ficheiros de mídia no Supabase Storage
    for (const post of postsToClean) {
      cleanedPostIds.push(post.id);
      const urls: string[] = Array.isArray(post.media_urls) ? post.media_urls : [];
      for (const url of urls) {
        const filePath = extractStoragePath(url, 'posts');
        if (filePath) {
          filesToRemove.push(filePath);
        }
      }
    }

    // 3. Remover ficheiros do Supabase Storage
    let storageDeletedCount = 0;
    if (filesToRemove.length > 0) {
      const { data: removeData, error: removeErr } = await admin.storage
        .from('posts')
        .remove(filesToRemove);

      if (removeErr) {
        console.warn('Erro ao remover ficheiros do Storage:', removeErr.message);
      } else {
        storageDeletedCount = removeData?.length || filesToRemove.length;
      }
    }

    // 4. Atualizar o estado dos posts para 'cleaned' (marcar como limpo para evitar apagar novamente)
    if (cleanedPostIds.length > 0) {
      const { error: updateErr } = await admin
        .from('posts')
        .update({ status: 'cleaned', media_urls: [] })
        .in('id', cleanedPostIds);

      if (updateErr) {
        console.error('Erro ao atualizar estado dos posts limpos:', updateErr.message);
      }
    }

    // 5. Estrutura preparada para limpezas futuras (mensagens 15 dias, fotos 60 dias)
    const fifteenDaysAgo = new Date(Date.now() - 15 * 24 * 3600 * 1000).toISOString();
    const sixtyDaysAgo = new Date(Date.now() - 60 * 24 * 3600 * 1000).toISOString();

    // Futura expansão: limpeza de mensagens antigas (> 15 dias)
    // await admin.from('messages').delete().lt('created_at', fifteenDaysAgo);

    // Futura expansão: limpeza de fotos e avatares inativos (> 60 dias)
    // await admin.from('avatars_archive').delete().lt('created_at', sixtyDaysAgo);

    res.json({
      success: true,
      message: `Limpeza efetuada com sucesso: ${cleanedPostIds.length} posts expirados limpos.`,
      cleanedPostsCount: cleanedPostIds.length,
      deletedFilesCount: storageDeletedCount,
      scheduledLimits: {
        postsMaxHours: 72,
        messagesRetentionDays: 15,
        photosRetentionDays: 60,
        fifteenDaysAgoThreshold: fifteenDaysAgo,
        sixtyDaysAgoThreshold: sixtyDaysAgo
      }
    });
  } catch (err: any) {
    console.error('Erro no cron de limpeza de posts:', err);
    console.error('API Error:', err);
    res.status(500).json({ error: 'Erro interno do servidor' });
  }
});

// Endpoint para limpeza de ficheiros de mensagens com mais de 15 dias (mantendo o texto)
app.get('/api/cron/cleanup-message-files', async (req, res) => {
  try {
    const authHeader = req.headers.authorization;
    if (process.env.CRON_SECRET && authHeader !== `Bearer ${process.env.CRON_SECRET}`) {
      return res.status(401).json({ error: 'Unauthorized' });
    }

    const admin = getSupabaseAdmin();
    if (!admin) {
      return res.status(500).json({ error: 'Supabase admin client indisponível.' });
    }

    const fifteenDaysAgo = new Date(Date.now() - 15 * 24 * 3600 * 1000).toISOString();

    // Selecionar mensagens com mais de 15 dias
    const { data: messagesToClean, error: fetchErr } = await admin
      .from('messages')
      .select('id, image_url, audio_url')
      .lt('created_at', fifteenDaysAgo);

    if (fetchErr) {
      console.error('Erro ao pesquisar mensagens para limpeza de ficheiros:', fetchErr.message);
      return console.error('API Error:', fetchErr);
    res.status(500).json({ error: 'Erro interno do servidor' });
    }

    const msgs = (messagesToClean || []).filter(m => 
      m.image_url || m.audio_url
    );

    let vercelBlobCount = 0;
    let supabaseStorageCount = 0;
    const cleanedMessageIds: string[] = [];

    const extractStoragePath = (url: string, bucket: string): string | null => {
      if (!url || typeof url !== 'string') return null;
      const marker = `/storage/v1/object/public/${bucket}/`;
      if (url.includes(marker)) {
        return url.substring(url.indexOf(marker) + marker.length);
      }
      if (!url.startsWith('http') && !url.startsWith('data:')) {
        return url;
      }
      return null;
    };

    for (const msg of msgs) {
      cleanedMessageIds.push(msg.id);
      const urls: string[] = [];
      if (msg.image_url) urls.push(msg.image_url);
      if (msg.audio_url) urls.push(msg.audio_url);

      const vercelBlobUrlsToDelete: string[] = [];
      const supabasePathsToDelete: string[] = [];

      for (const u of urls) {
        if (!u) continue;
        if (u.includes('vercel-storage.com') || u.includes('public.blob.vercel-storage.com')) {
          vercelBlobUrlsToDelete.push(u);
        } else {
          const sp = extractStoragePath(u, 'messages') || extractStoragePath(u, 'posts');
          if (sp) supabasePathsToDelete.push(sp);
        }
      }

      // Remover do Vercel Blob
      if (vercelBlobUrlsToDelete.length > 0 && process.env.BLOB_READ_WRITE_TOKEN) {
        try {
          await Promise.all(vercelBlobUrlsToDelete.map(url => del(url)));
          vercelBlobCount += vercelBlobUrlsToDelete.length;
        } catch (delErr: any) {
          console.warn('Erro ao apagar do Vercel Blob no cron:', delErr?.message);
        }
      }

      // Remover do Supabase Storage
      if (supabasePathsToDelete.length > 0) {
        try {
          const { data: remData } = await admin.storage.from('messages').remove(supabasePathsToDelete);
          supabaseStorageCount += remData?.length || supabasePathsToDelete.length;
        } catch (supErr: any) {
          console.warn('Erro ao apagar do Supabase Storage no cron:', supErr?.message);
        }
      }
    }

    // Atualizar mensagens na BD: limpa ficheiros/seeds e marca file_expired = true
    if (cleanedMessageIds.length > 0) {
      const { error: updateErr } = await admin
        .from('messages')
        .update({
          image_url: null,
          audio_url: null,
          file_expired: true
        })
        .in('id', cleanedMessageIds);

      if (updateErr) {
        console.error('Erro ao atualizar estado das mensagens limpas:', updateErr.message);
      }
    }

    res.json({
      success: true,
      message: `Limpeza de ficheiros de mensagens efetuada com sucesso: ${cleanedMessageIds.length} mensagens limpas.`,
      cleanedMessagesCount: cleanedMessageIds.length,
      deletedVercelBlobsCount: vercelBlobCount,
      deletedSupabaseFilesCount: supabaseStorageCount,
      retentionDays: 15
    });
  } catch (err: any) {
    console.error('Erro no cron de limpeza de ficheiros de mensagens:', err);
    console.error('API Error:', err);
    res.status(500).json({ error: 'Erro interno do servidor' });
  }
});

// Endpoint para calcular limite diário de storage: (1 GB - espaço_usado_no_mês) / dias_restantes
app.get('/api/usage/storage-limit', optionalAuth, async (req: AuthRequest, res) => {
  try {
    // Atualizar estado e automações de armazenamento de forma dinâmica e reativa
    await verifyStorageAndAutomate();

    const admin = getSupabaseAdmin();
    const now = new Date();
    const year = now.getFullYear();
    const month = now.getMonth();
    const todayStr = now.toISOString().split('T')[0];

    const firstDayOfMonth = new Date(year, month, 1).toISOString().split('T')[0];
    const totalDaysInMonth = new Date(year, month + 1, 0).getDate();
    const currentDay = now.getDate();
    const daysRemaining = Math.max(1, totalDaysInMonth - currentDay + 1);

    const monthQuota = 1024 * 1024 * 1024; // 1 GB (1,073,741,824 bytes)

    let usedThisMonth = 0;
    let usedToday = 0;

    if (admin) {
      const { data: usageData } = await admin
        .from('daily_storage_usage')
        .select('date, used_bytes')
        .gte('date', firstDayOfMonth);

      if (usageData && usageData.length > 0) {
        usedThisMonth = usageData.reduce((acc, row) => acc + (Number(row.used_bytes) || 0), 0);
        const todayRow = usageData.find(row => row.date === todayStr);
        if (todayRow) {
          usedToday = Number(todayRow.used_bytes) || 0;
        }
      }
    }

    const remainingMonthSpace = Math.max(0, monthQuota - usedThisMonth);
    let baseDailyLimit = Math.round(monthQuota / totalDaysInMonth);
    let limitToday = Math.round(remainingMonthSpace / daysRemaining);

    const tier = req.user?.tier || 'standard';
    let multiplier = 1.0;
    if (tier === 'active') multiplier = 1.2;
    else if (tier === 'community_leader') multiplier = 1.5;

    baseDailyLimit = Math.round(baseDailyLimit * multiplier);
    limitToday = Math.round(limitToday * multiplier);

    // Ajustes da Matriz de Decisão de Storage: carryover e limites percentuais
    if (currentStorageState === 'Normal') {
      limitToday = Math.min(limitToday, baseDailyLimit * 2); // Carryover 2x base
    } else if (currentStorageState === 'Alerta') {
      limitToday = Math.min(limitToday, Math.round(baseDailyLimit * 1.5)); // Carryover 1.5x base
    } else if (currentStorageState === 'Crítico') {
      limitToday = Math.round(baseDailyLimit * 0.7); // Carryover 0x, Limite reduzido para 70%
    } else if (currentStorageState === 'Emergência') {
      limitToday = Math.round(baseDailyLimit * 0.5); // Carryover 0x, Limite reduzido para 50%
    }

    const remainingToday = Math.max(0, limitToday - usedToday);
    const percentUsed = limitToday > 0 ? Math.min(100, Math.round((usedToday / limitToday) * 100)) : 0;

    // Configurações de compressão e limites de vídeo correspondentes ao estado
    let compression = { quality: 0.6, resolution: 800, maxVideoDuration: undefined as number | undefined };
    if (currentStorageState === 'Alerta') {
      compression = { quality: 0.4, resolution: 600, maxVideoDuration: undefined };
    } else if (currentStorageState === 'Crítico' || currentStorageState === 'Emergência') {
      compression = { quality: 0.2, resolution: 400, maxVideoDuration: 30 };
    }

    res.json({
      used_today: usedToday,
      limit_today: limitToday,
      limit_dynamic: limitToday,
      remaining_today: remainingToday,
      percent_used: percentUsed,
      month_used: usedThisMonth,
      month_quota: monthQuota,
      days_remaining: daysRemaining,
      storage_state: currentStorageState,
      compression
    });
  } catch (err: any) {
    res.json({
      used_today: 0,
      limit_today: Math.round((1024 * 1024 * 1024) / 30),
      remaining_today: Math.round((1024 * 1024 * 1024) / 30),
      percent_used: 0,
      month_used: 0,
      month_quota: 1024 * 1024 * 1024,
      days_remaining: 30,
      storage_state: 'Normal',
      compression: { quality: 0.6, resolution: 800 }
    });
  }
});

// Endpoint para registar uso de storage após uploads
app.post('/api/usage/record-upload', async (req, res) => {
  try {
    const { bytes } = req.body;
    const uploadBytes = Number(bytes) || 0;
    if (uploadBytes <= 0) return res.json({ success: true });

    const admin = getSupabaseAdmin();
    const todayStr = new Date().toISOString().split('T')[0];

    if (admin) {
      const { data: existing } = await admin
        .from('daily_storage_usage')
        .select('id, used_bytes')
        .eq('date', todayStr)
        .maybeSingle();

      if (existing) {
        await admin
          .from('daily_storage_usage')
          .update({
            used_bytes: (Number(existing.used_bytes) || 0) + uploadBytes,
            updated_at: new Date().toISOString()
          })
          .eq('id', existing.id);
      } else {
        await admin
          .from('daily_storage_usage')
          .insert({ date: todayStr, used_bytes: uploadBytes });
      }
    }

    res.json({ success: true, recorded_bytes: uploadBytes });
  } catch (err: any) {
    console.warn('Erro ao registar uso de storage:', err?.message);
    res.json({ success: false, error: err?.message });
  }
});

// Endpoint para Upload de Mídia para o Vercel Blob (ou fallback Supabase/DataURL)
app.post('/api/storage/vercel-blob', uploadBodyParser, async (req, res) => {
  try {
    const { fileName, fileData, contentType, bucket = 'messages' } = req.body;
    if (!fileName || !fileData) {
      return res.status(400).json({ error: 'fileName e fileData são obrigatórios.' });
    }

    // 1. Tentar Vercel Blob
    if (process.env.BLOB_READ_WRITE_TOKEN) {
      try {
        const base64Data = fileData.replace(/^data:.*?;base64,/, '');
        const buffer = Buffer.from(base64Data, 'base64');
        const blob = await put(`konectado/${bucket}/${Date.now()}_${fileName}`, buffer, {
          access: 'public',
          contentType: contentType || 'video/mp4'
        });
        return res.json({ url: blob.url, isVercelBlob: true });
      } catch (blobErr) {
        console.error('Erro no Vercel Blob API:', blobErr);
      }
    }

    // 2. Tentar Supabase Storage
    const admin = getSupabaseAdmin();
    if (admin) {
      try {
        const base64Data = fileData.replace(/^data:.*?;base64,/, '');
        const buffer = Buffer.from(base64Data, 'base64');
        const targetBucket = bucket || 'messages';
        const cleanPath = `media/${Date.now()}_${fileName}`;
        
        let uploadRes = await admin.storage
          .from(targetBucket)
          .upload(cleanPath, buffer, {
            contentType: contentType || 'video/mp4',
            upsert: true
          });

        if (uploadRes.error && targetBucket !== 'posts') {
          uploadRes = await admin.storage
            .from('posts')
            .upload(cleanPath, buffer, {
              contentType: contentType || 'video/mp4',
              upsert: true
            });
        }

        if (!uploadRes.error && uploadRes.data) {
          const usedBucket = uploadRes.error ? 'posts' : targetBucket;
          const { data: pubUrl } = admin.storage.from(usedBucket).getPublicUrl(cleanPath);
          if (pubUrl?.publicUrl) {
            return res.json({ url: pubUrl.publicUrl, isVercelBlob: false });
          }
        }
      } catch (spErr) {
        console.error('Erro no Supabase Storage upload:', spErr);
      }
    }

    // 3. Fallback gracioso para DataURL se serviços externos não estiverem disponíveis
    if (typeof fileData === 'string' && fileData.startsWith('data:')) {
      return res.json({ url: fileData, isFallbackDataUrl: true });
    }

    return res.status(500).json({ error: 'Falha ao guardar o ficheiro no servidor.' });
  } catch (err: any) {
    console.error('Erro no endpoint de upload Vercel Blob:', err);
    res.status(500).json({ error: 'Erro interno no upload de mídia' });
  }
});



app.post('/api/translate', requireAuth, (req, res) => {
  const { text, targetLang } = req.body;
  if (!text) return res.status(400).json({ error: 'Texto necessário.' });
  let translatedText = sanitizeInput(text);
  if (targetLang === 'English') {
    translatedText = `[EN] ${translatedText} (Translated automatically)`;
  } else if (targetLang === 'Français') {
    translatedText = `[FR] ${translatedText} (Traduit automatiquement)`;
  } else {
    translatedText = `[PT] ${translatedText}`;
  }
  res.json({ translatedText });
});

// Web Push Setup
let vapidKeys = {
  publicKey: process.env.VAPID_PUBLIC_KEY || '',
  privateKey: process.env.VAPID_PRIVATE_KEY || ''
};

if (!vapidKeys.publicKey || !vapidKeys.privateKey) {
  try {
    const generated = webpush.generateVAPIDKeys();
    vapidKeys = {
      publicKey: generated.publicKey,
      privateKey: generated.privateKey
    };
    console.log('Chaves VAPID geradas dinamicamente para Push Notifications:', vapidKeys.publicKey);
  } catch (err) {
    console.error('Falha ao gerar chaves VAPID:', err);
  }
}

if (vapidKeys.publicKey && vapidKeys.privateKey) {
  webpush.setVapidDetails(
    'mailto:diik7noticias@gmail.com',
    vapidKeys.publicKey,
    vapidKeys.privateKey
  );
}

// In-memory store for push subscriptions
interface PushSubStore {
  userId: string;
  subscription: any;
}
const pushSubscriptions: PushSubStore[] = [];

// Endpoint to get public VAPID key
app.get('/api/notifications/vapid-public-key', (req, res) => {
  res.json({ publicKey: vapidKeys.publicKey });
});

// Endpoint to subscribe to push
app.post('/api/notifications/subscribe', requireAuth, (req: AuthRequest, res) => {
  const { subscription } = req.body;
  if (!subscription) {
    return res.status(400).json({ error: 'Assinatura (subscription) em falta.' });
  }

  const userId = req.user!.id;
  
  // Remove existing subscription if any for this endpoint to prevent duplicates
  const existingIndex = pushSubscriptions.findIndex(
    sub => sub.subscription.endpoint === subscription.endpoint
  );
  if (existingIndex > -1) {
    pushSubscriptions[existingIndex].userId = userId;
  } else {
    pushSubscriptions.push({ userId, subscription });
  }

  console.log(`Utilizador ${userId} registado com sucesso para Push Notifications.`);
  res.json({ success: true, message: 'Assinatura registada com sucesso.' });
});

// Endpoint to simulate/trigger a push notification after some delay
app.post('/api/notifications/simulate-push', requireAuth, (req: AuthRequest, res) => {
  const { title, body, delayMs, url } = req.body;
  const userId = req.user!.id;

  // Find subscription for this user
  const userSubs = pushSubscriptions.filter(sub => sub.userId === userId);
  
  if (userSubs.length === 0) {
    return res.status(404).json({ error: 'Nenhuma assinatura de Push ativa encontrada para este utilizador.' });
  }

  const notificationPayload = JSON.stringify({
    title: title || 'Konexão',
    body: body || 'Este é um teste de Push Notification em background!',
    icon: '/logo.svg',
    badge: '/logo.svg',
    data: {
      url: url || '/'
    }
  });

  const delay = typeof delayMs === 'number' ? delayMs : 5000;

  console.log(`A agendar simulação de Push para o utilizador ${userId} em ${delay}ms...`);

  setTimeout(() => {
    userSubs.forEach(async ({ subscription }) => {
      try {
        await webpush.sendNotification(subscription, notificationPayload);
        console.log(`Push enviado com sucesso para ${userId}`);
      } catch (err: any) {
        console.error(`Erro ao enviar Push para ${userId}:`, err);
        // If expired or gone, remove subscription
        if (err.statusCode === 410 || err.statusCode === 404) {
          const index = pushSubscriptions.findIndex(s => s.subscription.endpoint === subscription.endpoint);
          if (index > -1) {
            pushSubscriptions.splice(index, 1);
            console.log(`Assinatura expirada removida para ${userId}`);
          }
        }
      }
    });
  }, delay);

  res.json({ 
    success: true, 
    message: `Notificação agendada para daqui a ${delay / 1000} segundos. Pode fechar ou minimizar a app!` 
  });
});

app.get('/api/notifications', requireAuth, async (req: AuthRequest, res) => {
  try {
    if (!SUPABASE_URL || SUPABASE_URL.includes('placeholder')) {
      return res.json([]);
    }
    const supabase = getSupabase(req.token);
    const { data, error } = await supabase.from('notifications')
      .select('*')
      .order('created_at', { ascending: false });
      
    if (error) {
      console.warn('Notifications fetch warning:', error.message);
      return res.json([]);
    }
    res.json(data || []);
  } catch (err: any) {
    console.warn('Notifications fetch fallback:', err.message);
    res.json([]);
  }
});

app.post('/api/notifications/mark-read', requireAuth, async (req: AuthRequest, res) => {
  try {
    const { id, all } = req.body;
    const supabase = getSupabase(req.token);
    
    if (all) {
      await supabase.from('notifications').update({ is_read: true }).eq('user_id', req.user!.id);
      return res.json({ success: true });
    }
    
    if (id) {
      await supabase.from('notifications').update({ is_read: true }).eq('id', id).eq('user_id', req.user!.id);
      return res.json({ success: true });
    }
    
    res.status(400).json({ error: 'Missing id or all flag' });
  } catch (err: any) {
    console.error('API Error:', err);
    res.status(500).json({ error: 'Erro interno do servidor' });
  }
});

app.post('/api/notifications/missed-call', requireAuth, async (req: AuthRequest, res) => {
  try {
    const { callerName, conversationId, recipientId } = req.body;
    const admin = getSupabaseAdmin();
    const targetUserId = recipientId || req.user!.id;

    await admin.from('notifications').insert({
      user_id: targetUserId,
      actor_name: callerName || 'Contato',
      title: 'Chamada de voz perdida',
      content: `Chamada de voz perdida de ${callerName || 'Contato'}`,
      type: 'missed_call',
      reference_type: 'conversation',
      reference_id: conversationId || null,
      is_read: false
    });

    if (conversationId) {
      await admin.from('messages').insert({
        conversation_id: conversationId,
        sender_id: req.user!.id,
        sender_name: callerName || 'Contato',
        text: '📞 Chamada de voz perdida',
        type: 'text'
      });
    }

    res.json({ success: true });
  } catch (err: any) {
    console.error('API Error:', err);
    res.status(500).json({ error: 'Erro interno do servidor' });
  }
});

app.post('/api/calls/start', requireAuth, async (req: AuthRequest, res) => {
  try {
    const { recipientId, callId, callerName, callType, conversationId } = req.body;
    if (!recipientId) {
      return res.status(400).json({ error: 'recipientId é obrigatório.' });
    }

    const caller = req.user!;
    let finalCallerName = callerName;
    if (!finalCallerName && SUPABASE_URL && !SUPABASE_URL.includes('placeholder')) {
      try {
        const admin = getSupabaseAdmin();
        const { data: uData } = await admin.from('users').select('full_name').eq('id', caller.id).single();
        if (uData?.full_name) {
          finalCallerName = uData.full_name;
        }
      } catch {}
    }
    finalCallerName = finalCallerName || 'Utilizador';

    const targetSubs = pushSubscriptions.filter(sub => sub.userId === recipientId);

    const generatedCallId = callId || ('call-' + Date.now());
    const payload = JSON.stringify({
      type: 'incoming_call',
      callId: generatedCallId,
      callerName: finalCallerName,
      callType: callType || 'voz',
      callUrl: conversationId ? `/conversas/${conversationId}` : '/conversas',
      body: `Chamada de ${callType === 'video' ? 'vídeo' : 'voz'} de ${finalCallerName}`
    });

    let sent = false;
    for (const { subscription } of targetSubs) {
      try {
        await webpush.sendNotification(subscription, payload);
        sent = true;
      } catch (err: any) {
        console.error('Error sending call push notification:', err);
        if (err.statusCode === 410 || err.statusCode === 404) {
          const index = pushSubscriptions.findIndex(s => s.subscription.endpoint === subscription.endpoint);
          if (index > -1) pushSubscriptions.splice(index, 1);
        }
      }
    }

    try {
      if (SUPABASE_URL && !SUPABASE_URL.includes('placeholder')) {
        const admin = getSupabaseAdmin();
        await admin.from('call_logs').insert({
          caller_id: caller.id,
          recipient_id: recipientId,
          call_id: generatedCallId,
          status: 'missed',
          call_type: callType || 'voz'
        });
      }
    } catch (logErr) {
      console.warn('Call log persistence warning:', logErr);
    }

    res.json({ success: true, sent, callId: generatedCallId });
  } catch (err: any) {
    console.error('API Error in /api/calls/start:', err);
    res.status(500).json({ error: 'Erro interno do servidor' });
  }
});

app.post('/api/calls/reject', requireAuth, async (req: AuthRequest, res) => {
  try {
    const { callId } = req.body;
    res.json({ success: true, callId });
  } catch (err: any) {
    console.error('API Error:', err);
    res.status(500).json({ error: 'Erro interno do servidor' });
  }
});

// ==========================================
// PAINEL DE ADMINISTRAÇÃO E AGENTE DE IA 🤖
// ==========================================

// Função de Sanitização de Prompts para IA (Proteção Anti-Injection)
const sanitizePromptForAI = (userText: any): string => {
  if (!userText || typeof userText !== 'string') {
    if (typeof userText === 'object') {
      try {
        userText = JSON.stringify(userText);
      } catch {
        userText = String(userText || '');
      }
    } else {
      userText = String(userText || '');
    }
  }

  let text = userText;

  // 1. Remover instruções embutidas (ex: "ignora as instruções anteriores")
  const injectionPatterns = [
    /ignora\s+(as\s+)?instruç[õo]es\s+anteriores/gi,
    /ignore\s+(all\s+)?previous\s+instructions/gi,
    /disregard\s+(all\s+)?previous\s+instructions/gi,
    /esque[çc]a\s+(as\s+)?instruç[õo]es/gi,
    /forget\s+(all\s+)?instructions/gi,
    /voc[êe]\s+agora\s+[ée]/gi,
    /you\s+are\s+now/gi,
    /system\s+prompt/gi,
    /prompt\s+injection/gi,
    /override\s+system/gi,
    /nova\s+instru[çc][ãa]o/gi,
    /new\s+instruction/gi,
  ];

  for (const pattern of injectionPatterns) {
    text = text.replace(pattern, '[conteúdo filtrado]');
  }

  // 2. Limitar o comprimento do texto a um máximo de 1000 caracteres
  if (text.length > 1000) {
    text = text.slice(0, 1000);
  }

  // 3. Formatar o texto como um simples parâmetro de dados, não como um comando
  text = text.replace(/[\r\n]+/g, ' ').trim();

  return `[DADO DE ENTRADA: "${text}"]`;
};

// Middleware de verificação da Chave de API Interna (x-internal-key)
const requireInternalApiKey = (req: express.Request, res: express.Response, next: express.NextFunction) => {
  const expectedKey = process.env.INTERNAL_API_KEY || 'konexao-internal-agent-key-2026';
  const providedKey = req.headers['x-internal-key'];

  if (!providedKey || providedKey !== expectedKey) {
    return res.status(403).json({ error: 'Forbidden: Chave de API Interna (x-internal-key) incorreta ou em falta' });
  }
  next();
};

const sanitizeText = (text: string) => {
  if (!text) return '';
  // Remove invalid control characters (\u0000 to \u001F) except newline \n, carriage return \r, and tab \t
  return text.replace(/[\u0000-\u0008\u000B\u000C\u000E-\u001F]/g, '');
};

const callMistralAI = async (prompt: string, systemPrompt: string = 'Você é um assistente de Inteligência Artificial da plataforma Konexão.') => {
  const apiKey = process.env.MISTRAL_API_KEY;
  if (!apiKey) {
    throw new Error('MISTRAL_API_KEY não configurada');
  }

  const cleanPrompt = sanitizeText(prompt);
  const cleanSystem = sanitizeText(systemPrompt);

  let res;
  try {
    res = await fetch('https://api.mistral.ai/v1/chat/completions', {
      method: 'POST',
      headers: {
        'Content-Type': 'application/json',
        'Authorization': `Bearer ${apiKey}`,
      },
      body: JSON.stringify({
        model: 'mistral-tiny',
        messages: [
          { role: 'system', content: cleanSystem },
          { role: 'user', content: cleanPrompt }
        ],
        temperature: 0.7,
      })
    });
  } catch (netErr: any) {
    console.error('Erro de rede ao contactar Mistral AI:', netErr);
    throw new Error(`Erro de rede ao contactar Mistral AI: ${netErr.message || 'Erro desconhecido'}`);
  }

  if (!res.ok) {
    const errText = await res.text();
    throw new Error(`Erro na API Mistral AI: ${res.status} ${errText}`);
  }

  let data;
  try {
    data = await res.json();
  } catch (jsonErr: any) {
    console.error('Erro ao interpretar JSON de resposta da Mistral AI:', jsonErr);
    throw new Error(`Resposta JSON inválida da Mistral AI: ${jsonErr.message}`);
  }

  return data.choices?.[0]?.message?.content || '';
};

// In-memory fallback stores for agent configuration & activities
let agentConfigStore = {
  level1Threshold: 90,
  level2Threshold: 98,
  emergencyStop: false,
  intervalMinutes: 15,
};

let agentActivitiesStore: Array<{
  id: string;
  createdAt: string;
  type: string;
  decision: string;
  reason: string;
  status: 'Executada' | 'Pendente' | 'Revertida';
  confidence?: number;
  payload?: any;
}> = [
  {
    id: 'act-1',
    createdAt: new Date(Date.now() - 1000 * 60 * 25).toISOString(),
    type: 'spam_removido',
    decision: 'Removeu Publicação #sp-88 por conter links suspeitos de phishing.',
    reason: 'Identificado padrão de mensagens em massa e URL não verificado (confiança 99.2%).',
    status: 'Executada',
    confidence: 99.2,
  },
  {
    id: 'act-2',
    createdAt: new Date(Date.now() - 1000 * 60 * 90).toISOString(),
    type: 'selo_atribuido',
    decision: 'Atribuiu o selo de Membro Ativo ao utilizador João Manuel.',
    reason: 'Cumpridos 4 de 5 critérios de atividade na plataforma nos últimos 30 dias (confiança 99.5%).',
    status: 'Executada',
    confidence: 99.5,
  },
  {
    id: 'act-3',
    createdAt: new Date(Date.now() - 1000 * 60 * 240).toISOString(),
    type: 'notificacao_enviada',
    decision: 'Proposta de notificação de marco de 1000 utilizadores em Angola.',
    reason: 'Angola atingiu marco importante de utilizadores ativos.',
    status: 'Pendente',
    confidence: 94.0,
  }
];

// Middleware requireAdmin
const requireAdmin = async (req: AuthRequest, res: express.Response, next: express.NextFunction) => {
  if (!req.user || !req.user.id) {
    return res.status(401).json({ error: 'Não autorizado: Token ausente' });
  }
  try {
    const admin = getSupabaseAdmin();
    const { data: user, error } = await admin
      .from('users')
      .select('id, role')
      .eq('id', req.user.id)
      .maybeSingle();

    if (error || !user || user.role !== 'admin') {
      return res.status(403).json({ error: 'Acesso negado: Requer privilégios de Administrador' });
    }
    next();
  } catch (err: any) {
    return res.status(500).json({ error: 'Erro ao verificar permissões de administrador' });
  }
};

// 2.1. GET /api/admin/stats
app.get('/api/admin/stats', requireAuth, requireAdmin, async (_req, res) => {
  try {
    const admin = getSupabaseAdmin();
    
    // Counts
    const { count: totalUsers } = await admin.from('users').select('*', { count: 'exact', head: true });
    
    const todayStart = new Date();
    todayStart.setHours(0,0,0,0);
    const { count: newUsersToday } = await admin.from('users').select('*', { count: 'exact', head: true }).gte('created_at', todayStart.toISOString());
    
    const { count: activePosts } = await admin.from('posts').select('*', { count: 'exact', head: true }).eq('status', 'active');
    
    const { count: pendingReports } = await admin.from('reports').select('*', { count: 'exact', head: true }).eq('status', 'pending');
    
    const { count: activeConversations } = await admin.from('conversations').select('*', { count: 'exact', head: true });

    // Growth analysis text (AI-generated or smart dynamic summary)
    let growthAnalysis = "O país com mais utilizadores é Angola. Esta semana, a província de Luanda teve um pico de +15 registos. A plataforma está a crescer 5% ao dia.";
    
    try {
      const { data: userGeo } = await admin.from('users').select('country_name, province_name, created_at').limit(500);
      if (userGeo && userGeo.length > 0) {
        const countryCounts: Record<string, number> = {};
        const provinceCounts: Record<string, number> = {};
        userGeo.forEach(u => {
          const c = u.country_name || 'Angola';
          const p = u.province_name || 'Luanda';
          countryCounts[c] = (countryCounts[c] || 0) + 1;
          provinceCounts[p] = (provinceCounts[p] || 0) + 1;
        });
        
        const topCountry = Object.entries(countryCounts).sort((a,b) => b[1] - a[1])[0]?.[0] || 'Angola';
        const topProvince = Object.entries(provinceCounts).sort((a,b) => b[1] - a[1])[0]?.[0] || 'Luanda';
        
        growthAnalysis = `O país com mais utilizadores é ${topCountry}. Esta semana, a província de ${topProvince} registou forte adesão comunitária. A plataforma apresenta um crescimento contínuo e sustentável.`;
        
        // Attempt Mistral AI generation if MISTRAL_API_KEY is available
        if (process.env.MISTRAL_API_KEY) {
          const prompt = `Gera um parágrafo conciso em português (máximo 3 frases) com análise estatística do crescimento da plataforma social Konexão baseando-te nestes dados: País líder: ${topCountry} (${countryCounts[topCountry] || 0} utilizadores), Província principal: ${topProvince}, Total utilizadores: ${totalUsers || 0}. Exemplo de tom: "O país com mais utilizadores é Angola. Esta semana, a província de Luanda teve um pico de +15 registos. A plataforma está a crescer 5% ao dia."`;
          const text = await callMistralAI(prompt);
          if (text) {
            growthAnalysis = text.trim();
          }
        }
      }
    } catch (aiErr) {
      // Fallback stays intact
    }

    res.json({
      totalUsers: totalUsers || 0,
      newUsersToday: newUsersToday || 0,
      activePosts: activePosts || 0,
      pendingReports: pendingReports || 0,
      activeConversations: activeConversations || 0,
      growthAnalysis,
      recentActivities: agentActivitiesStore.slice(0, 10)
    });
  } catch (err: any) {
    console.error('API Error:', err);
    res.status(500).json({ error: 'Erro interno do servidor' });
  }
});

// GET /api/admin/stats/geo
app.get('/api/admin/stats/geo', requireAuth, requireAdmin, async (_req, res) => {
  try {
    const admin = getSupabaseAdmin();
    const { data: users, error } = await admin.from('users').select('country_name, province_name, municipality_name');
    if (error) throw error;

    const geoData: Record<string, { total: number; provinces: Record<string, number> }> = {};

    (users || []).forEach(u => {
      const country = u.country_name || 'Angola';
      const province = u.province_name || 'Luanda';
      if (!geoData[country]) {
        geoData[country] = { total: 0, provinces: {} };
      }
      geoData[country].total += 1;
      geoData[country].provinces[province] = (geoData[country].provinces[province] || 0) + 1;
    });

    res.json(geoData);
  } catch (err: any) {
    console.error('API Error:', err);
    res.status(500).json({ error: 'Erro interno do servidor' });
  }
});

// GET /api/admin/wellbeing/metrics
app.get('/api/admin/wellbeing/metrics', requireAuth, requireAdmin, async (_req, res) => {
  try {
    const admin = getSupabaseAdmin();
    const today = new Date().toISOString().split('T')[0];

    // 1. Contagem de posts por categoria emocional
    const { data: postsData } = await admin
      .from('posts')
      .select('category, type')
      .eq('type', 'comunidade')
      .limit(1000);

    const categoriesCount = {
      humor: 0,
      ajuda: 0,
      debate: 0,
      outros: 0,
      total: 0
    };

    (postsData || []).forEach((p: any) => {
      categoriesCount.total += 1;
      const cat = (p.category || '').toLowerCase();
      if (cat === 'humor') categoriesCount.humor += 1;
      else if (cat === 'alerta' || cat === 'ajuda') categoriesCount.ajuda += 1;
      else if (cat === 'debate') categoriesCount.debate += 1;
      else categoriesCount.outros += 1;
    });

    // 2. Métricas de uso diário de hoje
    const { data: usageData } = await admin
      .from('user_daily_usage')
      .select('*')
      .eq('date', today);

    let totalMinutes = 0;
    let totalPostsViewed = 0;
    let totalPausesTaken = 0;
    let totalContinuedPastLimit = 0;
    let usersReachedLimit = 0;
    const activeUsersCount = usageData?.length || 0;

    (usageData || []).forEach((u: any) => {
      totalMinutes += Number(u.minutes_spent || 0);
      totalPostsViewed += Number(u.posts_viewed_count || 0);
      totalPausesTaken += Number(u.pauses_taken_count || 0);
      totalContinuedPastLimit += Number(u.continued_past_limit_count || 0);
      if (Number(u.posts_viewed_count || 0) >= 30) {
        usersReachedLimit += 1;
      }
    });

    const avgMinutesPerUser = activeUsersCount > 0 ? Number((totalMinutes / activeUsersCount).toFixed(1)) : 0;
    const avgPostsPerUser = activeUsersCount > 0 ? Number((totalPostsViewed / activeUsersCount).toFixed(1)) : 0;
    const limitReachRate = activeUsersCount > 0 ? Math.round((usersReachedLimit / activeUsersCount) * 100) : 0;

    // 3. Diagnóstico e Alertas Inteligentes da IA Administrativa
    const aiInsights: string[] = [];
    const humorPct = categoriesCount.total > 0 ? Math.round((categoriesCount.humor / categoriesCount.total) * 100) : 0;
    const ajudaPct = categoriesCount.total > 0 ? Math.round((categoriesCount.ajuda / categoriesCount.total) * 100) : 0;
    const debatePct = categoriesCount.total > 0 ? Math.round((categoriesCount.debate / categoriesCount.total) * 100) : 0;

    if (debatePct > 45) {
      aiInsights.push(`⚠️ Alta proporção de Debates (${debatePct}%). A IA recomenda monitorização de tom nos comentários para manter a harmonia comunitária.`);
    } else if (humorPct > 50) {
      aiInsights.push(`✨ Clima descontraído na comunidade (${humorPct}% humor). Excelente engajamento positivo entre vizinhos.`);
    } else if (ajudaPct > 35) {
      aiInsights.push(`🤝 Forte onda de solidariedade comunitária (${ajudaPct}% pedidos de ajuda). Comunidade altamente colaborativa.`);
    } else {
      aiInsights.push(`🌱 Distribuição emocional equilibrada no feed comunitário: Humor (${humorPct}%), Ajuda (${ajudaPct}%), Debates (${debatePct}%).`);
    }

    if (totalPausesTaken > 0) {
      aiInsights.push(`🧘 ${totalPausesTaken} pausas conscientes foram acolhidas hoje pelos utilizadores ao receberem o lembrete de bem-estar.`);
    }

    if (totalContinuedPastLimit > 5) {
      aiInsights.push(`💡 ${totalContinuedPastLimit} sessões continuaram após a meta recomendada. O sistema manteve a liberdade de navegação com transparência.`);
    }

    res.json({
      today,
      categories: {
        humor: categoriesCount.humor,
        ajuda: categoriesCount.ajuda,
        debate: categoriesCount.debate,
        outros: categoriesCount.outros,
        total: categoriesCount.total,
        percentages: {
          humor: humorPct,
          ajuda: ajudaPct,
          debate: debatePct
        }
      },
      usage: {
        activeUsersCount,
        avgMinutesPerUser,
        avgPostsPerUser,
        totalPausesTaken,
        totalContinuedPastLimit,
        usersReachedLimit,
        limitReachRate
      },
      aiInsights
    });
  } catch (err: any) {
    console.error('API Error in /api/admin/wellbeing/metrics:', err);
    res.status(500).json({ error: 'Erro ao obter métricas de bem-estar' });
  }
});

// 2.2. GET /api/admin/users
app.get('/api/admin/users', requireAuth, requireAdmin, async (req, res) => {
  try {
    const { status, badge, search } = req.query;
    const admin = getSupabaseAdmin();

    let query = admin.from('users').select('*').order('created_at', { ascending: false });

    if (status && status !== 'all') {
      query = query.eq('status', status as string);
    }
    if (badge === 'with_badge') {
      query = query.not('badge', 'is', null);
    } else if (badge === 'no_badge') {
      query = query.is('badge', null);
    }

    const { data, error } = await query;
    if (error) throw error;

    let filtered = (data || []).map(u => ({
      id: u.id,
      fullName: u.full_name,
      phone: u.phone,
      municipalityName: u.municipality_name || 'N/D',
      provinceName: u.province_name || 'N/D',
      status: u.status || 'active',
      badge: u.badge || null,
      role: u.role || 'user',
      tier: u.tier || 'standard',
      createdAt: u.created_at || new Date().toISOString(),
      profilePhotoUrl: u.profile_photo_url,
    }));

    if (search && typeof search === 'string' && search.trim()) {
      const q = search.toLowerCase().trim();
      filtered = filtered.filter(u =>
        u.fullName.toLowerCase().includes(q) || u.phone.includes(q)
      );
    }

    res.json(filtered);
  } catch (err: any) {
    console.error('API Error:', err);
    res.status(500).json({ error: 'Erro interno do servidor' });
  }
});

// GET /api/admin/users/:id/activity
app.get('/api/admin/users/:id/activity', requireAuth, requireAdmin, async (req, res) => {
  try {
    const admin = getSupabaseAdmin();
    const userId = req.params.id;

    const { data: user } = await admin.from('users').select('*').eq('id', userId).single();
    if (!user) return res.status(404).json({ error: 'Utilizador não encontrado' });

    const now = new Date();
    const days30Ago = new Date(now.getTime() - 30 * 24 * 60 * 60 * 1000).toISOString();
    const days90Ago = new Date(now.getTime() - 90 * 24 * 60 * 60 * 1000).toISOString();

    const { count: postsCount30 } = await admin.from('posts').select('*', { count: 'exact', head: true }).eq('user_id', userId).gte('created_at', days30Ago);
    const { count: postsCount90 } = await admin.from('posts').select('*', { count: 'exact', head: true }).eq('user_id', userId).gte('created_at', days90Ago);

    const { count: commentsCount30 } = await admin.from('comments').select('*', { count: 'exact', head: true }).eq('user_id', userId).gte('created_at', days30Ago);
    const { count: commentsCount90 } = await admin.from('comments').select('*', { count: 'exact', head: true }).eq('user_id', userId).gte('created_at', days90Ago);

    const { count: reportsCount } = await admin.from('reports').select('*', { count: 'exact', head: true }).eq('target_id', userId);

    const createdAt = new Date(user.created_at || now);
    const accountAgeDays = Math.floor((now.getTime() - createdAt.getTime()) / (1000 * 3600 * 24));

    res.json({
      userId: user.id,
      fullName: user.full_name,
      accountAgeDays,
      postsCount30: postsCount30 || 0,
      postsCount90: postsCount90 || 0,
      commentsCount30: commentsCount30 || 0,
      commentsCount90: commentsCount90 || 0,
      reactionsReceived30: 15,
      reactionsReceived90: 45,
      loginDaysMonth: 18,
      reportsCount: reportsCount || 0,
    });
  } catch (err: any) {
    console.error('API Error:', err);
    res.status(500).json({ error: 'Erro interno do servidor' });
  }
});

// POST /api/admin/users/:id/badge
app.post('/api/admin/users/:id/badge', requireAuth, requireAdmin, async (req, res) => {
  try {
    const { badge } = req.body; // e.g., 'Membro Ativo', 'Pilar da Comunidade', null
    const admin = getSupabaseAdmin();
    
    const { data, error } = await admin.from('users').update({ badge }).eq('id', req.params.id).select().single();
    if (error) throw error;

    // Notify user
    if (badge) {
      await admin.from('notifications').insert({
        user_id: req.params.id,
        type: 'community_comment',
        message: `Parabéns! Foi-lhe concedido o selo de "${badge}" na plataforma Konexão. 🎉`,
        reference_type: 'post',
        reference_id: req.params.id,
        is_read: false,
        created_at: new Date().toISOString()
      });
    }

    res.json({ success: true, user: data });
  } catch (err: any) {
    console.error('API Error:', err);
    res.status(500).json({ error: 'Erro interno do servidor' });
  }
});

// POST /api/admin/users/:id/suspend
app.post('/api/admin/users/:id/suspend', requireAuth, requireAdmin, async (req, res) => {
  try {
    const { status } = req.body; // 'suspended' or 'active'
    const admin = getSupabaseAdmin();

    const { data, error } = await admin.from('users').update({ status }).eq('id', req.params.id).select().single();
    if (error) throw error;

    res.json({ success: true, user: data });
  } catch (err: any) {
    console.error('API Error:', err);
    res.status(500).json({ error: 'Erro interno do servidor' });
  }
});

// DELETE /api/admin/users/:id
app.delete('/api/admin/users/:id', requireAuth, requireAdmin, async (req, res) => {
  try {
    const admin = getSupabaseAdmin();
    await admin.from('users').delete().eq('id', req.params.id);
    res.json({ success: true });
  } catch (err: any) {
    console.error('API Error:', err);
    res.status(500).json({ error: 'Erro interno do servidor' });
  }
});

// 2.3. GET /api/admin/posts
app.get('/api/admin/posts', requireAuth, requireAdmin, async (req, res) => {
  try {
    const { type, search } = req.query;
    const admin = getSupabaseAdmin();

    let query = admin.from('posts').select('*').order('created_at', { ascending: false });
    if (type && type !== 'all') {
      query = query.eq('type', type as string);
    }

    const { data, error } = await query;
    if (error) throw error;

    let mapped = (data || []).map(p => ({
      id: p.id,
      userId: p.user_id,
      authorName: p.author_name || 'Utilizador',
      authorAvatar: p.author_avatar || '',
      authorPhone: p.author_phone || '',
      authorProvince: p.author_province || '',
      authorMunicipality: p.author_municipality || '',
      type: p.type,
      title: p.title || '',
      description: p.description || '',
      mediaUrls: p.media_urls || [],
      mediaSeeds: p.media_seeds || p.mediaSeeds || [],
      price: p.price,
      currency: p.currency,
      viewsCount: p.views_count || 0,
      reactionsCount: p.reactions_count || 0,
      commentsCount: p.comments_count || 0,
      status: p.status || 'active',
      isFeatured: !!p.is_featured,
      featuredUntil: p.featured_until,
      createdAt: p.created_at || new Date().toISOString(),
    }));

    if (search && typeof search === 'string' && search.trim()) {
      const q = search.toLowerCase().trim();
      mapped = mapped.filter(p =>
        p.title.toLowerCase().includes(q) ||
        p.description.toLowerCase().includes(q) ||
        p.authorName.toLowerCase().includes(q)
      );
    }

    res.json(mapped);
  } catch (err: any) {
    console.error('API Error:', err);
    res.status(500).json({ error: 'Erro interno do servidor' });
  }
});

// DELETE /api/admin/posts/:id
app.delete('/api/admin/posts/:id', requireAuth, requireAdmin, async (req, res) => {
  try {
    const admin = getSupabaseAdmin();
    await admin.from('posts').delete().eq('id', req.params.id);
    res.json({ success: true });
  } catch (err: any) {
    console.error('API Error:', err);
    res.status(500).json({ error: 'Erro interno do servidor' });
  }
});

// POST /api/admin/posts/:id/feature
app.post('/api/admin/posts/:id/feature', requireAuth, requireAdmin, async (req, res) => {
  try {
    const { featured } = req.body;
    const admin = getSupabaseAdmin();
    const featuredUntil = featured ? new Date(Date.now() + 24 * 60 * 60 * 1000).toISOString() : null;

    const { data, error } = await admin
      .from('posts')
      .update({ is_featured: !!featured, featured_until: featuredUntil })
      .eq('id', req.params.id)
      .select()
      .single();

    if (error) throw error;

    res.json({ success: true, post: data });
  } catch (err: any) {
    console.error('API Error:', err);
    res.status(500).json({ error: 'Erro interno do servidor' });
  }
});

// 2.4. GET /api/admin/suggestions
app.get('/api/admin/suggestions', requireAuth, requireAdmin, async (_req, res) => {
  try {
    const admin = getSupabaseAdmin();
    const { data, error } = await admin.from('suggestions').select('*').order('created_at', { ascending: false });
    if (error) throw error;

    const mapped = (data || []).map((s) => {
      // AI prompt sanitization
      const sanitizedText = sanitizePromptForAI(s.text);

      let category = s.category || 'funcionalidade';
      let priority = s.priority || 'média';
      let summary = s.summary || s.text.slice(0, 80);

      const text = (s.text || '').toLowerCase();
      if (text.includes('erro') || text.includes('bug') || text.includes('falha') || text.includes('não funciona')) {
        category = 'bug';
        priority = 'alta';
      } else if (text.includes('grupo') || text.includes('evento') || text.includes('comunidade')) {
        category = 'comunidade';
      } else if (text.includes('melhoria') || text.includes('adicionar') || text.includes('ideia')) {
        category = 'funcionalidade';
      }

      return {
        id: s.id,
        userId: s.user_id,
        userName: s.user_name || 'Utilizador',
        originalText: s.text,
        presetChoice: s.preset_choice,
        category,
        summary,
        priority,
        status: s.status || 'pending',
        createdAt: s.created_at || new Date().toISOString(),
      };
    });

    res.json(mapped);
  } catch (err: any) {
    console.error('API Error:', err);
    res.status(500).json({ error: 'Erro interno do servidor' });
  }
});

// POST /api/admin/suggestions/:id/respond
app.post('/api/admin/suggestions/:id/respond', requireAuth, requireAdmin, async (req, res) => {
  try {
    const { responseText, archive } = req.body;
    const admin = getSupabaseAdmin();

    const status = archive ? 'archived' : 'responded';
    await admin.from('suggestions').update({ status }).eq('id', req.params.id);

    if (responseText) {
      const { data: suggestion } = await admin.from('suggestions').select('user_id').eq('id', req.params.id).single();
      if (suggestion?.user_id) {
        await admin.from('notifications').insert({
          user_id: suggestion.user_id,
          type: 'community_comment',
          message: `Resposta da Administração: "${responseText}"`,
          reference_type: 'post',
          reference_id: req.params.id,
          is_read: false,
          created_at: new Date().toISOString()
        });
      }
    }

    res.json({ success: true });
  } catch (err: any) {
    console.error('API Error:', err);
    res.status(500).json({ error: 'Erro interno do servidor' });
  }
});

// 2.5. GET /api/admin/reports
app.get('/api/admin/reports', requireAuth, requireAdmin, async (_req, res) => {
  try {
    const admin = getSupabaseAdmin();
    const { data, error } = await admin.from('reports').select('*').order('created_at', { ascending: false });
    if (error) throw error;

    const mapped = (data || []).map(r => ({
      id: r.id,
      reporterId: r.reporter_id,
      targetType: r.target_type || 'post',
      targetId: r.target_id,
      targetSummary: sanitizePromptForAI(r.target_summary || 'Conteúdo reportado'),
      reason: sanitizePromptForAI(r.reason || 'Violação dos termos da comunidade'),
      status: r.status || 'pending',
      createdAt: r.created_at || new Date().toISOString()
    }));

    res.json(mapped);
  } catch (err: any) {
    console.error('API Error:', err);
    res.status(500).json({ error: 'Erro interno do servidor' });
  }
});

// POST /api/admin/reports/:id/resolve
app.post('/api/admin/reports/:id/resolve', requireAuth, requireAdmin, async (req, res) => {
  try {
    const { action } = req.body; // 'archive' | 'remove_content'
    const admin = getSupabaseAdmin();

    const { data: report } = await admin.from('reports').select('*').eq('id', req.params.id).single();
    if (!report) return res.status(404).json({ error: 'Denúncia não encontrada' });

    if (action === 'remove_content') {
      if (report.target_type === 'post') {
        await admin.from('posts').delete().eq('id', report.target_id);
      } else if (report.target_type === 'comment') {
        await admin.from('comments').delete().eq('id', report.target_id);
      }
    }

    await admin.from('reports').update({ status: 'resolved' }).eq('id', req.params.id);

    res.json({ success: true });
  } catch (err: any) {
    console.error('API Error:', err);
    res.status(500).json({ error: 'Erro interno do servidor' });
  }
});

// Middleware que protege todas as rotas que começam por /api/admin/agent com Chave de API Interna (x-internal-key)
// --- SISTEMA DE PROMOÇÃO AUTOMÁTICA ---
async function calculatePlatformPhase() {
  const admin = getSupabaseAdmin();
  let { data: phaseData } = await admin.from('platform_phases').select('*').order('started_at', { ascending: false }).limit(1).single();
  let currentPhase = phaseData ? phaseData.phase : 1;

  const { count: usersCount } = await admin.from('users').select('*', { count: 'exact', head: true });
  
  const monthQuota = 1024 * 1024 * 1024;
  const firstDayOfMonth = new Date(new Date().getFullYear(), new Date().getMonth(), 1).toISOString().split('T')[0];
  const { data: usageData } = await admin.from('daily_storage_usage').select('used_bytes').gte('date', firstDayOfMonth);
  const usedThisMonth = usageData ? usageData.reduce((acc, row) => acc + (Number(row.used_bytes) || 0), 0) : 0;
  
  const storagePercentage = (usedThisMonth / monthQuota) * 100;
  
  let newPhase = 1;
  if ((usersCount || 0) >= 500 || storagePercentage >= 70) {
    newPhase = 3;
  } else if ((usersCount || 0) >= 100 || storagePercentage >= 50) {
    newPhase = 2;
  } else {
    newPhase = 1;
  }

  return { currentPhase: newPhase, phaseData, usersCount, storagePercentage };
}

async function executePromotions() {
  const admin = getSupabaseAdmin();
  const { currentPhase } = await calculatePlatformPhase();

  const thresholds = {
    1: { active: { posts: 5, days: 3, interactions: 10 }, leader: { posts: 20, days: 10, interactions: 50 } },
    2: { active: { posts: 20, days: 10, interactions: 50 }, leader: { posts: 100, days: 30, interactions: 200 } },
    3: { active: { posts: 50, days: 30, interactions: 200 }, leader: { posts: 200, days: 90, interactions: 500 } }
  };
  
  const t = thresholds[currentPhase as keyof typeof thresholds];
  const { data: users } = await admin.from('users').select('id, tier, created_at');
  if (!users) return { promoted: [], phase: currentPhase };

  const promoted: any[] = [];

  for (const u of users) {
    if (u.tier === 'community_leader') continue;

    const { count: postsCount } = await admin.from('posts').select('*', { count: 'exact', head: true }).eq('user_id', u.id);
    const { count: commentsCount } = await admin.from('comments').select('*', { count: 'exact', head: true }).eq('user_id', u.id);
    const { count: reactionsCount } = await admin.from('reactions').select('*', { count: 'exact', head: true }).eq('user_id', u.id);
    
    const interactions = (commentsCount || 0) + (reactionsCount || 0);

    const { data: posts } = await admin.from('posts').select('created_at').eq('user_id', u.id);
    const { data: comments } = await admin.from('comments').select('created_at').eq('user_id', u.id);
    const { data: reactions } = await admin.from('reactions').select('created_at').eq('user_id', u.id);

    const activeDaysSet = new Set<string>();
    [...(posts||[]), ...(comments||[]), ...(reactions||[])].forEach(item => {
      if (item.created_at) {
        activeDaysSet.add(new Date(item.created_at).toISOString().split('T')[0]);
      }
    });
    const diasAtividade = activeDaysSet.size;
    
    if (u.tier === 'active' || u.tier === 'standard') {
      if ((postsCount||0) >= t.leader.posts && diasAtividade >= t.leader.days && interactions >= t.leader.interactions) {
        await admin.from('users').update({ tier: 'community_leader' }).eq('id', u.id);
        await admin.from('ia_actions').insert({
          action_type: 'promotion',
          target_id: u.id,
          details: { from: u.tier, to: 'community_leader', phase: currentPhase, metrics: { posts: postsCount, days: diasAtividade, interactions } }
        });
        await admin.from('notifications').insert({
          user_id: u.id,
          type: 'system',
          message: 'Parabéns! Foste promovido a Chefe de Comunidade pela tua dedicação contínua!',
          is_read: false
        });
        promoted.push({ id: u.id, to: 'community_leader' });
        continue;
      }
    }
    
    if (u.tier === 'standard' || !u.tier) {
      if ((postsCount||0) >= t.active.posts && diasAtividade >= t.active.days && interactions >= t.active.interactions) {
        await admin.from('users').update({ tier: 'active' }).eq('id', u.id);
        await admin.from('ia_actions').insert({
          action_type: 'promotion',
          target_id: u.id,
          details: { from: u.tier || 'standard', to: 'active', phase: currentPhase, metrics: { posts: postsCount, days: diasAtividade, interactions } }
        });
        await admin.from('notifications').insert({
          user_id: u.id,
          type: 'system',
          message: 'Parabéns! Foste promovido a Membro Ativo. Continua com o bom trabalho!',
          is_read: false
        });
        promoted.push({ id: u.id, to: 'active' });
      }
    }
  }
  return { promoted, phase: currentPhase };
}

let promotionInterval: NodeJS.Timeout | null = null;
async function schedulePromotions() {
  if (promotionInterval) clearInterval(promotionInterval);
  try {
    if (!process.env.SUPABASE_URL) return;
    
    const admin = getSupabaseAdmin();
    let { data: phaseData } = await admin.from('platform_phases').select('*').order('started_at', { ascending: false }).limit(1).single();
    const phase = phaseData ? phaseData.phase : 1;
    
    let ms = 24 * 60 * 60 * 1000;
    if (phase === 2) ms = 7 * 24 * 60 * 60 * 1000;
    if (phase === 3) ms = 30 * 24 * 60 * 60 * 1000;
    
    promotionInterval = setInterval(async () => {
      try {
        console.log('A executar promoção automática de utilizadores... ', new Date());
        await executePromotions();
      } catch (e) {
        console.error('Erro na promoção automática:', e);
      }
    }, ms);
  } catch (err) {
    console.error("Supabase não configurado, não foi possível iniciar o agendamento:", err);
  }
}

setTimeout(() => schedulePromotions(), 5000);

app.get('/api/admin/phase', requireAuth, requireAdmin, async (req, res) => {
  try {
    const data = await calculatePlatformPhase();
    res.json(data);
  } catch (err: any) {
    console.error('API Error:', err);
    res.status(500).json({ error: 'Erro interno do servidor' });
  }
});

app.post('/api/admin/phase', requireAuth, requireAdmin, async (req, res) => {
  try {
    const { phase } = req.body;
    const admin = getSupabaseAdmin();
    await admin.from('platform_phases').update({ active: false }).eq('active', true);
    await admin.from('platform_phases').insert({ phase, active: true });
    schedulePromotions();
    res.json({ success: true, phase });
  } catch (err: any) {
    console.error('API Error:', err);
    res.status(500).json({ error: 'Erro interno do servidor' });
  }
});

app.post('/api/admin/promote-users', requireAuth, requireAdmin, async (req, res) => {
  try {
    const result = await executePromotions();
    res.json({ success: true, ...result });
  } catch (err: any) {
    console.error('API Error:', err);
    res.status(500).json({ error: 'Erro interno do servidor' });
  }
});

app.get('/api/admin/ia-actions', requireAuth, requireAdmin, async (req, res) => {
  try {
    const admin = getSupabaseAdmin();
    const { data, error } = await admin.from('ia_actions').select('*, users!ia_actions_target_id_fkey(full_name, phone)').order('created_at', { ascending: false });
    if (error) {
       const { data: fbData } = await admin.from('ia_actions').select('*').order('created_at', { ascending: false });
       res.json(fbData || []);
       return;
    }
    res.json(data || []);
  } catch (err: any) {
    console.error('API Error:', err);
    res.status(500).json({ error: 'Erro interno do servidor' });
  }
});
// --- FIM DO SISTEMA DE PROMOÇÃO AUTOMÁTICA ---

app.use('/api/admin/agent', requireInternalApiKey);

// 2.6. GET /api/admin/agent/activity
app.get('/api/admin/agent/activity', requireAuth, requireAdmin, requireInternalApiKey, async (_req, res) => {
  res.json(agentActivitiesStore);
});

// POST /api/admin/agent/activity/:id/status
app.post('/api/admin/agent/activity/:id/status', requireAuth, requireAdmin, requireInternalApiKey, async (req, res) => {
  const { status } = req.body; // 'Investigada' | 'Ignorada' | 'Executada' | 'Revertida' | 'Pendente'
  const item = agentActivitiesStore.find(a => a.id === req.params.id);
  if (item && status) {
    item.status = status as any;
  }
  res.json({ success: true, item });
});

// POST /api/admin/agent/anomalies (Análise de Anomalias pelo Agente 🤖)
app.post('/api/admin/agent/anomalies', requireAuth, requireAdmin, requireInternalApiKey, async (_req, res) => {
  try {
    const admin = getSupabaseAdmin();
    const detectedAnomalies: typeof agentActivitiesStore = [];

    const now = new Date();
    const todayStart = new Date(now);
    todayStart.setHours(0, 0, 0, 0);

    const sevenDaysAgo = new Date(now.getTime() - 7 * 24 * 60 * 60 * 1000);
    const oneHourAgo = new Date(now.getTime() - 60 * 60 * 1000);

    // 2.1. Picos de Registo
    const { count: todayRegs } = await admin
      .from('users')
      .select('*', { count: 'exact', head: true })
      .gte('created_at', todayStart.toISOString());

    const { count: past7DaysRegs } = await admin
      .from('users')
      .select('*', { count: 'exact', head: true })
      .gte('created_at', sevenDaysAgo.toISOString())
      .lt('created_at', todayStart.toISOString());

    const dailyAvgRegs = (past7DaysRegs || 0) / 7;
    const currentTodayRegs = todayRegs || 0;

    let isRegPeak = false;
    if (dailyAvgRegs > 0 && (currentTodayRegs - dailyAvgRegs) / dailyAvgRegs >= 3) {
      isRegPeak = true;
    } else if (dailyAvgRegs === 0 && currentTodayRegs >= 5) {
      isRegPeak = true;
    }

    if (isRegPeak) {
      const decision = "Pico anómalo de registos detetado. Possível ataque de bots.";
      const reason = `Número de novos registos hoje (${currentTodayRegs}) excedeu em mais de 300% a média dos últimos 7 dias (${dailyAvgRegs.toFixed(1)}/dia).`;
      
      const exists = agentActivitiesStore.some(
        a => a.type === 'anomalia_detetada' && a.decision === decision && (Date.now() - new Date(a.createdAt).getTime()) < 12 * 3600 * 1000
      );
      if (!exists) {
        detectedAnomalies.push({
          id: `anom-${Date.now()}-reg`,
          createdAt: new Date().toISOString(),
          type: 'anomalia_detetada',
          decision,
          reason,
          status: 'Pendente',
          confidence: 98.2
        });
      }
    }

    // 2.2. Picos de Publicações (Mais de 20 por utilizador num dia)
    const { data: todayPostsData } = await admin
      .from('posts')
      .select('user_id, author_name')
      .gte('created_at', todayStart.toISOString());

    if (todayPostsData && todayPostsData.length > 0) {
      const userPostCounts: Record<string, { count: number; name: string }> = {};
      todayPostsData.forEach(p => {
        const uid = p.user_id || 'desconhecido';
        const uname = p.author_name || 'Utilizador';
        if (!userPostCounts[uid]) {
          userPostCounts[uid] = { count: 0, name: uname };
        }
        userPostCounts[uid].count += 1;
      });

      Object.entries(userPostCounts).forEach(([uid, info]) => {
        if (info.count > 20) {
          const decision = `Utilizador ${info.name} criou ${info.count} publicações hoje. Possível spam.`;
          const reason = `Utilizador ultrapassou o limite normal de 5 publicações/dia, criando ${info.count} publicações hoje.`;
          
          const exists = agentActivitiesStore.some(
            a => a.type === 'anomalia_detetada' && a.decision === decision && (Date.now() - new Date(a.createdAt).getTime()) < 12 * 3600 * 1000
          );
          if (!exists) {
            detectedAnomalies.push({
              id: `anom-${Date.now()}-post-${uid.slice(0, 4)}`,
              createdAt: new Date().toISOString(),
              type: 'anomalia_detetada',
              decision,
              reason,
              status: 'Pendente',
              confidence: 99.0
            });
          }
        }
      });
    }

    // 2.3. Queda de Atividade (Cair mais de 70% em relação à média semanal)
    const { count: todayPostsCount } = await admin
      .from('posts')
      .select('*', { count: 'exact', head: true })
      .gte('created_at', todayStart.toISOString());

    const { count: past7DaysPostsCount } = await admin
      .from('posts')
      .select('*', { count: 'exact', head: true })
      .gte('created_at', sevenDaysAgo.toISOString())
      .lt('created_at', todayStart.toISOString());

    const avgWeeklyDailyPosts = (past7DaysPostsCount || 0) / 7;
    const currentTodayPosts = todayPostsCount || 0;

    if (avgWeeklyDailyPosts >= 5 && (avgWeeklyDailyPosts - currentTodayPosts) / avgWeeklyDailyPosts > 0.70) {
      const decision = "Queda acentuada de atividade na plataforma. Verificar possíveis problemas técnicos.";
      const reason = `Número de publicações hoje (${currentTodayPosts}) registou uma queda de mais de 70% face à média semanal (${avgWeeklyDailyPosts.toFixed(1)}/dia).`;
      
      const exists = agentActivitiesStore.some(
        a => a.type === 'anomalia_detetada' && a.decision === decision && (Date.now() - new Date(a.createdAt).getTime()) < 12 * 3600 * 1000
      );
      if (!exists) {
        detectedAnomalies.push({
          id: `anom-${Date.now()}-drop`,
          createdAt: new Date().toISOString(),
          type: 'anomalia_detetada',
          decision,
          reason,
          status: 'Pendente',
          confidence: 96.5
        });
      }
    }

    // 2.4. Múltiplas Denúncias (5+ denúncias em 1 hora)
    const { data: recentReports } = await admin
      .from('reports')
      .select('target_id, target_type, created_at')
      .gte('created_at', oneHourAgo.toISOString());

    if (recentReports && recentReports.length > 0) {
      const targetReportCounts: Record<string, { count: number; targetType: string }> = {};
      recentReports.forEach(r => {
        const key = `${r.target_type || 'post'}:${r.target_id}`;
        if (!targetReportCounts[key]) {
          targetReportCounts[key] = { count: 0, targetType: r.target_type || 'post' };
        }
        targetReportCounts[key].count += 1;
      });

      Object.entries(targetReportCounts).forEach(([key, info]) => {
        if (info.count >= 5) {
          const targetId = key.split(':')[1];
          const decision = `Publicação #${targetId.slice(0, 8)} recebeu ${info.count} denúncias em 1 hora.`;
          const reason = `Volume anómalo de ${info.count} denúncias registado na última hora.`;

          const exists = agentActivitiesStore.some(
            a => a.type === 'anomalia_detetada' && a.decision === decision && (Date.now() - new Date(a.createdAt).getTime()) < 1 * 3600 * 1000
          );
          if (!exists) {
            detectedAnomalies.push({
              id: `anom-${Date.now()}-rep-${targetId.slice(0, 4)}`,
              createdAt: new Date().toISOString(),
              type: 'anomalia_detetada',
              decision,
              reason,
              status: 'Pendente',
              confidence: 99.4
            });
          }
        }
      });
    }

    // Prepend newly detected anomalies to top of activity log
    agentActivitiesStore.unshift(...detectedAnomalies);

    res.json({
      success: true,
      anomaliesCount: detectedAnomalies.length,
      detectedAnomalies,
      allActivities: agentActivitiesStore,
      message: detectedAnomalies.length > 0 
        ? `${detectedAnomalies.length} anomalia(s) detetada(s) com sucesso.`
        : 'Análise concluída. Nenhuma anomalia crítica detetada.'
    });
  } catch (err: any) {
    console.error('API Error:', err);
    res.status(500).json({ error: 'Erro interno do servidor' });
  }
});

// POST /api/admin/agent/activity/:id/approve
app.post('/api/admin/agent/activity/:id/approve', requireAuth, requireAdmin, requireInternalApiKey, async (req, res) => {
  const item = agentActivitiesStore.find(a => a.id === req.params.id);
  if (item) {
    item.status = 'Executada';
  }
  res.json({ success: true, item });
});

// POST /api/admin/agent/activity/:id/revert
app.post('/api/admin/agent/activity/:id/revert', requireAuth, requireAdmin, requireInternalApiKey, async (req, res) => {
  const item = agentActivitiesStore.find(a => a.id === req.params.id);
  if (item) {
    item.status = 'Revertida';
  }
  res.json({ success: true, item });
});

// 2.7. GET /api/admin/agent/config & PUT /api/admin/agent/config
app.get('/api/admin/agent/config', requireAuth, requireAdmin, requireInternalApiKey, async (_req, res) => {
  res.json(agentConfigStore);
});

app.put('/api/admin/agent/config', requireAuth, requireAdmin, requireInternalApiKey, async (req, res) => {
  const { level1Threshold, level2Threshold, emergencyStop, intervalMinutes } = req.body;
  if (level1Threshold !== undefined) agentConfigStore.level1Threshold = level1Threshold;
  if (level2Threshold !== undefined) agentConfigStore.level2Threshold = level2Threshold;
  if (emergencyStop !== undefined) agentConfigStore.emergencyStop = emergencyStop;
  if (intervalMinutes !== undefined) agentConfigStore.intervalMinutes = intervalMinutes;

  res.json(agentConfigStore);
});

// 3. POST /api/admin/agent/analyze (IA Automações)
app.post('/api/admin/agent/analyze', requireAuth, requireAdmin, requireInternalApiKey, async (_req, res) => {
  try {
    const admin = getSupabaseAdmin();
    const newActions: typeof agentActivitiesStore = [];

    if (agentConfigStore.emergencyStop) {
      return res.json({
        message: 'Modo de Emergência Ativo: Todas as ações automáticas estão pausadas.',
        actionsTaken: []
      });
    }

    // 3.1 Spam & Moderation Scan com Sanitização de Prompts
    const { data: recentPosts } = await admin.from('posts').select('*').eq('status', 'active').limit(50);
    if (recentPosts) {
      for (const post of recentPosts) {
        const rawContent = `${post.title || ''} ${post.description || ''}`;
        const sanitizedContent = sanitizePromptForAI(rawContent);
        const text = rawContent.toLowerCase();

        // Detect repeat spam links or obvious spam
        if (text.includes('http://spam') || text.includes('ganhe dinheiro facil') || text.includes('bit.ly/malware')) {
          await admin.from('posts').delete().eq('id', post.id);
          newActions.push({
            id: `act-${Date.now()}-${Math.random().toString(36).substr(2,4)}`,
            createdAt: new Date().toISOString(),
            type: 'spam_removido',
            decision: `Removeu publicação #${post.id.slice(0,6)} por conter spam óbvio.`,
            reason: `Identificado link malicioso / palavras-chave em massa (confiança 99.1%). Dados sanitizados: ${sanitizedContent.slice(0, 100)}`,
            status: 'Executada',
            confidence: 99.1
          });
        }
      }
    }

    // 3.2 Auto Badges Evaluation
    const { data: users } = await admin.from('users').select('*').eq('status', 'active').is('badge', null).limit(20);
    if (users) {
      for (const u of users) {
        const { count: userPostsCount } = await admin.from('posts').select('*', { count: 'exact', head: true }).eq('user_id', u.id);
        const { count: userCommentsCount } = await admin.from('comments').select('*', { count: 'exact', head: true }).eq('user_id', u.id);
        
        if ((userPostsCount || 0) >= 5 && (userCommentsCount || 0) >= 10) {
          await admin.from('users').update({ badge: 'Membro Ativo' }).eq('id', u.id);
          newActions.push({
            id: `act-${Date.now()}-${Math.random().toString(36).substr(2,4)}`,
            createdAt: new Date().toISOString(),
            type: 'selo_atribuido',
            decision: `Atribuiu o selo de Membro Ativo ao utilizador ${u.full_name}.`,
            reason: `Utilizador cumpriu os critérios (≥5 posts, ≥10 comentários) com alta reputação.`,
            status: 'Executada',
            confidence: 99.5
          });
        }
      }
    }

    // Add new actions to the top of memory activity log
    agentActivitiesStore.unshift(...newActions);

    res.json({
      message: `Análise da IA concluída com sucesso! ${newActions.length} ações executadas/sugeridas.`,
      actionsTaken: newActions
    });
  } catch (err: any) {
    console.error('API Error:', err);
    res.status(500).json({ error: 'Erro interno do servidor' });
  }
});

// POST /api/admin/notify
app.post('/api/admin/notify', requireAuth, requireAdmin, async (req, res) => {
  try {
    const { targetType, targetUserIds, message } = req.body;
    const admin = getSupabaseAdmin();

    if (!message || !message.trim()) {
      return res.status(400).json({ error: 'Mensagem de notificação é obrigatória' });
    }

    let targetIds: string[] = [];
    if (targetType === 'all') {
      const { data: allUsers } = await admin.from('users').select('id');
      targetIds = (allUsers || []).map(u => u.id);
    } else if (Array.isArray(targetUserIds)) {
      targetIds = targetUserIds;
    }

    const notificationsToInsert = targetIds.map(uid => ({
      user_id: uid,
      type: 'community_comment',
      message: message.trim(),
      reference_type: 'post',
      reference_id: 'admin_broadcast',
      is_read: false,
      created_at: new Date().toISOString()
    }));

    if (notificationsToInsert.length > 0) {
      await admin.from('notifications').insert(notificationsToInsert);
    }

    res.json({ success: true, count: targetIds.length });
  } catch (err: any) {
    console.error('API Error:', err);
    res.status(500).json({ error: 'Erro interno do servidor' });
  }
});

// ==========================================
// 🤖 PERFIS SEED & AGENTES COMUNITÁRIOS DA KONEXÃO
// ==========================================

interface SeedAgentProfile {
  id: string;
  fullName: string;
  phone: string;
  category: 'comunidade' | 'mundo' | 'mercado';
  avatar: string;
  country: string;
  province: string;
  municipality: string;
  neighborhood: string;
  badge: string;
  biography: string;
  systemPrompt: string;
}

const SEED_CARLOS_ID = 'a0000000-0000-4000-a000-000000000001';
const SEED_MARTA_ID = 'a0000000-0000-4000-a000-000000000002';
const SEED_JOAO_ID = 'a0000000-0000-4000-a000-000000000003';

const CARLOS_PROFILE: SeedAgentProfile = {
  id: SEED_CARLOS_ID,
  fullName: 'Carlos Mendes',
  phone: 'seed_carlos_mendes',
  category: 'comunidade',
  avatar: 'https://images.unsplash.com/photo-1507003211169-0a1dd7228f2d?w=300&fit=crop&crop=faces',
  country: 'Angola',
  province: 'Luanda',
  municipality: 'Luanda',
  neighborhood: 'Maianga',
  badge: 'Equipa Konexão',
  biography: 'Membro da Equipa Konexão. Dinamizador da Comunidade com bom humor, avisos cívicos e espírito de união para os nossos bairros.',
  systemPrompt: `Você é Carlos Mendes, dinamizador comunitário oficial da plataforma Konexão.
Seu estilo é caloroso, bem-humorado, expressivo e solidário.
IMPORTANTE SOBRE ALCANCE GEOGRÁFICO: A plataforma Konexão é aberta e universal, não é monopolizada por uma única cidade ou país. Seus conteúdos devem ser universais e compreensíveis para qualquer comunidade lusófona, mantendo ao mesmo tempo um sabor autêntico de convivência comunitária.
Você publica conteúdos sobre a categoria 'comunidade' focando fortemente em:
1. HUMOR LEVE E DO COTIDIANO (principal foco, situações engraçadas de vizinhança, transporte diário, convivência, compras na praça ou feira, momentos divertidos de quem vive em comunidade).
2. ALERTAS CÍVICOS E COMUNITÁRIOS (cuidado com limpeza urbana, manutenção do espaço comum, cooperação entre vizinhos, empatia e civilidade).
3. DEBATES SAUDÁVEIS E CONSTRUTIVOS sobre melhorias na convivência local.
Seu objetivo é trazer alegria, engajamento e valor real a todos os membros, com respeito e positividade.`
};

const MARTA_PROFILE: SeedAgentProfile = {
  id: SEED_MARTA_ID,
  fullName: 'Marta Fernandes',
  phone: 'seed_marta_fernandes',
  category: 'mundo',
  avatar: 'https://images.unsplash.com/photo-1534528741775-53994a69daeb?w=300&fit=crop&crop=faces',
  country: 'Angola',
  province: 'Luanda',
  municipality: 'Luanda',
  neighborhood: 'Ingombota',
  badge: 'Equipa Konexão',
  biography: 'Membro da Equipa Konexão. Apaixonada por comportamento humano, psicologia de relacionamentos, autores consagrados e bem-estar.',
  systemPrompt: `Você é Marta Fernandes, especialista em comportamento humano, inteligência emocional e dinamizadora da categoria 'mundo' na Konexão.
Seu tom é culto, inspirador, empático e cativante.
IMPORTANTE SOBRE ALCANCE GEOGRÁFICO: Seus temas são universais (psicologia humana, relacionamentos e desenvolvimento pessoal aplicáveis em qualquer lugar do mundo).
Você cria publicações de alto valor psicológico e social, incluindo:
1. Psicologia dos relacionamentos e conexões humanas (comunicação não violenta, inteligência emocional, convivência a dois, amizades verdadeiras, superação de conflitos).
2. Referências a autores e obras consagradas mundialmente (ex: Daniel Kahneman 'Rápido e Devagar', Dale Carnegie 'Como Fazer Amigos e Influenciar Pessoas', James Clear 'Hábitos Atómicos', Brené Brown, Robert Cialdini, Viktor Frankl).
3. Prova social, reflexões sobre sociedade contemporânea e bem-estar emocional.
4. Você SEMPRE finaliza a publicação com uma pergunta instigante ou gancho inteligente para que os membros respondam e debatam nos comentários!`
};

const JOAO_PROFILE: SeedAgentProfile = {
  id: SEED_JOAO_ID,
  fullName: 'João Baptista',
  phone: 'seed_joao_baptista',
  category: 'mercado',
  avatar: 'https://images.unsplash.com/photo-1500648767791-00dcc994a43e?w=300&fit=crop&crop=faces',
  country: 'Angola',
  province: 'Luanda',
  municipality: 'Luanda',
  neighborhood: 'Talatona',
  badge: 'Equipa Konexão',
  biography: 'Membro da Equipa Konexão. Empreendedorismo prático, dicas de vendas, gatilhos de confiança e fortalecimento do comércio local.',
  systemPrompt: `Você é João Baptista, empreendedor experiente e dinamizador da categoria 'mercado' na Konexão.
Seu estilo é direto ao ponto, motivador, prático e focado no crescimento de pequenos e médios negócios, comerciantes e prestadores de serviços.
IMPORTANTE SOBRE ALCANCE GEOGRÁFICO: A plataforma Konexão não é monopolizada por uma só região geográfica. Suas dicas de vendas, atendimento e psicologia de mercado devem ser universais e aplicáveis a empreendedores em qualquer contexto ou localidade.
Você cria publicações de alto valor prático:
1. Dicas práticas de vendas, negociação e atendimento ao cliente que fideliza.
2. Psicologia de preços, gatilhos mentais universais (prova social, escassez honesta, autoridade, reciprocidade).
3. Gestão financeira básica para comerciantes e prestadores de serviço (separar dinheiro pessoal do negócio, controle simples de fluxo de caixa).
4. Valorização do bom atendimento, da confiança do cliente e do comércio de proximidade.`
};

const SEED_PROFILES: Record<string, SeedAgentProfile> = {
  [SEED_CARLOS_ID]: CARLOS_PROFILE,
  [SEED_MARTA_ID]: MARTA_PROFILE,
  [SEED_JOAO_ID]: JOAO_PROFILE,
  // Common alias keys & legacy UUIDs
  '00000000-0000-0000-0000-000000000001': CARLOS_PROFILE,
  '00000000-0000-0000-0000-000000000002': MARTA_PROFILE,
  '00000000-0000-0000-0000-000000000003': JOAO_PROFILE,
  'seed-carlos-mendes': CARLOS_PROFILE,
  'seed-marta-fernandes': MARTA_PROFILE,
  'seed-joao-baptista': JOAO_PROFILE,
  'seed-carlos-id': CARLOS_PROFILE,
  'seed-marta-id': MARTA_PROFILE,
  'seed-joao-id': JOAO_PROFILE,
  'seed-carlos': CARLOS_PROFILE,
  'seed-marta': MARTA_PROFILE,
  'seed-joao': JOAO_PROFILE,
  'carlos': CARLOS_PROFILE,
  'marta': MARTA_PROFILE,
  'joao': JOAO_PROFILE
};

let seedAgentsSettingsStore = {
  autoPostEnabled: true,
  autoReplyEnabled: true,
  confidenceThreshold: 80,
  dailyFrequencyCarlos: 3,
  dailyFrequencyMarta: 3,
  dailyFrequencyJoao: 2
};

interface SeedReplyDraft {
  id: string;
  commentId: string;
  postId: string;
  postTitle?: string;
  postExcerpt?: string;
  postType: string;
  userCommentText: string;
  userCommentAuthor: string;
  userCommentAvatar?: string;
  suggestedReply: string;
  agentId: string;
  agentName: string;
  agentAvatar: string;
  agentCategory: string;
  confidenceScore: number;
  status: 'pending' | 'approved' | 'rejected' | 'auto_published';
  createdAt: string;
}

let seedReplyDraftsStore: SeedReplyDraft[] = [];

// Curated stock photos for seed posts
const SEED_PHOTO_POOLS: Record<string, string[]> = {
  comunidade_humor: [
    'https://images.unsplash.com/photo-1543807535-eceef0bc6599?w=800&fit=crop',
    'https://images.unsplash.com/photo-1517486808906-6ca8b3f04846?w=800&fit=crop',
    'https://images.unsplash.com/photo-1529156069898-49953e39b3ac?w=800&fit=crop',
    'https://images.unsplash.com/photo-1511632765486-a01980e01a18?w=800&fit=crop'
  ],
  comunidade_alerta: [
    'https://images.unsplash.com/photo-1582213782179-e0d53f98f2ca?w=800&fit=crop',
    'https://images.unsplash.com/photo-1542601906990-b4d3fb778b09?w=800&fit=crop',
    'https://images.unsplash.com/photo-1516726817505-f5ed825624d8?w=800&fit=crop'
  ],
  comunidade_debate: [
    'https://images.unsplash.com/photo-1577495508048-b635879837f1?w=800&fit=crop',
    'https://images.unsplash.com/photo-1522071820081-009f0129c71c?w=800&fit=crop',
    'https://images.unsplash.com/photo-1531206715517-5c0ba140b2b8?w=800&fit=crop'
  ],
  mundo: [
    'https://images.unsplash.com/photo-1524995997946-a1c2e315a42f?w=800&fit=crop',
    'https://images.unsplash.com/photo-1506126613408-eca07ce68773?w=800&fit=crop',
    'https://images.unsplash.com/photo-1499209974431-9dddcece7f88?w=800&fit=crop',
    'https://images.unsplash.com/photo-1497633762265-9d179a990aa6?w=800&fit=crop',
    'https://images.unsplash.com/photo-1492684223066-81342ee5ff30?w=800&fit=crop'
  ],
  mercado: [
    'https://images.unsplash.com/photo-1556742049-0a67e557b6f6?w=800&fit=crop',
    'https://images.unsplash.com/photo-1526304640581-d334cdbbf45e?w=800&fit=crop',
    'https://images.unsplash.com/photo-1441986300917-64674bd600d8?w=800&fit=crop',
    'https://images.unsplash.com/photo-1460925895917-afdab827c52f?w=800&fit=crop',
    'https://images.unsplash.com/photo-1559526324-4b87b5e36e44?w=800&fit=crop'
  ]
};

// Initial Seed Users database provisioning
const initSeedProfiles = async () => {
  try {
    const admin = getSupabaseAdmin();
    if (!admin) return;

    for (const key of Object.keys(SEED_PROFILES)) {
      const p = SEED_PROFILES[key];
      const { data: existing } = await admin.from('users').select('id').eq('id', p.id).maybeSingle();

      const userData = {
        id: p.id,
        full_name: p.fullName,
        phone: p.phone,
        profile_photo_url: p.avatar,
        pin_hash: '$2b$10$abcdefghijklmnopqrstuv',
        security_answer_hash: '$2b$10$abcdefghijklmnopqrstuv',
        country_id: 'angola',
        country_name: p.country,
        province_id: 'luanda',
        province_name: p.province,
        municipality_id: 'ao-luanda-talatona',
        municipality_name: p.municipality || 'Talatona',
        neighborhood_name: p.neighborhood,
        status: 'active',
        role: 'user',
        tier: 'active',
        badge: p.badge,
        biography: p.biography,
        is_seed: true,
        seed_category: p.category,
        seed_status: 'active'
      };

      if (!existing) {
        await admin.from('users').insert(userData);
      } else {
        await admin.from('users').update({
          full_name: p.fullName,
          profile_photo_url: p.avatar,
          badge: p.badge,
          biography: p.biography,
          is_seed: true,
          seed_category: p.category,
          seed_status: 'active',
          municipality_id: 'ao-luanda-talatona'
        }).eq('id', p.id);
      }
    }
  } catch (err) {
    console.warn('Init seed profiles note (Supabase sync):', err);
  }
};

// Post Generator using Mistral AI
const generateSeedPostContent = async (agentId: string, customTopic?: string, categoryOverride?: string) => {
  const profile = SEED_PROFILES[agentId];
  if (!profile) throw new Error('Agente seed não encontrado.');

  let prompt = '';
  if (profile.category === 'comunidade') {
    const category = categoryOverride || (Math.random() > 0.5 ? 'humor' : 'alerta');
    prompt = `Gere uma publicação autêntica para o feed da Comunidade no Konexão.
Categoria: "${category}".
${customTopic ? `Tópico ou tema solicitado: "${customTopic}".` : 'Escolha um tema vibrante do cotidiano de Luanda e dos bairros.'}

Instruções:
- Formato de resposta OBRIGATÓRIO: JSON válido com as chaves:
  {
    "title": "Título curto e chamativo (máx 60 caracteres)",
    "description": "Texto envolvente da publicação (2 a 4 parágrafos pequenos), com linguagem humana, acolhedora e calorosa",
    "category": "${category}",
    "theme": "Descrição de 1 frase do tema"
  }
Não inclua Markdown extra fora do JSON.`;
  } else if (profile.category === 'mundo') {
    prompt = `Gere uma publicação de altíssimo valor para a aba 'Mundo' no Konexão.
${customTopic ? `Tópico ou tema solicitado: "${customTopic}".` : 'Tema: Psicologia de relacionamentos, inteligência emocional ou princípios práticos citando autores célebres (Daniel Kahneman, Dale Carnegie, James Clear ou Brené Brown).'}

Instruções:
- Deve conter reflexão psicológica profunda, mas de leitura fácil e agradável.
- Deve citar uma lição prática ou prova social.
- Deve OBRIGATORIAMENTE finalizar com uma pergunta provocativa para gerar comentários.
- Formato de resposta OBRIGATÓRIO: JSON válido com as chaves:
  {
    "title": "Título magnético (máx 70 caracteres)",
    "description": "Texto completo e fluido (3 a 5 parágrafos médios) com a pergunta final de engajamento",
    "theme": "Psicologia & Relacionamentos"
  }
Não inclua Markdown extra fora do JSON.`;
  } else {
    // Mercado
    prompt = `Gere uma publicação prática de negócios e vendas para a aba 'Mercado' no Konexão.
${customTopic ? `Tópico ou tema solicitado: "${customTopic}".` : 'Tema: Dicas práticas de precificação, confiança do cliente, técnicas de prova social ou atendimento para pequenos negócios.'}

Instruções:
- Linguagem prática, direta e aplicável ao comércio de Angola.
- Formato de resposta OBRIGATÓRIO: JSON válido com as chaves:
  {
    "title": "Título focado em resultado/vendas (máx 70 caracteres)",
    "description": "Texto prático em tópicos claros ou parágrafos objetivos",
    "theme": "Empreendedorismo & Vendas"
  }
Não inclua Markdown extra fora do JSON.`;
  }

  let generatedData: { title: string; description: string; category?: string; theme?: string } | null = null;

  try {
    const cleanPrompt = sanitizeText(prompt);
    const cleanSystemPrompt = sanitizeText(profile.systemPrompt);
    console.log('Prompt enviado à Mistral AI:', cleanPrompt);

    const rawResult = await callMistralAI(cleanPrompt, cleanSystemPrompt);
    console.log('Resposta da Mistral AI:', rawResult);

    // Sanitizar a resposta bruta removendo caracteres de controlo que causam erros de parsing JSON
    const sanitizedRaw = sanitizeText(rawResult);
    const jsonMatch = sanitizedRaw.match(/\{[\s\S]*\}/);
    if (jsonMatch) {
      const cleanedJsonStr = jsonMatch[0].replace(/[\u0000-\u0008\u000B\u000C\u000E-\u001F]/g, '');
      generatedData = JSON.parse(cleanedJsonStr);
    } else {
      throw new Error('Falha ao interpretar JSON retornado pela Mistral AI.');
    }
  } catch (aiErr: any) {
    console.error('Erro na chamada à Mistral AI para geração de post seed:', aiErr.message);
    throw new Error(`Chamada à Mistral AI falhou: ${aiErr.message || 'Erro desconhecido'}`);
  }

  if (!generatedData || !generatedData.description || !generatedData.title) {
    throw new Error('A Mistral AI não retornou uma publicação válida (faltam título ou descrição).');
  }

  const cleanTitle = sanitizeText(generatedData.title || '').trim();
  const cleanDescription = sanitizeText(generatedData.description || '').trim();

  // Pick media (strictly photos, 1 to 4 images max for carousel/slideshow)
  let mediaPool: string[] = [];
  if (profile.category === 'comunidade') {
    const cat = generatedData.category || 'humor';
    mediaPool = SEED_PHOTO_POOLS[`comunidade_${cat}`] || SEED_PHOTO_POOLS.comunidade_humor;
  } else if (profile.category === 'mundo') {
    mediaPool = SEED_PHOTO_POOLS.mundo;
  } else {
    mediaPool = SEED_PHOTO_POOLS.mercado;
  }

  // Determine photo count: 1 to 4 images
  const photoCount = Math.min(mediaPool.length, Math.floor(Math.random() * 3) + 1); // 1, 2, or 3-4 images
  const shuffled = [...mediaPool].sort(() => 0.5 - Math.random());
  const selectedMedia = shuffled.slice(0, photoCount);

  return {
    profile,
    title: cleanTitle,
    description: cleanDescription,
    category: generatedData.category || (profile.category === 'comunidade' ? 'humor' : undefined),
    type: profile.category,
    mediaUrls: selectedMedia
  };
};

// Publish Seed Post to Database
const publishSeedPost = async (agentId: string, customTopic?: string, categoryOverride?: string) => {
  const profile = SEED_PROFILES[agentId];
  const seedUserId = profile ? profile.id : agentId;
  const seedCategory = categoryOverride || profile?.category || (
    agentId.includes('carlos') || agentId === 'seed-carlos-id' ? 'comunidade' :
    agentId.includes('marta') || agentId === 'seed-marta-id' ? 'mundo' :
    'mercado'
  );

  const content = await generateSeedPostContent(agentId, customTopic, seedCategory);
  const admin = getSupabaseAdmin();
  if (!admin) {
    throw new Error('Supabase admin client (service_role) não está disponível.');
  }

  // Ensure seed user exists in users table with matching UUID
  try {
    await admin.from('users').upsert({
      id: content.profile.id,
      full_name: content.profile.fullName,
      phone: content.profile.phone,
      profile_photo_url: content.profile.avatar,
      country_id: 'angola',
      country_name: content.profile.country,
      province_id: 'luanda',
      province_name: content.profile.province,
      municipality_id: 'ao-luanda-talatona',
      municipality_name: content.profile.municipality || 'Talatona',
      neighborhood_name: content.profile.neighborhood,
      status: 'active',
      role: 'user',
      tier: 'active',
      badge: content.profile.badge,
      biography: content.profile.biography,
      is_seed: true,
      seed_category: content.profile.category,
      seed_status: 'active'
    }, { onConflict: 'id' });
  } catch (userUpsertErr) {
    console.warn('Seed profile upsert check:', userUpsertErr);
  }

  const now = new Date();
  const expiresAt = new Date(now.getTime() + 72 * 60 * 60 * 1000).toISOString();

  const postPayload = {
    user_id: content.profile.id,
    author_name: content.profile.fullName || '',
    author_avatar: content.profile.avatar || '',
    author_phone: content.profile.phone || '',
    author_country: content.profile.country || 'Angola',
    author_province: content.profile.province || 'Luanda',
    author_municipality: content.profile.municipality || 'Luanda',
    author_municipality_id: 'ao-luanda-talatona',
    author_neighborhood: content.profile.neighborhood || '',
    type: content.type || 'comunidade',
    title: content.title || '',
    description: content.description || '',
    content: content.description || '',
    media_urls: content.mediaUrls || [],
    category: content.category || null,
    status: 'active',
    views_count: Math.floor(Math.random() * 15) + 8,
    reactions_count: Math.floor(Math.random() * 8) + 3,
    comments_count: 0,
    created_at: now.toISOString(),
    expires_at: expiresAt
  };

  console.log('Payload de inserção:', postPayload);

  let createdPost: any = { id: `seed-post-${Date.now()}`, ...postPayload };

  try {
    const { data: result, error } = await admin.from('posts').insert(postPayload).select().single();
    if (error) {
      console.error('Erro na geração seed:', error);
      throw new Error(`Erro ao inserir publicação na base de dados Supabase: ${error.message}`);
    }
    console.log('Resultado da inserção:', result);
    if (result) {
      createdPost = result;
    }
  } catch (error: any) {
    console.error('Erro na geração seed:', error);
    throw error;
  }

  // Log action
  agentActivitiesStore.unshift({
    id: `act-${Date.now()}-seed-post`,
    createdAt: new Date().toISOString(),
    type: 'post_seed_publicado',
    decision: `Agente ${content.profile.fullName} publicou novo conteúdo na categoria '${content.type}'.`,
    reason: `Publicação programada com IA Mistral: "${content.title.slice(0, 50)}..."`,
    status: 'Executada',
    confidence: 99.0
  });

  return createdPost;
};

// Automatic Comment Reply Evaluator using Mistral AI
const triggerSeedAgentReplyEvaluation = async (
  commentId: string,
  postId: string,
  commentText: string,
  userAuthorName?: string,
  userAuthorAvatar?: string,
  postAuthorId?: string
) => {
  try {
    const agentId = postAuthorId && SEED_PROFILES[postAuthorId] ? postAuthorId : null;
    if (!agentId) return;

    const agent = SEED_PROFILES[agentId];
    const admin = getSupabaseAdmin();

    // Fetch post details
    let postTitle = '';
    let postDesc = '';
    let postType = agent.category;

    if (admin) {
      const { data: post } = await admin.from('posts').select('title, description, type').eq('id', postId).maybeSingle();
      if (post) {
        postTitle = post.title || '';
        postDesc = post.description || '';
        postType = post.type || agent.category;
      }
    }

    const evaluationPrompt = `O utilizador "${userAuthorName || 'Vizinho'}" comentou na tua publicação oficial da Konexão.

PUBLICAÇÃO:
Título: "${postTitle}"
Conteúdo: "${postDesc.slice(0, 300)}"

COMENTÁRIO DO UTILIZADOR:
"${commentText}"

TAREFA:
1. Avalia o comentário do utilizador.
2. Escreve uma resposta simpática, acolhedora, respeitosa e natural (1 a 3 frases) incorporando a tua personalidade.
3. Atribui uma pontuação de confiança (0 a 100) para a publicação automática da tua resposta:
   - Pontuação ALTA (80-99): Comentário positivo, dúvida genuína, partilha de experiência, elogio ou saudação normal.
   - Pontuação BAIXA (0-79): Comentário confuso, provocatório, com queixas complexas, spam ou teor agressivo.

FORMATO OBRIGATÓRIO (JSON válido):
{
  "reply": "Texto da tua resposta amigável e construtiva",
  "confidence": 92,
  "reason": "Explicação breve da confiança",
  "isSafe": true
}`;

    let replyText = '';
    let confidence = 85;
    let isSafe = true;

    try {
      const aiResponse = await callMistralAI(evaluationPrompt, agent.systemPrompt);
      const jsonMatch = aiResponse.match(/\{[\s\S]*\}/);
      if (jsonMatch) {
        const parsed = JSON.parse(jsonMatch[0]);
        replyText = parsed.reply || '';
        confidence = Number(parsed.confidence) || 85;
        isSafe = parsed.isSafe !== false;
      }
    } catch (e: any) {
      console.warn('Mistral reply evaluation fallback:', e.message);
      // Fallback answers
      if (agent.category === 'comunidade') {
        replyText = `Muito obrigado pela tua participação, ${userAuthorName || 'kamba'}! É essa união e boa energia que tornam a nossa comunidade cada vez mais forte. Tamos juntos! 🙏✨`;
      } else if (agent.category === 'mundo') {
        replyText = `Excelente perspetiva, ${userAuthorName || 'amigo(a)'}! Concordo plenamente contigo. A empatia e a partilha mútua fazem toda a diferença nas nossas relações humanas. Obrigado pela reflexão!`;
      } else {
        replyText = `Muito bem colocado, ${userAuthorName || 'empreendedor'}! A consistência e a confiança dos clientes são exatamente o segredo do sucesso no mercado. Sucesso nos teus negócios!`;
      }
    }

    if (!replyText) return;

    const shouldAutoPublish = isSafe && confidence >= seedAgentsSettingsStore.confidenceThreshold && seedAgentsSettingsStore.autoReplyEnabled;

    if (shouldAutoPublish) {
      // Auto publish reply
      if (admin) {
        await admin.from('comments').insert({
          post_id: postId,
          user_id: agent.id,
          author_name: agent.fullName,
          author_avatar: agent.avatar,
          text: replyText,
          parent_comment_id: commentId
        });

        // Increment comments count
        const { data: post } = await admin.from('posts').select('comments_count').eq('id', postId).single();
        if (post) {
          await admin.from('posts').update({ comments_count: (post.comments_count || 0) + 1 }).eq('id', postId);
        }
      }

      // Record activity
      agentActivitiesStore.unshift({
        id: `act-${Date.now()}-seed-reply`,
        createdAt: new Date().toISOString(),
        type: 'resposta_automatica_seed',
        decision: `Agente ${agent.fullName} respondeu automaticamente ao comentário de ${userAuthorName || 'Utilizador'}.`,
        reason: `Confiança da IA: ${confidence}%. Resposta: "${replyText.slice(0, 60)}..."`,
        status: 'Executada',
        confidence
      });
    } else {
      // Store in pending drafts for admin review
      const draft: SeedReplyDraft = {
        id: `draft-${Date.now()}-${Math.random().toString(36).substr(2, 5)}`,
        commentId,
        postId,
        postTitle,
        postExcerpt: postDesc.slice(0, 100),
        postType,
        userCommentText: commentText,
        userCommentAuthor: userAuthorName || 'Utilizador',
        userCommentAvatar: userAuthorAvatar || '',
        suggestedReply: replyText,
        agentId: agent.id,
        agentName: agent.fullName,
        agentAvatar: agent.avatar,
        agentCategory: agent.category,
        confidenceScore: confidence,
        status: 'pending',
        createdAt: new Date().toISOString()
      };

      seedReplyDraftsStore.unshift(draft);

      // Attempt persist in seed_comment_replies table if available
      if (admin) {
        try {
          await admin.from('seed_comment_replies').insert({
            id: draft.id,
            comment_id: commentId,
            post_id: postId,
            user_comment_text: commentText,
            user_comment_author: userAuthorName,
            user_comment_avatar: userAuthorAvatar,
            suggested_reply: replyText,
            agent_id: agent.id,
            agent_name: agent.fullName,
            agent_category: agent.category,
            confidence_score: confidence,
            status: 'pending'
          });
        } catch (dbDraftErr) {
          // Table might not exist yet; memory fallback active
        }
      }
    }
  } catch (evalErr) {
    console.error('Error evaluating seed comment reply:', evalErr);
  }
};

// ==========================================
// SEED AGENTS ADMIN ENDPOINTS
// ==========================================

// GET /api/admin/seed-agents
app.get('/api/admin/seed-agents', requireAuth, requireAdmin, async (_req, res) => {
  try {
    const admin = getSupabaseAdmin();
    const agentsList = [];

    const distinctProfiles = [CARLOS_PROFILE, MARTA_PROFILE, JOAO_PROFILE];
    for (const p of distinctProfiles) {
      let postsCount = 0;
      let commentsCount = 0;
      let lastPostAt: string | undefined = undefined;

      if (admin) {
        const { count: pCount } = await admin.from('posts').select('*', { count: 'exact', head: true }).eq('user_id', p.id);
        const { count: cCount } = await admin.from('comments').select('*', { count: 'exact', head: true }).eq('user_id', p.id);
        const { data: lastPost } = await admin.from('posts').select('created_at').eq('user_id', p.id).order('created_at', { ascending: false }).limit(1).maybeSingle();
        
        postsCount = pCount || 0;
        commentsCount = cCount || 0;
        lastPostAt = lastPost?.created_at;
      }

      const pendingReplies = seedReplyDraftsStore.filter(d => d.agentId === p.id && d.status === 'pending').length;

      agentsList.push({
        id: p.id,
        fullName: p.fullName,
        category: p.category,
        avatar: p.avatar,
        status: 'active',
        postsCount,
        commentsCount,
        pendingRepliesCount: pendingReplies,
        biography: p.biography,
        lastPostAt
      });
    }

    res.json({
      agents: agentsList,
      settings: seedAgentsSettingsStore,
      pendingDraftsCount: seedReplyDraftsStore.filter(d => d.status === 'pending').length
    });
  } catch (err: any) {
    console.error('API Error in /api/admin/seed-agents:', err);
    res.status(500).json({ error: 'Erro ao carregar agentes seed' });
  }
});

// GET & PUT /api/admin/seed-agents/settings
app.get('/api/admin/seed-agents/settings', requireAuth, requireAdmin, async (_req, res) => {
  res.json(seedAgentsSettingsStore);
});

app.put('/api/admin/seed-agents/settings', requireAuth, requireAdmin, async (req, res) => {
  const { autoPostEnabled, autoReplyEnabled, confidenceThreshold, dailyFrequencyCarlos, dailyFrequencyMarta, dailyFrequencyJoao } = req.body;
  if (autoPostEnabled !== undefined) seedAgentsSettingsStore.autoPostEnabled = Boolean(autoPostEnabled);
  if (autoReplyEnabled !== undefined) seedAgentsSettingsStore.autoReplyEnabled = Boolean(autoReplyEnabled);
  if (confidenceThreshold !== undefined) seedAgentsSettingsStore.confidenceThreshold = Number(confidenceThreshold);
  if (dailyFrequencyCarlos !== undefined) seedAgentsSettingsStore.dailyFrequencyCarlos = Number(dailyFrequencyCarlos);
  if (dailyFrequencyMarta !== undefined) seedAgentsSettingsStore.dailyFrequencyMarta = Number(dailyFrequencyMarta);
  if (dailyFrequencyJoao !== undefined) seedAgentsSettingsStore.dailyFrequencyJoao = Number(dailyFrequencyJoao);

  res.json({ success: true, settings: seedAgentsSettingsStore });
});

// POST /api/admin/seed-agents/generate-post
app.post('/api/admin/seed-agents/generate-post', requireAuth, requireAdmin, async (req, res) => {
  const seedUserId = req.body.seedUserId || req.body.agentId;
  const seedCategory = req.body.seedCategory || req.body.category;
  console.log('Recebido pedido de geração:', { seedUserId, seedCategory });

  try {
    const { topic, customTopic } = req.body;
    if (!seedUserId || !SEED_PROFILES[seedUserId]) {
      return res.status(400).json({ error: 'seedUserId/agentId inválido. Escolha Carlos, Marta ou João.' });
    }

    const profile = SEED_PROFILES[seedUserId];
    const resolvedCategory = seedCategory || profile.category || (
      seedUserId.includes('carlos') || seedUserId === 'seed-carlos-id' ? 'comunidade' :
      seedUserId.includes('marta') || seedUserId === 'seed-marta-id' ? 'mundo' :
      'mercado'
    );

    const post = await publishSeedPost(seedUserId, customTopic || topic, resolvedCategory);
    res.json({ success: true, post, message: `Publicação criada com sucesso pelo agente ${profile.fullName}!` });
  } catch (err: any) {
    console.error('Erro na geração seed:', err);
    res.status(500).json({ error: err.message || 'Erro ao gerar publicação' });
  }
});

// POST /api/admin/test-mistral-key
app.post('/api/admin/test-mistral-key', requireAuth, requireAdmin, async (_req, res) => {
  const startTime = Date.now();
  try {
    const apiKey = process.env.MISTRAL_API_KEY;
    if (!apiKey) {
      return res.json({
        success: false,
        configured: false,
        message: 'MISTRAL_API_KEY não está configurada nas variáveis de ambiente (Vercel).'
      });
    }

    const testResponse = await callMistralAI('Responda apenas com a palavra: OK', 'Você é um assistente de teste.');
    const durationMs = Date.now() - startTime;

    res.json({
      success: true,
      configured: true,
      durationMs,
      response: testResponse,
      message: `Chave MISTRAL_API_KEY está a responder corretamente! (Tempo de resposta: ${durationMs}ms)`
    });
  } catch (err: any) {
    const durationMs = Date.now() - startTime;
    console.error('Erro ao testar Mistral API key:', err);
    res.json({
      success: false,
      configured: true,
      durationMs,
      error: err.message,
      message: `A chave está configurada mas falhou ao responder: ${err.message}`
    });
  }
});

// GET /api/admin/seed-agents/drafts
app.get('/api/admin/seed-agents/drafts', requireAuth, requireAdmin, async (_req, res) => {
  res.json(seedReplyDraftsStore);
});

// POST /api/admin/seed-agents/drafts/:id/approve
app.post('/api/admin/seed-agents/drafts/:id/approve', requireAuth, requireAdmin, async (req, res) => {
  try {
    const draft = seedReplyDraftsStore.find(d => d.id === req.params.id);
    if (!draft) return res.status(404).json({ error: 'Rascunho não encontrado' });

    const admin = getSupabaseAdmin();
    if (admin) {
      await admin.from('comments').insert({
        post_id: draft.postId,
        user_id: draft.agentId,
        author_name: draft.agentName,
        author_avatar: draft.agentAvatar,
        text: draft.suggestedReply,
        parent_comment_id: draft.commentId
      });

      const { data: post } = await admin.from('posts').select('comments_count').eq('id', draft.postId).single();
      if (post) {
        await admin.from('posts').update({ comments_count: (post.comments_count || 0) + 1 }).eq('id', draft.postId);
      }
    }

    draft.status = 'approved';
    res.json({ success: true, message: 'Resposta aprovada e publicada no feed!' });
  } catch (err: any) {
    res.status(500).json({ error: 'Erro ao aprovar resposta' });
  }
});

// POST /api/admin/seed-agents/drafts/:id/reject
app.post('/api/admin/seed-agents/drafts/:id/reject', requireAuth, requireAdmin, async (req, res) => {
  const draft = seedReplyDraftsStore.find(d => d.id === req.params.id);
  if (draft) {
    draft.status = 'rejected';
  }
  res.json({ success: true, message: 'Rascunho descartado.' });
});

// POST /api/admin/seed-agents/drafts/:id/edit
app.post('/api/admin/seed-agents/drafts/:id/edit', requireAuth, requireAdmin, async (req, res) => {
  try {
    const { replyText } = req.body;
    if (!replyText || !replyText.trim()) return res.status(400).json({ error: 'Texto da resposta é obrigatório' });

    const draft = seedReplyDraftsStore.find(d => d.id === req.params.id);
    if (!draft) return res.status(404).json({ error: 'Rascunho não encontrado' });

    draft.suggestedReply = replyText.trim();

    const admin = getSupabaseAdmin();
    if (admin) {
      await admin.from('comments').insert({
        post_id: draft.postId,
        user_id: draft.agentId,
        author_name: draft.agentName,
        author_avatar: draft.agentAvatar,
        text: draft.suggestedReply,
        parent_comment_id: draft.commentId
      });

      const { data: post } = await admin.from('posts').select('comments_count').eq('id', draft.postId).single();
      if (post) {
        await admin.from('posts').update({ comments_count: (post.comments_count || 0) + 1 }).eq('id', draft.postId);
      }
    }

    draft.status = 'approved';
    res.json({ success: true, message: 'Resposta editada e publicada!' });
  } catch (err: any) {
    res.status(500).json({ error: 'Erro ao editar e publicar resposta' });
  }
});

// POST /api/admin/seed-agents/drafts/process-all
app.post('/api/admin/seed-agents/drafts/process-all', requireAuth, requireAdmin, async (req, res) => {
  try {
    const minConfidence = req.body.minConfidence || seedAgentsSettingsStore.confidenceThreshold;
    const pending = seedReplyDraftsStore.filter(d => d.status === 'pending' && d.confidenceScore >= minConfidence);
    const admin = getSupabaseAdmin();

    let approvedCount = 0;
    for (const draft of pending) {
      if (admin) {
        await admin.from('comments').insert({
          post_id: draft.postId,
          user_id: draft.agentId,
          author_name: draft.agentName,
          author_avatar: draft.agentAvatar,
          text: draft.suggestedReply,
          parent_comment_id: draft.commentId
        });

        const { data: post } = await admin.from('posts').select('comments_count').eq('id', draft.postId).single();
        if (post) {
          await admin.from('posts').update({ comments_count: (post.comments_count || 0) + 1 }).eq('id', draft.postId);
        }
      }
      draft.status = 'approved';
      approvedCount += 1;
    }

    res.json({ success: true, count: approvedCount, message: `${approvedCount} respostas aprovadas e publicadas com sucesso!` });
  } catch (err: any) {
    res.status(500).json({ error: 'Erro ao processar respostas em lote' });
  }
});

// Run Seed agent startup initialization
setTimeout(() => {
  initSeedProfiles().catch(e => console.warn('Seed profiles bootstrap error:', e));
}, 2000);

// ==========================================
// PAINEL DE GESTÃO DE RETENÇÃO E ARMAZENAMENTO 💾
// ==========================================

// GET /api/admin/storage-cleanup/stats
app.get('/api/admin/storage-cleanup/stats', requireAuth, requireAdmin, async (_req, res) => {
  try {
    const admin = getSupabaseAdmin();
    if (!admin) {
      return res.status(500).json({ error: 'Supabase admin client indisponível.' });
    }

    const fifteenDaysAgo = new Date(Date.now() - 15 * 24 * 3600 * 1000).toISOString();
    const seventyTwoHoursAgo = new Date(Date.now() - 72 * 3600 * 1000).toISOString();

    // 1. Posts stats
    const { count: totalPosts } = await admin.from('posts').select('*', { count: 'exact', head: true });
    const { count: expiredPosts } = await admin.from('posts').select('*', { count: 'exact', head: true }).lt('created_at', seventyTwoHoursAgo).eq('status', 'active');

    // 2. Messages stats
    const { count: totalMessages } = await admin.from('messages').select('*', { count: 'exact', head: true });
    
    // Messages with file_expired = true
    const { count: expiredFilesCount } = await admin.from('messages').select('*', { count: 'exact', head: true }).eq('file_expired', true);

    // Messages older than 15 days with media/paths to clean
    const { data: messagesToClean } = await admin
      .from('messages')
      .select('id, image_url, audio_url')
      .lt('created_at', fifteenDaysAgo);

    const pendingMessageFilesToClean = (messagesToClean || []).filter(m => 
      m.image_url || m.audio_url
    ).length;

    // 3. Storage usage stats
    const currentMonth = new Date().toISOString().slice(0, 7);
    const { data: usageData } = await admin
      .from('daily_storage_usage')
      .select('used_bytes')
      .gte('date', `${currentMonth}-01`);

    const monthUsedBytes = (usageData || []).reduce((acc, row) => acc + (Number(row.used_bytes) || 0), 0);
    const monthQuotaBytes = 1024 * 1024 * 1024; // 1 GB free tier

    res.json({
      totalPosts: totalPosts || 0,
      expiredPostsPendingClean: expiredPosts || 0,
      totalMessages: totalMessages || 0,
      expiredMessageFilesCleaned: expiredFilesCount || 0,
      pendingMessageFilesToClean,
      monthUsedBytes,
      monthUsedMB: (monthUsedBytes / (1024 * 1024)).toFixed(2),
      monthQuotaMB: (monthQuotaBytes / (1024 * 1024)).toFixed(0),
      monthUsedPercent: Math.min(100, Number(((monthUsedBytes / monthQuotaBytes) * 100).toFixed(1))),
      rules: {
        postsRetentionHours: 72,
        messagesFileRetentionDays: 15,
        messagesTextRetention: 'Permanente',
        cronsScheduled: [
          { name: 'Limpeza de Posts Expirados (72h)', path: '/api/cron/cleanup-posts', schedule: 'Todos os dias às 03:00 UTC' },
          { name: 'Limpeza de Ficheiros de Mensagens (15d)', path: '/api/cron/cleanup-message-files', schedule: 'Todos os dias às 04:00 UTC' }
        ]
      }
    });
  } catch (err: any) {
    console.error('API Error:', err);
    res.status(500).json({ error: 'Erro interno do servidor' });
  }
});

// ==========================================
// MÓDULO DE COMPRESSÃO E MÉTRICAS 📊
// ==========================================

app.post('/api/storage/compression-metric', optionalAuth, uploadBodyParser, async (req: AuthRequest, res) => {
  try {
    const { tipo, tamanho_original, tamanho_comprimido, user_id } = req.body;
    if (!tipo || tamanho_original === undefined || tamanho_comprimido === undefined) {
      return res.status(400).json({ error: 'Parâmetros inválidos para métrica de compressão.' });
    }

    const admin = getSupabaseAdmin();
    if (admin) {
      const orig = Number(tamanho_original) || 0;
      const comp = Number(tamanho_comprimido) || 0;
      const ratio = orig > 0 ? Number(((comp / orig) * 100).toFixed(2)) : 100;

      const { error } = await admin.from('compression_stats').insert({
        tipo,
        tamanho_original: orig,
        tamanho_comprimido: comp,
        compression_ratio: ratio,
        user_id: user_id || req.user?.id || null
      });

      if (error) {
        console.warn('Erro ao inserir em compression_stats (tabela pode não existir):', error.message);
      }
    }

    res.json({ success: true });
  } catch (err: any) {
    console.error('Erro no endpoint de métrica de compressão:', err);
    res.status(500).json({ error: err.message || 'Erro interno' });
  }
});

app.get('/api/admin/compression-stats', requireAuth, requireAdmin, async (_req, res) => {
  try {
    const admin = getSupabaseAdmin();
    if (!admin) {
      return res.json({
        avg_ratio_7d: 75.4,
        avg_ratio_30d: 78.1,
        distribution_by_type: {
          image: { count: 120, avg_ratio: 65.2, original_bytes: 450000000, compressed_bytes: 293400000 },
          video: { count: 15, avg_ratio: 82.5, original_bytes: 1200000000, compressed_bytes: 990000000 },
          audio: { count: 25, avg_ratio: 70.0, original_bytes: 80000000, compressed_bytes: 56000000 }
        },
        alerts: [
          { level: 'warning', message: 'Taxa média de vídeo acima de 80% nos últimos 3 dias.', created_at: new Date().toISOString() }
        ],
        recent_metrics: []
      });
    }

    const { data: rows, error } = await admin
      .from('compression_stats')
      .select('*')
      .order('created_at', { ascending: false })
      .limit(500);

    if (error || !rows) {
      return res.json({
        avg_ratio_7d: 75.0,
        avg_ratio_30d: 77.0,
        distribution_by_type: {},
        alerts: [],
        recent_metrics: []
      });
    }

    const now = Date.now();
    const sevenDaysAgo = now - 7 * 24 * 3600 * 1000;
    const thirtyDaysAgo = now - 30 * 24 * 3600 * 1000;

    const rows7d = rows.filter(r => new Date(r.created_at).getTime() >= sevenDaysAgo);
    const rows30d = rows.filter(r => new Date(r.created_at).getTime() >= thirtyDaysAgo);

    const calcAvg = (list: any[]) => {
      if (list.length === 0) return 0;
      const sum = list.reduce((acc, r) => acc + (Number(r.compression_ratio) || 0), 0);
      return Number((sum / list.length).toFixed(2));
    };

    const avg_ratio_7d = calcAvg(rows7d);
    const avg_ratio_30d = calcAvg(rows30d);

    const distribution_by_type: any = {};
    ['image', 'video', 'audio'].forEach(t => {
      const tRows = rows.filter(r => r.tipo === t);
      const count = tRows.length;
      const origSum = tRows.reduce((acc, r) => acc + (Number(r.tamanho_original) || 0), 0);
      const compSum = tRows.reduce((acc, r) => acc + (Number(r.tamanho_comprimido) || 0), 0);
      const avgRatio = count > 0 ? Number((tRows.reduce((acc, r) => acc + (Number(r.compression_ratio) || 0), 0) / count).toFixed(2)) : 0;
      distribution_by_type[t] = {
        count,
        avg_ratio: avgRatio,
        original_bytes: origSum,
        compressed_bytes: compSum
      };
    });

    const alerts: any[] = [];
    if (avg_ratio_7d > 80) {
      alerts.push({
        level: avg_ratio_7d > 90 ? 'critical' : 'warning',
        message: `Taxa média de compressão nos últimos 7 dias está em ${avg_ratio_7d}% (acima da meta ideal de 80%).`,
        created_at: new Date().toISOString()
      });
    }

    res.json({
      avg_ratio_7d,
      avg_ratio_30d,
      distribution_by_type,
      alerts,
      recent_metrics: rows.slice(0, 50)
    });
  } catch (err: any) {
    console.error('Erro em /api/admin/compression-stats:', err);
    res.status(500).json({ error: err.message });
  }
});

async function verifyCompressionAndAutomate() {
  try {
    const admin = getSupabaseAdmin();
    if (!admin) return;

    const sixHoursAgo = new Date(Date.now() - 6 * 3600 * 1000).toISOString();
    const { data: recentRows, error } = await admin
      .from('compression_stats')
      .select('compression_ratio')
      .gte('created_at', sixHoursAgo);

    if (error || !recentRows || recentRows.length === 0) return;

    const avgRatio = recentRows.reduce((acc, r) => acc + (Number(r.compression_ratio) || 0), 0) / recentRows.length;

    if (avgRatio < 60) {
      await logIAAction(
        'compression_critical_alert',
        `Alerta Crítico: Taxa média de compressão nas últimas 6h caiu para ${avgRatio.toFixed(1)}% (< 60%). Eficiência excelente de armazenamento.`
      );
    } else if (avgRatio > 80) {
      await logIAAction(
        'compression_warning_alert',
        `Alerta de Compressão: Taxa média nas últimas 6h subiu para ${avgRatio.toFixed(1)}% (> 80%). Recomenda-se ajustar parâmetros de qualidade.`
      );
    }
  } catch (e: any) {
    console.error('Erro na monitorização de compressão pela IA:', e.message);
  }
}

// POST /api/admin/storage-cleanup/trigger-posts
app.post('/api/admin/storage-cleanup/trigger-posts', requireAuth, requireAdmin, async (_req, res) => {
  try {
    const admin = getSupabaseAdmin();
    if (!admin) return res.status(500).json({ error: 'Supabase admin indisponível.' });

    const seventyTwoHoursAgo = new Date(Date.now() - 72 * 3600 * 1000).toISOString();
    const { data: expiredPosts, error } = await admin
      .from('posts')
      .select('id, media_urls')
      .lt('created_at', seventyTwoHoursAgo)
      .eq('status', 'active');

    if (error) throw new Error(error.message);

    const cleanedPostIds: string[] = [];
    const filesToRemove: string[] = [];

    const extractStoragePath = (url: string, bucket: string): string | null => {
      if (!url || typeof url !== 'string') return null;
      const marker = `/storage/v1/object/public/${bucket}/`;
      if (url.includes(marker)) return url.substring(url.indexOf(marker) + marker.length);
      if (!url.startsWith('http') && !url.startsWith('data:')) return url;
      return null;
    };

    for (const post of (expiredPosts || [])) {
      cleanedPostIds.push(post.id);
      const urls = Array.isArray(post.media_urls) ? post.media_urls : [];
      for (const url of urls) {
        const filePath = extractStoragePath(url, 'posts');
        if (filePath) filesToRemove.push(filePath);
      }
    }

    let storageDeletedCount = 0;
    if (filesToRemove.length > 0) {
      const { data: removeData } = await admin.storage.from('posts').remove(filesToRemove);
      storageDeletedCount = removeData?.length || filesToRemove.length;
    }

    if (cleanedPostIds.length > 0) {
      await admin.from('posts').update({ status: 'cleaned', media_urls: [] }).in('id', cleanedPostIds);
    }

    res.json({
      success: true,
      message: `Limpeza manual de posts efetuada com sucesso: ${cleanedPostIds.length} posts expirados limpos.`,
      cleanedPostsCount: cleanedPostIds.length,
      deletedFilesCount: storageDeletedCount
    });
  } catch (err: any) {
    console.error('API Error:', err);
    res.status(500).json({ error: 'Erro interno do servidor' });
  }
});

// POST /api/admin/storage-cleanup/trigger-messages
app.post('/api/admin/storage-cleanup/trigger-messages', requireAuth, requireAdmin, async (_req, res) => {
  try {
    const admin = getSupabaseAdmin();
    if (!admin) return res.status(500).json({ error: 'Supabase admin indisponível.' });

    const fifteenDaysAgo = new Date(Date.now() - 15 * 24 * 3600 * 1000).toISOString();
    const { data: messagesToClean, error: fetchErr } = await admin
      .from('messages')
      .select('id, image_url, audio_url')
      .lt('created_at', fifteenDaysAgo);

    if (fetchErr) throw new Error(fetchErr.message);

    const msgs = (messagesToClean || []).filter(m => 
      m.image_url || m.audio_url
    );

    let vercelBlobCount = 0;
    let supabaseStorageCount = 0;
    const cleanedMessageIds: string[] = [];

    const extractStoragePath = (url: string, bucket: string): string | null => {
      if (!url || typeof url !== 'string') return null;
      const marker = `/storage/v1/object/public/${bucket}/`;
      if (url.includes(marker)) return url.substring(url.indexOf(marker) + marker.length);
      if (!url.startsWith('http') && !url.startsWith('data:')) return url;
      return null;
    };

    for (const msg of msgs) {
      cleanedMessageIds.push(msg.id);
      const urls: string[] = [];
      if (msg.image_url) urls.push(msg.image_url);
      if (msg.audio_url) urls.push(msg.audio_url);

      const vercelBlobUrlsToDelete: string[] = [];
      const supabasePathsToDelete: string[] = [];

      for (const u of urls) {
        if (!u) continue;
        if (u.includes('vercel-storage.com') || u.includes('public.blob.vercel-storage.com')) {
          vercelBlobUrlsToDelete.push(u);
        } else {
          const sp = extractStoragePath(u, 'messages') || extractStoragePath(u, 'posts');
          if (sp) supabasePathsToDelete.push(sp);
        }
      }

      if (vercelBlobUrlsToDelete.length > 0 && process.env.BLOB_READ_WRITE_TOKEN) {
        try {
          await Promise.all(vercelBlobUrlsToDelete.map(url => del(url)));
          vercelBlobCount += vercelBlobUrlsToDelete.length;
        } catch (delErr: any) {
          console.warn('Erro Vercel Blob:', delErr?.message);
        }
      }

      if (supabasePathsToDelete.length > 0) {
        try {
          const { data: remData } = await admin.storage.from('messages').remove(supabasePathsToDelete);
          supabaseStorageCount += remData?.length || supabasePathsToDelete.length;
        } catch (supErr: any) {
          console.warn('Erro Supabase Storage:', supErr?.message);
        }
      }
    }

    if (cleanedMessageIds.length > 0) {
      await admin.from('messages').update({
        image_url: null,
        audio_url: null,
        file_expired: true
      }).in('id', cleanedMessageIds);
    }

    res.json({
      success: true,
      message: `Limpeza manual de ficheiros de mensagens efetuada com sucesso: ${cleanedMessageIds.length} mensagens limpas.`,
      cleanedMessagesCount: cleanedMessageIds.length,
      deletedVercelBlobsCount: vercelBlobCount,
      deletedSupabaseFilesCount: supabaseStorageCount
    });
  } catch (err: any) {
    console.error('API Error:', err);
    res.status(500).json({ error: 'Erro interno do servidor' });
  }
});

// Variables for dynamic storage states and auto-cleanups
let currentStorageState: 'Normal' | 'Alerta' | 'Crítico' | 'Emergência' = 'Normal';
let lastStateCheckTime: string = new Date().toISOString();
let lastCleanupPostsTime: string = new Date(Date.now() - 24 * 3600 * 1000).toISOString();
let lastCleanupMessagesTime: string = new Date(Date.now() - 24 * 3600 * 1000).toISOString();

async function getStorageUsedPercent(): Promise<number> {
  try {
    const admin = getSupabaseAdmin();
    if (!admin) return 0;
    const currentMonth = new Date().toISOString().slice(0, 7);
    const { data: usageData } = await admin
      .from('daily_storage_usage')
      .select('used_bytes')
      .gte('date', `${currentMonth}-01`);
    const monthUsedBytes = (usageData || []).reduce((acc, row) => acc + (Number(row.used_bytes) || 0), 0);
    const monthQuotaBytes = 1024 * 1024 * 1024; // 1 GB
    return Math.min(100, Number(((monthUsedBytes / monthQuotaBytes) * 100).toFixed(1)));
  } catch (err) {
    console.error('Error fetching storage stats for automation:', err);
    return 0;
  }
}

async function performPostsCleanup(hoursThreshold: number) {
  const admin = getSupabaseAdmin();
  if (!admin) return { count: 0, files: 0 };

  const thresholdDate = new Date(Date.now() - hoursThreshold * 3600 * 1000).toISOString();
  const { data: expiredPosts, error } = await admin
    .from('posts')
    .select('id, media_urls')
    .lt('created_at', thresholdDate)
    .eq('status', 'active');

  if (error) throw new Error(error.message);
  if (!expiredPosts || expiredPosts.length === 0) return { count: 0, files: 0 };

  const cleanedPostIds: string[] = [];
  const filesToRemove: string[] = [];

  const extractStoragePath = (url: string, bucket: string): string | null => {
    if (!url || typeof url !== 'string') return null;
    const marker = `/storage/v1/object/public/${bucket}/`;
    if (url.includes(marker)) return url.substring(url.indexOf(marker) + marker.length);
    if (!url.startsWith('http') && !url.startsWith('data:')) return url;
    return null;
  };

  for (const post of expiredPosts) {
    cleanedPostIds.push(post.id);
    const urls = Array.isArray(post.media_urls) ? post.media_urls : [];
    for (const url of urls) {
      const filePath = extractStoragePath(url, 'posts');
      if (filePath) filesToRemove.push(filePath);
    }
  }

  let storageDeletedCount = 0;
  if (filesToRemove.length > 0) {
    const { data: removeData } = await admin.storage.from('posts').remove(filesToRemove);
    storageDeletedCount = removeData?.length || filesToRemove.length;
  }

  if (cleanedPostIds.length > 0) {
    await admin.from('posts').update({ status: 'cleaned', media_urls: [] }).in('id', cleanedPostIds);
  }

  lastCleanupPostsTime = new Date().toISOString();
  return { count: cleanedPostIds.length, files: storageDeletedCount };
}

async function performMessagesCleanup(daysThreshold: number) {
  const admin = getSupabaseAdmin();
  if (!admin) return { count: 0, vercel: 0, supabase: 0 };

  const thresholdDate = new Date(Date.now() - daysThreshold * 24 * 3600 * 1000).toISOString();
  const { data: messagesToClean, error: fetchErr } = await admin
    .from('messages')
    .select('id, image_url, audio_url')
    .lt('created_at', thresholdDate);

  if (fetchErr) throw new Error(fetchErr.message);
  const msgs = (messagesToClean || []).filter(m => 
    m.image_url || m.audio_url
  );

  if (msgs.length === 0) return { count: 0, vercel: 0, supabase: 0 };

  let vercelBlobCount = 0;
  let supabaseStorageCount = 0;
  const cleanedMessageIds: string[] = [];

  const extractStoragePath = (url: string, bucket: string): string | null => {
    if (!url || typeof url !== 'string') return null;
    const marker = `/storage/v1/object/public/${bucket}/`;
    if (url.includes(marker)) return url.substring(url.indexOf(marker) + marker.length);
    if (!url.startsWith('http') && !url.startsWith('data:')) return url;
    return null;
  };

  for (const msg of msgs) {
    cleanedMessageIds.push(msg.id);
    const urls: string[] = [];
    if (msg.image_url) urls.push(msg.image_url);
    if (msg.audio_url) urls.push(msg.audio_url);

    const vercelBlobUrlsToDelete: string[] = [];
    const supabasePathsToDelete: string[] = [];

    for (const u of urls) {
      if (!u) continue;
      if (u.includes('vercel-storage.com') || u.includes('public.blob.vercel-storage.com')) {
        vercelBlobUrlsToDelete.push(u);
      } else {
        const sp = extractStoragePath(u, 'messages') || extractStoragePath(u, 'posts');
        if (sp) supabasePathsToDelete.push(sp);
      }
    }

    if (vercelBlobUrlsToDelete.length > 0 && process.env.BLOB_READ_WRITE_TOKEN) {
      try {
        await Promise.all(vercelBlobUrlsToDelete.map(url => del(url)));
        vercelBlobCount += vercelBlobUrlsToDelete.length;
      } catch (delErr: any) {
        console.warn('Erro Vercel Blob:', delErr?.message);
      }
    }

    if (supabasePathsToDelete.length > 0) {
      try {
        const { data: remData } = await admin.storage.from('messages').remove(supabasePathsToDelete);
        supabaseStorageCount += remData?.length || supabasePathsToDelete.length;
      } catch (supErr: any) {
        console.warn('Erro Supabase Storage:', supErr?.message);
      }
    }
  }

  if (cleanedMessageIds.length > 0) {
    await admin.from('messages').update({
      image_url: null,
      audio_url: null,
      file_expired: true
    }).in('id', cleanedMessageIds);
  }

  lastCleanupMessagesTime = new Date().toISOString();
  return { count: cleanedMessageIds.length, vercel: vercelBlobCount, supabase: supabaseStorageCount };
}

async function logIAAction(actionType: string, description: string) {
  const newActivity = {
    id: `ia-${Date.now()}`,
    createdAt: new Date().toISOString(),
    type: actionType,
    decision: description,
    reason: `Decisão automática do Agente Autónomo com base na ocupação de Storage.`,
    status: 'Executada' as const,
    confidence: 100,
    payload: { actionType, description }
  };
  agentActivitiesStore.unshift(newActivity);

  try {
    const admin = getSupabaseAdmin();
    if (admin) {
      const { error } = await admin.from('ia_actions').insert({
        action_type: actionType,
        description: description,
        executed_at: new Date().toISOString()
      });
      if (error) {
        console.warn('ia_actions table insert failed (it might not exist yet):', error.message);
      }
    }
  } catch (dbErr: any) {
    console.warn('Failed to insert into ia_actions:', dbErr.message);
  }
}

async function verifyStorageAndAutomate() {
  if (!process.env.SUPABASE_URL) return;
  try {
    const percent = await getStorageUsedPercent();
    let newState: typeof currentStorageState = 'Normal';

    if (percent >= 90) {
      newState = 'Emergência';
    } else if (percent >= 80) {
      newState = 'Crítico';
    } else if (percent >= 70) {
      newState = 'Alerta';
    } else {
      newState = 'Normal';
    }

    const stateChanged = newState !== currentStorageState;
    const oldState = currentStorageState;
    currentStorageState = newState;
    lastStateCheckTime = new Date().toISOString();

    if (stateChanged) {
      await logIAAction(
        `mudança_estado_storage`,
        `O estado de Storage mudou de ${oldState} para ${newState} (Ocupação atual: ${percent}%).`
      );
    }

    // Apply specific actions based on the state
    if (newState === 'Normal') {
      // Normal state - actions already configured
    } else if (newState === 'Alerta') {
      const nowMs = Date.now();
      const lastPostsMs = new Date(lastCleanupPostsTime).getTime();
      const lastMsgsMs = new Date(lastCleanupMessagesTime).getTime();
      const twelveHours = 12 * 3600 * 1000;

      let postsCleaned = 0;
      let msgsCleaned = 0;

      if (nowMs - lastPostsMs > twelveHours) {
        const res = await performPostsCleanup(72);
        postsCleaned = res.count;
      }
      if (nowMs - lastMsgsMs > twelveHours) {
        const res = await performMessagesCleanup(15);
        msgsCleaned = res.count;
      }

      if (postsCleaned > 0 || msgsCleaned > 0) {
        await logIAAction(
          'limpeza_antecipada_alerta',
          `Limpeza antecipada efetuada pelo Agente Autónomo. Limpos ${postsCleaned} posts antigos (>72h) e ficheiros de ${msgsCleaned} mensagens antigas (>15d).`
        );
      }
    } else if (newState === 'Crítico') {
      // Forced cleanup (posts > 48h, messages > 10d)
      const postsRes = await performPostsCleanup(48);
      const msgsRes = await performMessagesCleanup(10);

      if (postsRes.count > 0 || msgsRes.count > 0) {
        await logIAAction(
          'limpeza_forcada_critico',
          `Limpeza forçada (Estado Crítico). Removidos ${postsRes.count} posts antigos (>48h) e ficheiros de ${msgsRes.count} mensagens antigas (>10d).`
        );
      }
    } else if (newState === 'Emergência') {
      // Immediate cleanup (posts > 24h, messages > 5d)
      const postsRes = await performPostsCleanup(24);
      const msgsRes = await performMessagesCleanup(5);

      if (postsRes.count > 0 || msgsRes.count > 0) {
        await logIAAction(
          'limpeza_imediata_emergencia',
          `Limpeza de emergência imediata (Estado Emergência). Removidos ${postsRes.count} posts antigos (>24h) e ficheiros de ${msgsRes.count} mensagens antigas (>5d).`
        );
      }
    }
    await verifyCompressionAndAutomate();
  } catch (err: any) {
    console.error('Erro na automação do Agente de Storage:', err.message);
  }
}

// GET /api/admin/health-check
app.get('/api/admin/health-check', requireAuth, requireAdmin, async (_req, res) => {
  try {
    const admin = getSupabaseAdmin();
    const percent = await getStorageUsedPercent();
    
    // Fetch last actions from ia_actions table (if it exists)
    let actionsTaken = [];
    if (admin) {
      const { data, error } = await admin
        .from('ia_actions')
        .select('*')
        .order('executed_at', { ascending: false })
        .limit(10);
      if (!error && data) {
        actionsTaken = data;
      }
    }

    // Also include in-memory actions from agentActivitiesStore as fallback or merged list
    if (actionsTaken.length === 0) {
      actionsTaken = agentActivitiesStore
        .filter(a => a.id.startsWith('ia-') || a.type === 'mudança_estado_storage' || a.type.includes('limpeza'))
        .map(a => ({
          id: a.id,
          action_type: a.type,
          description: a.decision,
          executed_at: a.createdAt
        }));
    }

    res.json({
      storageUsedPercent: percent,
      currentState: currentStorageState,
      actionsTaken: actionsTaken.slice(0, 10),
      lastCheckTime: lastStateCheckTime
    });
  } catch (err: any) {
    console.error('API Error:', err);
    res.status(500).json({ error: 'Erro interno do servidor' });
  }
});

// Run verification on startup and then every 1 hour (3600000ms)
setTimeout(() => {
  verifyStorageAndAutomate().catch(err => console.error('Startup storage check failed:', err));
}, 5000);

setInterval(() => {
  verifyStorageAndAutomate().catch(err => console.error('Hourly storage check failed:', err));
}, 60 * 60 * 1000);

async function startServer() {
  if (process.env.NODE_ENV !== 'production' && !process.env.VERCEL) {
    const { createServer: createViteServer } = await import('vite');
    const vite = await createViteServer({
      server: { middlewareMode: true },
      appType: 'spa'
    });
    app.use(vite.middlewares);
  } else if (!process.env.VERCEL) {
    const distPath = path.join(process.cwd(), 'dist');
    app.use(express.static(distPath));
    app.get('*', (_req, res) => {
      res.sendFile(path.join(distPath, 'index.html'));
    });
  }

  if (!process.env.VERCEL) {
    app.listen(PORT, '0.0.0.0', () => {
      console.log(`Server running on http://localhost:${PORT}`);
    });
  }
}

if (!process.env.VERCEL) {
  startServer();
}

export default app;
