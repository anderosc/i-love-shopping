import { expect, test } from './support/fixtures'
import { openTopBarIfCollapsed } from './support/ui'

test.describe('Site navigation and content pages', () => {
  test('home page shows hero, featured products and collections', async ({ page }) => {
    await page.goto('/')
    await expect(page.getByRole('heading', { level: 1, name: 'Home for standout products and curated collections' })).toBeVisible()
    await expect(page.getByRole('heading', { level: 2, name: 'Top picks this week' })).toBeVisible()
    await expect(page.getByRole('heading', { level: 2, name: 'Browse by collection' })).toBeVisible()
    await expect(page).toHaveTitle(/I Love Shopping/)
  })

  test('main navigation reaches every storefront page with unique titles', async ({ page }) => {
    await page.goto('/')
    const nav = page.getByRole('navigation', { name: 'Main navigation' })

    await openTopBarIfCollapsed(page)
    await nav.getByRole('link', { name: 'Shop' }).click()
    await expect(page).toHaveURL(/\/shop$/)
    await expect(page).toHaveTitle(/^Shop \| I Love Shopping$/)

    await openTopBarIfCollapsed(page)
    await nav.getByRole('link', { name: 'About' }).click()
    await expect(page).toHaveURL(/\/about$/)
    await expect(page).toHaveTitle(/About/)

    await openTopBarIfCollapsed(page)
    await nav.getByRole('link', { name: 'Support' }).click()
    await expect(page).toHaveURL(/\/support$/)
    await expect(page).toHaveTitle(/Support/)

    const title = await page.title()
    expect(title.length).toBeLessThan(60)
  })

  test('unknown routes render the 404 page with recovery links', async ({ page }) => {
    await page.goto('/this/route/does/not/exist')
    await expect(page.getByRole('heading', { level: 1, name: 'Page not found' })).toBeVisible()
    await expect(page.getByRole('link', { name: 'Go to home' })).toBeVisible()
    await page.getByRole('link', { name: 'Browse products' }).click()
    await expect(page).toHaveURL(/\/shop$/)
  })

  test('support form creates a ticket and confirms it', async ({ page, api }) => {
    await page.goto('/support')
    await expect(page.getByRole('heading', { level: 1, name: 'Need help with an order or product?' })).toBeVisible()

    await page.getByLabel('Email').fill('help@example.com')
    await page.getByLabel('Subject').fill('Damaged parcel')
    await page.getByLabel('Message').fill('Order ILS-1001 arrived with a cracked box. Please advise on a replacement.')
    await page.getByRole('button', { name: 'Send support request' }).click()

    await expect(page.locator('.support-success')).toHaveText('Support request #101 was sent successfully.')
    expect(api.supportTickets).toHaveLength(1)
    expect(api.supportTickets[0]).toMatchObject({ email: 'help@example.com', subject: 'Damaged parcel' })
  })

  test('support form requires all fields before sending', async ({ page, api }) => {
    await page.goto('/support')
    await page.getByLabel('Email').fill('help@example.com')
    await page.getByRole('button', { name: 'Send support request' }).click()
    expect(api.supportTickets).toHaveLength(0)
    await expect(page.getByLabel('Subject')).toBeFocused()
  })
})

test.describe('Accessibility basics', () => {
  test('every product image has alt text and there is exactly one h1 per page', async ({ page }) => {
    for (const path of ['/', '/shop', '/products/1', '/cart', '/support', '/login']) {
      await page.goto(path)
      await expect(page.getByRole('heading', { level: 1 })).toHaveCount(1)
      const missingAlt = await page.locator('img:not([alt])').count()
      expect(missingAlt, `${path} has <img> elements without alt`).toBe(0)
    }
  })

  test('the shop remains usable at 320px and 1440px widths', async ({ page }) => {
    await page.setViewportSize({ width: 320, height: 720 })
    await page.goto('/shop')
    await expect(page.getByRole('heading', { level: 1, name: 'Shop' })).toBeVisible()
    await expect(page.locator('.product-card').first()).toBeVisible()
    const scrollWidth = await page.evaluate(() => document.documentElement.scrollWidth)
    expect(scrollWidth).toBeLessThanOrEqual(320)

    await page.setViewportSize({ width: 1440, height: 900 })
    await expect(page.locator('.product-card').first()).toBeVisible()
    await expect(page.getByRole('searchbox', { name: 'Search products' })).toBeVisible()
  })
})
