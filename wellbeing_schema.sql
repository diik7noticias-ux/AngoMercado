-- =========================================================
-- FASE 1: Estrutura de Dados - Categorias Emocionais e Bem-Estar
-- =========================================================

-- 1.1. Adicionar Coluna 'category' à Tabela posts
ALTER TABLE public.posts ADD COLUMN IF NOT EXISTS category TEXT;
DO $$ 
BEGIN
  IF NOT EXISTS (
    SELECT 1 FROM pg_constraint WHERE conname = 'posts_category_check'
  ) THEN
    ALTER TABLE public.posts ADD CONSTRAINT posts_category_check 
      CHECK (category IS NULL OR category IN ('humor', 'ajuda', 'debate'));
  END IF;
END $$;

-- 1.2. Criar Tabela user_daily_usage
CREATE TABLE IF NOT EXISTS public.user_daily_usage (
  id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
  user_id UUID NOT NULL REFERENCES public.users(id) ON DELETE CASCADE,
  date DATE NOT NULL DEFAULT CURRENT_DATE,
  posts_viewed INTEGER DEFAULT 0,
  pauses_taken INTEGER DEFAULT 0,
  limits_exceeded INTEGER DEFAULT 0,
  session_start TIMESTAMP WITH TIME ZONE DEFAULT NOW(),
  created_at TIMESTAMP WITH TIME ZONE DEFAULT NOW(),
  updated_at TIMESTAMP WITH TIME ZONE DEFAULT NOW()
);

CREATE UNIQUE INDEX IF NOT EXISTS idx_user_daily_usage_user_date ON public.user_daily_usage(user_id, date);

-- 1.3. Adicionar Colunas de Bem-Estar na Tabela users
ALTER TABLE public.users ADD COLUMN IF NOT EXISTS wellbeing_limit_daily INTEGER DEFAULT 60;
ALTER TABLE public.users ADD COLUMN IF NOT EXISTS wellbeing_warning_interval INTEGER DEFAULT 12;

-- Índice para acelerar consultas analíticas do Agente de IA
CREATE INDEX IF NOT EXISTS idx_posts_comunidade_category ON public.posts(category) WHERE type = 'comunidade';
CREATE INDEX IF NOT EXISTS idx_user_daily_usage_date ON public.user_daily_usage(date);
