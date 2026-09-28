import { expect, test } from './support/fixtures'
import { EXISTING_USER_EMAIL, TEST_USER, TWO_FACTOR_USER } from './support/mockApi'
import { openTopBarIfCollapsed } from './support/ui'

const submit = (page: import('@playwright/test').Page) => page.locator('form.login-form').getByRole('button', { name: /^(Login|Register|Confirm code)$/ })

test.describe('Authentication', () => {
  test('rejects invalid credentials with a visible error', async ({ page }) => {
    await page.goto('/login')
    await expect(page.getByRole('heading', { level: 1, name: 'Login' })).toBeVisible()

    await page.getByLabel('Email').fill(TEST_USER.email)
    await page.getByLabel('Password', { exact: true }).fill('wrong-password')
    await submit(page).click()

    await expect(page.locator('.error-message')).toHaveText('Invalid email or password.')
    await expect(page).toHaveURL(/\/login$/)
  })

  test('logs in, shows the profile menu and logs out again', async ({ page, api }) => {
    await page.goto('/login')
    await page.getByLabel('Email').fill(TEST_USER.email)
    await page.getByLabel('Password', { exact: true }).fill(TEST_USER.password)
    await submit(page).click()

    await expect(page).toHaveURL(/\/$/)
    await expect(page.getByRole('heading', { level: 1, name: 'Welcome back to your next find' })).toBeVisible()

    await openTopBarIfCollapsed(page)
    await expect(page.getByRole('link', { name: 'Log in' })).toHaveCount(0)
    await page.getByRole('button', { name: 'Open profile menu' }).click()
    const menu = page.getByRole('menu')
    await expect(menu.getByRole('menuitem', { name: 'Orders' })).toBeVisible()
    await expect(menu.getByRole('menuitem', { name: 'Profile settings' })).toBeVisible()
    await expect(menu.getByRole('menuitem', { name: 'Admin' })).toHaveCount(0)

    await menu.getByRole('button', { name: 'Log out' }).click()
    await openTopBarIfCollapsed(page)
    await expect(page.getByRole('link', { name: 'Log in' })).toBeVisible()
    expect(api.requests.some((r) => r.method === 'POST' && r.path === '/auth/logout')).toBe(true)
  })

  test('sends the CSRF header on state-changing requests', async ({ page, api }) => {
    await page.goto('/login')
    await page.getByLabel('Email').fill(TEST_USER.email)
    await page.getByLabel('Password', { exact: true }).fill(TEST_USER.password)

    const loginRequest = page.waitForRequest((request) => request.url().endsWith('/auth/login') && request.method() === 'POST')
    await submit(page).click()
    const request = await loginRequest

    expect(request.headers()['x-xsrf-token']).toBe('csrf-token')
    expect(api.requests.filter((r) => r.path === '/auth/login')).toHaveLength(1)
  })

  test('completes the two-factor challenge before granting access', async ({ page }) => {
    await page.goto('/login')
    await page.getByLabel('Email').fill(TWO_FACTOR_USER.email)
    await page.getByLabel('Password', { exact: true }).fill(TWO_FACTOR_USER.password)
    await submit(page).click()

    await expect(page.getByText('Two-factor authentication is enabled for this account.')).toBeVisible()
    await expect(page.getByLabel('Authenticator code')).toBeVisible()
    await expect(page).toHaveURL(/\/login$/)

    await page.getByLabel('Authenticator code').fill('000000')
    await submit(page).click()
    await expect(page.locator('.error-message')).toHaveText('Invalid authenticator code.')

    await page.getByLabel('Authenticator code').fill(TWO_FACTOR_USER.code)
    await submit(page).click()
    await expect(page).toHaveURL(/\/$/)
    await expect(page.getByRole('heading', { level: 1, name: 'Welcome back to your next find' })).toBeVisible()
  })

  test('registers a new account and reports duplicates', async ({ page, api }) => {
    await page.goto('/signup')
    await expect(page.getByRole('heading', { level: 1, name: 'Create account' })).toBeVisible()

    await page.getByLabel('Email').fill('new.shopper@example.com')
    await page.getByLabel('Password', { exact: true }).fill('Password123!')
    await page.getByLabel('Repeat password').fill('Password123!')
    await submit(page).click()

    await expect(page.locator('.success-message')).toHaveText(
      'Registration successful! Please check your email to confirm your account.',
    )
    await expect(page.getByLabel('Email')).toHaveValue('')
    expect(api.registeredEmails.has('new.shopper@example.com')).toBe(true)

    await page.getByLabel('Email').fill(EXISTING_USER_EMAIL)
    await page.getByLabel('Password', { exact: true }).fill('Password123!')
    await page.getByLabel('Repeat password').fill('Password123!')
    await submit(page).click()
    await expect(page.locator('.error-message')).toHaveText('An account with this email already exists.')
  })

  test('blocks registration when the passwords differ', async ({ page, api }) => {
    await page.goto('/signup')
    await page.getByLabel('Email').fill('mismatch@example.com')
    await page.getByLabel('Password', { exact: true }).fill('Password123!')
    await page.getByLabel('Repeat password').fill('Different123!')
    await submit(page).click()

    await expect(page.locator('.error-message')).toBeVisible()
    expect(api.registeredEmails.has('mismatch@example.com')).toBe(false)
  })
})

test.describe('Signed-in shopper', () => {
  test.use({ mockApiOptions: { authenticated: true } })

  test('sees signed-in checkout and the review purchase rule', async ({ page }) => {
    await page.goto('/products/1')
    await expect(page.getByText('You can leave a review after purchasing this product.')).toBeVisible()
    await page.getByRole('button', { name: 'Add to Cart' }).click()
    await expect(page.getByText('Added 1 item(s) to cart!')).toBeVisible()

    await page.goto('/checkout')
    await expect(page.getByRole('heading', { level: 2, name: 'Signed-in checkout' })).toBeVisible()
    await expect(page.getByLabel('Email')).toHaveValue(TEST_USER.email)
    await expect(page.getByLabel('First name')).toHaveValue('Sam')
  })
})
