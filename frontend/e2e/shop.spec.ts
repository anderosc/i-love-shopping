import { expect, test } from './support/fixtures'
import { PRODUCTS } from './support/mockApi'

test.describe('Shop listing', () => {
  test('shows all products with details, count and pagination', async ({ page }) => {
    await page.goto('/shop')

    await expect(page.getByRole('heading', { level: 1, name: 'Shop' })).toBeVisible()
    await expect(page.getByText(`(${PRODUCTS.length} items)`)).toBeVisible()
    await expect(page.getByText(`Showing 1-8 of ${PRODUCTS.length} results.`)).toBeVisible()

    const cards = page.locator('.product-card')
    await expect(cards).toHaveCount(8)

    const first = cards.first()
    await expect(first.locator('.product-name')).toHaveText(PRODUCTS[0].name)
    await expect(first.locator('.product-price')).toHaveText(`$${PRODUCTS[0].price.toFixed(2)}`)
    await expect(first.locator('.product-rating')).toContainText(PRODUCTS[0].rating.toFixed(1))
    await expect(first.locator('.product-image')).toHaveAttribute('alt', PRODUCTS[0].name)

    await page.getByRole('navigation', { name: 'Product pagination' }).getByRole('button', { name: 'Next' }).click()
    await expect(page.getByText(`Showing 9-${PRODUCTS.length} of ${PRODUCTS.length} results.`)).toBeVisible()
    await expect(cards).toHaveCount(1)
  })

  test('search filters by name, SKU and description and syncs the URL', async ({ page }) => {
    await page.goto('/shop')
    const search = page.getByRole('searchbox', { name: 'Search products' })

    await search.fill('kettle')
    await expect(page.locator('.product-card')).toHaveCount(1)
    await expect(page.getByText('Showing 1-1 of 1 result for "kettle".')).toBeVisible()
    await expect(page).toHaveURL(/[?&]query=kettle/)

    await search.fill('HRT-')
    await expect(page.locator('.product-card')).toHaveCount(PRODUCTS.filter((p) => p.sku.startsWith('HRT-')).length)

    await page.getByRole('button', { name: 'Clear search' }).click()
    await expect(search).toHaveValue('')
    await expect(page).not.toHaveURL(/query=/)
    await expect(page.locator('.product-card')).toHaveCount(8)
  })

  test('deep links with ?query= pre-fill the search', async ({ page }) => {
    await page.goto('/shop?query=candle')
    await expect(page.getByRole('searchbox', { name: 'Search products' })).toHaveValue('candle')
    await expect(page.locator('.product-card .product-name')).toHaveText(['Hearth Scented Candle'])
  })

  test('sorting by price, rating and newest reorders results', async ({ page }) => {
    await page.goto('/shop')
    const names = page.locator('.product-card .product-name')
    const sort = page.getByRole('combobox', { name: 'Sort products' })

    await sort.selectOption('price-low')
    await expect(names.first()).toHaveText('Hearth Scented Candle')

    await sort.selectOption('price-high')
    await expect(names.first()).toHaveText('Nimbus Studio Speaker')

    await sort.selectOption('rating')
    await expect(names.first()).toHaveText('Nimbus Studio Speaker')

    await sort.selectOption('newest')
    await expect(names.first()).toHaveText('Hearth Scented Candle')
  })

  test('category, brand, price and stock filters narrow the list', async ({ page }) => {
    await page.goto('/shop')
    const cards = page.locator('.product-card')

    await page.getByRole('button', { name: 'Home', exact: true }).click()
    await expect(page.getByRole('heading', { level: 2, name: 'Home', exact: true })).toBeVisible()
    await expect(cards).toHaveCount(PRODUCTS.filter((p) => p.categoryId === 3).length)

    await page.getByRole('checkbox', { name: 'In Stock Only' }).check()
    await expect(cards).toHaveCount(PRODUCTS.filter((p) => p.categoryId === 3 && p.stockQuantity > 0).length)

    await page.getByPlaceholder('Max').fill('50')
    await expect(cards).toHaveCount(PRODUCTS.filter((p) => p.categoryId === 3 && p.stockQuantity > 0 && p.price <= 50).length)

    await page.getByRole('button', { name: 'Reset' }).click()
    await expect(cards).toHaveCount(8)

    await page.locator('.filter-select').selectOption('Nimbus')
    await expect(cards).toHaveCount(PRODUCTS.filter((p) => p.brand === 'Nimbus').length)
  })

  test('switches between grid and list views and remembers the choice', async ({ page }) => {
    await page.goto('/shop')
    const results = page.getByTestId('product-results')
    await expect(results).toHaveAttribute('data-view', 'grid')

    await page.getByRole('button', { name: 'List view' }).click()
    await expect(results).toHaveAttribute('data-view', 'list')
    await expect(results).toHaveClass(/products-list/)
    await expect(page.getByRole('button', { name: 'List view' })).toHaveAttribute('aria-pressed', 'true')

    await page.reload()
    await expect(page.getByTestId('product-results')).toHaveAttribute('data-view', 'list')

    await page.getByRole('button', { name: 'Grid view' }).click()
    await expect(page.getByTestId('product-results')).toHaveAttribute('data-view', 'grid')
  })

  test('shows an empty state with a reset action', async ({ page }) => {
    await page.goto('/shop')
    await page.getByRole('searchbox', { name: 'Search products' }).fill('does-not-exist')
    await expect(page.getByRole('heading', { name: 'No products found' })).toBeVisible()
    await page.getByRole('button', { name: 'Clear all filters' }).click()
    await expect(page.locator('.product-card')).toHaveCount(8)
  })
})
