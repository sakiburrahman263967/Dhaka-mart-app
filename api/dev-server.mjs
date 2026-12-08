import http from 'node:http';
import fs from 'node:fs';
import path from 'node:path';
import { URL } from 'node:url';

const PORT = Number(process.env.PORT || 3000);
const HOST = '0.0.0.0';

function readJson(filePath, fallback) {
  try {
    return JSON.parse(fs.readFileSync(filePath, 'utf-8'));
  } catch {
    return fallback;
  }
}

const rootDir = process.cwd();
const bundledProductsPath = path.join(rootDir, 'app/src/main/assets/products.json');
const apiProductsPath = path.join(rootDir, 'api/products.json');
const products = readJson(
  fs.existsSync(bundledProductsPath) ? bundledProductsPath : apiProductsPath,
  []
);
const categories = readJson(path.join(rootDir, 'api/categories.json'), []);
const outlets = readJson(path.join(rootDir, 'api/outlets.json'), []);
const scrapeLog = readJson(path.join(rootDir, 'api/scrape_log.json'), {});
const orders = new Map();

function sendJson(res, status, payload) {
  res.writeHead(status, {
    'Content-Type': 'application/json; charset=utf-8',
    'Access-Control-Allow-Origin': '*',
    'Access-Control-Allow-Methods': 'GET, POST, OPTIONS',
    'Access-Control-Allow-Headers': 'Content-Type',
  });
  res.end(JSON.stringify(payload));
}

function readBody(req) {
  return new Promise((resolve, reject) => {
    let body = '';
    req.on('data', (chunk) => {
      body += chunk;
      if (body.length > 1_000_000) reject(new Error('Payload too large'));
    });
    req.on('end', () => resolve(body));
    req.on('error', reject);
  });
}

const server = http.createServer(async (req, res) => {
  if (req.method === 'OPTIONS') {
    sendJson(res, 204, {});
    return;
  }

  const reqUrl = new URL(req.url || '/', `http://${req.headers.host || 'localhost'}`);
  const pathname = reqUrl.pathname;

  if (req.method === 'GET' && pathname === '/') {
    sendJson(res, 200, {
      service: 'Dhaka Mart Product API (Dev Runtime)',
      note: 'Native Android Kotlin + Jetpack Compose + Rust JNI app is in app/ and rust-core/; built via .github/workflows/android.yml',
      products: products.length,
      outlets: outlets.length,
      endpoints: [
        '/api/health',
        '/api/config',
        '/api/categories',
        '/api/products',
        '/api/products/:key',
        '/api/search?q=',
        '/api/outlets',
        'POST /api/orders',
        'GET /api/orders/:id',
      ],
    });
    return;
  }

  if (req.method === 'GET' && (pathname === '/api/health' || pathname === '/health')) {
    sendJson(res, 200, {
      status: 'ok',
      products: products.length,
      categories: categories.length,
      outlets: outlets.length,
      updated_at: scrapeLog.finished_at || null,
      scraped_ok: scrapeLog.scraped_ok || products.length,
      failed: scrapeLog.failed || 0,
    });
    return;
  }

  if (req.method === 'GET' && pathname === '/api/config') {
    sendJson(res, 200, {
      hero_video_id: '4t-V3O0g6Lg',
      sale_enabled: false,
      sale_title: 'Sale — up to 40% off',
      hotline: '01958-344155',
      email: 'mail@dhakamart.fashion',
    });
    return;
  }

  if (req.method === 'GET' && (pathname === '/api/categories' || pathname === '/categories')) {
    sendJson(res, 200, { data: categories });
    return;
  }

  if (req.method === 'GET' && (pathname === '/api/outlets' || pathname === '/outlets')) {
    sendJson(res, 200, { data: outlets });
    return;
  }

  if (
    req.method === 'GET' &&
    (pathname === '/api/products' || pathname === '/products' || pathname === '/api/search' || pathname === '/search')
  ) {
    const pageParam = Math.max(1, Number(reqUrl.searchParams.get('page') || 1));
    const limit = Math.min(100, Math.max(1, Number(reqUrl.searchParams.get('limit') || 20)));
    const category = (reqUrl.searchParams.get('category') || '').toLowerCase().trim();
    const search = (reqUrl.searchParams.get('search') || reqUrl.searchParams.get('q') || '').toLowerCase().trim();

    let list = products;
    if (category && category !== 'saree' && category !== 'all') {
      const catNeedle = category.replace(/-/g, ' ');
      list = list.filter(
        (p) =>
          (p.category_slug || '').toLowerCase() === category ||
          (p.name || '').toLowerCase().includes(catNeedle)
      );
    }
    if (search) {
      list = list.filter((p) =>
        `${p.name || ''} ${p.sku || ''} ${p.tags || ''} ${p.colour || ''} ${p.category || ''} ${p.fabric || ''}`
          .toLowerCase()
          .includes(search)
      );
    }

    const total = list.length;
    const pages = Math.max(1, Math.ceil(total / limit));
    const page = Math.min(pageParam, pages);
    const start = (page - 1) * limit;
    sendJson(res, 200, {
      data: list.slice(start, start + limit),
      meta: { total, page, limit, pages },
    });
    return;
  }

  if (req.method === 'GET' && (pathname.startsWith('/api/products/') || pathname.startsWith('/products/'))) {
    const key = decodeURIComponent(pathname.replace(/^\/(api\/)?products\//, ''));
    const found = products.find(
      (p) => p.slug === key || (p.sku || '').toLowerCase() === key.toLowerCase()
    );
    if (found) {
      sendJson(res, 200, { data: found });
    } else {
      sendJson(res, 404, { error: 'product_not_found', key });
    }
    return;
  }

  if (req.method === 'POST' && (pathname === '/api/orders' || pathname === '/orders')) {
    try {
      const body = JSON.parse(await readBody(req));
      if (!Array.isArray(body.items) || body.items.length === 0 || !body.customer_name || !body.phone) {
        sendJson(res, 400, { error: 'invalid_order_payload' });
        return;
      }
      const subtotal = body.items.reduce(
        (sum, item) => sum + Number(item.price_tk || 0) * Number(item.quantity || 1),
        0
      );
      const id = `DM-2026-${1001 + orders.size}`;
      const record = {
        id,
        status: 'Processing',
        customer_name: body.customer_name,
        phone: body.phone,
        address: body.address || '',
        city: body.city || '',
        delivery_area: body.delivery_area || 'inside_dhaka',
        payment_method: body.payment_method || 'cod',
        subtotal_tk: subtotal,
        total_tk: subtotal,
        items: body.items,
      };
      orders.set(id, record);
      sendJson(res, 201, { data: record });
    } catch {
      sendJson(res, 400, { error: 'invalid_json' });
    }
    return;
  }

  if (req.method === 'GET' && (pathname.startsWith('/api/orders/') || pathname.startsWith('/orders/'))) {
    const id = decodeURIComponent(pathname.replace(/^\/(api\/)?orders\//, ''));
    const found = orders.get(id);
    if (found) {
      sendJson(res, 200, { data: found });
    } else {
      sendJson(res, 404, { error: 'order_not_found', id });
    }
    return;
  }

  sendJson(res, 404, {
    error: 'not_found',
    hint: 'Try GET /api/health, /api/categories, /api/products, /api/outlets',
  });
});

server.listen(PORT, HOST, () => {
  console.log(`[api] Dhaka Mart JSON API dev server listening on http://${HOST}:${PORT} (${products.length} products)`);
});
