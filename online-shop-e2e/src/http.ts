import { env, tokenUrl } from './env.ts'

export interface HttpResult<T> {
  status: number
  headers: Headers
  text: string
  json: T | null
}

export interface RequestOptions {
  token?: string
  body?: unknown
  headers?: Record<string, string>
  redirect?: 'manual' | 'follow'
}

export async function http<T = unknown>(
  method: string,
  url: string,
  options: RequestOptions = {},
): Promise<HttpResult<T>> {
  const headers: Record<string, string> = { ...options.headers }
  if (options.token) {
    headers['Authorization'] = `Bearer ${options.token}`
  }
  let body: string | undefined
  if (options.body !== undefined) {
    headers['Content-Type'] ??= 'application/json'
    body = typeof options.body === 'string' ? options.body : JSON.stringify(options.body)
  }
  const response = await fetch(url, {
    method,
    headers,
    body,
    redirect: options.redirect ?? 'manual',
    signal: AbortSignal.timeout(30_000),
  })
  const text = await response.text()
  let json: T | null = null
  try {
    json = JSON.parse(text) as T
  } catch {
    json = null
  }
  return { status: response.status, headers: response.headers, text, json }
}

interface TokenResponse {
  access_token: string
  expires_in: number
}

export async function passwordGrant(
  email: string,
  password: string,
  scope = 'openid',
): Promise<{ accessToken: string; expiresIn: number }> {
  const response = await fetch(tokenUrl, {
    method: 'POST',
    headers: { 'Content-Type': 'application/x-www-form-urlencoded' },
    body: new URLSearchParams({
      grant_type: 'password',
      client_id: 'online-shop-cli',
      username: email,
      password,
      scope,
    }),
    signal: AbortSignal.timeout(30_000),
  })
  if (!response.ok) {
    throw new Error(`token request for ${email} failed with ${response.status} at ${tokenUrl}`)
  }
  const body = (await response.json()) as TokenResponse
  return { accessToken: body.access_token, expiresIn: body.expires_in }
}

export class TokenSource {
  private cached: { token: string; until: number } | null = null

  constructor(
    readonly email: string,
    readonly password: string,
    readonly scope = 'openid',
  ) {}

  async get(): Promise<string> {
    const now = Date.now()
    if (this.cached && this.cached.until > now) {
      return this.cached.token
    }
    const { accessToken, expiresIn } = await passwordGrant(this.email, this.password, this.scope)
    this.cached = { token: accessToken, until: now + Math.max(expiresIn - 60, 10) * 1000 }
    return accessToken
  }
}

export function originOf(url: string): string {
  return new URL(url).origin
}

export const shopOrigin = originOf(env.shop)
