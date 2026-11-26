import { expect, test, type Page } from '@playwright/test'
import { mockApi } from './mock-api'

async function loginFromCatalog(page: Page) {
  await page.goto('/')
  await page.getByTestId('add-to-cart-1').click()
  await expect(page).toHaveURL(/\/login$/)
  await page.getByLabel('Email').fill('ana@example.com')
  await page.getByLabel('Parolă').fill('parola123')
  await page.getByTestId('login-submit').click()
  await expect(page).toHaveURL(/\/$/)
  await expect(page.getByTestId('user-name')).toHaveText('Ana Popescu')
}

test('login, adaugă în coș, plasează comanda și o vede în comenzi', async ({ page }) => {
  // Arrange
  await mockApi(page)

  // Act
  await loginFromCatalog(page)
  await page.getByTestId('add-to-cart-1').click()
  await expect(page.getByTestId('cart-message')).toContainText('Laptop Pro')
  await page.getByRole('link', { name: 'Coș' }).click()

  // Assert
  await expect(page.getByTestId('cart-row')).toHaveCount(1)
  await expect(page.getByTestId('cart-total')).toContainText('4.500')

  // Act
  await page.getByTestId('place-order').click()

  // Assert
  await expect(page).toHaveURL(/\/orders$/)
  await expect(page.getByTestId('order-card')).toHaveCount(1)
  await expect(page.getByTestId('order-card')).toContainText('Laptop Pro')
  await expect(page.getByTestId('order-status')).toHaveText('Nouă')
})

test('409 la plasare afișează mesajul din detail', async ({ page }) => {
  // Arrange
  await mockApi(page, { orderConflict: 'Insufficient stock for product Laptop Pro' })

  // Act
  await loginFromCatalog(page)
  await page.getByTestId('add-to-cart-1').click()
  await page.getByRole('link', { name: 'Coș' }).click()
  await page.getByTestId('place-order').click()

  // Assert
  await expect(page.getByTestId('cart-error')).toHaveText(
    'Insufficient stock for product Laptop Pro',
  )
  await expect(page).toHaveURL(/\/cart$/)
})
