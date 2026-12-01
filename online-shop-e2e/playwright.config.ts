import { defineConfig, devices } from '@playwright/test'
import { env } from './src/env.ts'

const desktop = devices['Desktop Chrome']

function client(name: string, baseURL: string) {
  return {
    name,
    testDir: './tests/client',
    use: { ...desktop, baseURL },
  }
}

const reports = process.env['REPORTS_DIR'] ?? 'reports'

export default defineConfig({
  testDir: './tests',
  outputDir: `${reports}/test-results`,
  globalSetup: './src/global-setup.ts',
  fullyParallel: false,
  workers: Number(process.env['WORKERS'] ?? 2),
  retries: 0,
  timeout: 90_000,
  expect: { timeout: 15_000 },
  reporter: [
    ['list'],
    ['./reporters/skips.ts'],
    ['html', { outputFolder: `${reports}/html`, open: 'never' }],
  ],
  use: {
    trace: 'retain-on-failure',
    ignoreHTTPSErrors: env.insecureTls,
    locale: 'ro-RO',
  },
  projects: [
    client('react', env.react),
    client('angular', env.angular),
    client('vue', env.vue),
    {
      name: 'ui',
      testDir: './tests/ui',
      use: { ...desktop, baseURL: env.shop },
    },
    {
      name: 'api',
      testDir: './tests/api',
    },
  ],
})
