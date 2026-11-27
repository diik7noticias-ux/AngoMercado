/**
 * Centralized utility to identify seed profiles and posts (Equipa Konexão).
 */

export const SEED_NAMES = ['Carlos Mendes', 'Marta Fernandes', 'João Baptista'];

export function isSeedProfile(userOrPost: any): boolean {
  if (!userOrPost) return false;

  // 1. Direct boolean flags
  if (userOrPost.is_seed === true || userOrPost.isSeed === true) return true;

  // 2. Badge indicator
  if (userOrPost.authorBadge === 'Equipa Konexão' || userOrPost.badge === 'Equipa Konexão') return true;

  // 3. User / Author ID prefixes
  const id = userOrPost.id || userOrPost.userId || userOrPost.authorId || userOrPost.author_id;
  if (typeof id === 'string') {
    if (id.startsWith('seed-') || id.startsWith('a0000000-0000-4000-a000-')) return true;
  }

  // 4. Phone prefix indicator
  const phone = userOrPost.phone || userOrPost.authorPhone || userOrPost.author_phone;
  if (typeof phone === 'string') {
    if (phone.startsWith('seed_') || phone.startsWith('+244 900 000') || phone.startsWith('+244900000')) return true;
  }

  // 5. Official seed author names
  const name = userOrPost.name || userOrPost.authorName || userOrPost.author_name || userOrPost.author;
  if (typeof name === 'string' && SEED_NAMES.includes(name.trim())) {
    return true;
  }

  return false;
}
