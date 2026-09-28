# Testing report

## Scope

This report describes the automated and manual testing done for the online store, admin features, and security features.

## Automated tests

The project has backend tests for important parts of the application, including:

- Review validation and sorting
- Data encryption and decryption
- Refresh token handling
- Product validation
- Product service logic

Security-focused automated tests:

- `RateLimitingFilterTest` – token bucket exhaustion returns 429 with `Retry-After`, per-client isolation, refill over time, `X-Forwarded-For` handling
- `AdminAccessCheckerTest` – admin endpoints are denied until 2FA is enabled; non-admins are never granted admin access
- `TwoFactorServiceTest` – TOTP secrets are stored encrypted, codes are verified against an independent RFC 6238 implementation (±1 time step), recovery codes are hashed and single-use
- `SecurityIntegrationTest` – CSRF cookie/header enforcement and anonymous access rules over HTTP
- `RefreshTokenServiceTest` – rotation and replay detection
- `SensitiveDataCryptoTest` – AES-GCM round trip

Run the tests with:

```bash
cd backend
./mvnw test
```

Run only the security tests:

```bash
cd backend
./mvnw test -Dtest='RateLimitingFilterTest,AdminAccessCheckerTest,TwoFactorServiceTest,SecurityIntegrationTest'
```

Load testing is scripted with k6 in `scripts/load-test.js` (see `docs/performance-report.md`).

## Automated user-flow (end-to-end) tests

Browser tests live in `frontend/e2e` and run with Playwright against the real React application. The backend is replaced by an in-memory mock (`frontend/e2e/support/mockApi.ts`) that implements the same `/api`, `/auth` and `/2fa` contracts, so the suite is deterministic and needs no database, message broker or payment provider. Each spec runs on a desktop and a mobile (Pixel 5) profile.

| Spec | Flows covered |
|------|---------------|
| `shop.spec.ts` | Listing details, result count, pagination, search by name/SKU/description with URL sync, deep links, sorting (price/rating/newest), category/price/stock filters, grid/list toggle persistence, empty state |
| `shopping-flow.spec.ts` | Browse → product detail (gallery, reviews sorted by helpfulness, related products, page title) → quantity → add to cart → mini cart → cart page (thumbnails, qty +/−, line totals, subtotal, remove, clear) → guest checkout (contact, address, delivery options, shipping in total, payment gate); stock limits; empty-cart checkout |
| `auth.spec.ts` | Invalid login error, successful login → profile menu → logout, CSRF header on POST, two-factor challenge (wrong then right code), registration success/duplicate/mismatch, signed-in checkout pre-fill, review-only-after-purchase rule |
| `navigation.spec.ts` | Home hero/featured/collections, main navigation + per-route titles (< 60 chars), 404 recovery links, support form ticket creation and required-field validation, one `h1` per page, all images have `alt`, no horizontal overflow at 320 px and usable at 1440 px |

Run them with:

```bash
cd frontend
npm install
npm run test:e2e:install   # first time only: downloads Chromium
npm run test:e2e           # headless
npm run test:e2e:ui        # interactive runner
```

To exercise a running stack instead of the mock (for example the Docker compose deployment), point the suite at it: `E2E_BASE_URL=https://localhost:5173 npm run test:e2e` (the mock routes are still installed, so seed data and credentials remain deterministic).
## User-flow testing checklist

- User registration and login
- Google login
- Adding, updating, and removing items from the cart
- Checkout as a guest and logged-in user
- Order confirmation and status tracking
- Admin product management and bulk import
- Review submission and moderation

## Security testing checklist

- Enabling and checking 2FA
- Two-factor login flow
- Refresh token rotation
- Admin access restrictions
- Encryption of sensitive data

## Manual testing

Manual testing complements the automated browser suite for the parts that cannot be mocked safely: real Stripe card entry and 3-D Secure, Google OAuth, the emails sent after registration/orders, and admin uploads of real image files.

## Result

The project has automated unit, API-integration, security and end-to-end user-flow tests, plus a short manual checklist for provider-dependent steps.

The next steps are performance testing and load testing in an environment similar to production.