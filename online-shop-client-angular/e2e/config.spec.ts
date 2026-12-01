import { expect, test } from '@playwright/test';
import { mockApi } from './mock-api';

test('config.json lipsă afișează un mesaj clar', async ({ page }) => {
  // Arrange
  await mockApi(page, { user: null });
  await page.route('**/config.json', (route) => route.fulfill({ status: 404, body: '' }));

  // Act
  await page.goto('/');

  // Assert
  await expect(page.getByTestId('config-error')).toContainText('Aplicația nu a putut porni');
  await expect(page.getByTestId('config-error')).toContainText(
    'Nu am putut încărca config.json (404).',
  );
});

test('config.json invalid afișează cheile cerute', async ({ page }) => {
  // Arrange
  await mockApi(page, { user: null });
  await page.route('**/config.json', (route) =>
    route.fulfill({ contentType: 'application/json', body: JSON.stringify({ apiUrl: 'x' }) }),
  );

  // Act
  await page.goto('/');

  // Assert
  await expect(page.getByTestId('config-error')).toContainText('config.json este invalid');
  await expect(page.getByTestId('config-error')).toContainText('keycloakUrl');
});

test('adresele din config.json sunt cele folosite de client', async ({ page }) => {
  // Arrange
  await mockApi(page, { user: null });
  await page.route('**/config.json', (route) =>
    route.fulfill({
      contentType: 'application/json',
      body: JSON.stringify({
        apiUrl: 'http://localhost',
        aiUrl: 'http://localhost',
        keycloakUrl: 'http://localhost',
        realm: 'altul',
        clientId: 'alt-client',
      }),
    }),
  );
  await page.route('http://localhost/realms/**', (route) =>
    route.fulfill({ contentType: 'text/html', body: '<h1>Keycloak</h1>' }),
  );
  await page.goto('/');

  // Act
  await page.getByRole('button', { name: 'Autentificare' }).click();

  // Assert
  await expect(page).toHaveURL(
    /\/realms\/altul\/protocol\/openid-connect\/auth\?client_id=alt-client/,
  );
});
