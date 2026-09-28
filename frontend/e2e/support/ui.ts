import type { Page } from '@playwright/test'

/** On narrow viewports the top bar collapses behind a hamburger; open it when needed. */
export async function openTopBarIfCollapsed(page: Page) {
  const toggle = page.getByRole('button', { name: 'Open menu' })
  if (await toggle.isVisible()) {
    await toggle.click()
  }
}

export function cartTrigger(page: Page) {
  return page.getByRole('button', { name: /^Shopping cart,/ })
}
