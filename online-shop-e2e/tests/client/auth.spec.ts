import { browserTest as test, expect } from '../../src/fixtures.ts'
import { newIdentity } from '../../src/accounts.ts'
import { keycloakLogin, keycloakRegister, signIn, signedInMarker, waitForKeycloak } from '../../src/ui.ts'

test('„Creează cont” de pe o rută înregistrează clientul și întoarce pe aceeași rută', async ({ page, baseURL }, testInfo) => {
  const identity = newIdentity(`${testInfo.project.name}-reg`)
  await page.goto('/forbidden')
  await expect(page.getByText('Nu ai permisiunea să vezi această pagină.')).toBeVisible()

  await page.getByRole('button', { name: 'Creează cont' }).click()
  await expect(page.locator('#password-confirm')).toBeVisible({ timeout: 30_000 })
  await keycloakRegister(page, identity)

  await expect(page).toHaveURL(`${baseURL}/forbidden`)
  await expect(signedInMarker(page)).toBeVisible()
  await expect(page.getByText(`${identity.firstName} ${identity.lastName}`, { exact: true })).toBeVisible()
  expect(page.url()).not.toMatch(/code=|state=|session_state=/)
})

test('login de pe o rută protejată întoarce pe /cart', async ({ page, baseURL, customer, admin }) => {
  await customer.api.emptyCart()
  await page.goto('/cart')

  await waitForKeycloak(page)
  await keycloakLogin(page, customer.email, customer.password)

  await expect(page).toHaveURL(`${baseURL}/cart`)
  await expect(page.getByRole('heading', { name: 'Coșul meu' })).toBeVisible()
  await expect(page.getByText('Coșul este gol.')).toBeVisible()
  expect(admin).toBeDefined()
})

test('reload-ul păstrează sesiunea fără cadru de deconectat și fără erori de iframe', async ({ page, baseURL, customer }) => {
  await page.addInitScript(() => {
    const flag = window as unknown as { signedOutSeen: boolean }
    flag.signedOutSeen = false
    new MutationObserver(() => {
      if (document.body?.innerText.includes('Autentificare')) {
        flag.signedOutSeen = true
      }
    }).observe(document, { childList: true, subtree: true, characterData: true })
  })
  const frameErrors: string[] = []
  page.on('console', (message) => {
    if (/frame-ancestors|X-Frame-Options/i.test(message.text())) {
      frameErrors.push(message.text())
    }
  })
  await signIn(page, customer)
  await page.getByRole('link', { name: 'Coș' }).click()
  await expect(page.getByRole('heading', { name: 'Coșul meu' })).toBeVisible()
  await page.evaluate(() => {
    ;(window as unknown as { signedOutSeen: boolean }).signedOutSeen = false
  })

  await page.reload()
  await expect(page.getByRole('heading', { name: 'Coșul meu' })).toBeVisible()
  await page.waitForTimeout(3000)

  expect(await page.evaluate(() => (window as unknown as { signedOutSeen: boolean }).signedOutSeen)).toBe(false)
  await expect(page).toHaveURL(`${baseURL}/cart`)
  await expect(signedInMarker(page)).toBeVisible()
  expect(frameErrors).toEqual([])
})

test('logout-ul încheie sesiunea Keycloak: /cart cere din nou credențiale', async ({ page, customer }) => {
  await signIn(page, customer)

  await signedInMarker(page).click()
  await expect(page.getByRole('button', { name: 'Autentificare' })).toBeVisible({ timeout: 30_000 })
  await page.goto('/cart')

  await waitForKeycloak(page)
  await expect(page.locator('#username')).toBeVisible()
})

test('schimbul de cod eșuat: o singură navigare spre Keycloak, mesaj și „Încearcă din nou”', async ({ page, customer, guard }) => {
  guard.allow(/\b400\b/)
  const authNavigations: string[] = []
  page.on('request', (request) => {
    if (request.isNavigationRequest() && request.frame() === page.mainFrame() && /openid-connect\/auth\?/.test(request.url())) {
      authNavigations.push(request.url())
    }
  })
  await page.route('**/protocol/openid-connect/token', (route) =>
    route.fulfill({
      status: 400,
      contentType: 'application/json',
      body: '{"error":"invalid_grant","error_description":"Code not valid"}',
    }),
  )
  await page.goto('/')
  await page.getByRole('button', { name: 'Autentificare' }).click()
  await keycloakLogin(page, customer.email, customer.password)

  await expect(page.getByText('Autentificarea a eșuat.')).toBeVisible({ timeout: 30_000 })
  await page.waitForTimeout(3000)
  expect(authNavigations).toHaveLength(1)
  expect(page.url()).not.toMatch(/code=|state=|session_state=/)

  await page.unroute('**/protocol/openid-connect/token')
  await page.getByRole('button', { name: 'Încearcă din nou' }).or(page.getByRole('link', { name: 'Încearcă din nou' })).first().click()

  await expect(signedInMarker(page)).toBeVisible({ timeout: 30_000 })
  await expect(page.getByText('Autentificarea a eșuat.')).toHaveCount(0)
  expect(authNavigations).toHaveLength(2)
})
