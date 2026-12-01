import { expect, test } from '@playwright/test';
import {
  KEYCLOAK_AUTH_URL,
  KEYCLOAK_REGISTER_URL,
  admin,
  loggedOutWasShown,
  mockApi,
  mockKeycloak,
  recordLoggedOutFrames,
  signIn,
} from './mock-api';

test('vizitatorul pe o rută protejată este trimis la Keycloak', async ({ page }) => {
  // Arrange
  await mockApi(page, { user: null });
  await mockKeycloak(page);

  // Act
  await page.goto('/cart');

  // Assert
  await expect(page).toHaveURL(new RegExp(`^${KEYCLOAK_AUTH_URL}\\?`));
  const redirectUri = new URL(page.url()).searchParams.get('redirect_uri');
  expect(redirectUri).toBe('http://localhost:5176/cart');
});

test('vizitatorul care adaugă în coș este trimis la Keycloak', async ({ page }) => {
  // Arrange
  await mockApi(page, { user: null });
  await mockKeycloak(page);
  await page.goto('/');

  // Act
  await page.getByRole('button', { name: 'Adaugă în coș' }).first().click();

  // Assert
  await expect(page).toHaveURL(new RegExp(`^${KEYCLOAK_AUTH_URL}\\?`));
});

test('„Creează cont” duce la pagina de înregistrare Keycloak', async ({ page }) => {
  // Arrange
  await mockApi(page, { user: null });
  await mockKeycloak(page);
  await page.goto('/');

  // Act
  await page.getByRole('button', { name: 'Creează cont' }).click();

  // Assert
  await expect(page).toHaveURL(new RegExp(`^${KEYCLOAK_REGISTER_URL}\\?`));
});

test('„Creează cont” păstrează ruta curentă pentru întoarcere', async ({ page }) => {
  // Arrange
  await mockApi(page, { user: null });
  await mockKeycloak(page);
  await page.goto('/forbidden');

  // Act
  await page.getByRole('button', { name: 'Creează cont' }).click();

  // Assert
  await expect(page).toHaveURL(new RegExp(`^${KEYCLOAK_REGISTER_URL}\\?`));
  const redirectUri = new URL(page.url()).searchParams.get('redirect_uri');
  expect(redirectUri).toBe('http://localhost:5176/forbidden');
});

test('cât se verifică sesiunea nu apare starea de deconectat', async ({ page }) => {
  // Arrange
  await mockApi(page, { meDelayMs: 600 });
  await mockKeycloak(page);
  await signIn(page);
  await recordLoggedOutFrames(page);

  // Act
  await page.goto('/');
  await expect(page.getByText('Ana Popescu')).toBeVisible();
  await page.getByRole('button', { name: 'Adaugă în coș' }).first().click();

  // Assert
  await expect(page.getByText('a fost adăugat în coș')).toBeVisible();
  await expect(page).toHaveURL('http://localhost:5176/');
  expect(await loggedOutWasShown(page)).toBe(false);
});

test('sesiunea pierdută pe o pagină protejată duce la Keycloak cu întoarcere pe pagină', async ({
  page,
}) => {
  // Arrange
  await mockApi(page);
  await mockKeycloak(page);
  await signIn(page);
  await page.goto('/cart');
  await expect(page.getByRole('heading', { name: 'Coșul meu' })).toBeVisible();

  // Act
  await page.evaluate(() => sessionStorage.removeItem('e2e-session'));
  await page.getByRole('link', { name: 'Comenzi' }).click();

  // Assert
  await expect(page).toHaveURL(new RegExp(`^${KEYCLOAK_AUTH_URL}\\?`));
  const redirectUri = new URL(page.url()).searchParams.get('redirect_uri');
  expect(redirectUri).toBe('http://localhost:5176/orders');
});

test('utilizatorul autentificat își vede numele și poate ieși din cont', async ({ page }) => {
  // Arrange
  await mockApi(page);
  await signIn(page);

  // Act
  await page.goto('/');

  // Assert
  await expect(page.getByText('Ana Popescu')).toBeVisible();
  await expect(page.getByRole('button', { name: 'Autentificare' })).toHaveCount(0);

  // Act
  await page.getByRole('button', { name: 'Ieși din cont' }).click();

  // Assert
  await expect(page.getByRole('button', { name: 'Autentificare' })).toBeVisible();
});

test('CUSTOMER nu vede acțiunile de admin', async ({ page }) => {
  // Arrange
  await mockApi(page);
  await signIn(page);

  // Act
  await page.goto('/');

  // Assert
  await expect(page.getByRole('article')).toHaveCount(3);
  await expect(page.getByRole('link', { name: 'Admin' })).toHaveCount(0);
  await expect(page.getByRole('link', { name: 'Produs nou' })).toHaveCount(0);
  await expect(page.getByRole('link', { name: 'Editează' })).toHaveCount(0);
  await expect(page.getByRole('button', { name: 'Șterge' })).toHaveCount(0);

  // Act
  await page.goto('/admin/products/new');

  // Assert
  await expect(page).toHaveURL('http://localhost:5176/forbidden');
  await expect(page.getByRole('alert')).toHaveText('Nu ai permisiunea să vezi această pagină.');
});

test('ADMIN vede acțiunile de admin', async ({ page }) => {
  // Arrange
  await mockApi(page, { user: admin });
  await signIn(page);

  // Act
  await page.goto('/');

  // Assert
  await expect(page.getByRole('link', { name: 'Admin' })).toBeVisible();
  await expect(page.getByRole('link', { name: 'Produs nou' })).toBeVisible();
  await expect(page.getByRole('link', { name: 'Editează' })).toHaveCount(3);
  await expect(page.getByRole('button', { name: 'Șterge' })).toHaveCount(3);
});
