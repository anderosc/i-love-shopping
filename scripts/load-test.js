// k6 load test for the I Love Shopping storefront API.
//
// Prerequisites: k6 (https://k6.io) — or run it in Docker (no host install):
//   docker run --rm -i --network host -v "${PWD}/scripts:/scripts" grafana/k6 run /scripts/load-test.js
//
// Usage:
//   k6 run scripts/load-test.js
//   k6 run -e BASE_URL=https://localhost:8443 -e INSECURE=true scripts/load-test.js
//   k6 run -e MAX_VUS=300 scripts/load-test.js
//
// Note on rate limiting: the backend applies a per-client token bucket
// (120 requests burst, 2 req/s refill, keyed by X-Forwarded-For / remote IP).
// A load test from a single host would therefore be throttled almost immediately,
// which measures the rate limiter rather than the application. Each virtual user
// is given its own X-Forwarded-For address so that it is treated as a distinct client,
// exactly as distinct real shoppers behind different IPs would be.
// Set -e SIMULATE_DISTINCT_CLIENTS=false to observe the rate limiter kicking in instead.
//
// Pass/fail thresholds mirror the assessment criteria:
//   - p(95) response time must stay under 5000 ms
//   - error rate (5xx / network) must stay under 1%
// The ramp-up stages let you read off the concurrent-user level at which p(95) crosses 5 s
// from the summary output (see "Max concurrent users" in the end-of-test summary).

import http from 'k6/http'
import { check, group, sleep } from 'k6'
import { Counter, Rate, Trend } from 'k6/metrics'
import { textSummary } from 'https://jslib.k6.io/k6-summary/0.0.1/index.js'

const BASE_URL = __ENV.BASE_URL || 'http://localhost:8080'
const MAX_VUS = Number(__ENV.MAX_VUS || 200)
const SIMULATE_DISTINCT_CLIENTS = (__ENV.SIMULATE_DISTINCT_CLIENTS || 'true') !== 'false'

const listingDuration = new Trend('product_listing_duration', true)
const detailDuration = new Trend('product_detail_duration', true)
const searchDuration = new Trend('product_search_duration', true)
const rateLimited = new Counter('rate_limited_responses')
const transactions = new Counter('transactions')
const slowResponses = new Rate('responses_over_5s')

export const options = {
  insecureSkipTLSVerify: (__ENV.INSECURE || 'false') === 'true',
  scenarios: {
    browse: {
      executor: 'ramping-vus',
      startVUs: 5,
      stages: [
        { duration: '30s', target: Math.round(MAX_VUS * 0.25) },
        { duration: '60s', target: Math.round(MAX_VUS * 0.5) },
        { duration: '60s', target: Math.round(MAX_VUS * 0.75) },
        { duration: '60s', target: MAX_VUS },
        { duration: '30s', target: MAX_VUS },
        { duration: '20s', target: 0 },
      ],
      gracefulRampDown: '10s',
    },
  },
  thresholds: {
    http_req_failed: ['rate<0.01'],
    http_req_duration: ['p(95)<5000'],
    product_listing_duration: ['p(95)<5000'],
    product_detail_duration: ['p(95)<5000'],
    product_search_duration: ['p(95)<5000'],
    responses_over_5s: ['rate<0.05'],
  },
  summaryTrendStats: ['avg', 'med', 'p(90)', 'p(95)', 'p(99)', 'max'],
}

const SEARCH_TERMS = ['shirt', 'shoe', 'bag', 'watch', 'lamp', 'phone', 'coffee', 'chair']

function headersFor(vu) {
  const headers = { Accept: 'application/json' }
  if (SIMULATE_DISTINCT_CLIENTS) {
    // 10.x.y.z — one stable pseudo-address per virtual user.
    headers['X-Forwarded-For'] = `10.${(vu >> 16) & 255}.${(vu >> 8) & 255}.${vu & 255}`
  }
  return headers
}

function record(response, trend) {
  trend.add(response.timings.duration)
  transactions.add(1)
  slowResponses.add(response.timings.duration > 5000)
  if (response.status === 429) {
    rateLimited.add(1)
  }
}

export function setup() {
  const response = http.get(`${BASE_URL}/api/products`, { headers: headersFor(0) })
  if (response.status !== 200) {
    throw new Error(`Backend not reachable at ${BASE_URL} (status ${response.status}).`)
  }
  const products = response.json()
  const ids = products.slice(0, 50).map((product) => product.id)
  if (ids.length === 0) {
    throw new Error('No products found; seed the catalog before load testing.')
  }
  return { ids }
}

export default function (data) {
  const params = { headers: headersFor(__VU), tags: { name: 'browse' } }

  group('product listing', () => {
    const response = http.get(`${BASE_URL}/api/products`, { ...params, tags: { name: 'GET /api/products' } })
    record(response, listingDuration)
    check(response, {
      'listing 200': (r) => r.status === 200,
      'listing returns array': (r) => r.status === 200 && Array.isArray(r.json()),
    })
  })

  group('categories', () => {
    const response = http.get(`${BASE_URL}/api/categories`, { ...params, tags: { name: 'GET /api/categories' } })
    record(response, listingDuration)
    check(response, { 'categories 200': (r) => r.status === 200 })
  })

  group('product detail', () => {
    const id = data.ids[Math.floor(Math.random() * data.ids.length)]
    const detail = http.get(`${BASE_URL}/api/products/${id}`, { ...params, tags: { name: 'GET /api/products/{id}' } })
    record(detail, detailDuration)
    check(detail, { 'detail 200': (r) => r.status === 200 })

    const images = http.get(`${BASE_URL}/api/product-images/product/${id}`, {
      ...params,
      tags: { name: 'GET /api/product-images/product/{id}' },
    })
    record(images, detailDuration)
    check(images, { 'images 200': (r) => r.status === 200 })
  })

  group('search', () => {
    const term = SEARCH_TERMS[Math.floor(Math.random() * SEARCH_TERMS.length)]
    const response = http.get(`${BASE_URL}/api/products?query=${term}&sortBy=relevance`, {
      ...params,
      tags: { name: 'GET /api/products?query' },
    })
    record(response, searchDuration)
    check(response, { 'search 200': (r) => r.status === 200 })
  })

  // Think time between page views, like a real shopper.
  sleep(Math.random() * 2 + 1)
}

export function handleSummary(data) {
  const p95 = data.metrics.http_req_duration.values['p(95)']
  const durationSeconds = data.state.testRunDurationMs / 1000
  const totalTransactions = data.metrics.transactions ? data.metrics.transactions.values.count : 0
  const throughput = totalTransactions / durationSeconds
  const maxVus = data.metrics.vus_max ? data.metrics.vus_max.values.value : MAX_VUS
  const limited = data.metrics.rate_limited_responses ? data.metrics.rate_limited_responses.values.count : 0

  const lines = [
    '',
    '================ LOAD TEST SUMMARY ================',
    `Target:                     ${BASE_URL}`,
    `Max concurrent users (VUs): ${maxVus}`,
    `Total transactions:         ${totalTransactions}`,
    `Transaction throughput:     ${throughput.toFixed(2)} req/s`,
    `http_req_duration p(95):    ${p95.toFixed(0)} ms  (limit 5000 ms)`,
    `Responses over 5 s:         ${(data.metrics.responses_over_5s.values.rate * 100).toFixed(2)} %`,
    `Failed requests:            ${(data.metrics.http_req_failed.values.rate * 100).toFixed(2)} %`,
    `Rate-limited (429):         ${limited}`,
    p95 < 5000
      ? `RESULT: ${maxVus} concurrent users stayed under the 5 s p(95) budget. Increase MAX_VUS to find the ceiling.`
      : 'RESULT: p(95) exceeded 5 s. Inspect the per-stage timeline to find the VU level where it crossed.',
    '====================================================',
    '',
  ]

  return {
    stdout: textSummary(data, { indent: ' ', enableColors: true }) + lines.join('\n'),
    'load-test-summary.json': JSON.stringify(data, null, 2),
  }
}
