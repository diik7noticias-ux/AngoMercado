export interface OfflineAction {
  id: string;
  type: 'post' | 'comment' | 'reaction' | 'profile_update';
  endpoint: string;
  payload: any;
  timestamp: number;
}

const QUEUE_KEY = 'konexao_offline_queue';

export function getOfflineQueue(): OfflineAction[] {
  try {
    const raw = localStorage.getItem(QUEUE_KEY);
    return raw ? JSON.parse(raw) : [];
  } catch {
    return [];
  }
}

export function queueOfflineAction(action: Omit<OfflineAction, 'id' | 'timestamp'>) {
  const queue = getOfflineQueue();
  const newAction: OfflineAction = {
    ...action,
    id: 'offline_' + Math.random().toString(36).substring(2, 9),
    timestamp: Date.now()
  };
  queue.push(newAction);
  localStorage.setItem(QUEUE_KEY, JSON.stringify(queue));
  
  if ('serviceWorker' in navigator && 'SyncManager' in window) {
    navigator.serviceWorker.ready.then((reg: any) => {
      if (reg.sync) {
        reg.sync.register('sync-konexao-actions').catch(() => {});
      }
    }).catch(() => {});
  }
}

export async function processOfflineQueue() {
  if (!navigator.onLine) return;
  const queue = getOfflineQueue();
  if (queue.length === 0) return;

  const remaining: OfflineAction[] = [];
  for (const action of queue) {
    try {
      const res = await fetch(action.endpoint, {
        method: 'POST',
        headers: { 'Content-Type': 'application/json' },
        body: JSON.stringify(action.payload)
      });
      if (!res.ok) {
        remaining.push(action);
      }
    } catch {
      remaining.push(action);
    }
  }

  localStorage.setItem(QUEUE_KEY, JSON.stringify(remaining));
}

if (typeof window !== 'undefined') {
  window.addEventListener('online', () => {
    processOfflineQueue();
  });
  
  navigator.serviceWorker?.addEventListener('message', (event) => {
    if (event.data && event.data.type === 'PROCESS_OFFLINE_QUEUE') {
      processOfflineQueue();
    }
  });
}
