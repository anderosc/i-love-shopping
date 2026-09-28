const backendUrl = import.meta.env.VITE_BACKEND_URL

if (!backendUrl) {
  throw new Error('VITE_BACKEND_URL is not configured')
}

export const config = {
  backendUrl: backendUrl.replace(/\/$/, ''),
} as const

export function apiUrl(path: string) {
  return `${config.backendUrl}${path.startsWith('/') ? path : `/${path}`}`
}

const csrfCookieName = 'XSRF-TOKEN'
const csrfHeaderName = 'X-XSRF-TOKEN'
let csrfTokenRequest: Promise<void> | null = null

function readCookie(name: string) {
  const value = document.cookie
    .split('; ')
    .find((cookie) => cookie.startsWith(`${name}=`))
    ?.split('=')[1]

  return value ? decodeURIComponent(value) : null
}

function requiresCsrfToken(method?: string) {
  return !['GET', 'HEAD', 'OPTIONS', 'TRACE'].includes((method ?? 'GET').toUpperCase())
}

async function ensureCsrfToken() {
  if (readCookie(csrfCookieName)) {
    return
  }

  if (!csrfTokenRequest) {
    csrfTokenRequest = fetch(apiUrl('/api/users/token'), { credentials: 'include' })
      .then((response) => {
        if (!response.ok) {
          throw new Error('Could not initialize CSRF protection.')
        }
      })
      .finally(() => {
        csrfTokenRequest = null
      })
  }

  await csrfTokenRequest

  if (!readCookie(csrfCookieName)) {
    throw new Error('Could not initialize CSRF protection.')
  }
}

export function initializeCsrfToken() {
  return ensureCsrfToken()
}

export async function apiFetch(path: string, options: RequestInit = {}) {
  const headers = new Headers(options.headers)

  if (requiresCsrfToken(options.method)) {
    await ensureCsrfToken()
    headers.set(csrfHeaderName, readCookie(csrfCookieName)!)
  }

  return fetch(apiUrl(path), {
    ...options,
    credentials: 'include',
    headers,
  })
}

export function mediaUrl(url: string | null | undefined) {
  if (!url) return undefined
  return /^https?:\/\//i.test(url) ? url : apiUrl(url)
}

/** Local fallback shown when a product has no uploaded image yet. */
export const PRODUCT_PLACEHOLDER_IMAGE = '/product-placeholder.svg'
