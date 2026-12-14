/* ============================================================================
   DEAR Service Worker — App Shell, Offline Fallback & Safe Cache Versioning
   Security rule: Never cache auth responses, private messages, or user data.
   ============================================================================ */

const CACHE_VERSION = 'dear-v1.0.0';
const SHELL_CACHE = `${CACHE_VERSION}-shell`;
const RUNTIME_CACHE = `${CACHE_VERSION}-runtime`;

const CORE_SHELL_ASSETS = [
  './',
  './index.html',
  './manifest.webmanifest',
  './offline.html',
  './icons/icon.svg',
  './icons/icon-maskable.svg'
];

const OPTIONAL_ICON_ASSETS = [
  './icons/icon-192.png',
  './icons/icon-512.png',
  './icons/icon-maskable-192.png',
  './icons/icon-maskable-512.png',
  './icons/apple-touch-icon-180.png'
];

const SENSITIVE_HOST_RE = /(firebaseio\.com|firebasedatabase\.app|firestore\.googleapis\.com|identitytoolkit\.googleapis\.com|securetoken\.googleapis\.com|cloudfunctions\.net|fcm\.googleapis\.com)/i;
const SENSITIVE_PATH_RE = /\/(api|auth|oauth|login|register|token|session|messages|private)\b/i;

function isSensitiveRequest(request, url) {
  if (request.method !== 'GET') return true;
  if (request.headers && request.headers.has('authorization')) return true;
  if (SENSITIVE_HOST_RE.test(url.hostname)) return true;
  if (url.origin === self.location.origin && SENSITIVE_PATH_RE.test(url.pathname)) return true;
  return false;
}

function isStaticShellRequest(request, url) {
  if (url.origin !== self.location.origin) return false;
  return /\.(html|css|js|mjs|webmanifest|svg|png|jpg|jpeg|webp|woff2?)$/i.test(url.pathname) ||
    url.pathname === self.registration.scope ||
    url.pathname.endsWith('/');
}

self.addEventListener('install', (event) => {
  event.waitUntil((async () => {
    const cache = await caches.open(SHELL_CACHE);
    await cache.addAll(CORE_SHELL_ASSETS);
    await Promise.allSettled(
      OPTIONAL_ICON_ASSETS.map((asset) => cache.add(asset))
    );
  })());
});

self.addEventListener('activate', (event) => {
  event.waitUntil((async () => {
    const keys = await caches.keys();
    await Promise.all(
      keys
        .filter((key) => key !== SHELL_CACHE && key !== RUNTIME_CACHE)
        .map((oldKey) => caches.delete(oldKey))
    );
    await self.clients.claim();
  })());
});

self.addEventListener('message', (event) => {
  if (event.data && event.data.type === 'SKIP_WAITING') {
    self.skipWaiting();
  }
});

self.addEventListener('fetch', (event) => {
  const { request } = event;
  const url = new URL(request.url);

  if (url.protocol !== 'http:' && url.protocol !== 'https:') return;
  if (isSensitiveRequest(request, url)) return;

  // 1. Navigation requests: Network-first with cached app shell + offline fallback
  if (request.mode === 'navigate') {
    event.respondWith((async () => {
      try {
        const networkResponse = await fetch(request);
        if (networkResponse && networkResponse.ok && networkResponse.type === 'basic') {
          const shellCache = await caches.open(SHELL_CACHE);
          shellCache.put('./index.html', networkResponse.clone());
        }
        return networkResponse;
      } catch {
        const cachedPage =
          (await caches.match(request)) ||
          (await caches.match('./index.html')) ||
          (await caches.match('./')) ||
          (await caches.match('./offline.html'));
        return cachedPage || new Response('Offline', { status: 503, statusText: 'Offline' });
      }
    })());
    return;
  }

  // 2. Same-origin static app shell assets: Cache-first with background refresh
  if (isStaticShellRequest(request, url)) {
    event.respondWith((async () => {
      const cached = await caches.match(request);
      if (cached) {
        event.waitUntil((async () => {
          try {
            const fresh = await fetch(request);
            if (fresh && fresh.ok && fresh.type === 'basic') {
              const shellCache = await caches.open(SHELL_CACHE);
              await shellCache.put(request, fresh.clone());
            }
          } catch {
            // Offline: keep cached asset
          }
        })());
        return cached;
      }
      try {
        const networkResponse = await fetch(request);
        if (networkResponse && networkResponse.ok && networkResponse.type === 'basic') {
          const shellCache = await caches.open(SHELL_CACHE);
          await shellCache.put(request, networkResponse.clone());
        }
        return networkResponse;
      } catch {
        return new Response('', { status: 504, statusText: 'Offline' });
      }
    })());
    return;
  }

  // 3. Public non-sensitive images (e.g., UI icons / background art): Cache-first runtime
  if (request.destination === 'image') {
    event.respondWith((async () => {
      const cached = await caches.match(request);
      if (cached) return cached;
      try {
        const networkResponse = await fetch(request);
        if (networkResponse && (networkResponse.ok || networkResponse.type === 'opaque')) {
          const runtimeCache = await caches.open(RUNTIME_CACHE);
          await runtimeCache.put(request, networkResponse.clone());
        }
        return networkResponse;
      } catch {
        return new Response('', { status: 504, statusText: 'Image unavailable offline' });
      }
    })());
    return;
  }

  // 4. Other safe GET dynamic resources: Network-first with runtime cache fallback
  event.respondWith((async () => {
    try {
      const networkResponse = await fetch(request);
      if (networkResponse && networkResponse.ok && networkResponse.type === 'basic') {
        const runtimeCache = await caches.open(RUNTIME_CACHE);
        await runtimeCache.put(request, networkResponse.clone());
      }
      return networkResponse;
    } catch {
      const cached = await caches.match(request);
      return cached || new Response('', { status: 504, statusText: 'Offline' });
    }
  })());
});
