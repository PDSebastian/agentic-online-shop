import { expect, test } from '@playwright/test';
import { mockApi, signIn } from './mock-api';

test('adaugă în coș, plasează comanda și o vede în „Comenzile mele”', async ({ page }) => {
  // Arrange
  await mockApi(page);
  await signIn(page);
  await page.goto('/');

  // Act
  await page
    .getByRole('article', { name: 'Laptop Pro' })
    .getByRole('button', { name: 'Adaugă în coș' })
    .click();

  // Assert
  await expect(page.getByRole('alert')).toContainText('Laptop Pro');

  // Act
  await page.getByRole('link', { name: 'Coș' }).click();

  // Assert
  await expect(page.getByRole('row', { name: /Laptop Pro/ })).toHaveCount(1);
  await expect(page.getByText(/^Total:/)).toContainText('4.500');

  // Act
  await page.getByRole('button', { name: 'Plasează comanda' }).click();

  // Assert
  await expect(page).toHaveURL(/\/orders$/);
  await expect(page.getByRole('heading', { name: 'Comenzile mele' })).toBeVisible();
  await expect(page.getByRole('article')).toHaveCount(1);
  await expect(page.getByRole('article')).toContainText('Laptop Pro');
  await expect(page.getByRole('article')).toContainText('Nouă');
});

test('409 la plasare afișează mesajul din detail', async ({ page }) => {
  // Arrange
  await mockApi(page, { orderConflict: 'Insufficient stock for product Laptop Pro' });
  await signIn(page);
  await page.goto('/');
  await page
    .getByRole('article', { name: 'Laptop Pro' })
    .getByRole('button', { name: 'Adaugă în coș' })
    .click();
  await page.getByRole('link', { name: 'Coș' }).click();

  // Act
  await page.getByRole('button', { name: 'Plasează comanda' }).click();

  // Assert
  await expect(page.getByRole('alert')).toHaveText('Insufficient stock for product Laptop Pro');
  await expect(page).toHaveURL(/\/cart$/);
});

test('„Comenzile mele” fără comenzi arată starea goală', async ({ page }) => {
  // Arrange
  await mockApi(page);
  await signIn(page);

  // Act
  await page.goto('/orders');

  // Assert
  await expect(page.getByText('Nu ai nicio comandă.')).toBeVisible();
});

test('asistentul răspunde cu surse', async ({ page }) => {
  // Arrange
  await mockApi(page);
  await signIn(page);
  await page.goto('/assistant');

  // Act
  await page.getByLabel('Întrebare').fill('Ce dimensiune are Laptop Pro?');
  await page.getByRole('button', { name: 'Întreabă' }).click();

  // Assert
  await expect(page.getByText('Laptop Pro are 14 inch.')).toBeVisible();
  await expect(page.getByText('Surse')).toBeVisible();
  await expect(page.getByText('Laptop de 14 inch')).toBeVisible();
});
