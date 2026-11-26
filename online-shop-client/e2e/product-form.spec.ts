import { expect, test } from '@playwright/test'
import { admin, mockApi } from './mock-api'

test('formularul de produs afișează erorile de validare de la server', async ({ page }) => {
  // Arrange
  await mockApi(page, { user: admin })
  await page.addInitScript(() => localStorage.setItem('token', 'fake-token'))

  // Act
  await page.goto('/admin/products/new')
  await page.getByTestId('product-submit').click()

  // Assert
  await expect(page.getByTestId('error-name')).toHaveText('must not be blank')
  await expect(page.getByTestId('error-price')).toHaveText('must be greater than 0')
  await expect(page).toHaveURL(/\/admin\/products\/new$/)
})
