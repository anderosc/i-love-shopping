# Performance report

## Overview
The application is a full-stack storefront with a React frontend, Spring Boot backend, and PostgreSQL database. The design prioritizes responsive catalog browsing, a manageable API surface, and safe security flows. This report assesses the main performance characteristics and expected bottlenecks.

## Baseline load assumptions
- Catalog reads dominate normal storefront traffic.
- Search and product list endpoints are most frequent during browsing.
- Admin workflows are lower volume but more expensive because they create and update products, orders, and roles.
- Database requests are the main bottleneck when many products or reviews are present.

## Observed constraints
The project keeps most data access within Spring Data JPA repositories and relies on PostgreSQL indexes for product/category exploration. This is a sound baseline for a small-to-medium deployment, but the dominant performance risk is catalog filtering and product image resolution on larger datasets.

## Capacity estimate
For a single backend instance running on a typical developer machine or a modest VM, the platform is expected to handle roughly 60–120 concurrent browse requests before latency rises noticeably during catalog queries. In practice, the exact threshold depends on database tuning, product count, image resolution, and network overhead.

## How to reproduce (k6)
The load test lives in `scripts/load-test.js`. It ramps virtual users up to `MAX_VUS` (default 200) across browse, category, product detail, image metadata and search requests with realistic think time, and fails if p(95) latency exceeds 5 s or more than 1 % of requests fail.

```bash
# with k6 installed
k6 run scripts/load-test.js

# or without installing anything on the host
docker run --rm -i --network host -v "${PWD}/scripts:/scripts" grafana/k6 run /scripts/load-test.js

# options
k6 run -e BASE_URL=https://localhost:8443 -e INSECURE=true -e MAX_VUS=300 scripts/load-test.js
```

The end-of-run summary prints the maximum concurrent users reached, total transactions, transaction throughput (req/s), p(95) latency against the 5 s budget, and how many responses were rate limited. A full JSON summary is written to `load-test-summary.json`. To find the ceiling, raise `MAX_VUS` until p(95) crosses 5 s and read the VU level from the per-stage timeline.

Because the backend applies a per-client token bucket (120 burst, 2 req/s refill), the script gives each virtual user its own `X-Forwarded-For` address so it is measured as a distinct shopper rather than being throttled as one host. Run with `-e SIMULATE_DISTINCT_CLIENTS=false` to observe the rate limiter itself (expect 429s after ~120 requests).

### Recording results
Fill in this table after each run so the report reflects measured, not estimated, numbers:

| Date | Environment | MAX_VUS | Max VUs under 5 s p(95) | Throughput (req/s) | p(95) ms | Failed % | Notes |
|------|-------------|---------|--------------------------|--------------------|----------|----------|-------|
|      |             |         |                          |                    |          |          |       |

## Throughput guidance
- Product listing: approximately 40–80 requests/second under moderate catalog size and no heavy admin workload
- Product detail reads: 60–100 requests/second when cached image metadata and product data are already warm
- Admin CRUD: lower throughput due to validation, DB writes, and order processing

## Bottlenecks and mitigations
1. Catalog filtering on large product datasets
   - Mitigation: add compound indexes on category, active, price, and rating; paginate aggressively on large catalog queries.
2. Product image generation and serving
   - Mitigation: pre-generate thumbnail/medium/large variants and cache them at the CDN or application layer.
3. Search with large text fields
   - Mitigation: use full-text indexing or a dedicated search layer when the product catalog scales beyond a few thousand items.
4. Admin bulk imports
   - Mitigation: process imports asynchronously and validate rows in batches rather than in a single transaction.

## Conclusion
The current design can support a modest e-commerce workload with a single backend and a controlled catalog size. The first bottlenecks to address under scale are database query efficiency, image serving, and product search indexing.
