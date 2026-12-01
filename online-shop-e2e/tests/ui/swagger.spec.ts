import { request, type Page } from '@playwright/test'
import { browserTest as test, expect } from '../../src/fixtures.ts'
import { env } from '../../src/env.ts'
import { keycloakLogin, waitForKeycloak } from '../../src/ui.ts'

const DENIED = 'The API documentation is only for accounts with the ADMIN role'

async function openSwaggerAsAdmin(page: Page, email: string, password: string): Promise<void> {
  await page.goto('/swagger-ui.html')
  await keycloakLogin(page, email, password)
  await expect(page.locator('.opblock-tag').first()).toBeVisible({ timeout: 30_000 })
}

test('fără sesiune: redirect la Keycloak și specificația nu apare', async ({ page }) => {
  const anonymous = await request.newContext({ ignoreHTTPSErrors: env.insecureTls, maxRedirects: 0 })
  try {
    for (const path of ['/swagger-ui.html', '/swagger-ui/index.html', '/v3/api-docs', '/v3/api-docs.yaml']) {
      const response = await anonymous.get(`${env.shop}${path}`)
      const body = await response.text()

      expect(response.status(), path).toBe(302)
      expect(response.headers()['location'], path).toContain('/oauth2/start')
      expect(body, path).not.toMatch(/"openapi"|openapi:|"paths"|swagger-ui-bundle/)
    }
  } finally {
    await anonymous.dispose()
  }

  await page.goto('/swagger-ui.html')

  await waitForKeycloak(page)
  await expect(page.locator('#username')).toBeVisible()
  await expect(page.locator('.swagger-ui')).toHaveCount(0)
})

test('client: pagina 403 și nicio specificație', async ({ page, customer, guard }) => {
  guard.allow(/\b403\b/)
  const documentStatuses: number[] = []
  page.on('response', (response) => {
    if (response.request().isNavigationRequest()) {
      documentStatuses.push(response.status())
    }
  })
  await page.goto('/swagger-ui.html')

  await keycloakLogin(page, customer.email, customer.password)

  await expect(page.getByText(DENIED)).toBeVisible({ timeout: 30_000 })
  expect(documentStatuses.at(-1)).toBe(403)
  await expect(page.locator('.swagger-ui')).toHaveCount(0)
  const spec = await page.request.get('/v3/api-docs', { maxRedirects: 0 })
  expect(spec.status()).not.toBe(200)
  expect(await spec.text()).not.toMatch(/"openapi"|"paths"/)
  await page.goto('/v3/api-docs')
  await expect(page.getByText(DENIED)).toBeVisible({ timeout: 30_000 })
})

test('admin: Swagger UI se încarcă, „Servers” este SHOP_URL', async ({ page, adminAccount }) => {
  await openSwaggerAsAdmin(page, adminAccount.email, adminAccount.password)

  await expect(page.locator('.opblock').first()).toBeVisible()
  const servers = page.locator('.servers select')
  await expect(servers).toHaveCount(1)
  expect(await servers.inputValue()).toBe(env.shop)
  const options = await servers.locator('option').allInnerTexts()
  expect(options).toHaveLength(1)
  expect(options[0]).toMatch(new RegExp(`^${env.shop.replace(/[.*+?^${}()|[\]\\]/g, '\\$&')}( |$)`))
})

test('admin: Authorize (PKCE), POST 201 din Swagger, produsul se șterge apoi', async ({ page, adminAccount, admin, products, categories }) => {
  const name = `${products.prefix}swagger`
  const categoryId = categories[0]?.id ?? 1
  const swaggerAuthRequests: string[] = []
  page.context().on('request', (request) => {
    if (request.url().includes('client_id=online-shop-swagger')) {
      swaggerAuthRequests.push(request.url())
    }
  })
  await openSwaggerAsAdmin(page, adminAccount.email, adminAccount.password)

  await page.getByRole('button', { name: 'Authorize' }).first().click()
  const checkboxes = page.locator('.dialog-ux input[type=checkbox]')
  for (const checkbox of await checkboxes.all()) {
    if (!(await checkbox.isChecked())) {
      await page.locator(`label[for="${await checkbox.getAttribute('id')}"]`).click()
    }
  }
  const popup = page.context().waitForEvent('page')
  await page.locator('.dialog-ux button.authorize').first().click()
  await (await popup).waitForEvent('close', { timeout: 30_000 })
  await expect(page.locator('.dialog-ux')).toContainText('Authorized')
  await page.locator('.dialog-ux').getByRole('button', { name: 'Close' }).click()

  expect(swaggerAuthRequests.some((url) => url.includes('code_challenge_method=S256') && url.includes('code_challenge='))).toBe(true)
  const operation = page.locator('.opblock-post', { has: page.locator('[data-path="/api/products"]') }).first()
  await operation.locator('.opblock-summary-control').click()
  await operation.getByRole('button', { name: 'Try it out' }).click()
  await operation
    .locator('textarea.body-param__text')
    .fill(JSON.stringify({ name, description: 'created from Swagger by online-shop-e2e', price: 5, stock: 1, categoryId }))
  await operation.getByRole('button', { name: 'Execute' }).click()

  const status = operation.locator('.live-responses-table tbody .response-col_status').first()
  await expect(status).toHaveText(/201/, { timeout: 30_000 })
  const created = await admin.searchProducts(name)
  expect(created.totalElements).toBe(1)
  expect(await admin.deleteProduct(created.content[0]?.id ?? 0)).toBe(204)
  expect((await admin.searchProducts(name)).totalElements).toBe(0)
})

test('după sign_out Swagger cere din nou login', async ({ page, adminAccount }) => {
  await openSwaggerAsAdmin(page, adminAccount.email, adminAccount.password)

  await page.goto('/oauth2/sign_out')
  await page.goto('/swagger-ui.html')

  await waitForKeycloak(page)
  await expect(page.locator('#username')).toBeVisible()
  await expect(page.locator('.swagger-ui')).toHaveCount(0)
})
