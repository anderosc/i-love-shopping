import { useEffect } from 'react'
import { useLocation } from 'react-router-dom'

const SITE_NAME = 'I Love Shopping'
const MAX_TITLE_LENGTH = 60

const ROUTE_TITLES: Array<{ pattern: RegExp; title: string }> = [
  { pattern: /^\/$/, title: 'Home' },
  { pattern: /^\/logged-in$/, title: 'Home' },
  { pattern: /^\/shop$/, title: 'Shop' },
  { pattern: /^\/about$/, title: 'About Us' },
  { pattern: /^\/support$/, title: 'Support' },
  { pattern: /^\/cart$/, title: 'Your Cart' },
  { pattern: /^\/checkout$/, title: 'Checkout' },
  { pattern: /^\/login$/, title: 'Sign In' },
  { pattern: /^\/register$/, title: 'Create Account' },
  { pattern: /^\/forgotpassword$/, title: 'Reset Password' },
  { pattern: /^\/profilesettings$/, title: 'Profile Settings' },
  { pattern: /^\/orders$/, title: 'My Orders' },
  { pattern: /^\/admin$/, title: 'Admin Overview' },
  { pattern: /^\/admin\/2fa-required$/, title: 'Admin 2FA Setup' },
  { pattern: /^\/admin\/products$/, title: 'Admin Products' },
  { pattern: /^\/admin\/productimages$/, title: 'Admin Product Images' },
  { pattern: /^\/admin\/categories$/, title: 'Admin Categories' },
  { pattern: /^\/admin\/bulkuploads$/, title: 'Admin Bulk Uploads' },
  { pattern: /^\/admin\/deliveryoptions$/, title: 'Admin Delivery Options' },
  { pattern: /^\/admin\/orderstatus$/, title: 'Admin Order Status' },
  { pattern: /^\/admin\/refunds$/, title: 'Admin Refunds' },
  { pattern: /^\/admin\/reviewmoderation$/, title: 'Admin Review Moderation' },
  { pattern: /^\/admin\/userroles$/, title: 'Admin User Roles' },
  { pattern: /^\/(products|shop\/product)\/[^/]+$/, title: 'Product' },
]

export function formatPageTitle(pageTitle?: string | null) {
  const trimmed = pageTitle?.trim()
  if (!trimmed) {
    return SITE_NAME
  }
  const full = `${trimmed} | ${SITE_NAME}`
  if (full.length <= MAX_TITLE_LENGTH) {
    return full
  }
  const available = MAX_TITLE_LENGTH - SITE_NAME.length - 3 - 1
  return `${trimmed.slice(0, Math.max(available, 1)).trimEnd()}… | ${SITE_NAME}`
}

/**
 * Sets document.title for the current page.
 * Pass an explicit title to override the route-based default (e.g. product name).
 */
export function usePageTitle(title?: string | null) {
  const { pathname } = useLocation()

  useEffect(() => {
    const routeTitle = ROUTE_TITLES.find((entry) => entry.pattern.test(pathname))?.title ?? 'Page Not Found'
    document.title = formatPageTitle(title ?? routeTitle)
  }, [pathname, title])
}

export function PageTitle() {
  usePageTitle()
  return null
}
