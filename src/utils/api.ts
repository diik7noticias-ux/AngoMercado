export const apiFetch = async (url: string, options: RequestInit = {}) => {
  const token = typeof window !== 'undefined' ? localStorage.getItem('auth_token') : null;
  const headers = new Headers(options.headers || {});

  if (token && !headers.has('Authorization')) {
    headers.set('Authorization', `Bearer ${token}`);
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
      return data;
    } catch {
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
    throw new Error('Erro ao comunicar com o servidor.');
  }

  return {} as T;
};