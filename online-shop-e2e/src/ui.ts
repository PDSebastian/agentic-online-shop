import { expect, type Locator, type Page } from '@playwright/test'
import type { Account } from './accounts.ts'
import { keycloakBase } from './env.ts'

export const KEYCLOAK_URL = new RegExp(`${keycloakBase.replace(/[.*+?^${}()|[\]\\]/g, '\\$&')}/`)

export async function waitForKeycloak(page: Page): Promise<void> {
  try {
    await page.waitForURL(KEYCLOAK_URL, { timeout: 30_000 })
  } catch {
    const body = (await page.locator('body').innerText().catch(() => '')).replace(/\s+/g, ' ').slice(0, 200)
    throw new Error(`expected the Keycloak page (${keycloakBase}/…), the browser is at ${page.url()} showing "${body}"`)
  }
}

export async function keycloakLogin(page: Page, email: string, password: string): Promise<void> {
  await waitForKeycloak(page)
  await page.locator('#username').fill(email)
  await page.locator('#password').fill(password)
  await page.locator('#kc-login').click()
}

export async function keycloakRegister(page: Page, account: Omit<Account, 'api' | 'fullName'>): Promise<void> {
  await waitForKeycloak(page)
  await page.locator('#firstName').fill(account.firstName)
  await page.locator('#lastName').fill(account.lastName)
  await page.locator('#email').fill(account.email)
  if ((await page.locator('#username').count()) > 0) {
    await page.locator('#username').fill(account.email)
  }
  await page.locator('#password').fill(account.password)
  await page.locator('#password-confirm').fill(account.password)
  await page.locator('input[type=submit], button[type=submit]').first().click()
}

export function signedInMarker(page: Page): Locator {
  return page.getByRole('button', { name: 'Ieși din cont' })
}

export async function signIn(page: Page, account: Pick<Account, 'email' | 'password' | 'fullName'>, path = '/'): Promise<void> {
  await page.goto(path)
  await page.getByRole('button', { name: 'Autentificare' }).click()
  await keycloakLogin(page, account.email, account.password)
  await expect(signedInMarker(page)).toBeVisible({ timeout: 30_000 })
  await expect(page.getByText(account.fullName, { exact: true })).toBeVisible()
}

export function card(page: Page, name: string): Locator {
  return page.locator('article').filter({ has: page.getByText(name, { exact: true }) })
}

export async function search(page: Page, term: string): Promise<void> {
  await page.getByLabel('Caută').first().fill(term)
  await page.getByRole('button', { name: 'Caută' }).click()
}

export async function cardTitles(page: Page): Promise<string[]> {
  const titles = await page.locator('article').locator('h2, h3').allInnerTexts()
  return titles.map((title) => title.trim())
}

export async function waitForCatalog(page: Page): Promise<void> {
  await expect(page.locator('article').first().or(page.getByText('Nu am găsit niciun produs.'))).toBeVisible()
}
