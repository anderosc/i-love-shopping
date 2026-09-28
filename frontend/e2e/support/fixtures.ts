import { test as base, expect } from '@playwright/test'
import { installMockApi, type MockApiOptions, type MockApiState } from './mockApi'

type Fixtures = {
  mockApiOptions: MockApiOptions
  api: MockApiState
}

/**
 * `test` from this module wires the in-memory backend before every test.
 * Override `mockApiOptions` with `test.use({ mockApiOptions: { authenticated: true } })`
 * to start a test with a signed-in shopper.
 */
export const test = base.extend<Fixtures>({
  mockApiOptions: [{}, { option: true }],
  api: async ({ page, baseURL, mockApiOptions }, use) => {
    const state = await installMockApi(page, { baseURL: baseURL ?? undefined, ...mockApiOptions })
    await use(state)
  },
})

export { expect }
