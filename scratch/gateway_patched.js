// ==============================================================================
// EntityKart Universal Mobile Gateway (Zero-Dependency Node.js Server)
// Listens on Port 5000 & 9900:
// 1. Serves Angular Frontend SPA with HTML5 routing
// 2. Proxies /api/* to Spring Boot Backend (Port 8080)
// 3. Probed by com.entitykart.app.debug (Android APK) automatically
// ==============================================================================

const http = require('http');
const fs = require('fs');
const path = require('path');
const url = require('url');

const CANDIDATE_DIRS = [
  process.env.FRONTEND_DIR,
  path.resolve(__dirname, 'browser'),
  path.resolve(__dirname, 'dist'),
  path.resolve(__dirname, 'frontend/dist/frontend-app/browser'),
  path.resolve(__dirname, '../../frontend/dist/frontend-app/browser')
].filter(Boolean);

const FRONTEND_DIR = CANDIDATE_DIRS.find(dir => fs.existsSync(dir) && fs.existsSync(path.join(dir, 'index.html'))) || path.resolve(__dirname, 'browser');
console.log(`[Gateway] Serving frontend from: ${FRONTEND_DIR}`);
const BACKEND_HOST = process.env.BACKEND_HOST || '127.0.0.1';
const BACKEND_PORT = parseInt(process.env.BACKEND_PORT || '8080', 10);
const PRIMARY_PORT = parseInt(process.env.GATEWAY_PORT || '5000', 10);
const FALLBACK_PORT = 9900;

const MIME_TYPES = {
  '.html': 'text/html; charset=utf-8',
  '.js': 'application/javascript; charset=utf-8',
  '.mjs': 'application/javascript; charset=utf-8',
  '.css': 'text/css; charset=utf-8',
  '.json': 'application/json; charset=utf-8',
  '.png': 'image/png',
  '.jpg': 'image/jpeg',
  '.jpeg': 'image/jpeg',
  '.gif': 'image/gif',
  '.svg': 'image/svg+xml',
  '.ico': 'image/x-icon',
  '.webp': 'image/webp',
  '.woff': 'font/woff',
  '.woff2': 'font/woff2',
  '.ttf': 'font/ttf'
};

function handleRequest(req, res) {
  // CORS Headers
  res.setHeader('Access-Control-Allow-Origin', '*');
  res.setHeader('Access-Control-Allow-Methods', 'GET, POST, PUT, DELETE, PATCH, OPTIONS');
  res.setHeader('Access-Control-Allow-Headers', '*');

  if (req.method === 'OPTIONS') {
    res.writeHead(200);
    res.end();
    return;
  }

  const parsedUrl = url.parse(req.url);
  const pathname = parsedUrl.pathname;

  // 1. Health Checks
  if (pathname === '/health' || pathname === '/api/health') {
    res.writeHead(200, { 'Content-Type': 'application/json' });
    res.end(JSON.stringify({ status: 'UP', service: 'EntityKart Gateway', timestamp: new Date().toISOString() }));
    return;
  }

  // 2. API Proxy -> Spring Boot Backend (Port 8080)
  if (pathname.startsWith('/api')) {
    const proxyReq = http.request({
      hostname: BACKEND_HOST,
      port: BACKEND_PORT,
      path: req.url,
      method: req.method,
      headers: {
        ...req.headers,
        host: `${BACKEND_HOST}:${BACKEND_PORT}`
      }
    }, (proxyRes) => {
      res.writeHead(proxyRes.statusCode, proxyRes.headers);
      proxyRes.pipe(res);
    });

    proxyReq.on('error', (err) => {
      res.writeHead(502, { 'Content-Type': 'application/json' });
      res.end(JSON.stringify({
        error: 'Backend Gateway Error',
        message: 'Spring Boot backend is initializing or unreachable on port 8080.',
        details: err.message
      }));
    });

    req.pipe(proxyReq);
    return;
  }

  // 3. Static File Serving (Angular SPA)
  let safePath = path.normalize(decodeURIComponent(pathname)).replace(/^(\.\.[\/\\])+/, '');
  let filePath = path.join(FRONTEND_DIR, safePath);

  fs.stat(filePath, (err, stats) => {
    if (!err && stats.isFile()) {
      serveFile(filePath, res);
    } else {
      // SPA Fallback: Serve index.html with injected API_BASE
      const indexPath = path.join(FRONTEND_DIR, 'index.html');
      fs.readFile(indexPath, 'utf8', (readErr, htmlContent) => {
        if (readErr) {
          res.writeHead(200, { 'Content-Type': 'text/html; charset=utf-8' });
          res.end(`<!DOCTYPE html><html><head><title>EntityKart</title></head><body style="font-family:sans-serif;text-align:center;padding:50px;"><h2>ðŸš€ EntityKart Mobile Server Active</h2><p>Frontend dist not found at ${FRONTEND_DIR}. Running in API mode.</p><p><a href="/api/products">Browse API Products</a></p></body></html>`);
          return;
        }

        // Inject window.ENTITYKART_API_BASE for Android WebView & Browser
        const injection = `<script>
          window.ENTITYKART_API_BASE = 'http://127.0.0.1:5000/api';
          try {
            localStorage.setItem('API_IP', '127.0.0.1');
            localStorage.setItem('API_PORT', '5000');
          } catch(e) {}
        </script>`;
        const modifiedHtml = htmlContent.replace('<head>', '<head>' + injection);

        res.writeHead(200, { 'Content-Type': 'text/html; charset=utf-8' });
        res.end(modifiedHtml);
      });
    }
  });
}

function serveFile(filePath, res) {
  const ext = path.extname(filePath).toLowerCase();
  const contentType = MIME_TYPES[ext] || 'application/octet-stream';

  fs.readFile(filePath, (err, data) => {
    if (err) {
      res.writeHead(500);
      res.end('Error reading file');
      return;
    }
    res.writeHead(200, { 'Content-Type': contentType });
    res.end(data);
  });
}

// Create Primary Server on Port 5000
const primaryServer = http.createServer(handleRequest);
primaryServer.listen(PRIMARY_PORT, '0.0.0.0', () => {
  console.log(`[EntityKart Gateway] Primary listening on http://0.0.0.0:${PRIMARY_PORT}`);
});

// Create Fallback Server on Port 9900 (for older APK targets)
const fallbackServer = http.createServer(handleRequest);
fallbackServer.listen(FALLBACK_PORT, '0.0.0.0', () => {
  console.log(`[EntityKart Gateway] Fallback listening on http://0.0.0.0:${FALLBACK_PORT}`);
});
