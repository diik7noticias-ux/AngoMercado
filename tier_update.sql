ALTER TABLE public.users ADD COLUMN IF NOT EXISTS tier TEXT DEFAULT 'standard';
ALTER TABLE public.users ADD CONSTRAINT users_tier_check 
  CHECK (tier IN ('standard', 'active', 'community_leader'));
