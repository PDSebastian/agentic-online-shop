import type { Page } from '@playwright/test'
import { browserTest as test, expect } from '../../src/fixtures.ts'
import { card, search, signIn } from '../../src/ui.ts'

test.describe.configure({ mode: 'serial' })

const SLUG = 'admin-crud'

async function fillForm(page: Page, name: string, price: string): Promise<void> {
  await page.getByLabel('Nume').fill(name)
  await page.getByLabel('Descriere').fill('created by online-shop-e2e')
  await page.getByLabel('Preț (lei)').fill(price)
  await page.getByLabel('Stoc').fill('4')
  await page.getByLabel('Categorie').selectOption({ index: 1 })
}

test('adminul vede „Admin” și creează un produs', async ({ page, baseURL, adminAccount, products }) => {
  const name = `${products.prefix}${SLUG}`
  await signIn(page, adminAccount)
  await expect(page.getByRole('link', { name: 'Admin' })).toBeVisible()
  await expect(page.getByRole('link', { name: 'Produs nou' })).toBeVisible()

  await page.goto('/admin/products/new')
  await fillForm(page, name, '12.5')
  await page.getByRole('button', { name: 'Salvează' }).click()

  await expect(page).toHaveURL(`${baseURL}/`)
  await search(page, name)
  await expect(card(page, name)).toHaveCount(1)
})

test('numele duplicat arată mesajul de 409 în formular', async ({ page, baseURL, adminAccount, products, guard }) => {
  guard.allow(/\b409\b/)
  const name = `${products.prefix}${SLUG}`
  await signIn(page, adminAccount)

  await page.goto('/admin/products/new')
  await fillForm(page, name, '12.5')
  await page.getByRole('button', { name: 'Salvează' }).click()

  await expect(page.getByRole('alert').filter({ hasText: /already exists/ })).toBeVisible()
  await expect(page).toHaveURL(`${baseURL}/admin/products/new`)
})

test('adminul editează prețul unui produs', async ({ page, baseURL, adminAccount, products }) => {
  const name = `${products.prefix}${SLUG}`
  await signIn(page, adminAccount)
  await search(page, name)

  await card(page, name).getByRole('link', { name: 'Editează' }).click()
  await page.getByLabel('Preț (lei)').fill('99')
  await page.getByRole('button', { name: 'Salvează' }).click()

  await expect(page).toHaveURL(`${baseURL}/`)
  await search(page, name)
  await expect(card(page, name)).toContainText('99')
})

test('adminul șterge produsul', async ({ page, adminAccount, products, admin }) => {
  const name = `${products.prefix}${SLUG}`
  await signIn(page, adminAccount)
  await search(page, name)

  await card(page, name).getByRole('button', { name: 'Șterge' }).click()
  await page.getByRole('dialog').getByRole('button', { name: 'Șterge' }).click()

  await expect(card(page, name)).toHaveCount(0)
  expect((await admin.searchProducts(name)).totalElements).toBe(0)
})
