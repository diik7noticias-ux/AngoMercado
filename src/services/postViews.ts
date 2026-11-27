import { apiFetch } from '../utils/api';
import { useAppStore } from '../store';

// Set local que armazena os IDs de posts já registados durante a sessão
const viewedPosts = new Set<string>();

export function getVisitorSessionId(): string {
  let sessionId = localStorage.getItem('konexao_session_id');
  if (!sessionId) {
    sessionId = 'sess_' + Math.random().toString(36).substring(2) + '_' + Date.now();
    localStorage.setItem('konexao_session_id', sessionId);
  }
  return sessionId;
}

export async function registerView(postId: string) {
  if (!postId || viewedPosts.has(postId)) return;
  viewedPosts.add(postId);

  try {
    const sessionId = getVisitorSessionId();
    const res = await apiFetch(`/api/posts/${postId}/view`, {
      method: 'POST',
      headers: { 'Content-Type': 'application/json' },
      body: JSON.stringify({ sessionId })
    });
    if (res.ok) {
      const data = await res.json();
      if (typeof data.viewsCount === 'number') {
        useAppStore.getState().setPosts((prev) =>
          prev.map((p) => (p.id === postId ? { ...p, viewsCount: data.viewsCount } : p))
        );
      }
    }
  } catch (err) {
    console.error('Error registering post view:', err);
  }
}
