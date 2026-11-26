import type { Page, Route } from '@playwright/test'

export const categories = [
  { id: 1, name: 'Electronice' },
  { id: 2, name: 'Cărți' },
]

export const products = [
  {
    id: 1,
    name: 'Laptop Pro',
    description: 'Laptop de 14 inch',
    price: 4500,
    stock: 5,
    createdAt: '2026-11-01T10:00:00Z',
    category: categories[0],
  },
  {
    id: 2,
    name: 'Căști wireless',
    description: 'Căști cu anulare a zgomotului',
    price: 350,
    stock: 20,
    createdAt: '2026-11-02T10:00:00Z',
    category: categories[0],
  },
  {
    id: 3,
    name: 'Clean Code',
    description: 'Robert C. Martin',
    price: 120,
    stock: 8,
    createdAt: '2026-11-03T10:00:00Z',
    category: categories[1],
  },
]

export const customer = {
  id: 1,
  email: 'ana@example.com',
  fullName: 'Ana Popescu',
  role: 'CUSTOMER',
  authorities: ['CART_MANAGE', 'ORDER_CREATE', 'ORDER_READ_OWN'],
}

export const admin = {
  id: 2,
  email: 'admin@example.com',
  fullName: 'Admin Shop',
  role: 'ADMIN',
  authorities: [
    'CART_MANAGE',
    'ORDER_CREATE',
    'ORDER_READ_OWN',
    'PRODUCT_WRITE',
    'CATEGORY_WRITE',
    'ORDER_READ_ALL',
    'ORDER_MANAGE',
  ],
}

interface CartLine {
  productId: number
  quantity: number
}

interface MockOptions {
  user?: typeof customer
  orderConflict?: string
}

const cors = {
  'access-control-allow-origin': '*',
  'access-control-allow-headers': '*',
  'access-control-allow-methods': '*',
}

function json(route: Route, status: number, body: unknown) {
  return route.fulfill({
    status,
    headers: cors,
    contentType: 'application/json',
    body: JSON.stringify(body),
  })
}

export async function mockApi(page: Page, options: MockOptions = {}) {
  const user = options.user ?? customer
  let cartLines: CartLine[] = []
  const orders: unknown[] = []

  function buildCart() {
    const items = cartLines.map((line) => {
      const product = products.find((p) => p.id === line.productId)!
      return {
        productId: product.id,
        name: product.name,
        unitPrice: product.price,
        quantity: line.quantity,
        lineTotal: product.price * line.quantity,
      }
    })
    return { items, total: items.reduce((sum, item) => sum + item.lineTotal, 0) }
  }

  await page.route('**/api/**', async (route) => {
    const request = route.request()
    const url = new URL(request.url())
    const path = url.pathname
    const method = request.method()

    if (method === 'OPTIONS') {
      return route.fulfill({ status: 204, headers: cors })
    }

    if (path === '/api/auth/login') {
      return json(route, 200, { token: 'fake-token', user })
    }
    if (path === '/api/users/me') {
      return json(route, 200, user)
    }
    if (path === '/api/categories') {
      return json(route, 200, categories)
    }
    if (path === '/api/products' && method === 'GET') {
      const categoryId = url.searchParams.get('categoryId')
      const content = categoryId
        ? products.filter((p) => String(p.category.id) === categoryId)
        : products
      return json(route, 200, {
        content,
        page: 0,
        size: 12,
        totalElements: content.length,
        totalPages: 1,
      })
    }
    if (path === '/api/cart' && method === 'GET') {
      return json(route, 200, buildCart())
    }
    if (path === '/api/cart/items' && method === 'POST') {
      const { productId, quantity } = request.postDataJSON()
      const existing = cartLines.find((line) => line.productId === productId)
      if (existing) {
        existing.quantity += quantity
      } else {
        cartLines.push({ productId, quantity })
      }
      return json(route, 200, buildCart())
    }
    if (path === '/api/orders' && method === 'POST') {
      if (options.orderConflict) {
        return json(route, 409, {
          status: 409,
          title: 'Conflict',
          detail: options.orderConflict,
        })
      }
      const cart = buildCart()
      const order = {
        id: 101,
        status: 'NEW',
        total: cart.total,
        createdAt: '2026-11-26T12:00:00Z',
        customerEmail: user.email,
        items: cart.items.map((item) => ({
          productId: item.productId,
          productName: item.name,
          unitPrice: item.unitPrice,
          quantity: item.quantity,
          lineTotal: item.lineTotal,
        })),
      }
      orders.unshift(order)
      cartLines = []
      return json(route, 201, order)
    }
    if (path === '/api/orders' && method === 'GET') {
      return json(route, 200, orders)
    }
    if (path === '/api/products' && method === 'POST') {
      return json(route, 400, {
        status: 400,
        title: 'Bad Request',
        detail: 'Validation failed',
        errors: {
          name: 'must not be blank',
          price: 'must be greater than 0',
        },
      })
    }
    return json(route, 404, { status: 404, title: 'Not Found', detail: 'Nu există' })
  })
}
