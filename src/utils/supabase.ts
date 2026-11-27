import { createClient } from '@supabase/supabase-js';

const env = (import.meta as any).env || {};
const rawUrl = env.VITE_SUPABASE_URL;
const rawKey = env.VITE_SUPABASE_ANON_KEY;

console.log('Supabase URL:', rawUrl);

const supabaseUrl = typeof rawUrl === 'string' && rawUrl.trim() !== '' ? rawUrl : 'https://placeholder.supabase.co';
const supabaseAnonKey = typeof rawKey === 'string' && rawKey.trim() !== '' ? rawKey : 'placeholder-key';

export const supabase = createClient(supabaseUrl, supabaseAnonKey);


