import { createHash, randomBytes } from 'node:crypto'
import { request } from '@playwright/test'
import { ShopApi } from './api.ts'
import { env, keycloakBase } from './env.ts'
import { TokenSource } from './http.ts'

export interface Account {
  email: string
  password: string
  firstName: string
  lastName: string
  fullName: string
  api: ShopApi
}

export function newIdentity(label: string): {
  email: string
  password: string
  firstName: string
  lastName: string
} {
  return {
    email: `e2e-${env.runId}-${label}@example.com`,
    password: `E2e-${randomBytes(9).toString('hex')}!`,
    firstName: 'E2E',
    lastName: label,
  }
}

function unescapeHtml(value: string): string {
  return value.replaceAll('&amp;', '&').replaceAll('&quot;', '"').replaceAll('&#39;', "'")
}

export async function registerCustomer(label: string): Promise<Account> {
  const identity = newIdentity(label)
  const verifier = randomBytes(32).toString('base64url')
  const challenge = createHash('sha256').update(verifier).digest('base64url')
  const redirectUri = `${env.angular}/`
  const context = await request.newContext({ ignoreHTTPSErrors: env.insecureTls })
  try {
    const registrationUrl =
      `${keycloakBase}/protocol/openid-connect/registrations?client_id=online-shop-client` +
      `&response_type=code&scope=openid&redirect_uri=${encodeURIComponent(redirectUri)}` +
      `&code_challenge=${challenge}&code_challenge_method=S256`
    const page = await context.get(registrationUrl)
    const html = await page.text()
    const action = /<form[^>]*id="kc-register-form"[^>]*action="([^"]+)"/.exec(html)?.[1]
    if (!page.ok() || !action) {
      throw new Error(`registration form not found at ${registrationUrl} (status ${page.status()})`)
    }
    const form: Record<string, string> = {
      firstName: identity.firstName,
      lastName: identity.lastName,
      email: identity.email,
      password: identity.password,
      'password-confirm': identity.password,
    }
    if (html.includes('name="username"')) {
      form['username'] = identity.email
    }
    const submitted = await context.post(unescapeHtml(action), { form, maxRedirects: 0 })
    const location = submitted.headers()['location'] ?? ''
    if (submitted.status() !== 302 || !location.startsWith(redirectUri)) {
      throw new Error(
        `registration of ${identity.email} was not accepted: ${submitted.status()} ${location || (await submitted.text()).slice(0, 200)}`,
      )
    }
  } finally {
    await context.dispose()
  }
  const tokens = new TokenSource(identity.email, identity.password)
  await tokens.get()
  return {
    ...identity,
    fullName: `${identity.firstName} ${identity.lastName}`,
    api: new ShopApi(tokens),
  }
}
