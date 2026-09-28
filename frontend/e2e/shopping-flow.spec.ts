import { expect, test } from './support/fixtures'
import { DELIVERY_OPTIONS, PRODUCTS } from './support/mockApi'
import { cartTrigger, openTopBarIfCollapsed } from './support/ui'

const headphones = PRODUCTS[0]
const earbuds = PRODUCTS[1]

test.describe('Guest shopping flow', () => {
  test('browse -> product detail -> add to cart -> cart -> guest checkout', async ({ page, api }) => {
    await page.goto('/shop')
    await page.locator('.product-card').first().locator('.product-name a').click()

    // Product detail
    await expect(page).toHaveURL(new RegExp(`/products/${headphones.id}$`))
    await expect(page.getByRole('heading', { level: 1, name: headphones.name })).toBeVisible()
    await expect(page.getByText(`SKU: ${headphones.sku}`)).toBeVisible()
    await expect(page.getByText(`$${headphones.price.toFixed(2)}`).first()).toBeVisible()
    await expect(page.getByRole('heading', { level: 2, name: 'Reviews' })).toBeVisible()
    await expect(page.locator('.product-review-card')).toHaveCount(2)
    await expect(page.locator('.product-review-card').first()).toContainText('Excellent sound and comfort.')
    await expect(page.getByText('Sign in to submit a review.')).toBeVisible()
    await expect(page.getByRole('heading', { level: 2, name: 'Related and Recommended' })).toBeVisible()
    await expect(page.locator('.product-related-card').first()).toBeVisible()
    await expect(page).toHaveTitle(/Nimbus Wireless Headphones/)

    // Add two units
    await page.locator('.quantity-selector').getByRole('button', { name: '+' }).click()
    await expect(page.locator('.quantity-value')).toHaveText('2')
    await page.getByRole('button', { name: 'Add to Cart' }).click()
    await expect(page.getByText('Added 2 item(s) to cart!')).toBeVisible()

    // Mini cart in the top bar
    await openTopBarIfCollapsed(page)
    await expect(page.locator('.cart-badge')).toHaveText('2')
    await cartTrigger(page).click()
    const preview = page.locator('.cart-preview-dropdown')
    await expect(preview.getByText('Quick cart preview')).toBeVisible()
    await expect(preview.locator('.cart-preview-item')).toContainText(headphones.name)
    await expect(preview.locator('.cart-preview-total-row')).toContainText(`USD ${(headphones.price * 2).toFixed(2)}`)
    await preview.getByRole('link', { name: 'View cart' }).click()

    // Cart page
    await expect(page.getByRole('heading', { level: 1, name: 'Your Shopping Cart' })).toBeVisible()
    const row = page.locator('.cart-item-row')
    await expect(row).toHaveCount(1)
    await expect(row.locator('.cart-item-thumb')).toHaveAttribute('alt', headphones.name)
    await expect(row.locator('.cart-item-price')).toHaveText(`USD ${headphones.price.toFixed(2)}`)
    await expect(row.locator('.cart-item-quantity span')).toHaveText('2')

    await row.getByRole('button', { name: `Increase quantity of ${headphones.name}` }).click()
    await expect(row.locator('.cart-item-quantity span')).toHaveText('3')
    await expect(row.locator('.cart-item-line-total')).toHaveText(`USD ${(headphones.price * 3).toFixed(2)}`)
    await expect(page.locator('.cart-subtotal')).toHaveText(`Subtotal: USD ${(headphones.price * 3).toFixed(2)}`)

    await row.getByRole('button', { name: `Decrease quantity of ${headphones.name}` }).click()
    await expect(row.locator('.cart-item-quantity span')).toHaveText('2')

    await page.getByRole('link', { name: 'Proceed to Checkout' }).click()

    // Guest checkout
    await expect(page.getByRole('heading', { level: 1, name: 'Checkout' })).toBeVisible()
    await expect(page.getByRole('heading', { level: 2, name: 'Guest checkout' })).toBeVisible()
    await expect(page.getByLabel('Email')).toBeVisible()
    await expect(page.getByLabel('Address line 1')).toBeVisible()
    await expect(page.getByLabel('Postal code')).toBeVisible()
    await expect(page.getByLabel('Country')).toBeVisible()
    for (const option of DELIVERY_OPTIONS) {
      await expect(page.getByRole('radio', { name: new RegExp(option.name) })).toBeVisible()
    }
    await expect(page.getByRole('radio', { name: /Stripe card payment/ })).toBeChecked()
    await expect(page.getByRole('heading', { level: 2, name: 'Order summary' })).toBeVisible()
    await expect(page.locator('.checkout-summary')).toContainText(headphones.name)

    // Choosing express shipping is reflected in the summary total
    await page.getByRole('radio', { name: /Express delivery/ }).check()
    const express = DELIVERY_OPTIONS.find((o) => o.id === 'express')!
    await expect(page.locator('.checkout-summary-breakdown')).toContainText(`USD ${express.price.toFixed(2)}`)
    await expect(page.locator('.checkout-summary-total')).toContainText(`USD ${(headphones.price * 2 + express.price).toFixed(2)}`)

    // Fill the guest contact + shipping form
    await page.getByLabel('First name').fill('Sam')
    await page.getByLabel('Last name').fill('Shopper')
    await page.getByLabel('Email').fill('guest@example.com')
    await page.getByLabel('Address line 1').fill('1 Market Street')
    await page.getByLabel('City').fill('Amsterdam')
    await page.getByLabel('Postal code').fill('1012AB')

    // Stripe is intentionally disabled in the e2e environment, so the order cannot be placed
    // until card details exist; the button must stay disabled instead of submitting blindly.
    await expect(page.getByText('Card payments are not configured.')).toBeVisible()
    await expect(page.getByRole('button', { name: 'Place order' })).toBeDisabled()

    // The mock backend recorded the whole journey through the same cart endpoints the real API exposes.
    expect(api.requests.some((r) => r.method === 'POST' && r.path === '/api/cart/items')).toBe(true)
    expect(api.requests.some((r) => r.method === 'PUT' && r.path === `/api/cart/items/${headphones.id}`)).toBe(true)
    expect(api.requests.some((r) => r.path === '/api/delivery-options')).toBe(true)
  })

  test('cart supports removing items and clearing the cart', async ({ page }) => {
    await page.goto('/shop')
    const cards = page.locator('.product-card')
    await cards.nth(0).getByRole('button', { name: 'Add to Cart' }).click()
    await expect(cards.nth(0).getByRole('button', { name: 'Added ✓' })).toBeVisible()
    await cards.nth(1).getByRole('button', { name: 'Add to Cart' }).click()
    await expect(cards.nth(1).getByRole('button', { name: 'Added ✓' })).toBeVisible()

    await page.goto('/cart')
    const rows = page.locator('.cart-item-row')
    await expect(rows).toHaveCount(2)
    await expect(page.locator('.cart-subtotal')).toHaveText(`Subtotal: USD ${(headphones.price + earbuds.price).toFixed(2)}`)

    await rows.first().getByRole('button', { name: `Remove ${headphones.name} from cart` }).click()
    await expect(rows).toHaveCount(1)
    await expect(rows.first()).toContainText(earbuds.name)

    await page.getByRole('button', { name: 'Clear cart' }).click()
    await expect(page.getByRole('heading', { name: 'Your cart is empty' })).toBeVisible()
    await page.getByRole('link', { name: 'Continue shopping' }).click()
    await expect(page).toHaveURL(/\/shop$/)
  })

  test('out-of-stock products cannot be added and stock limits are enforced', async ({ page }) => {
    await page.goto('/shop?query=kettle')
    const card = page.locator('.product-card').first()
    await expect(card.locator('.product-stock-badge')).toHaveText('Out of Stock')
    await expect(card.getByRole('button', { name: 'Out of Stock' })).toBeDisabled()

    // Studio speaker has 5 units in stock.
    await page.goto(`/products/3`)
    const plus = page.locator('.quantity-selector').getByRole('button', { name: '+' })
    for (let i = 0; i < 4; i += 1) await plus.click()
    await expect(page.locator('.quantity-value')).toHaveText('5')
    await expect(plus).toBeDisabled()
    await page.getByRole('button', { name: 'Add to Cart' }).click()
    await expect(page.getByText('Added 5 item(s) to cart!')).toBeVisible()
    await expect(page.getByRole('button', { name: 'Cart Full' })).toBeDisabled()
  })

  test('checkout redirects to shopping when the cart is empty', async ({ page }) => {
    await page.goto('/checkout')
    await expect(page.getByText('Your cart is empty. Add some products before checking out.')).toBeVisible()
    await page.getByRole('link', { name: 'Continue shopping' }).click()
    await expect(page).toHaveURL(/\/shop$/)
  })
})
