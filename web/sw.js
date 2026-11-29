/* Bittergiggle PWA — cache do shell e da mídia principal. */
'use strict';

const CACHE_NAME = 'bittergiggle-pwa-v4';
const CORE_FILES = [
  './',
  './index.html',
  './styles.css?v=20261129-resources-toolbar-1',
  './app.js?v=20261129-resources-toolbar-1',
  './manifest.webmanifest',
  './icons/pwa-192.png',
  './icons/pwa-512.png',
  './assets/bittergiggle_background.png',
  './assets/bittergiggle_background_mirrored.png',
  './assets/bittergiggle_background_negative.png',
  './assets/bittergiggle_alt_arms_open.webp',
  './assets/bittergiggle_alt_close_up.webp',
  './assets/bittergiggle_alt_close_up_black.webp',
  './assets/bittergiggle_theme.mp3',
  './assets/bittergiggle_theme_reverse.mp3'
];

self.addEventListener('install', (event) => {
  event.waitUntil((async () => {
    const cache = await caches.open(CACHE_NAME);
    await cache.addAll(CORE_FILES.map((path) =>
      new Request(new URL(path, self.registration.scope), { cache: 'reload' })
    ));
    await self.skipWaiting();
  })());
});

self.addEventListener('activate', (event) => {
  event.waitUntil((async () => {
    const keys = await caches.keys();
    await Promise.all(keys.filter((key) => key.startsWith('bittergiggle-pwa-') && key !== CACHE_NAME)
      .map((key) => caches.delete(key)));
    await self.clients.claim();
  })());
});

async function cachedRangeResponse(request, cached) {
  const range = request.headers.get('Range');
  if (!range) return cached;

  const match = /^bytes=(\d*)-(\d*)$/.exec(range);
  if (!match) return cached;

  const body = await cached.arrayBuffer();
  const total = body.byteLength;
  let start = match[1] ? Number(match[1]) : 0;
  let end = match[2] ? Number(match[2]) : total - 1;
  if (!Number.isFinite(start) || !Number.isFinite(end) || start >= total || end < start) {
    return new Response(null, { status: 416, headers: { 'Content-Range': `bytes */${total}` } });
  }
  end = Math.min(end, total - 1);

  const headers = new Headers(cached.headers);
  headers.set('Accept-Ranges', 'bytes');
  headers.set('Content-Range', `bytes ${start}-${end}/${total}`);
  headers.set('Content-Length', String(end - start + 1));
  return new Response(body.slice(start, end + 1), { status: 206, statusText: 'Partial Content', headers });
}

self.addEventListener('fetch', (event) => {
  const request = event.request;
  if (request.method !== 'GET') return;

  const url = new URL(request.url);
  if (url.origin !== self.location.origin) return;

  event.respondWith((async () => {
    const isNavigation = request.mode === 'navigate';
    const cached = await caches.match(request, { ignoreSearch: false })
      || await caches.match(url.href, { ignoreSearch: true });

    if (cached) {
      if (request.headers.has('Range') && /\.mp3$/i.test(url.pathname)) {
        return cachedRangeResponse(request, cached);
      }
      if (!isNavigation) return cached;
    }

    try {
      const response = await fetch(request);
      if (response.ok && response.type === 'basic' && !request.headers.has('Range')) {
        const cache = await caches.open(CACHE_NAME);
        cache.put(request, response.clone()).catch(() => {});
      }
      return response;
    } catch (error) {
      if (isNavigation) {
        const shell = await caches.match(new URL('./index.html', self.registration.scope).href);
        if (shell) return shell;
      }
      if (cached) return cached;
      return new Response('Você está sem conexão. Abra o Bittergiggle Web novamente quando a internet voltar.', {
        status: 503,
        headers: { 'Content-Type': 'text/plain; charset=utf-8' }
      });
    }
  })());
});
