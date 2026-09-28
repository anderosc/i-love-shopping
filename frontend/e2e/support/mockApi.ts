import type { Page, Route } from '@playwright/test'

/**
 * In-memory mock of the Spring Boot backend used by the user-flow tests.
 *
 * Every request that targets the frontend origin under /api, /auth or /2fa is
 * answered here; third-party scripts (reCAPTCHA, Stripe, geocoding, image CDN)
 * are short-circuited so tests never leave the machine.
 */

export const TEST_USER = { email: 'shopper@example.com', password: 'Password123!' }
export const TWO_FACTOR_USER = { email: 'twofactor@example.com', password: 'Password123!', code: '123456' }
export const EXISTING_USER_EMAIL = 'taken@example.com'

export const CATEGORIES = [
  { id: 1, parentId: null, name: 'Audio', slug: 'audio', description: 'Speakers and headphones', active: true },
  { id: 2, parentId: 1, name: 'Headphones', slug: 'headphones', description: 'Over-ear and in-ear', active: true },
  { id: 3, parentId: null, name: 'Home', slug: 'home', description: 'Home essentials', active: true },
]

export const BRANDS = [
  { id: 1, name: 'Nimbus', slug: 'nimbus', description: 'Audio brand', logoUrl: null },
  { id: 2, name: 'Hearth', slug: 'hearth', description: 'Home brand', logoUrl: null },
]

export const PRODUCTS = [
  product(1, 2, 'Nimbus', 'Nimbus Wireless Headphones', 'NIM-WH-001', 'Noise cancelling over-ear headphones with 30h battery.', 199.99, 4.7, 12, '2025-01-05'),
  product(2, 2, 'Nimbus', 'Nimbus Sport Earbuds', 'NIM-EB-002', 'Sweat resistant earbuds for running.', 89.5, 4.2, 30, '2025-02-10'),
  product(3, 1, 'Nimbus', 'Nimbus Studio Speaker', 'NIM-SP-003', 'Compact bookshelf speaker with rich bass.', 349.0, 4.9, 5, '2024-11-20'),
  product(4, 3, 'Hearth', 'Hearth Ceramic Kettle', 'HRT-KT-004', 'Stoneware kettle with matte finish.', 59.0, 4.0, 0, '2025-03-01'),
  product(5, 3, 'Hearth', 'Hearth Linen Throw', 'HRT-TH-005', 'Soft linen throw blanket, 130x170 cm.', 74.25, 3.8, 18, '2025-03-15'),
  product(6, 3, 'Hearth', 'Hearth Oak Serving Board', 'HRT-SB-006', 'Solid oak board for serving and chopping.', 42.0, 4.4, 9, '2025-04-02'),
  product(7, 1, 'Nimbus', 'Nimbus Soundbar Mini', 'NIM-SB-007', 'Slim soundbar with Bluetooth 5.3.', 149.0, 4.1, 7, '2025-04-20'),
  product(8, 2, 'Nimbus', 'Nimbus Kids Headphones', 'NIM-KH-008', 'Volume limited headphones for children.', 39.99, 4.3, 22, '2025-05-01'),
  product(9, 3, 'Hearth', 'Hearth Scented Candle', 'HRT-CN-009', 'Soy wax candle, cedar and amber.', 24.0, 4.6, 40, '2025-05-11'),
]

export const DELIVERY_OPTIONS = [
  { id: 'standard', name: 'Standard delivery', description: '3-5 business days', price: 4.99, estimatedDaysMin: 3, estimatedDaysMax: 5, active: true },
  { id: 'express', name: 'Express delivery', description: '1-2 business days', price: 12.5, estimatedDaysMin: 1, estimatedDaysMax: 2, active: true },
]

const COUNTRIES = [
  { name: 'Netherlands', dialCode: '+31', code: 'NL' },
  { name: 'Germany', dialCode: '+49', code: 'DE' },
  { name: 'United States', dialCode: '+1', code: 'US' },
]

type Product = (typeof PRODUCTS)[number]

interface CartItem {
  id: number
  productId: number
  productName: string
  productSlug: string
  productPrice: number
  productImageUrl: string | null
  quantity: number
  stockQuantity: number
}

export interface MockApiState {
  cartItems: CartItem[]
  session: { email: string; roles: string[] } | null
  registeredEmails: Set<string>
  supportTickets: Array<{ id: number; email: string; subject: string; message: string }>
  requests: Array<{ method: string; path: string; body: unknown }>
}

export interface MockApiOptions {
  /** Start the browser session already authenticated as TEST_USER. */
  authenticated?: boolean
  /** Frontend origin; used to pre-seed the CSRF cookie. */
  baseURL?: string
}

function product(
  id: number,
  categoryId: number,
  brand: string,
  name: string,
  sku: string,
  description: string,
  price: number,
  rating: number,
  stockQuantity: number,
  createdAt: string,
) {
  return {
    id,
    categoryId,
    brandId: String(BRANDS.find((b) => b.name === brand)?.id ?? ''),
    brand,
    name,
    slug: name.toLowerCase().replace(/[^a-z0-9]+/g, '-'),
    sku,
    description,
    price,
    rating,
    stockQuantity,
    active: true,
    createdAt: `${createdAt}T10:00:00Z`,
    updatedAt: `${createdAt}T10:00:00Z`,
  }
}

function base64Url(value: string) {
  return Buffer.from(value).toString('base64').replace(/\+/g, '-').replace(/\//g, '_').replace(/=+$/, '')
}

export function fakeJwt(email: string, roles: string[]) {
  const header = base64Url(JSON.stringify({ alg: 'HS256', typ: 'JWT' }))
  const payload = base64Url(
    JSON.stringify({ sub: email, authorities: roles, exp: Math.floor(Date.now() / 1000) + 3600 }),
  )
  return `${header}.${payload}.e2e-signature`
}

function imageFor(p: Product) {
  const svg = `data:image/svg+xml;utf8,${encodeURIComponent(
    `<svg xmlns="http://www.w3.org/2000/svg" width="64" height="64"><rect width="64" height="64" fill="#0f4c5c"/></svg>`,
  )}`
  return {
    id: p.id,
    productId: p.id,
    imageUrl: svg,
    thumbnailUrl: svg,
    mediumUrl: svg,
    largeUrl: svg,
    altText: p.name,
    sortOrder: 0,
    primaryImage: true,
  }
}

function filterProducts(params: URLSearchParams) {
  let result = [...PRODUCTS]
  const query = params.get('query')?.trim().toLowerCase()
  if (query) {
    result = result.filter(
      (p) => p.name.toLowerCase().includes(query) || p.sku.toLowerCase().includes(query) || p.description.toLowerCase().includes(query),
    )
  }
  const categoryId = params.get('categoryId')
  if (categoryId) {
    const id = Number(categoryId)
    const childIds = CATEGORIES.filter((c) => c.parentId === id).map((c) => c.id)
    result = result.filter((p) => p.categoryId === id || childIds.includes(p.categoryId))
  }
  const brand = params.get('brand')
  if (brand) {
    result = result.filter((p) => p.brand === brand)
  }
  const minPrice = params.get('minPrice')
  if (minPrice) result = result.filter((p) => p.price >= Number(minPrice))
  const maxPrice = params.get('maxPrice')
  if (maxPrice) result = result.filter((p) => p.price <= Number(maxPrice))
  if (params.get('inStock') === 'true') result = result.filter((p) => p.stockQuantity > 0)

  const sortBy = params.get('sortBy')
  const desc = params.get('sortDirection') === 'desc'
  if (sortBy === 'price') result.sort((a, b) => (desc ? b.price - a.price : a.price - b.price))
  if (sortBy === 'rating') result.sort((a, b) => (desc ? b.rating - a.rating : a.rating - b.rating))
  if (sortBy === 'newest') result.sort((a, b) => (desc ? b.createdAt.localeCompare(a.createdAt) : a.createdAt.localeCompare(b.createdAt)))
  return result
}

function cartResponse(state: MockApiState) {
  const subtotal = state.cartItems.reduce((sum, item) => sum + item.productPrice * item.quantity, 0)
  return {
    id: state.cartItems.length ? 1 : null,
    currency: 'USD',
    items: state.cartItems,
    subtotal: Number(subtotal.toFixed(2)),
    expiresAt: null,
  }
}

function readJson(route: Route): unknown {
  const raw = route.request().postData()
  if (!raw) return undefined
  try {
    return JSON.parse(raw)
  } catch {
    return raw
  }
}

function json(route: Route, body: unknown, status = 200, headers: Record<string, string> = {}) {
  return route.fulfill({
    status,
    contentType: 'application/json',
    headers: { 'access-control-allow-origin': '*', ...headers },
    body: body === undefined ? '' : JSON.stringify(body),
  })
}

function text(route: Route, body: string, status = 400) {
  return route.fulfill({ status, contentType: 'text/plain', body })
}

export async function installMockApi(page: Page, options: MockApiOptions = {}): Promise<MockApiState> {
  const state: MockApiState = {
    cartItems: [],
    session: options.authenticated ? { email: TEST_USER.email, roles: ['ROLE_USER'] } : null,
    registeredEmails: new Set([TEST_USER.email, TWO_FACTOR_USER.email, EXISTING_USER_EMAIL]),
    supportTickets: [],
    requests: [],
  }

  if (options.baseURL) {
    await page.context().addCookies([{ name: 'XSRF-TOKEN', value: 'csrf-token', url: options.baseURL }])
  }

  // Third-party resources: never leave the machine.
  await page.route(/https:\/\/(www\.google\.com|www\.gstatic\.com|js\.stripe\.com|m\.stripe\.network|api\.bigdatacloud\.net)\/.*/, (route) =>
    route.fulfill({ status: 200, contentType: 'application/javascript', body: '' }),
  )
  await page.route(/https:\/\/picsum\.photos\/.*/, (route) =>
    route.fulfill({
      status: 200,
      contentType: 'image/svg+xml',
      body: '<svg xmlns="http://www.w3.org/2000/svg" width="1" height="1"/>',
    }),
  )

  // Only intercept backend paths at the origin root; Vite module URLs such as
  // /src/api/cartApi.ts must keep flowing to the dev server.
  await page.route(/^https?:\/\/[^/]+\/(api|auth|2fa)(\/|\?|$)/, async (route) => {
    const request = route.request()
    const url = new URL(request.url())
    const method = request.method().toUpperCase()
    const path = url.pathname
    const body = readJson(route)
    state.requests.push({ method, path, body })

    const bearer = request.headers()['authorization']?.replace(/^Bearer\s+/i, '') ?? ''

    // --- CSRF bootstrap -------------------------------------------------
    if (path === '/api/users/token') {
      return json(route, { token: 'csrf-token' }, 200, { 'set-cookie': 'XSRF-TOKEN=csrf-token; Path=/; SameSite=Lax' })
    }

    // --- Auth -----------------------------------------------------------
    if (path === '/auth/refresh' && method === 'POST') {
      if (!state.session) return json(route, { error: 'No refresh token.' }, 401)
      return json(route, { token: fakeJwt(state.session.email, state.session.roles) })
    }
    if (path === '/auth/login' && method === 'POST') {
      const { email, password } = (body ?? {}) as { email?: string; password?: string }
      if (email === TWO_FACTOR_USER.email && password === TWO_FACTOR_USER.password) {
        return json(route, { requiresTwoFactor: true, challengeToken: 'challenge-token' })
      }
      if (email === TEST_USER.email && password === TEST_USER.password) {
        state.session = { email, roles: ['ROLE_USER'] }
        return json(route, { token: fakeJwt(email, ['ROLE_USER']) })
      }
      return json(route, { error: 'Invalid email or password.' }, 401)
    }
    if (path === '/2fa/login/verify' && method === 'POST') {
      const { code } = (body ?? {}) as { code?: string }
      if (bearer !== 'challenge-token') return json(route, { error: 'Invalid challenge.' }, 401)
      if (code !== TWO_FACTOR_USER.code) return json(route, { error: 'Invalid authenticator code.' }, 401)
      state.session = { email: TWO_FACTOR_USER.email, roles: ['ROLE_USER'] }
      return json(route, { token: fakeJwt(TWO_FACTOR_USER.email, ['ROLE_USER']) })
    }
    if (path === '/auth/logout' && method === 'POST') {
      state.session = null
      return json(route, undefined, 204)
    }
    if (path === '/api/users/register' && method === 'POST') {
      const { email, password, repeatedPassword } = (body ?? {}) as Record<string, string | undefined>
      if (!email || !password) return json(route, { error: 'Email and password are required.' }, 400)
      if (password !== repeatedPassword) return json(route, { error: 'Passwords do not match.' }, 400)
      if (state.registeredEmails.has(email.toLowerCase())) return json(route, { error: 'An account with this email already exists.' }, 409)
      state.registeredEmails.add(email.toLowerCase())
      return json(route, { message: 'Registration successful. Please confirm your email.' }, 201)
    }
    if (path === '/api/users/hello') {
      if (!bearer || !state.session) return json(route, { error: 'Unauthorized' }, 401)
      return json(route, { id: 1, email: state.session.email, firstName: 'Sam', lastName: 'Shopper', phoneNumber: null })
    }
    if (path === '/api/addresses' && method === 'GET') {
      return json(route, [])
    }

    // --- Catalog --------------------------------------------------------
    if (path === '/api/categories') return json(route, CATEGORIES)
    if (path === '/api/brands') return json(route, BRANDS)
    if (path === '/api/products' && method === 'GET') return json(route, filterProducts(url.searchParams))
    if (path === '/api/product-images' && method === 'GET') return json(route, PRODUCTS.map(imageFor))

    const productImages = path.match(/^\/api\/product-images\/product\/(\d+)$/)
    if (productImages) {
      const found = PRODUCTS.find((p) => p.id === Number(productImages[1]))
      return json(route, found ? [imageFor(found)] : [])
    }
    const reviews = path.match(/^\/api\/products\/(\d+)\/reviews$/)
    if (reviews && method === 'GET') {
      const id = Number(reviews[1])
      return json(route, {
        productId: id,
        averageRating: 4.5,
        reviewCount: 2,
        canReview: false,
        reviews: [
          { id: 1, productId: id, userId: 7, reviewerName: 'Ada', rating: 5, body: 'Excellent sound and comfort.', helpfulVotes: 9, createdAt: '2025-05-01T10:00:00Z', updatedAt: '2025-05-01T10:00:00Z' },
          { id: 2, productId: id, userId: 8, reviewerName: 'Ben', rating: 4, body: 'Great value, slightly tight fit.', helpfulVotes: 3, createdAt: '2025-05-03T10:00:00Z', updatedAt: '2025-05-03T10:00:00Z' },
        ],
      })
    }
    const productById = path.match(/^\/api\/products\/(\d+)$/)
    if (productById && method === 'GET') {
      const found = PRODUCTS.find((p) => p.id === Number(productById[1]))
      return found ? json(route, found) : json(route, { error: 'Product not found.' }, 404)
    }
    const productBySlug = path.match(/^\/api\/products\/slug\/([^/]+)$/)
    if (productBySlug && method === 'GET') {
      const found = PRODUCTS.find((p) => p.slug === productBySlug[1])
      return found ? json(route, found) : json(route, { error: 'Product not found.' }, 404)
    }

    // --- Cart -----------------------------------------------------------
    if (path === '/api/cart' && method === 'GET') return json(route, cartResponse(state))
    if (path === '/api/cart' && method === 'DELETE') {
      state.cartItems = []
      return json(route, undefined, 204)
    }
    if (path === '/api/cart/items' && method === 'POST') {
      const { productId, quantity = 1 } = (body ?? {}) as { productId?: number; quantity?: number }
      const found = PRODUCTS.find((p) => p.id === Number(productId))
      if (!found) return text(route, 'Product not found.', 404)
      const existing = state.cartItems.find((item) => item.productId === found.id)
      const nextQuantity = (existing?.quantity ?? 0) + Number(quantity)
      if (nextQuantity > found.stockQuantity) return text(route, `Only ${found.stockQuantity} left in stock.`, 409)
      if (existing) {
        existing.quantity = nextQuantity
      } else {
        state.cartItems.push({
          id: state.cartItems.length + 1,
          productId: found.id,
          productName: found.name,
          productSlug: found.slug,
          productPrice: found.price,
          productImageUrl: imageFor(found).thumbnailUrl,
          quantity: nextQuantity,
          stockQuantity: found.stockQuantity,
        })
      }
      return json(route, cartResponse(state))
    }
    const cartItem = path.match(/^\/api\/cart\/items\/(\d+)$/)
    if (cartItem) {
      const productId = Number(cartItem[1])
      const existing = state.cartItems.find((item) => item.productId === productId)
      if (!existing) return text(route, 'Cart item not found.', 404)
      if (method === 'PUT') {
        const { quantity } = (body ?? {}) as { quantity?: number }
        if (!quantity || quantity < 1) {
          state.cartItems = state.cartItems.filter((item) => item !== existing)
        } else if (quantity > existing.stockQuantity) {
          return text(route, `Only ${existing.stockQuantity} left in stock.`, 409)
        } else {
          existing.quantity = quantity
        }
        return json(route, cartResponse(state))
      }
      if (method === 'DELETE') {
        state.cartItems = state.cartItems.filter((item) => item !== existing)
        return json(route, cartResponse(state))
      }
    }

    // --- Checkout support data -----------------------------------------
    if (path === '/api/delivery-options') return json(route, DELIVERY_OPTIONS)
    if (path === '/api/countries') return json(route, COUNTRIES)
    if (path === '/api/payments/intent' && method === 'POST') return json(route, { clientSecret: 'pi_test_secret' })

    // --- Support --------------------------------------------------------
    if (path === '/api/support/contact' && method === 'POST') {
      const input = (body ?? {}) as { email?: string; subject?: string; message?: string }
      if (!input.email || !input.subject || !input.message) return text(route, 'All fields are required.', 400)
      const ticket = { id: state.supportTickets.length + 101, email: input.email, subject: input.subject, message: input.message }
      state.supportTickets.push(ticket)
      return json(route, { ...ticket, status: 'OPEN', createdAt: new Date().toISOString() }, 201)
    }

    return json(route, { error: `Unhandled mock route: ${method} ${path}` }, 501)
  })

  return state
}
