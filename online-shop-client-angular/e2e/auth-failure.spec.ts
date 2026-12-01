import { expect, test } from '@playwright/test';
import { mockApi, mockKeycloakTokenFailure, useRealKeycloak } from './mock-api';

for (const tokenStatus of [400, 503]) {
  test(`schimbul codului eșuat (${tokenStatus}) nu pornește o buclă de redirecționări`, async ({
    page,
  }) => {
    // Arrange
    await mockApi(page, { user: null });
    await useRealKeycloak(page);
    const authNavigations = await mockKeycloakTokenFailure(page, tokenStatus);

    // Act
    await page.goto('/cart').catch(() => undefined);
    await page.waitForTimeout(1500);

    // Assert
    expect(authNavigations.length).toBeLessThanOrEqual(1);
    await expect(page.getByText('Autentificarea a eșuat.')).toBeVisible();
    await expect(page.getByRole('button', { name: 'Încearcă din nou' })).toBeVisible();
    expect(page.url()).not.toMatch(/state=|code=|session_state=/);
  });
}

test('„Încearcă din nou” pornește exact o nouă autentificare', async ({ page }) => {
  // Arrange
  await mockApi(page, { user: null });
  await useRealKeycloak(page);
  const authNavigations = await mockKeycloakTokenFailure(page, 400);
  await page.goto('/cart');
  await expect(page.getByText('Autentificarea a eșuat.')).toBeVisible();
  const before = authNavigations.length;

  // Act
  await page.getByRole('button', { name: 'Încearcă din nou' }).click();
  await expect(page.getByText('Autentificarea a eșuat.')).toBeVisible();
  await page.waitForTimeout(1000);

  // Assert
  expect(authNavigations.length).toBe(before + 1);
  const redirectUri = new URL(authNavigations.at(-1) ?? '').searchParams.get('redirect_uri');
  expect(redirectUri).toBe('http://localhost:4201/cart');
});
