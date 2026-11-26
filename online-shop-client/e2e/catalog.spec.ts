import { expect, test } from '@playwright/test'
import { mockApi } from './mock-api'

test('catalogul afișează produsele și filtrează pe categorie', async ({ page }) => {
  // Arrange
  await mockApi(page)

  // Act
  await page.goto('/')

  // Assert
  await expect(page.getByTestId('product-card')).toHaveCount(3)
  await expect(page.getByText('Laptop Pro')).toBeVisible()

  // Act
  await page.getByTestId('category-filter').selectOption({ label: 'Cărți' })

  // Assert
  await expect(page.getByTestId('product-card')).toHaveCount(1)
  await expect(page.getByText('Clean Code')).toBeVisible()
  await expect(page.getByText('Laptop Pro')).toHaveCount(0)
})
