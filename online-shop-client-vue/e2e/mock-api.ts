import type { Page, Route } from '@playwright/test';

export const KEYCLOAK_AUTH_URL =
  'http://localhost/realms/online-shop/protocol/openid-connect/auth';
export const KEYCLOAK_REGISTER_URL =
  'http://localhost/realms/online-shop/protocol/openid-connect/registrations';

const electronics = { id: 1, name: 'Electronice' };
const books = { id: 2, name: 'Cărți' };

export const categories = [electronics, books];

export const products = [
  {
    id: 1,
    name: 'Laptop Pro',
    description: 'Laptop de 14 inch',
    price: 4500,
    stock: 5,
    createdAt: '2026-11-01T10:00:00Z',
    category: electronics,
  },
  {
    id: 2,
    name: 'Căști wireless',
    description: 'Căști cu anulare a zgomotului',
    price: 350,
    stock: 20,
    createdAt: '2026-11-02T10:00:00Z',
    category: electronics,
  },
  {
    id: 3,
    name: 'Clean Code',
    description: 'Robert C. Martin',
    price: 120,
    stock: 8,
    createdAt: '2026-11-03T10:00:00Z',
    category: books,
  },
];

export const customer = {
  id: 'b1c2d3e4-0000-4000-8000-000000000001',
  email: 'ana@example.com',
  fullName: 'Ana Popescu',
  roles: ['CUSTOMER'],
  authorities: ['CART_MANAGE', 'ORDER_CREATE', 'ORDER_READ_OWN'],
};

export const admin = {
  id: 'b1c2d3e4-0000-4000-8000-000000000002',
  email: 'admin@example.com',
  fullName: 'Admin Shop',
  roles: ['ADMIN'],
  authorities: [
    'CART_MANAGE',
    'ORDER_CREATE',
    'ORDER_READ_OWN',
    'PRODUCT_WRITE',
    'CATEGORY_WRITE',
    'ORDER_READ_ALL',
    'ORDER_MANAGE',
  ],
};

interface CartLine {
  productId: number;
  quantity: number;
}

interface MockOptions {
  user?: typeof customer | null;
  orderConflict?: string;
  extraProducts?: number;
  meDelayMs?: number;
}

const cors = {
  'access-control-allow-origin': '*',
  'access-control-allow-headers': '*',
  'access-control-allow-methods': '*',
};

function json(route: Route, status: number, body: unknown) {
  return route.fulfill({
    status,
    headers: cors,
    contentType: 'application/json',
    body: JSON.stringify(body),
  });
}

export async function mockKeycloak(page: Page) {
  await page.route('http://localhost/realms/**', (route) =>
    route.fulfill({ contentType: 'text/html', body: '<h1>Keycloak</h1>' }),
  );
}

export async function signIn(page: Page) {
  await page.addInitScript(() => {
    if (sessionStorage.getItem('e2e-seeded') === null) {
      sessionStorage.setItem('e2e-seeded', '1');
      sessionStorage.setItem('e2e-session', '1');
    }
  });
}

export async function mockApi(page: Page, options: MockOptions = {}) {
  const user = options.user === undefined ? customer : options.user;
  const catalog = [...products];
  for (let i = 0; i < (options.extraProducts ?? 0); i++) {
    catalog.push({
      id: 100 + i,
      name: `Produs extra ${i + 1}`,
      description: 'Produs de test',
      price: 10 + i,
      stock: 3,
      createdAt: '2026-11-04T10:00:00Z',
      category: books,
    });
  }
  let cartLines: CartLine[] = [];
  const orders: unknown[] = [];

  function buildCart() {
    const items = cartLines.map((line) => {
      const product = products.find((p) => p.id === line.productId)!;
      return {
        productId: product.id,
        name: product.name,
        unitPrice: product.price,
        quantity: line.quantity,
        lineTotal: product.price * line.quantity,
      };
    });
    return { items, total: items.reduce((sum, item) => sum + item.lineTotal, 0) };
  }

  const handler = async (route: Route) => {
    const request = route.request();
    const url = new URL(request.url());
    const path = url.pathname;
    const method = request.method();

    if (method === 'OPTIONS') {
      return route.fulfill({ status: 204, headers: cors });
    }
    if (path === '/api/users/me') {
      if (options.meDelayMs) {
        await new Promise((resolve) => setTimeout(resolve, options.meDelayMs));
      }
      return user
        ? json(route, 200, user)
        : json(route, 401, { status: 401, title: 'Unauthorized', detail: 'Token lipsă' });
    }
    if (path === '/api/categories') {
      return json(route, 200, categories);
    }
    if (path === '/api/products' && method === 'GET') {
      const categoryId = url.searchParams.get('categoryId');
      const search = url.searchParams.get('search')?.toLowerCase();
      const page = Number(url.searchParams.get('page') ?? 0);
      const size = Number(url.searchParams.get('size') ?? 12);
      const filtered = catalog
        .filter((p) => !categoryId || String(p.category.id) === categoryId)
        .filter((p) => !search || p.name.toLowerCase().includes(search))
        .sort((a, b) => {
          const key = (url.searchParams.get('sort') ?? 'name') as 'name' | 'price' | 'createdAt';
          const factor = url.searchParams.get('direction') === 'desc' ? -1 : 1;
          return String(a[key]).localeCompare(String(b[key]), 'ro', { numeric: true }) * factor;
        });
      return json(route, 200, {
        content: filtered.slice(page * size, (page + 1) * size),
        page,
        size,
        totalElements: filtered.length,
        totalPages: Math.max(1, Math.ceil(filtered.length / size)),
      });
    }
    if (path === '/api/products' && method === 'POST') {
      const body = request.postDataJSON();
      if (!body.name) {
        return json(route, 400, {
          status: 400,
          title: 'Bad Request',
          detail: 'Validation failed',
          errors: { name: 'must not be blank', price: 'must be greater than 0' },
        });
      }
      if (body.name === 'Laptop Pro') {
        return json(route, 409, {
          status: 409,
          title: 'Conflict',
          detail: "Product with name 'Laptop Pro' already exists",
        });
      }
      return json(route, 201, { id: 500, createdAt: '2026-11-26T12:00:00Z', ...body });
    }
    const productMatch = path.match(/^\/api\/products\/(\d+)$/);
    if (productMatch) {
      const id = Number(productMatch[1]);
      const index = catalog.findIndex((p) => p.id === id);
      if (index === -1) {
        return json(route, 404, { status: 404, title: 'Not Found', detail: 'Produsul nu există' });
      }
      if (method === 'GET') {
        return json(route, 200, catalog[index]);
      }
      if (method === 'DELETE') {
        catalog.splice(index, 1);
        return route.fulfill({ status: 204, headers: cors });
      }
      if (method === 'PUT') {
        const body = request.postDataJSON();
        const category = categories.find((c) => c.id === body.categoryId) ?? electronics;
        catalog[index] = { ...catalog[index], ...body, category };
        return json(route, 200, catalog[index]);
      }
    }
    if (path === '/api/cart' && method === 'GET') {
      return json(route, 200, buildCart());
    }
    if (path === '/api/cart/items' && method === 'POST') {
      const { productId, quantity } = request.postDataJSON();
      const existing = cartLines.find((line) => line.productId === productId);
      if (existing) {
        existing.quantity += quantity;
      } else {
        cartLines.push({ productId, quantity });
      }
      return json(route, 200, buildCart());
    }
    if (path === '/api/orders' && method === 'POST') {
      if (options.orderConflict) {
        return json(route, 409, { status: 409, title: 'Conflict', detail: options.orderConflict });
      }
      const cart = buildCart();
      const order = {
        id: 101,
        status: 'NEW',
        total: cart.total,
        createdAt: '2026-11-26T12:00:00Z',
        customerEmail: user?.email,
        items: cart.items.map((item) => ({
          productId: item.productId,
          productName: item.name,
          unitPrice: item.unitPrice,
          quantity: item.quantity,
          lineTotal: item.lineTotal,
        })),
      };
      orders.unshift(order);
      cartLines = [];
      return json(route, 201, order);
    }
    if (path === '/api/orders' && method === 'GET') {
      return json(route, 200, orders);
    }
    if (path === '/api/assistant/ask' && method === 'POST') {
      return json(route, 200, {
        answer: 'Laptop Pro are 14 inch.',
        sources: [{ title: 'Laptop Pro', excerpt: 'Laptop de 14 inch' }],
      });
    }
    return json(route, 404, { status: 404, title: 'Not Found', detail: 'Nu există' });
  };

  await page.route('http://localhost/api/**', handler);
}

export async function recordLoggedOutFrames(page: Page) {
  await page.addInitScript(() => {
    const flags = window as Window & { loggedOutSeen?: boolean };
    flags.loggedOutSeen = false;
    new MutationObserver(() => {
      if (document.body?.innerText.includes('Autentificare')) {
        flags.loggedOutSeen = true;
      }
    }).observe(document, { childList: true, subtree: true, characterData: true });
  });
}

export async function loggedOutWasShown(page: Page) {
  return page.evaluate(() => (window as Window & { loggedOutSeen?: boolean }).loggedOutSeen === true);
}

export async function useRealKeycloak(page: Page) {
  await page.addInitScript(() => sessionStorage.setItem('e2e-real-keycloak', '1'));
}

export async function mockKeycloakTokenFailure(page: Page, tokenStatus: number) {
  const authNavigations: string[] = [];
  page.on('request', (request) => {
    if (
      request.isNavigationRequest() &&
      request.frame() === page.mainFrame() &&
      request.url().startsWith(KEYCLOAK_AUTH_URL)
    ) {
      authNavigations.push(request.url());
    }
  });
  await page.route('http://localhost/realms/online-shop/protocol/openid-connect/3p-cookies/*', (route) =>
    route.fulfill({
      contentType: 'text/html',
      body: "<script>parent.postMessage('supported', '*')</script>",
    }),
  );
  await page.route(`${KEYCLOAK_AUTH_URL}?*`, (route) => {
    const params = new URL(route.request().url()).searchParams;
    const redirectUri = params.get('redirect_uri') ?? '/';
    const state = params.get('state') ?? '';
    const result =
      params.get('prompt') === 'none' ? 'error=login_required' : 'code=invalid-code&session_state=s1';
    return route.fulfill({
      status: 302,
      headers: { location: `${redirectUri}#state=${state}&${result}` },
    });
  });
  await page.route('http://localhost/realms/online-shop/protocol/openid-connect/token', (route) =>
    route.fulfill({
      status: tokenStatus,
      headers: {
        'access-control-allow-origin': route.request().headers()['origin'] ?? '*',
        'access-control-allow-credentials': 'true',
      },
      contentType: 'application/json',
      body: JSON.stringify({ error: 'invalid_grant' }),
    }),
  );
  return authNavigations;
}
