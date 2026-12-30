import http from 'node:http';
import fs from 'node:fs';
import path from 'node:path';
import { execFile } from 'node:child_process';
import { fileURLToPath } from 'node:url';

const __filename = fileURLToPath(import.meta.url);
const __dirname = path.dirname(__filename);
const ROOT_DIR = path.resolve(__dirname, '..');
const FX_DIR = path.resolve(ROOT_DIR, 'fx');
const amrWavCache = new Map();
const PORT = Number(process.env.PORT) || 3000;
const HOST = '0.0.0.0';

const MIME_TYPES = {
  '.html': 'text/html; charset=utf-8',
  '.css': 'text/css; charset=utf-8',
  '.js': 'application/javascript; charset=utf-8',
  '.mjs': 'application/javascript; charset=utf-8',
  '.json': 'application/json; charset=utf-8',
  '.java': 'text/plain; charset=utf-8',
  '.png': 'image/png',
  '.jpg': 'image/jpeg',
  '.jpeg': 'image/jpeg',
  '.svg': 'image/svg+xml',
  '.ico': 'image/x-icon',
  '.txt': 'text/plain; charset=utf-8',
  '.amr': 'audio/amr',
  '.wav': 'audio/wav'
};

const ALLOWED_ROOT_FILES = new Set([
  'blocks.png',
  'blocksa.png',
  'items.png',
  'mobs.png',
  'player.png',
  'wall.png'
]);

const SAFE_AUDIO_NAME_RE = /^[a-zA-Z0-9_-]+$/;

function handleAmrWav(req, res, baseName) {
  if (!SAFE_AUDIO_NAME_RE.test(baseName)) {
    res.writeHead(400, { 'Content-Type': 'text/plain; charset=utf-8' });
    res.end('Bad Request');
    return;
  }
  const amrPath = path.resolve(FX_DIR, baseName + '.amr');
  if (!amrPath.startsWith(FX_DIR + path.sep)) {
    res.writeHead(403, { 'Content-Type': 'text/plain; charset=utf-8' });
    res.end('Forbidden');
    return;
  }
  fs.stat(amrPath, (statErr, stats) => {
    if (statErr || !stats.isFile()) {
      res.writeHead(404, { 'Content-Type': 'text/plain; charset=utf-8' });
      res.end('Not Found');
      return;
    }
    const cached = amrWavCache.get(baseName);
    if (cached && cached.mtimeMs === stats.mtimeMs) {
      res.writeHead(200, {
        'Content-Type': 'audio/wav',
        'Content-Length': cached.wav.length,
        'Cache-Control': 'no-store'
      });
      if (req.method === 'HEAD') res.end();
      else res.end(cached.wav);
      return;
    }
    execFile(
      'ffmpeg',
      ['-loglevel', 'error', '-i', amrPath, '-ar', '22050', '-ac', '1', '-f', 'wav', '-'],
      { encoding: 'buffer', maxBuffer: 8 * 1024 * 1024 },
      (ffErr, stdout) => {
        if (ffErr || !stdout || stdout.length < 44) {
          res.writeHead(500, { 'Content-Type': 'text/plain; charset=utf-8' });
          res.end('AMR decode failed');
          return;
        }
        amrWavCache.set(baseName, { mtimeMs: stats.mtimeMs, wav: stdout });
        res.writeHead(200, {
          'Content-Type': 'audio/wav',
          'Content-Length': stdout.length,
          'Cache-Control': 'no-store'
        });
        if (req.method === 'HEAD') res.end();
        else res.end(stdout);
      }
    );
  });
}

function isAllowedPath(urlPath) {
  if (urlPath === '/favicon.ico') return false;
  if (urlPath.startsWith('/web_preview/')) return true;
  if (urlPath.startsWith('/src/') && urlPath.endsWith('.java')) return true;
  if (urlPath.startsWith('/fx/') && urlPath.endsWith('.amr')) return true;
  if (urlPath.startsWith('/public/')) return true;
  const trimmed = urlPath.replace(/^\/+/, '');
  if (!trimmed.includes('/') && ALLOWED_ROOT_FILES.has(trimmed)) return true;
  return false;
}

function sendIndex(req, res, injectBase) {
  const indexPath = path.join(__dirname, 'index.html');
  fs.readFile(indexPath, 'utf8', (err, html) => {
    if (err) {
      res.writeHead(500, { 'Content-Type': 'text/plain; charset=utf-8' });
      res.end('Failed to read web_preview/index.html');
      return;
    }
    const body = injectBase
      ? html.replace('<head>', '<head>\n  <base href="/web_preview/" />')
      : html;
    res.writeHead(200, {
      'Content-Type': 'text/html; charset=utf-8',
      'Content-Length': Buffer.byteLength(body),
      'Cache-Control': 'no-store'
    });
    if (req.method === 'HEAD') {
      res.end();
      return;
    }
    res.end(body);
  });
}

const server = http.createServer((req, res) => {
  if (req.method !== 'GET' && req.method !== 'HEAD') {
    res.writeHead(405, { 'Content-Type': 'text/plain; charset=utf-8' });
    res.end('Method Not Allowed');
    return;
  }

  let pathname = '/';
  try {
    pathname = decodeURIComponent(new URL(req.url || '/', `http://${req.headers.host || 'localhost'}`).pathname);
  } catch {
    res.writeHead(400, { 'Content-Type': 'text/plain; charset=utf-8' });
    res.end('Bad Request');
    return;
  }

  if (pathname === '/' || pathname === '/index.html') {
    sendIndex(req, res, true);
    return;
  }

  if (pathname === '/web_preview') {
    res.writeHead(302, { Location: '/web_preview/' });
    res.end();
    return;
  }

  if (pathname === '/web_preview/' || pathname === '/web_preview/index.html') {
    sendIndex(req, res, false);
    return;
  }

  const amrMatch = pathname.match(/^\/web_preview\/amr-wav\/([^/]+)\.wav$/);
  if (amrMatch) {
    handleAmrWav(req, res, amrMatch[1]);
    return;
  }

  if (!isAllowedPath(pathname)) {
    res.writeHead(404, { 'Content-Type': 'text/plain; charset=utf-8' });
    res.end('Not Found');
    return;
  }

  const resolved = path.resolve(ROOT_DIR, '.' + pathname);
  if (!resolved.startsWith(ROOT_DIR + path.sep)) {
    res.writeHead(403, { 'Content-Type': 'text/plain; charset=utf-8' });
    res.end('Forbidden');
    return;
  }

  fs.stat(resolved, (statErr, stats) => {
    if (statErr || !stats.isFile()) {
      res.writeHead(404, { 'Content-Type': 'text/plain; charset=utf-8' });
      res.end('Not Found');
      return;
    }

    const ext = path.extname(resolved).toLowerCase();
    const contentType = MIME_TYPES[ext] || 'application/octet-stream';
    res.writeHead(200, {
      'Content-Type': contentType,
      'Content-Length': stats.size,
      'Cache-Control': 'no-store'
    });

    if (req.method === 'HEAD') {
      res.end();
      return;
    }

    const stream = fs.createReadStream(resolved);
    stream.on('error', () => {
      if (!res.headersSent) res.writeHead(500);
      res.end();
    });
    stream.pipe(res);
  });
});

let activePort = PORT;
server.on('error', (err) => {
  if (err && err.code === 'EADDRINUSE' && activePort !== 3000) {
    activePort = 3000;
    server.listen(activePort, HOST);
    return;
  }
  console.error('Failed to start web preview server:', err);
  process.exit(1);
});

server.listen(activePort, HOST, () => {
  console.log(`MyCraft J2ME web preview running at http://localhost:${activePort}/`);
});
