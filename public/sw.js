// Konexão Service Worker - Push Notifications & Gestão de Chamadas

self.addEventListener('install', (event) => {
  self.skipWaiting();
});

self.addEventListener('activate', (event) => {
  event.waitUntil(
    Promise.all([
      caches.keys().then((cacheNames) => Promise.all(cacheNames.map((name) => caches.delete(name)))),
      self.clients.claim()
    ])
  );
});

self.addEventListener('message', (event) => {
  if (event.data) {
    if (event.data.type === 'SKIP_WAITING') {
      self.skipWaiting();
    } else if (event.data.type === 'SHOW_ONGOING_CALL') {
      event.waitUntil(
        self.registration.showNotification(event.data.title || 'Em chamada', {
          body: event.data.body || 'Chamada ativa em curso...',
          icon: '/logo.svg',
          badge: '/logo.svg',
          tag: 'ongoing-call',
          requireInteraction: false,
          silent: true,
          data: event.data
        })
      );
    } else if (event.data.type === 'CLOSE_ONGOING_CALL') {
      event.waitUntil(
        self.registration.getNotifications({ tag: 'ongoing-call' }).then((notifications) => {
          notifications.forEach((n) => n.close());
        })
      );
    }
  }
});

// Push Notification Listeners
self.addEventListener('push', (event) => {
  let payload = {
    title: 'Konexão',
    body: 'Nova atividade na tua comunidade!',
    icon: '/logo.svg',
    badge: '/logo.svg',
    data: { url: '/' }
  };

  if (event.data) {
    try {
      payload = event.data.json();
    } catch (e) {
      payload.body = event.data.text();
    }
  }

  if (payload.type === 'incoming_call') {
    const callTime = Date.now();
    const callId = payload.callId || ('call-' + callTime);
    const data = { ...payload, callId, callTime };
    const options = {
      body: payload.body || 'Chamada de voz/vídeo...',
      icon: payload.icon || '/logo.svg',
      badge: payload.badge || '/logo.svg',
      vibrate: [300, 100, 300, 100, 300],
      data: data,
      requireInteraction: true,
      actions: [
        { action: 'accept', title: 'Atender' },
        { action: 'reject', title: 'Recusar' }
      ],
      tag: 'call-' + callId,
      renotify: true
    };

    event.waitUntil(
      self.registration.showNotification('Chamada de ' + (payload.callerName || 'Utilizador'), options)
    );
    return;
  }

  const options = {
    body: payload.body,
    icon: payload.icon || '/logo.svg',
    badge: payload.badge || '/logo.svg',
    vibrate: payload.vibrate || [100, 50, 100],
    data: payload.data || { url: '/' },
    actions: payload.actions || [
      { action: 'open', title: 'Ver Agora' },
      { action: 'close', title: 'Fechar' }
    ],
    tag: payload.tag || 'konexao-push-notification',
    renotify: payload.renotify !== undefined ? payload.renotify : true
  };

  event.waitUntil(
    self.registration.showNotification(payload.title, options)
  );
});

self.addEventListener('notificationclick', (event) => {
  const data = event.notification.data || {};
  event.notification.close();

  if (event.action === 'reject') {
    const callId = data.callId;
    event.waitUntil(
      Promise.all([
        fetch('/api/calls/reject', {
          method: 'POST',
          headers: { 'Content-Type': 'application/json' },
          body: JSON.stringify({ callId })
        }).catch(() => {}),
        self.registration.showNotification('Chamada perdida', {
          body: 'A chamada de ' + (data.callerName || 'Utilizador') + ' foi recusada.',
          icon: '/logo.svg',
          badge: '/logo.svg',
          tag: 'missed-' + (callId || Date.now())
        })
      ])
    );
    return;
  }

  if (event.action === 'close') {
    return;
  }

  let targetUrl = self.location.origin + '/';
  if (data && data.url) {
    const urlStr = data.url;
    if (urlStr.startsWith('http')) {
      targetUrl = urlStr;
    } else {
      targetUrl = self.location.origin + (urlStr.startsWith('/') ? urlStr : '/' + urlStr);
    }
  } else if (data.type === 'incoming_call') {
    targetUrl = self.location.origin + (data.callUrl || '/');
    const isAccept = event.action === 'accept' || !event.action;
    if (isAccept) {
      targetUrl += (targetUrl.includes('?') ? '&' : '?') + 'callAction=accept&callId=' + encodeURIComponent(data.callId) + '&callerName=' + encodeURIComponent(data.callerName || 'Utilizador') + '&callType=' + encodeURIComponent(data.callType || 'voz') + '&isIncoming=true';
    }
  }

  event.waitUntil(
    clients.matchAll({ type: 'window', includeUncontrolled: true }).then((windowClients) => {
      for (let i = 0; i < windowClients.length; i++) {
        const client = windowClients[i];
        if (client.url === targetUrl && 'focus' in client) {
          return client.focus();
        }
      }
      if (clients.openWindow) {
        return clients.openWindow(targetUrl);
      }
    })
  );
});
