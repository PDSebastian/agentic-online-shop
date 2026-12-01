import { expect, test } from '@playwright/test';
import { mockApi } from './mock-api';

test('catalogul afișează produsele și filtrează pe categorie', async ({ page }) => {
  // Arrange
  await mockApi(page, { user: null });

  // Act
  await page.goto('/');

  // Assert
  await expect(page.getByRole('article')).toHaveCount(3);
  await expect(page.getByRole('heading', { name: 'Laptop Pro' })).toBeVisible();

  // Act
  await page.getByLabel('Categorie').selectOption({ label: 'Cărți' });

  // Assert
  await expect(page.getByRole('article')).toHaveCount(1);
  await expect(page.getByRole('heading', { name: 'Clean Code' })).toBeVisible();
  await expect(page.getByRole('heading', { name: 'Laptop Pro' })).toHaveCount(0);
});

test('căutarea filtrează după nume și arată starea goală', async ({ page }) => {
  // Arrange
  await mockApi(page, { user: null });
  await page.goto('/');

  // Act
  await page.getByLabel('Caută').fill('căști');
  await page.getByRole('button', { name: 'Caută' }).click();

  // Assert
  await expect(page.getByRole('article')).toHaveCount(1);
  await expect(page.getByRole('heading', { name: 'Căști wireless' })).toBeVisible();

  // Act
  await page.getByLabel('Caută').fill('inexistent');
  await page.getByRole('button', { name: 'Caută' }).click();

  // Assert
  await expect(page.getByText('Nu am găsit niciun produs.')).toBeVisible();
});

test('paginarea trece între pagini', async ({ page }) => {
  // Arrange
  await mockApi(page, { user: null, extraProducts: 10 });

  // Act
  await page.goto('/');

  // Assert
  await expect(page.getByRole('article')).toHaveCount(12);
  await expect(page.getByText('Pagina 1 din 2')).toBeVisible();
  await expect(page.getByRole('button', { name: 'Înapoi' })).toBeDisabled();

  // Act
  await page.getByRole('button', { name: 'Înainte' }).click();

  // Assert
  await expect(page.getByText('Pagina 2 din 2')).toBeVisible();
  await expect(page.getByRole('article')).toHaveCount(1);
  await expect(page.getByRole('button', { name: 'Înainte' })).toBeDisabled();
});

test('sortarea schimbă ordinea produselor', async ({ page }) => {
  // Arrange
  await mockApi(page, { user: null });
  await page.goto('/');
  await expect(page.getByRole('article')).toHaveCount(3);

  // Act
  await page.getByLabel('Sortare').selectOption({ label: 'Preț descrescător' });

  // Assert
  await expect(page.getByRole('article').first().getByRole('heading')).toHaveText('Laptop Pro');

  // Act
  await page.getByLabel('Sortare').selectOption({ label: 'Preț crescător' });

  // Assert
  await expect(page.getByRole('article').first().getByRole('heading')).toHaveText('Clean Code');
});
