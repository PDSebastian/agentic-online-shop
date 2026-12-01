import { defineConfig } from '@playwright/test'

export default defineConfig({
  testDir: './e2e',
  use: { baseURL: 'http://localhost:5178' },
  webServer: {
    command: 'npm run dev -- --port 5178 --strictPort',
    env: { VITE_AUTH_MODE: 'mock' },
    url: 'http://localhost:5178',
    reuseExistingServer: false,
  },
})
