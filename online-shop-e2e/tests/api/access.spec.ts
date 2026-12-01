import { test, expect } from '../../src/fixtures.ts'
import { env } from '../../src/env.ts'
import { http } from '../../src/http.ts'
import type { Order, ProblemDetail, Product } from '../../src/types.ts'

const PRODUCT = { name: '', description: 'd', price: 1, stock: 1, categoryId: 1 }

interface Route {
  method: string
  path: string
  body?: unknown
}

const NEEDS_LOGIN: Route[] = [
  { method: 'GET', path: '/api/users/me' },
  { method: 'GET', path: '/api/cart' },
  { method: 'POST', path: '/api/cart/items', body: { productId: 1, quantity: 1 } },
  { method: 'GET', path: '/api/orders' },
  { method: 'POST', path: '/api/orders' },
  { method: 'POST', path: '/api/products', body: PRODUCT },
  { method: 'POST', path: '/api/categories', body: { name: 'x' } },
  { method: 'GET', path: '/api/admin/orders' },
  { method: 'POST', path: '/api/assistant/ask', body: { question: 'x' } },
  { method: 'POST', path: '/api/assistant/index' },
]

const ADMIN_ONLY: Route[] = [
  { method: 'POST', path: '/api/products', body: { ...PRODUCT, name: 'e2e-denied' } },
  { method: 'PUT', path: '/api/products/1', body: { ...PRODUCT, name: 'e2e-denied' } },
  { method: 'DELETE', path: '/api/products/1' },
  { method: 'POST', path: '/api/categories', body: { name: 'e2e-denied' } },
  { method: 'PUT', path: '/api/categories/1', body: { name: 'e2e-denied' } },
  { method: 'DELETE', path: '/api/categories/1' },
  { method: 'GET', path: '/api/admin/orders' },
  { method: 'GET', path: '/api/admin/orders/1' },
  { method: 'PATCH', path: '/api/admin/orders/1/status', body: { status: 'PAID' } },
  { method: 'POST', path: '/api/assistant/index' },
]

for (const route of NEEDS_LOGIN) {
  test(`fără token: ${route.method} ${route.path} -> 401`, async () => {
    const response = await http('GET' === route.method ? 'GET' : route.method, `${env.shop}${route.path}`, {
      body: route.body,
    })

    expect(response.status).toBe(401)
  })
}

for (const path of ['/api/products', '/api/categories', '/api/products/1']) {
  test(`token invalid pe ruta publică ${path} -> 401`, async () => {
    const response = await http('GET', `${env.shop}${path}`, { token: 'not.a.valid.token' })

    expect(response.status).toBe(401)
  })
}

for (const route of ADMIN_ONLY) {
  test(`client: ${route.method} ${route.path} -> 403`, async ({ customer }) => {
    const response = await customer.api.call(route.method, route.path, { body: route.body })

    expect(response.status).toBe(403)
  })
}

test('rutele publice răspund 200 fără token', async ({ products }) => {
  const product = await products.create('public')

  for (const path of ['/api/products', '/api/categories', '/api/categories/1', `/api/products/${product.id}`]) {
    expect((await http('GET', `${env.shop}${path}`)).status, path).toBe(200)
  }
})

test('404: resurse care nu există', async ({ admin, customer }) => {
  const missing = 999_999_999

  expect((await admin.call('GET', `/api/products/${missing}`)).status).toBe(404)
  expect((await admin.call('PUT', `/api/products/${missing}`, { body: { ...PRODUCT, name: 'e2e-missing' } })).status).toBe(404)
  expect((await admin.call('DELETE', `/api/products/${missing}`)).status).toBe(404)
  expect((await admin.call('GET', `/api/categories/${missing}`)).status).toBe(404)
  expect((await admin.call('GET', `/api/admin/orders/${missing}`)).status).toBe(404)
  expect((await customer.api.call('GET', `/api/orders/${missing}`)).status).toBe(404)
  expect((await customer.api.addToCart(missing, 1)).status).toBe(404)
  expect((await customer.api.call('PUT', `/api/cart/items/${missing}`, { body: { quantity: 1 } })).status).toBe(404)
  expect((await customer.api.call('DELETE', `/api/cart/items/${missing}`)).status).toBe(404)
})

test('404: comanda altui cont nu se vede', async ({ customer, otherCustomer, admin, products }) => {
  const product = await products.create('foreign-order')
  await customer.api.emptyCart()
  expect((await customer.api.addToCart(product.id, 1)).status).toBe(200)
  const placed = await customer.api.placeOrder()
  expect(placed.status).toBe(201)
  const order = placed.json as Order

  expect((await otherCustomer.api.call('GET', `/api/orders/${order.id}`)).status).toBe(404)
  expect((await customer.api.call('GET', `/api/orders/${order.id}`)).status).toBe(200)
  expect((await admin.call('GET', `/api/admin/orders/${order.id}`)).status).toBe(200)
  const others = await otherCustomer.api.expect(otherCustomer.api.call<Order[]>('GET', '/api/orders'), 200)
  expect(others.map((entry) => entry.id)).not.toContain(order.id)
})

test('201 + Location la crearea produsului, apoi 200 pe adresa din Location', async ({ admin, products, categories }) => {
  const first = categories[0]
  const response = await admin.createProduct({
    name: `${products.prefix}created`,
    description: 'd',
    price: 5,
    stock: 2,
    categoryId: first?.id ?? 1,
  })

  expect(response.status).toBe(201)
  const location = response.headers.get('location') ?? ''
  const created = response.json as Product
  expect(new URL(location, env.shop).origin).toBe(new URL(env.shop).origin)
  expect(new URL(location, env.shop).pathname).toBe(`/api/products/${created.id}`)
  expect((await http('GET', new URL(location, env.shop).toString())).status).toBe(200)
})

test('201 + Location la crearea categoriei, apoi 204 la ștergere', async ({ admin }) => {
  const name = `e2e-${env.runId}-category`
  const response = await admin.call<{ id: number }>('POST', '/api/categories', { body: { name } })

  expect(response.status).toBe(201)
  const location = response.headers.get('location') ?? ''
  expect(new URL(location, env.shop).origin).toBe(new URL(env.shop).origin)
  expect(new URL(location, env.shop).pathname).toBe(`/api/categories/${response.json?.id}`)
  const duplicate = await admin.call<ProblemDetail>('POST', '/api/categories', { body: { name } })
  expect(duplicate.status).toBe(409)
  expect((await admin.call('DELETE', `/api/categories/${response.json?.id}`)).status).toBe(204)
})

test('409: nume de produs duplicat, ca ProblemDetail', async ({ admin, products }) => {
  const product = await products.create('duplicate')

  const response = await admin.createProduct({ ...PRODUCT, name: product.name, categoryId: product.category.id })

  expect(response.status).toBe(409)
  const problem = response.json as unknown as ProblemDetail
  expect(problem.status).toBe(409)
  expect(problem.title).toBe('Conflict')
  expect(problem.detail).toContain('already exists')
})

test('409: categoria cu produse nu se șterge', async ({ admin, products }) => {
  const product = await products.create('in-category')

  const response = await admin.call<ProblemDetail>('DELETE', `/api/categories/${product.category.id}`)

  expect(response.status).toBe(409)
})

test('409: comandă cu coșul gol', async ({ customer }) => {
  await customer.api.emptyCart()

  const response = await customer.api.placeOrder()

  expect(response.status).toBe(409)
  expect((response.json as unknown as ProblemDetail).detail).toBe('Cannot place an order with an empty cart')
})

test('409: stoc insuficient, iar comanda nu se plasează', async ({ customer, products, admin }) => {
  const product = await products.create('low-stock', { stock: 1 })
  await customer.api.emptyCart()
  expect((await customer.api.addToCart(product.id, 2)).status).toBe(200)

  const response = await customer.api.placeOrder()

  expect(response.status).toBe(409)
  expect((response.json as unknown as ProblemDetail).detail).toContain('Insufficient stock')
  const after = await admin.expect(admin.call<Product>('GET', `/api/products/${product.id}`), 200)
  expect(after.stock).toBe(1)
  await customer.api.emptyCart()
})

test('409: tranziție de stare nepermisă; 200 pe cea permisă', async ({ customer, admin, products }) => {
  const product = await products.create('transition')
  await customer.api.emptyCart()
  expect((await customer.api.addToCart(product.id, 1)).status).toBe(200)
  const order = (await customer.api.placeOrder()).json as Order

  const skipped = await admin.call<ProblemDetail>('PATCH', `/api/admin/orders/${order.id}/status`, {
    body: { status: 'SHIPPED' },
  })
  const paid = await admin.call<Order>('PATCH', `/api/admin/orders/${order.id}/status`, { body: { status: 'PAID' } })

  expect(skipped.status).toBe(409)
  expect(paid.status).toBe(200)
  expect(paid.json?.status).toBe('PAID')
})

test('400: validarea produsului numește câmpurile', async ({ admin }) => {
  const response = await admin.call<ProblemDetail>('POST', '/api/products', {
    body: { name: '', description: 'd', price: -1, stock: -1, categoryId: 1 },
  })

  expect(response.status).toBe(400)
  expect(response.json?.errors).toBeTruthy()
  expect(Object.keys(response.json?.errors ?? {})).toEqual(expect.arrayContaining(['name', 'price']))
})

test('400: corp JSON invalid și cantitate 0 în coș', async ({ admin, customer, products }) => {
  const product = await products.create('bad-body')

  const broken = await admin.call<ProblemDetail>('POST', '/api/products', { body: '{not json' })
  const zero = await customer.api.addToCart(product.id, 0)

  expect(broken.status).toBe(400)
  expect(broken.text).not.toMatch(/stackTrace|\.java:\d+/)
  expect(zero.status).toBe(400)
})
