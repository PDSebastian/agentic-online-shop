import type { Cookie, Page } from '@playwright/test'
import { browserTest as test, expect } from '../../src/fixtures.ts'
import { env } from '../../src/env.ts'
import { keycloakLogin } from '../../src/ui.ts'

const SESSION_COOKIES = /^(_oauth2_proxy(_\d+)?|grafana_session|KEYCLOAK_IDENTITY|AUTH_SESSION_ID)$/
const REQUIRED = [/^_oauth2_proxy(_\d+)?$/, /^grafana_session$/, /^KEYCLOAK_IDENTITY$/]

function expectPresent(cookies: Cookie[]): void {
  for (const pattern of REQUIRED) {
    expect(cookies.some((cookie) => pattern.test(cookie.name)), `a cookie matching ${pattern}`).toBe(true)
  }
}

async function sessionCookies(page: Page, email: string, password: string): Promise<Cookie[]> {
  await page.goto('/swagger-ui.html')
  await keycloakLogin(page, email, password)
  await expect(page.locator('.opblock-tag').first()).toBeVisible({ timeout: 30_000 })
  await page.goto('/grafana/')
  await expect.poll(async () => (await page.request.get('/grafana/api/user')).status(), { timeout: 30_000 }).toBe(200)
  return (await page.context().cookies()).filter((cookie) => SESSION_COOKIES.test(cookie.name))
}

test('cookie-urile de sesiune (Keycloak, oauth2-proxy, Grafana) sunt HttpOnly', async ({ page, adminAccount, guard }) => {
  guard.allow(/userstorage\.grafana\.app/, /Failed to load resource: the server responded with a status of 404/)

  const cookies = await sessionCookies(page, adminAccount.email, adminAccount.password)

  expectPresent(cookies)
  for (const cookie of cookies) {
    expect(cookie.httpOnly, `${cookie.name} HttpOnly`).toBe(true)
  }
})

test('cookie-urile de sesiune au atributul Secure pe https', async ({ page, adminAccount, guard }) => {
  test.skip(!env.https, 'ținta e http (SHOP_URL=http://localhost): oauth2-proxy și Grafana pun Secure doar pe https')
  guard.allow(/userstorage\.grafana\.app/, /Failed to load resource: the server responded with a status of 404/)

  const cookies = await sessionCookies(page, adminAccount.email, adminAccount.password)

  expectPresent(cookies)
  for (const cookie of cookies) {
    expect(cookie.secure, `${cookie.name} Secure`).toBe(true)
  }
})
