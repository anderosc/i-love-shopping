import { defineConfig, devices } from '@playwright/test'

/**
 * End-to-end user-flow tests.
 *
 * By default the Vite dev server is started on http://127.0.0.1:5174 with HTTPS,
 * reCAPTCHA and Stripe disabled, and every backend call is answered by the
 * in-memory mock API in e2e/support/mockApi.ts. This keeps the suite fast,
 * deterministic and runnable in CI without PostgreSQL/RabbitMQ/Stripe.
 *
 * Set E2E_BASE_URL to point at an already running frontend (e.g. the Docker
 * stack) to reuse it instead of starting the dev server.
 */
const port = 5174
const baseURL = process.env.E2E_BASE_URL ?? `http://127.0.0.1:${port}`

export default defineConfig({
  testDir: './e2e',
  fullyParallel: true,
  forbidOnly: !!process.env.CI,
  retries: process.env.CI ? 2 : 0,
  workers: process.env.CI ? 2 : undefined,
  reporter: process.env.CI ? [['list'], ['html', { open: 'never' }]] : [['list']],
  timeout: 30_000,
  expect: { timeout: 7_500 },
  use: {
    baseURL,
    trace: 'retain-on-failure',
    screenshot: 'only-on-failure',
    permissions: [],
    geolocation: undefined,
  },
  projects: [
    { name: 'desktop-chromium', use: { ...devices['Desktop Chrome'] } },
    { name: 'mobile-chromium', use: { ...devices['Pixel 5'] } },
  ],
  webServer: process.env.E2E_BASE_URL
    ? undefined
    : {
        command: `npm run dev -- --host 127.0.0.1 --port ${port} --strictPort`,
        url: baseURL,
        reuseExistingServer: !process.env.CI,
        timeout: 120_000,
        env: {
          ...process.env,
          VITE_DEV_SERVER_HTTPS: 'false',
          VITE_BACKEND_URL: baseURL,
          VITE_RECAPTCHA_SITE_KEY: '',
          VITE_STRIPE_PUBLISHABLE_KEY: '',
        },
      },
})
