import { expect, type Page } from '@playwright/test'
import { env } from './env.ts'

const LOCAL_SCHEMES = ['data:', 'blob:', 'about:']

export class PageGuard {
  private readonly problems: string[] = []
  private readonly allowed: RegExp[] = []

  constructor(private readonly allowedOrigins: string[]) {}

  allow(...patterns: RegExp[]): void {
    this.allowed.push(...patterns)
  }

  watch(page: Page): void {
    page.on('console', (message) => {
      if (message.type() === 'error') {
        this.record(`console.error: ${message.text()}`)
      }
    })
    page.on('pageerror', (error) => this.record(`pageerror: ${error.message}`))
    page.on('requestfailed', (request) => {
      const failure = request.failure()?.errorText ?? 'unknown'
      if (failure !== 'net::ERR_ABORTED') {
        this.record(`request failed: ${request.method()} ${request.url()} ${failure}`)
      }
    })
    page.on('request', (request) => this.checkTarget(request.url()))
    page.on('response', (response) => {
      if (response.status() >= 400) {
        this.record(`http ${response.status()}: ${response.request().method()} ${response.url()}`)
      }
    })
  }

  private checkTarget(url: string): void {
    const parsed = new URL(url)
    if (LOCAL_SCHEMES.includes(parsed.protocol)) {
      return
    }
    if (env.https && parsed.protocol !== 'https:' && parsed.protocol !== 'wss:') {
      this.problems.push(`mixed content or insecure request: ${url}`)
      return
    }
    if (!this.allowedOrigins.includes(parsed.origin)) {
      this.problems.push(`request to an origin outside the target (internal port or third party): ${url}`)
    }
  }

  private record(entry: string): void {
    if (!this.allowed.some((pattern) => pattern.test(entry))) {
      this.problems.push(entry)
    }
  }

  assertClean(): void {
    expect(this.problems, 'unexpected console errors, failed or internal requests').toEqual([])
  }
}
