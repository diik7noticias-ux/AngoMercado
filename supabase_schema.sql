-- ==============================================================================
-- ANGO-MERCADO & KONEXÃO: COMPLETE SUPABASE SQL SCHEMA
-- Includes Users (Base, Verificado, Empresa tiers), Posts (Sell & Wanted),
-- Messages, Seed Agents, Referral System, Wallet (DT), and Wellbeing Metrics.
-- ==============================================================================

-- 1. EXTENSIONS
CREATE EXTENSION IF NOT EXISTS "uuid-ossp";

-- 2. USERS TABLE
CREATE TABLE IF NOT EXISTS public.users (
  id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
  full_name TEXT NOT NULL,
  phone TEXT UNIQUE NOT NULL,
  pin_hash TEXT NOT NULL,
  security_answer_hash TEXT NOT NULL,
  birthday DATE,
  gender TEXT,
  marital_status TEXT,
  profile_photo_url TEXT,
  country_id TEXT DEFAULT 'angola',
  country_name TEXT DEFAULT 'Angola',
  province_id TEXT DEFAULT 'luanda',
  province_name TEXT DEFAULT 'Luanda',
  municipality_id TEXT DEFAULT 'luanda',
  municipality_name TEXT DEFAULT 'Luanda',
  neighborhood_name TEXT DEFAULT 'Central',
  status TEXT DEFAULT 'active',
  role TEXT DEFAULT 'user',
  tier TEXT DEFAULT 'base', -- 'base', 'verificado', 'empresa'
  badge TEXT,
  biography TEXT,
  wallet_balance NUMERIC(12, 2) DEFAULT 0.00,
  referral_code TEXT UNIQUE,
  referred_by TEXT,
  is_seed BOOLEAN DEFAULT FALSE,
  seed_category TEXT,
  seed_status TEXT DEFAULT 'active',
  theme TEXT DEFAULT 'light',
  locale TEXT DEFAULT 'Português',
  platform_background TEXT,
  chat_background_type TEXT,
  chat_background_value TEXT,
  created_at TIMESTAMPTZ DEFAULT NOW(),
  updated_at TIMESTAMPTZ DEFAULT NOW()
);

-- 3. POSTS TABLE (Mundo, Comunidade, Mercado with Sell & Wanted)
CREATE TABLE IF NOT EXISTS public.posts (
  id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
  user_id UUID REFERENCES public.users(id) ON DELETE CASCADE,
  author_name TEXT NOT NULL,
  author_avatar TEXT,
  author_phone TEXT,
  author_country TEXT,
  author_province TEXT,
  author_municipality TEXT,
  author_neighborhood TEXT,
  type TEXT NOT NULL, -- 'mundo', 'comunidade', 'mercado'
  post_mode TEXT DEFAULT 'sell', -- 'sell' (Publicar Anúncio) or 'wanted' (O que Procuras)
  category TEXT, -- 'humor', 'debate', 'alerta' for comunidade
  title TEXT,
  description TEXT NOT NULL,
  media_urls JSONB DEFAULT '[]'::jsonb,
  media_seeds JSONB DEFAULT '[]'::jsonb,
  is_video BOOLEAN DEFAULT FALSE,
  bg_music_url TEXT,
  bg_music_title TEXT,
  -- Market specific
  price NUMERIC(12, 2),
  currency TEXT DEFAULT 'Kz',
  condition TEXT, -- 'Novo', 'Usado', 'Antigo'
  negotiable BOOLEAN DEFAULT FALSE,
  category_id TEXT,
  category_name TEXT,
  -- Stats
  views_count INTEGER DEFAULT 0,
  reactions_count INTEGER DEFAULT 0,
  comments_count INTEGER DEFAULT 0,
  reactions JSONB DEFAULT '{}'::jsonb,
  is_featured BOOLEAN DEFAULT FALSE,
  featured_until TIMESTAMPTZ,
  is_seed BOOLEAN DEFAULT FALSE,
  status TEXT DEFAULT 'active',
  expires_at TIMESTAMPTZ DEFAULT (NOW() + INTERVAL '72 hours'),
  created_at TIMESTAMPTZ DEFAULT NOW()
);

-- 4. CONVERSATIONS TABLE
CREATE TABLE IF NOT EXISTS public.conversations (
  id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
  type TEXT DEFAULT 'direct', -- 'direct', 'market', 'community'
  participant_ids JSONB DEFAULT '[]'::jsonb,
  participant_names JSONB DEFAULT '{}'::jsonb,
  participant_avatars JSONB DEFAULT '{}'::jsonb,
  participant_phones JSONB DEFAULT '{}'::jsonb,
  last_message_text TEXT,
  last_message_time TIMESTAMPTZ DEFAULT NOW(),
  created_at TIMESTAMPTZ DEFAULT NOW()
);

-- 5. MESSAGES TABLE (Text-only negotiation policy, 15-day retention)
CREATE TABLE IF NOT EXISTS public.messages (
  id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
  conversation_id UUID REFERENCES public.conversations(id) ON DELETE CASCADE,
  sender_id UUID REFERENCES public.users(id) ON DELETE CASCADE,
  sender_name TEXT NOT NULL,
  text TEXT,
  image_url TEXT,
  audio_url TEXT,
  media_seeds JSONB DEFAULT '[]'::jsonb,
  is_edited BOOLEAN DEFAULT FALSE,
  reactions JSONB DEFAULT '{}'::jsonb,
  file_expired BOOLEAN DEFAULT FALSE,
  created_at TIMESTAMPTZ DEFAULT NOW()
);

-- 6. COMMENTS TABLE
CREATE TABLE IF NOT EXISTS public.comments (
  id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
  post_id UUID REFERENCES public.posts(id) ON DELETE CASCADE,
  user_id UUID REFERENCES public.users(id) ON DELETE CASCADE,
  author_name TEXT NOT NULL,
  author_avatar TEXT,
  content TEXT NOT NULL,
  reactions JSONB DEFAULT '{}'::jsonb,
  created_at TIMESTAMPTZ DEFAULT NOW()
);

-- 7. REFERRAL CLAIMS TABLE
CREATE TABLE IF NOT EXISTS public.referral_claims (
  id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
  referrer_id UUID REFERENCES public.users(id),
  referred_id UUID REFERENCES public.users(id),
  bonus_amount NUMERIC(10, 2) DEFAULT 100.00,
  created_at TIMESTAMPTZ DEFAULT NOW()
);

-- 8. AI ACTIONS & COMPRESSION STATS
CREATE TABLE IF NOT EXISTS public.ia_actions (
  id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
  action_type TEXT NOT NULL,
  description TEXT,
  executed_at TIMESTAMPTZ DEFAULT NOW()
);

CREATE TABLE IF NOT EXISTS public.compression_stats (
  id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
  user_id UUID REFERENCES public.users(id),
  tipo TEXT NOT NULL,
  tamanho_original BIGINT NOT NULL,
  tamanho_comprimido BIGINT NOT NULL,
  compression_ratio NUMERIC NOT NULL,
  created_at TIMESTAMPTZ DEFAULT NOW()
);

-- 9. INDEXES FOR PERFORMANCE
CREATE INDEX IF NOT EXISTS idx_users_phone ON public.users(phone);
CREATE INDEX IF NOT EXISTS idx_users_tier ON public.users(tier);
CREATE INDEX IF NOT EXISTS idx_posts_type ON public.posts(type);
CREATE INDEX IF NOT EXISTS idx_posts_post_mode ON public.posts(post_mode);
CREATE INDEX IF NOT EXISTS idx_posts_user_id ON public.posts(user_id);
CREATE INDEX IF NOT EXISTS idx_messages_conv_id ON public.messages(conversation_id);
