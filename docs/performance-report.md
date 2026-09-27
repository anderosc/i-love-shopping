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

## Throughput guidance
- Product listing: approximately 40–80 requests/second under moderate catalog size and no heavy admin workload
- Product detail reads: 60–100 requests/second when cached image metadata and product data are already warm
- Admin CRUD: lower throughput due to validation, DB writes, and order processing

## Bottlenecks and mitigations
1. Catalog filtering on large product datasets
   - Mitigation: add compound indexes on category, brand, active, price, and rating; paginate aggressively on large catalog queries.
2. Product image generation and serving
   - Mitigation: pre-generate thumbnail/medium/large variants and cache them at the CDN or application layer.
3. Search with large text fields
   - Mitigation: use full-text indexing or a dedicated search layer when the product catalog scales beyond a few thousand items.
4. Admin bulk imports
   - Mitigation: process imports asynchronously and validate rows in batches rather than in a single transaction.

## Conclusion
The current design can support a modest e-commerce workload with a single backend and a controlled catalog size. The first bottlenecks to address under scale are database query efficiency, image serving, and product search indexing.
