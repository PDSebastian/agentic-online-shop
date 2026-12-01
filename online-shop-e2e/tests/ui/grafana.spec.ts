import type { Page } from '@playwright/test'
import { browserTest as test, expect } from '../../src/fixtures.ts'
import { env, requiredCredentials } from '../../src/env.ts'
import { passwordGrant } from '../../src/http.ts'
import { McpSession, toolText } from '../../src/mcp.ts'
import { KEYCLOAK_URL, keycloakLogin, waitForKeycloak } from '../../src/ui.ts'

interface DataSource {
  name: string
  type: string
  uid: string
}

interface LokiResponse {
  data: { result: { stream: Record<string, string>; values: [string, string][] }[] }
}

const GRAFANA_NOISE = [/userstorage\.grafana\.app/, /Failed to load resource: the server responded with a status of 404/]
const DASHBOARD = '/grafana/d/online-shop-overview/online-shop-servicii'

async function openGrafana(page: Page): Promise<void> {
  await page.goto('/grafana/')
  const sso = page.getByRole('link', { name: /Keycloak/i }).or(page.getByRole('button', { name: /Keycloak/i }))
  await Promise.race([page.waitForURL(KEYCLOAK_URL, { timeout: 15_000 }), sso.first().click().catch(() => undefined)])
  if (!KEYCLOAK_URL.test(page.url())) {
    await waitForKeycloak(page)
  }
}

async function loginGrafana(page: Page, email: string, password: string): Promise<void> {
  await openGrafana(page)
  await keycloakLogin(page, email, password)
}

async function adminGrafana(page: Page): Promise<void> {
  const { email, password } = requiredCredentials()
  await loginGrafana(page, email, password)
  await expect.poll(async () => (await page.request.get('/grafana/api/user')).status(), { timeout: 30_000 }).toBe(200)
}

async function json<T>(page: Page, path: string): Promise<T> {
  const response = await page.request.get(path)
  expect(response.status(), path).toBe(200)
  return (await response.json()) as T
}

test('fără sesiune: Grafana duce la Keycloak și nu arată nimic din monitorizare', async ({ page }) => {
  await openGrafana(page)

  await expect(page.locator('#username')).toBeVisible()
  const anonymous = await page.request.get('/grafana/api/search?type=dash-db', { maxRedirects: 0 })
  expect(anonymous.status()).not.toBe(200)
  expect(await anonymous.text()).not.toContain('online-shop-overview')
})

test('client: accesul la Grafana este refuzat', async ({ page, customer }) => {
  await loginGrafana(page, customer.email, customer.password)

  await page.waitForLoadState('networkidle')
  await page.waitForTimeout(2000)

  const user = await page.request.get('/grafana/api/user', { maxRedirects: 0 })
  expect(user.status()).not.toBe(200)
  const dashboards = await page.request.get('/grafana/api/search?type=dash-db', { maxRedirects: 0 })
  expect(dashboards.status()).not.toBe(200)
  await expect(page).toHaveURL(/\/grafana\/login/)
  await expect(page.getByText('Login failed')).toBeVisible()
  await expect(page.getByText('IdP did not return a role attribute')).toBeVisible()
})

test('admin: toate sursele de date sunt OK', async ({ page, guard }) => {
  guard.allow(...GRAFANA_NOISE)
  await adminGrafana(page)

  const sources = await json<DataSource[]>(page, '/grafana/api/datasources')

  expect(sources.map((source) => source.type).sort()).toEqual(['loki', 'prometheus', 'tempo'])
  for (const source of sources) {
    const health = await page.request.get(`/grafana/api/datasources/uid/${source.uid}/health`)
    expect(health.status(), source.name).toBe(200)
    expect(((await health.json()) as { status: string }).status, source.name).toBe('OK')
  }
})

test('admin: dashboard-ul „servicii” nu are panouri „No data”', async ({ page, admin, products, guard }) => {
  guard.allow(...GRAFANA_NOISE)
  const product = await products.create('dashboard')
  for (let i = 0; i < 20; i++) {
    await admin.call('GET', `/api/products/${product.id}`)
    await admin.call('GET', '/api/products?size=5')
  }
  const { email, password } = requiredCredentials()
  const session = await McpSession.open((await passwordGrant(email, password, 'mcp')).accessToken)
  await session.callTool('search_products', { search: product.name })
  await adminGrafana(page)

  await expect(async () => {
    await page.goto(`${DASHBOARD}?from=now-15m&to=now&refresh=`)
    await expect(page.getByTestId('data-testid Panel header').first().or(page.locator('[data-testid*="Panel header"]').first())).toBeVisible()
    await page.waitForTimeout(6000)
    expect(await page.getByText('No data').count()).toBe(0)
  }).toPass({ timeout: 120_000, intervals: [10_000] })
  expect(await page.locator('[data-testid*="Panel header"]').count()).toBeGreaterThan(3)
})

test('un apel MCP marcat apare în Loki, iar trace-ul lui în Tempo cu span-uri din ai și api', async ({ page, adminAccount, guard }) => {
  guard.allow(...GRAFANA_NOISE)
  const marker = `e2e-marker-${env.runId}`
  const session = await McpSession.open((await passwordGrant(adminAccount.email, adminAccount.password, 'mcp')).accessToken)
  const reply = await session.callTool('search_products', { search: marker })
  expect(reply.status).toBe(200)
  expect(toolText(reply)).not.toBe('')
  await adminGrafana(page)

  const query = encodeURIComponent(`{service_name=~".+"} |= "${marker}"`)
  let traceId = ''
  await expect(async () => {
    const now = Date.now()
    const loki = await json<LokiResponse>(
      page,
      `/grafana/api/datasources/proxy/uid/loki/loki/api/v1/query_range?query=${query}&start=${(now - 900_000) * 1e6}&end=${(now + 60_000) * 1e6}&limit=20`,
    )
    const stream = loki.data.result.find((entry) => entry.stream['service_name'] === 'online-shop-api')
    expect(stream, `a log line from online-shop-api containing ${marker}`).toBeTruthy()
    traceId = stream?.stream['trace_id'] ?? ''
    expect(traceId).toMatch(/^[0-9a-f]{32}$/)
  }).toPass({ timeout: 90_000, intervals: [3000] })

  await expect(async () => {
    const response = await page.request.get(`/grafana/api/datasources/proxy/uid/tempo/api/traces/${traceId}`)
    expect(response.status()).toBe(200)
    const trace = await response.text()
    const services = new Set([...trace.matchAll(/"service\.name","value":\{"stringValue":"([^"]+)"/g)].map((match) => match[1]))
    expect([...services].sort()).toEqual(expect.arrayContaining(['online-shop-ai', 'online-shop-api']))
  }).toPass({ timeout: 90_000, intervals: [3000] })
})
