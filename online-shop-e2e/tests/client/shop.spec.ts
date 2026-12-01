import { browserTest as test, expect } from '../../src/fixtures.ts'
import { card, search, signIn } from '../../src/ui.ts'

test.afterEach(async ({ customer }) => {
  await customer.api.emptyCart()
})

test('coș, comandă și „Comenzile mele”', async ({ page, baseURL, customer, products, admin }) => {
  const product = await products.create('order', { price: 25, stock: 5 })
  await customer.api.emptyCart()
  await signIn(page, customer)
  await search(page, product.name)

  await card(page, product.name).getByRole('button', { name: 'Adaugă în coș' }).click()
  await expect(page.getByText(`„${product.name}” a fost adăugat în coș.`)).toBeVisible()
  await page.getByRole('link', { name: 'Coș' }).click()
  await expect(page.getByRole('row').filter({ hasText: product.name })).toBeVisible()
  await page.getByRole('button', { name: 'Plasează comanda' }).click()

  await expect(page).toHaveURL(`${baseURL}/orders`)
  await expect(page.getByRole('heading', { name: 'Comenzile mele' })).toBeVisible()
  const order = page.locator('article').filter({ hasText: product.name })
  await expect(order).toHaveCount(1)
  await expect(order).toContainText('Nouă')
  await expect(order).toContainText('× 1')
  const after = await admin.expect(admin.call<{ stock: number }>('GET', `/api/products/${product.id}`), 200)
  expect(after.stock).toBe(4)
  expect((await customer.api.cart()).items).toEqual([])
})

test('stoc insuficient: comanda este refuzată cu mesajul de 409', async ({ page, baseURL, customer, products, guard }) => {
  guard.allow(/\b409\b/)
  const product = await products.create('stock', { stock: 1 })
  await customer.api.emptyCart()
  expect((await customer.api.addToCart(product.id, 2)).status).toBe(200)
  await signIn(page, customer)

  await page.getByRole('link', { name: 'Coș' }).click()
  await expect(page.getByRole('row').filter({ hasText: product.name })).toBeVisible()
  await page.getByRole('button', { name: 'Plasează comanda' }).click()

  await expect(page.getByRole('alert').filter({ hasText: /Insufficient stock/ })).toBeVisible()
  await expect(page).toHaveURL(`${baseURL}/cart`)
  await expect(page.getByRole('row').filter({ hasText: product.name })).toBeVisible()
})

test('clientul pe o rută de admin ajunge la /forbidden', async ({ page, baseURL, customer }) => {
  await signIn(page, customer)

  await page.goto('/admin/products/new')

  await expect(page).toHaveURL(`${baseURL}/forbidden`)
  await expect(page.getByText('Nu ai permisiunea să vezi această pagină.')).toBeVisible()
  await expect(page.getByRole('link', { name: 'Admin' })).toHaveCount(0)
  await expect(page.getByRole('link', { name: 'Produs nou' })).toHaveCount(0)
})
