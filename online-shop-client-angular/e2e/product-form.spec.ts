import { expect, test } from '@playwright/test';
import { admin, mockApi, signIn } from './mock-api';

test('formularul de produs afișează erorile de validare de la server', async ({ page }) => {
  // Arrange
  await mockApi(page, { user: admin });
  await signIn(page);
  await page.goto('/admin/products/new');

  // Act
  await page.getByRole('button', { name: 'Salvează' }).click();

  // Assert
  await expect(page.getByText('must not be blank')).toBeVisible();
  await expect(page.getByText('must be greater than 0')).toBeVisible();
  await expect(page).toHaveURL(/\/admin\/products\/new$/);
});

test('409 la salvare afișează mesajul din detail, apoi produsul se creează', async ({ page }) => {
  // Arrange
  await mockApi(page, { user: admin });
  await signIn(page);
  await page.goto('/admin/products/new');
  await page.getByLabel('Descriere').fill('Duplicat');
  await page.getByLabel('Preț (lei)').fill('10');
  await page.getByLabel('Stoc').fill('2');
  await page.getByLabel('Categorie').selectOption({ label: 'Electronice' });

  // Act
  await page.getByLabel('Nume').fill('Laptop Pro');
  await page.getByRole('button', { name: 'Salvează' }).click();

  // Assert
  await expect(page.getByRole('alert')).toHaveText(
    "Product with name 'Laptop Pro' already exists",
  );
  await expect(page).toHaveURL(/\/admin\/products\/new$/);

  // Act
  await page.getByLabel('Nume').fill('Tastatură');
  await page.getByRole('button', { name: 'Salvează' }).click();

  // Assert
  await expect(page).toHaveURL(/\/$/);
  await expect(page.getByRole('heading', { name: 'Catalog' })).toBeVisible();
});

test('editarea precompletează formularul și salvează modificarea', async ({ page }) => {
  // Arrange
  await mockApi(page, { user: admin });
  await signIn(page);
  await page.goto('/');

  // Act
  await page
    .getByRole('article', { name: 'Laptop Pro' })
    .getByRole('link', { name: 'Editează' })
    .click();

  // Assert
  await expect(page.getByRole('heading', { name: 'Editează produsul' })).toBeVisible();
  await expect(page.getByLabel('Nume')).toHaveValue('Laptop Pro');
  await expect(page.getByLabel('Preț (lei)')).toHaveValue('4500');
  await expect(page.getByLabel('Categorie')).toHaveValue('1');

  // Act
  await page.getByLabel('Preț (lei)').fill('4200');
  await page.getByRole('button', { name: 'Salvează' }).click();

  // Assert
  await expect(page).toHaveURL(/\/$/);
  await expect(
    page.getByRole('article', { name: 'Laptop Pro' }).getByText('4.200,00 lei'),
  ).toBeVisible();
});

test('ștergerea cere confirmare și scoate produsul din catalog', async ({ page }) => {
  // Arrange
  await mockApi(page, { user: admin });
  await signIn(page);
  await page.goto('/');

  // Act
  await page
    .getByRole('article', { name: 'Clean Code' })
    .getByRole('button', { name: 'Șterge' })
    .click();

  // Assert
  await expect(page.getByRole('dialog', { name: 'Ștergi produsul?' })).toBeVisible();

  // Act
  await page.getByRole('dialog').getByRole('button', { name: 'Șterge' }).click();

  // Assert
  await expect(page.getByRole('article')).toHaveCount(2);
  await expect(page.getByRole('heading', { name: 'Clean Code' })).toHaveCount(0);
});
