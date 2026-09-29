# I Love Shopping - B2C E-Commerce Platform

A modern, secure, full-stack Business-to-Consumer (B2C) e-commerce platform built with Spring Boot, PostgreSQL, and React + TypeScript.

---

## Table of Contents
1. [Project Overview](#project-overview)
2. [Architecture & Tech Stack](#architecture--tech-stack)
3. [Key Features](#key-features)
4. [Entity Relationship Diagram (ERD)](#entity-relationship-diagram-erd)
5. [Security & Authentication](#security--authentication)
6. [Installation & Setup](#installation--setup)
7. [API Endpoints](#api-endpoints)
8. [Testing Guide](#testing-guide)
9. [Performance Analysis](#performance-analysis)
10. [Student Demonstration Answers](#student-demonstration-answers)

---

## Project Overview
"I Love Shopping" is an e-commerce platform designed to deliver a smooth shopping experience with a focus on enterprise-grade security, catalog browsing, and structured product data management.

### Key Objectives:
- **Security-First Architecture:** Multi-factor authentication (2FA/TOTP), JWT access token storage in-memory, single-use refresh token rotation, token revocation (blacklisting), and Google reCAPTCHA v3 bot protection.
- **Rich Catalog & Shopping Experience:** Hierarchical category browsing, product detail view with image gallery, full product specifications (metric & imperial dimensions), and flexible dynamic attributes.

---

## Architecture & Tech Stack

### Backend
- **Framework:** Spring Boot 4.x / Java 21
- **Database & ORM:** PostgreSQL, Spring Data JPA, Hibernate
- **Security:** Spring Security 6.x, OAuth2 Resource Server (JWT with Nimbus), Google OAuth2 Client, BCrypt
- **Email & 2FA:** Spring Mail (SMTP), QR Code & TOTP

### Frontend
- **Framework:** React 19, TypeScript, Vite
- **Routing:** React Router v7
- **Security:** In-memory token management, reCAPTCHA v3 client integration, TOTP QR rendering
- **Styling:** Custom responsive CSS

---

## Key Features

### 1. Authentication & User Management
- **Dual Authentication Methods:** Standard email/password registration with validation & Google OAuth2 Single Sign-On.
- **Bot Mitigation:** Google reCAPTCHA v3 integration preventing automated registrations.
- **In-Memory Access Tokens:** Mitigates XSS attacks by keeping access tokens in JavaScript memory instead of localStorage/cookies.
- **Secure Refresh Token Rotation:** Single-use refresh tokens stored in HTTP-only cookies; reusing an old refresh token invalidates the session.
- **Token Blacklisting / Revocation:** Access tokens can be explicitly revoked before expiration upon logout or security events.
- **Two-Factor Authentication (2FA):** Optional TOTP authentication with QR code setup and emergency recovery codes.
- **Password Recovery:** Email-based password reset using secure verification tokens.

### 2. Product Catalog & Management
- **Structured Product Catalog:** Products with SKU, price, stock quantity, dual-unit dimensions (cm/inches) and weight (kg/lbs).
- **Hierarchical Categories:** Support for parent-child category trees (e.g. Electronics -> Smartphones, Laptops).
- **Dynamic Attribute System:** Flexible key-value attribute definition (`TEXT`, `NUMBER`, `SELECT`, `BOOLEAN`) for varied product categories.
- **Image Storage & Serving:** Multipart image upload with local persistent disk storage and metadata persistence.

### 3. Bulk Product Upload
Admins can upload product data in bulk using either CSV or JSON files from the admin panel. The upload endpoint supports a single file submission and records the results in an import job so admins can review counts and failures after processing.

#### Supported file types
- CSV (`.csv`)
- JSON (`.json`)

#### Where it is used
- Admin UI: bulk upload area in the admin dashboard
- API: `POST /api/admin/products/import`
- Import tracking: `GET /api/admin/product-import-jobs`

#### CSV format
Product IDs must not be included in upload files. The database generates an ID for each successfully imported product.

CSV files must include a header row and the following required fields:
- `categoryId`
- `name`
- `slug`
- `sku`
- `price`

Optional fields supported by the import logic include:
- `brand` (free-text brand name)
- `description`
- `rating`
- `stockQuantity`
- `active`
- `weightKg`, `weightLb`
- `lengthCm`, `widthCm`, `heightCm`
- `lengthIn`, `widthIn`, `heightIn`

Dimension and weight columns may be present but left empty (`""`), in which case they are stored as null. Product images are not part of the import; admins attach them afterwards in the Product Images section of the dashboard.

Example:

```csv
categoryId,name,slug,sku,price,brand,description,rating,stockQuantity,active,weightKg,weightLb,lengthCm,widthCm,heightCm,lengthIn,widthIn,heightIn
1,Wireless Headphones,wireless-headphones,WH-100,129.99,AudioPro,Noise-cancelling over-ear headphones,4.8,25,true,0.25,0.55,18.0,16.0,8.0,7.09,6.30,3.15
2,Smart Watch,smart-watch,SW-210,219.00,FitTech,Water-resistant wearable device,4.6,18,true,,,,,,,,
```

The server reads the header row, validates required columns, maps each row to a product request, and creates each product through the normal product service so the same validation and persistence rules are applied as in a normal admin create flow.

#### JSON format
As with CSV imports, omit the product ID; it is generated when the product is persisted.

JSON files can be either:

1. A single product object
2. An array of product objects
3. An object with a `products` array

Example:

```json
[
  {
    "categoryId": 1,
    "name": "Wireless Headphones",
    "slug": "wireless-headphones",
    "sku": "WH-100",
    "price": 129.99,
    "brand": "AudioPro",
    "description": "Noise-cancelling over-ear headphones",
    "rating": 4.8,
    "stockQuantity": 25,
    "active": true,
    "weightKg": 0.25,
    "weightLb": 0.55,
    "lengthCm": 18.0,
    "widthCm": 16.0,
    "heightCm": 8.0,
    "lengthIn": "",
    "widthIn": "",
    "heightIn": ""
  }
]
```

#### Import behavior and status
- Files are rejected if they are empty or use an unsupported extension.
- Rows with invalid values are counted as failed rows and reported back in the import job.
- Successful rows are created immediately.
- Import jobs record:
  - file name
  - file format (CSV or JSON)
  - total rows
  - successful rows
  - failed rows
  - completion status
  - error summary for failed entries

#### Admin workflow
1. Sign in as an admin with 2FA enabled.
2. Open the admin dashboard and go to the bulk upload section.
3. Choose a CSV or JSON product file.
4. Submit the upload.
5. Review the import job details in the job list to confirm totals and any row-level issues.

This bulk import flow is designed to make catalog updates fast while keeping validation consistent with the regular product creation process.

---

## Entity Relationship Diagram (ERD)

> **Note on `ATTRIBUTES` / `ATTRIBUTE_OPTIONS`:** the dynamic attribute system defines attributes and their options, but there is no join entity linking them to `PRODUCTS` yet, so they are drawn disconnected from the rest of the schema.
>
> **Note on `ORDERS.shipping_method_id` / `DELIVERY_OPTIONS`:** checkout uses delivery options, and `orders.shipping_method_id` stores the selected `delivery_options.id`, but the current entity model stores it as a UUID value instead of a direct JPA relationship. The tables are shown separately to reflect the current implementation.

```mermaid
erDiagram
    USERS ||--o{ USER_ROLES : has
    ROLES ||--o{ USER_ROLES : assigned_to
    USERS ||--o| USER_2FA : configures
    USERS ||--o{ USER_2FA_RECOVERY_CODES : owns
    USERS ||--o{ REFRESH_TOKENS : owns
    USERS ||--o{ PASSWORD_RESET_TOKENS : requests
    USERS ||--o{ ADDRESSES : owns
    USERS ||--o| CARTS : owns
    USERS ||--o{ ORDERS : places
    USERS ||--o{ REVIEWS : writes
    USERS ||--o{ REFUNDS : creates
    USERS ||--o{ ORDER_STATUS_HISTORY : changes

    CATEGORIES ||--o{ CATEGORIES : "parent / subcategories"
    CATEGORIES ||--o{ PRODUCTS : categorizes
    PRODUCTS ||--o{ PRODUCT_IMAGES : contains
    PRODUCTS ||--o{ CART_ITEMS : "added to"
    PRODUCTS ||--o{ ORDER_ITEMS : "ordered as"
    PRODUCTS ||--o{ REVIEWS : receives
    PRODUCTS ||--o{ INVENTORY_RESERVATIONS : reserves
    CARTS ||--o{ CART_ITEMS : contains
    ORDERS ||--o{ ORDER_ITEMS : contains
    ORDERS ||--o{ PAYMENTS : has
    ORDERS ||--o{ SHIPMENTS : ships
    ORDERS ||--o{ REFUNDS : refunds
    ORDERS ||--o{ ORDER_STATUS_HISTORY : tracks
    ORDERS ||--o{ INVENTORY_RESERVATIONS : allocates
    PAYMENTS ||--o{ REFUNDS : returns

    ATTRIBUTES ||--o{ ATTRIBUTE_OPTIONS : provides

    USERS {
        bigint id PK
        varchar email UK
        varchar password
        varchar first_name
        varchar last_name
        varchar phone_number
        varchar provider
        varchar provider_subject
        boolean enabled
        timestamp created_at
        timestamp updated_at
    }

    ROLES {
        bigint id PK
        varchar name UK
    }

    USER_2FA {
        bigint user_id FK
        varchar secret_encrypted
        boolean enabled
        timestamp created_at
    }

    USER_2FA_RECOVERY_CODES {
        bigint id PK
        bigint user_id FK
        varchar code_hash
        timestamp created_at
        timestamp used_at
    }

    REFRESH_TOKENS {
        bigint id PK
        bigint user_id FK
        varchar token_hash UK
        uuid family_id
        timestamp expires_at
        timestamp revoked_at
        varchar replaced_by_hash
    }

    REVOKED_ACCESS_TOKENS {
        bigint id PK
        varchar token_id UK
        timestamp expires_at
    }

    PASSWORD_RESET_TOKENS {
        bigint id PK
        bigint user_id FK
        integer otp
        timestamp expires_at
        timestamp used_at
        timestamp created_at
    }

    CATEGORIES {
        bigint id PK
        bigint parent_id FK
        varchar name
        varchar slug UK
        text description
    }

    PRODUCTS {
        bigint id PK
        bigint category_id FK
        varchar name
        varchar slug UK
        varchar sku UK
        text description
        decimal price
        decimal rating
        varchar brand "free-text brand name"
        integer stock_quantity
        decimal weight_kg
        decimal length_cm
        decimal width_cm
        decimal height_cm
        decimal length_in
        decimal width_in
        decimal height_in
        boolean is_active
        timestamp created_at
        timestamp updated_at
    }

    PRODUCT_IMAGES {
        bigint id PK
        bigint product_id FK
        text image_url
        varchar alt_text
        integer sort_order
        boolean is_primary
        timestamp created_at
    }

    ATTRIBUTES {
        uuid id PK
        varchar name
        varchar slug UK
        varchar type
        varchar unit
        boolean is_required
        boolean is_filterable
        timestamp created_at
        timestamp updated_at
    }

    ATTRIBUTE_OPTIONS {
        uuid id PK
        uuid attribute_id FK
        varchar value
        varchar slug
        integer sort_order
    }

    CARTS {
        bigint id PK
        bigint user_id FK
        varchar guest_token_hash UK
        char currency
        timestamp expires_at
        timestamp created_at
        timestamp updated_at
    }

    CART_ITEMS {
        bigint id PK
        bigint cart_id FK
        bigint product_id FK
        integer quantity
        timestamp created_at
        timestamp updated_at
    }

    ORDERS {
        bigint id PK
        bigint user_id FK
        varchar status
        char currency
        varchar order_number UK
        decimal total_amount
        decimal subtotal
        decimal shipping_cost
        decimal tax_amount
        decimal discount_amount
        varchar contact_email
        varchar contact_phone
        varchar shipping_first_name
        varchar shipping_last_name
        varchar shipping_company_name
        varchar shipping_address_line_1
        varchar shipping_address_line_2
        varchar shipping_city
        varchar shipping_state
        varchar shipping_postal_code
        varchar shipping_country_code
        varchar shipping_phone
        varchar billing_first_name
        varchar billing_last_name
        varchar billing_address_line_1
        varchar billing_address_line_2
        varchar billing_city
        varchar billing_state
        varchar billing_postal_code
        varchar billing_country_code
        uuid shipping_method_id "logical reference to DELIVERY_OPTIONS.id"
        date estimated_delivery_from
        date estimated_delivery_to
        varchar payment_method
        varchar payment_reference
        timestamp placed_at
        timestamp cancelled_at
        timestamp delivered_at
        timestamp created_at
        timestamp updated_at
    }

    ORDER_ITEMS {
        bigint id PK
        bigint order_id FK
        bigint product_id FK
        varchar product_name
        varchar sku
        decimal unit_price
        integer quantity
        decimal line_total
    }

    ADDRESSES {
        bigint id PK
        bigint user_id FK
        varchar first_name
        varchar last_name
        varchar address_line_1
        varchar city
        varchar postal_code
        varchar country_code
        boolean is_default_shipping
        boolean is_default_billing
        timestamp created_at
        timestamp updated_at
    }

    DELIVERY_OPTIONS {
        uuid id PK
        varchar name UK
        text description
        decimal price
        integer estimated_days_min
        integer estimated_days_max
        boolean is_active
        timestamp created_at
        timestamp updated_at
    }

    PAYMENTS {
        bigint id PK
        bigint order_id FK
        varchar provider
        varchar provider_payment_id
        varchar status
        decimal amount
        char currency
        varchar failure_code
        varchar failure_message
        timestamp created_at
        timestamp processed_at
    }

    REFUNDS {
        bigint id PK
        bigint payment_id FK
        bigint order_id FK
        bigint created_by FK
        decimal amount
        text reason
        varchar status
        varchar provider_refund_id UK
        timestamp created_at
        timestamp processed_at
    }

    SHIPMENTS {
        bigint id PK
        bigint order_id FK
        varchar carrier
        varchar tracking_number
        varchar status
        timestamp shipped_at
        timestamp estimated_delivery_at
        timestamp delivered_at
        timestamp created_at
        timestamp updated_at
    }

    ORDER_STATUS_HISTORY {
        bigint id PK
        bigint order_id FK
        bigint changed_by FK
        varchar old_status
        varchar new_status
        text note
        timestamp created_at
    }

    INVENTORY_RESERVATIONS {
        bigint id PK
        bigint product_id FK
        bigint order_id FK
        integer quantity
        varchar status
        timestamp expires_at
        timestamp created_at
        timestamp released_at
    }

    REVIEWS {
        bigint id PK
        bigint product_id FK
        bigint user_id FK
        integer rating
        text body
        integer helpful_votes
        timestamp created_at
        timestamp updated_at
    }
```


## Security & Authentication

| Feature | Implementation |
| :--- | :--- | 
| **Access Token Storage** | In-Memory (React context --> <AuthContext>) | 
| **Refresh Token Rotation** | Single-Use token in HTTP-only Cookie | 
| **Token Revocation** | Blacklist (`RevokedAccessTokenRepository`) | 
| **Multi-Factor Auth (2FA)** | User can add application to their app via QR code. User gets recovery codes. | 
| **Bot Protection** | Google reCAPTCHA v3 -> works behind the scene |
| **Password Storage** | Using BCrypt  | 

---

### JWT structure

A JSON Web Token (JWT) is a compact, signed credential consisting of three Base64URL-encoded sections separated by periods:

```
header.payload.signature
```

- **Header:** Identifies how the token is protected, for example `{"alg":"HS256","typ":"JWT"}`. This application signs JWTs with HMAC SHA-256 (HS256).
- **Payload:** Contains claims used by the application, including the issuer (`iss`), subject/email (`sub`), issued-at time (`iat`), expiry (`exp`), token identifier (`jti`), authorities, and the `twoFactorPending` flag for the temporary 2FA challenge.
- **Signature:** Is generated from the encoded header and payload using the server-only JWT secret. Spring Security verifies it before accepting a token, so an altered token fails validation.

The payload is encoded, not encrypted; sensitive data must never be placed in it. Access tokens remain only in the React authentication context, while refresh tokens are random opaque values stored as hashes in the database and sent only in HTTP-only cookies.

---

## Installation & Setup

### Prerequisites
- **Docker Desktop** (or Docker Engine with the Compose plugin)
- **Payment simulation CLI** for local payment-provider sandbox testing, such as the Stripe CLI or an equivalent tool supported by your provider

### Docker setup

Docker Compose runs PostgreSQL, the Spring Boot backend, and the production React frontend. Java, Maven, Node.js, npm, and PostgreSQL are installed inside the containers.

If you want to test local payment callbacks or sandbox events, install and authenticate the payment simulation CLI separately on the host machine.

#### Install Docker Desktop (Windows)

1. Install [Docker Desktop](https://www.docker.com/products/docker-desktop/).
2. Enable CPU virtualization in BIOS/UEFI if Docker Desktop reports that it is unavailable.
3. In an Administrator PowerShell window, enable the WSL 2 requirements:
   ```powershell
   dism.exe /online /enable-feature /featurename:VirtualMachinePlatform /all /norestart
   dism.exe /online /enable-feature /featurename:Microsoft-Windows-Subsystem-Linux /all /norestart
   bcdedit /set hypervisorlaunchtype auto
   ```
4. Restart Windows, then run `wsl --install` in PowerShell if WSL is not already installed.
5. Start Docker Desktop and wait until it shows **Engine running**. Verify the installation:
   ```powershell
   docker --version
   docker compose version
   ```

#### Start the application

1. Create the Compose environment file:
   ```powershell
   Copy-Item .env.root.example .env
   ```
2. Edit the root `.env` file. Do not use `backend/.env` for Docker:
   ```env
   DB_NAME=shopping
   DB_USERNAME=postgres
   DB_PASSWORD=choose-a-strong-password
   JWT_SECRET=replace-with-a-base64-encoded-32-byte-secret
   ...
   ```
   Generate a JWT secret in PowerShell:
   ```powershell
   [Convert]::ToBase64String((1..32 | ForEach-Object { Get-Random -Maximum 256 }))
   ```
3. Generate the local TLS certificate files used by Docker HTTPS:
   ```powershell
   .\scripts\generate-local-tls.ps1 -TrustCertificate
   ```
   The `-TrustCertificate` flag adds the self-signed certificate to your Windows user Trusted Root store so browsers stop flagging it as insecure. If you already generated the certificate without this flag, or Chrome still shows "Not secure", trust it manually and fully restart the browser:
   ```powershell
   certutil.exe -user -f -addstore Root .\.tls\localhost.cer
   ```
4. Build and start the complete application:
   ```powershell
   docker compose up --build -d
   ```

The frontend is available at `https://localhost:5173` and the backend at `https://localhost:8443`. In Docker, the browser should use the frontend origin (`https://localhost:5173`) for OAuth and API traffic; the frontend container proxies `/api`, `/auth`, `/oauth2`, `/login/oauth2`, `/2fa`, and `/forgotpassword` to the backend container. Stop the stack with `docker compose down`; add `-v` only when you intentionally want to remove the database and uploaded-image volumes.

#### Docker HTTPS configuration

Docker Compose now expects the root `.env` file to contain HTTPS values like these:

```env
SERVER_SSL_ENABLED=true
SERVER_PORT=8443
SERVER_SSL_KEY_STORE=file:/run/tls/localhost.pfx
SERVER_SSL_KEY_STORE_PASSWORD=changeit
SERVER_SSL_KEY_STORE_TYPE=PKCS12
SERVER_SSL_KEY_ALIAS=localhost
SERVER_SSL_KEY_PASSWORD=changeit
COOKIE_SECURE=true
FRONTEND_URL=https://localhost:5173
GOOGLE_REDIRECT_URI=https://localhost:5173/login/oauth2/code/google
VITE_BACKEND_URL=https://localhost:5173
FRONTEND_HTTPS=true
FRONTEND_PORT=5173
FRONTEND_TLS_PFX_PATH=/run/tls/localhost.pfx
FRONTEND_TLS_PFX_PASSPHRASE=changeit
FRONTEND_PROXY_TARGET=https://backend:8443
```

Compose mounts the local `.tls` directory into both containers, so the same self-signed certificate is used by the Spring Boot backend and the Docker frontend server.

#### Docker commands

Run all commands from the project root, the directory containing `compose.yml`.

| Task | Command |
| :--- | :--- |
| Start containers | `docker compose up -d` |
| Rebuild after code changes | `docker compose up --build -d` |
| Check status | `docker compose ps` |
| View backend logs | `docker compose logs -f backend` |
| Stop containers, keep data | `docker compose down` |
| Start with an empty database and uploads | `docker compose down -v` then `docker compose up --build -d` |

#### Troubleshooting

- **`docker` is not recognized:** Install Docker Desktop, start it, then open a new PowerShell window.
- **`dockerDesktopLinuxEngine` cannot be found:** Docker Desktop is stopped. Start it and wait for **Engine running**.
- **Port `5173` or `8080` is already allocated:** Stop the other stack with `docker compose down`, or choose a different host port in `compose.yml`; for example, change `"5173:80"` to `"5174:80"`.
- **Registration returns an error after an old image is running:** Rebuild the backend using `docker compose up --build -d`.

---

### Local development without Docker

- **Java 21** or later
- **Maven 3.9+** (or bundled `./mvnw`)
- **Node.js 20+** & **npm**
- **PostgreSQL 15+**

---

### 1. Database Setup
Create the PostgreSQL database:
```sql
CREATE DATABASE postgres;
```

---

### 2. Backend Configuration
Create or edit `backend/.env`:
```env
DB_URL=jdbc:postgresql://localhost:5432/postgres
DB_USERNAME=postgres
DB_PASSWORD=your_password

JWT_SECRET=your_base64_encoded_32byte_secret_key
JWT_ISSUER=student
JWT_EXPIRY=900
JWT_REFRESH_EXPIRY_SECONDS=604800
UPLOAD_DIR=uploads/product-images

GOOGLE_CLIENT_ID=your_google_client_id
GOOGLE_CLIENT_SECRET=your_google_client_secret
GOOGLE_REDIRECT_URI=https://localhost:5173/login/oauth2/code/google

MAIL_HOST=smtp.gmail.com
MAIL_PORT=587
MAIL_PROVIDER=your_email@gmail.com
MAIL_PASSWORD=your_app_password

FRONTEND_URL=https://localhost:5173
COOKIE_SECURE=true
SERVER_SSL_ENABLED=true
SERVER_PORT=8443
SERVER_SSL_KEY_STORE=file:../.tls/localhost.pfx
SERVER_SSL_KEY_STORE_PASSWORD=changeit
SERVER_SSL_KEY_STORE_TYPE=PKCS12
SERVER_SSL_KEY_ALIAS=localhost
SERVER_SSL_KEY_PASSWORD=changeit

RECAPTCHA_SECRET_KEY=your_recaptcha_v3_secret_key
TOTP_ENCRYPTION_KEY=your_base64_encoded_32byte_totp_key
STRIPE_SECRET_KEY=sk_test_your_stripe_secret_key
RABBITMQ_HOST=localhost
RABBITMQ_PORT=5672
RABBITMQ_USERNAME=guest
RABBITMQ_PASSWORD=guest
```

Run the backend:
```bash
cd backend
./mvnw spring-boot:run
```
The backend starts at `http://localhost:8080` by default, or `https://localhost:8443` when local TLS is enabled as described above.

If you run the backend directly on your machine while keeping PostgreSQL or RabbitMQ in Docker, make sure the container ports are reachable from the host and that the backend uses matching credentials. RabbitMQ uses AMQP port `5672`, and this project's Docker setup uses `RABBITMQ_USERNAME` / `RABBITMQ_PASSWORD` rather than the local default `guest` account.

---

### 3. Frontend Configuration
Create or edit `frontend/.env`:
```env
VITE_BACKEND_URL=https://localhost:5173
VITE_RECAPTCHA_SITE_KEY=your_recaptcha_v3_site_key
VITE_STRIPE_PUBLISHABLE_KEY=pk_test_your_stripe_publishable_key
VITE_DEV_SERVER_HTTPS=true
VITE_DEV_SERVER_PFX_PATH=../.tls/localhost.pfx
VITE_DEV_SERVER_PFX_PASSPHRASE=changeit
VITE_DEV_SERVER_PROXY_TARGET=https://localhost:8443
```

Run the frontend:
```bash
cd frontend
npm install
npm run dev
```
The application will be accessible at `http://localhost:5173` by default, or `https://localhost:5173` when `VITE_DEV_SERVER_HTTPS=true` and `VITE_DEV_SERVER_PFX_PATH` points to the generated `.pfx` file.

---

## API Endpoints

### Authentication (`/auth`, `/api/users`)
- `POST /api/users/register` – Register new user with password & reCAPTCHA token
- `POST /auth/login` – Authenticate with email and password
- `POST /auth/refresh` – Exchange refresh cookie for new access & refresh token
- `POST /auth/logout` – Revoke current access token & clear refresh cookie
- `POST /2fa/setup` – Generate 2FA secret and TOTP QR code
- `POST /2fa/verify` – Verify TOTP code and enable 2FA
- `POST /forgotpassword/verify` – Send password reset OTP
- `POST /forgotpassword/veryfyotp/{otp}/{email}` – Verify a password reset OTP
- `POST /forgotpassword/changepassword/{email}` – Reset the password after OTP verification

### Product Catalog (`/api/products`, `/api/categories`, `/api/product-images`)
- `GET /api/categories` – List all hierarchical product categories
- `GET /api/categories/{id}` – Get category by ID
- `GET /api/products` – List all active products
- `GET /api/products/{id}` – Get product details by ID
- `GET /api/products/slug/{slug}` – Get product details by URL slug
- `POST /api/products` – Create new product *(Admin)*
- `POST /api/product-images` – Upload product image *(Admin)*
- `GET /api/product-images/files/{filename}` – Serve static product image

### Dynamic Attributes (`/api/attributes`)
- `GET /api/attributes` – List all attributes
- `POST /api/attributes` – Create dynamic attribute *(Admin)*
- `POST /api/attributes/{id}/options` – Add option to select attribute *(Admin)*

### Payments (`/api/payments`)
- `POST /api/payments/intent` – Create a Stripe Payment Intent for the authenticated user's cart

### Orders (`/api/orders`)
- `POST /api/orders` – Place an order for the authenticated user
- `GET /api/orders` – List the authenticated user's orders with optional `status`, `fromDate`, and `toDate` filters
- `GET /api/orders/{id}` – Get one order with status history, shipment tracking, and refunds
- `POST /api/orders/{id}/cancel` – Cancel an eligible order and start the refund workflow when payment was already captured

---

## Testing Guide

Run backend automated test suite:
```bash
cd backend
./mvnw test
```

Run only the security-focused tests (rate limiting, admin 2FA enforcement, TOTP/recovery codes, CSRF/auth over HTTP):
```bash
cd backend
./mvnw test -Dtest='RateLimitingFilterTest,AdminAccessCheckerTest,TwoFactorServiceTest,SecurityIntegrationTest'
```

Run frontend linting & build verification:
```bash
cd frontend
npm run lint
npm run build
```

Run the end-to-end user-flow tests (Playwright, desktop + mobile profiles; backend is mocked in-memory so no database or Stripe account is required):
```bash
cd frontend
npm run test:e2e:install   # first time only – downloads Chromium
npm run test:e2e
```

Test layers:
- **Unit** – services and security components with Mockito (e.g. `OrderServiceTest`, `TwoFactorServiceTest`, `RateLimitingFilterTest`, `SensitiveDataCryptoTest`)
- **API integration** – full Spring context over HTTP / MockMvc (e.g. `SecurityIntegrationTest`, `ProductApiIntegrationTest`, `AuthControllerTest`)
- **Security** – CSRF, JWT/refresh-token rotation, encryption at rest, token-bucket rate limiting, admin 2FA gate
- **User flow (E2E)** – Playwright specs in [frontend/e2e](frontend/e2e): browse → search/sort/filter → product detail → cart → guest and signed-in checkout, login/2FA/registration, support form, 404, accessibility basics (one `h1`, `alt` text, 320 px layout)

Full write-up: [docs/testing-report.md](docs/testing-report.md). SEO/accessibility checklist: [docs/seo-accessibility-checklist.md](docs/seo-accessibility-checklist.md).

---

## Performance Analysis

Full report: [docs/performance-report.md](docs/performance-report.md).

**Load test** – a k6 script ramps virtual users across product listing, categories, product detail, image metadata and search with realistic think time, and fails if p(95) latency exceeds 5 s or more than 1 % of requests fail. The end-of-run summary prints max concurrent users, total transactions, transaction throughput (req/s), p(95) latency and the number of rate-limited responses.

```bash
# with k6 installed
k6 run scripts/load-test.js

# or entirely in Docker (no host install)
docker run --rm -i --network host -v "${PWD}/scripts:/scripts" grafana/k6 run /scripts/load-test.js

# tune target / users / TLS
k6 run -e BASE_URL=https://localhost:8443 -e INSECURE=true -e MAX_VUS=300 scripts/load-test.js
```

Each virtual user is given its own `X-Forwarded-For` address so the per-client token bucket (120 burst, 2 req/s refill) measures distinct shoppers rather than throttling the test host; pass `-e SIMULATE_DISTINCT_CLIENTS=false` to demonstrate the rate limiter instead.

**Capacity & throughput (single backend instance, developer machine)** – roughly 60–120 concurrent browsing users before catalog p(95) latency degrades; product listing ~40–80 req/s, product detail ~60–100 req/s, admin writes lower. Record measured numbers in the results table in the report after each run.

**Identified bottlenecks and mitigations**
1. Catalog filtering on large datasets → compound indexes on category/active/price/rating, server-side pagination.
2. Image generation and serving → variants (160/640/1440 px) are pre-generated at upload; serve via CDN/cache headers.
3. Free-text search (`name`/`sku`/`description` `LIKE`) → PostgreSQL full-text index or a dedicated search engine beyond a few thousand products.
4. Bulk imports → already asynchronous job-based; validate rows in batches rather than one transaction.
5. Payment/refund processing → decoupled through RabbitMQ so Stripe latency does not block the request thread.

---

## Student Demonstration Answers

### Project overview and B2C model

This is a B2C (Business-to-Consumer) online shopping platform. This means that a business can show products to normal customers, and customers can browse the categories, search for products, create an account, and sign in. The README includes the project overview, technology choices, ERD, setup instructions, API endpoints, Docker instructions, and testing commands.

### Authentication, CAPTCHA, and tokens

Users can register and log in with an email and password. They can also use Google OAuth2, which lets Google confirm their identity instead of the user typing a password into this application. reCAPTCHA v3 is checked during registration to help block bots and automated account creation.

A JWT has three parts separated by dots: `header.payload.signature`. The header says which signing algorithm is used. The payload contains claims such as the user email, expiry time, roles, and token ID. The signature proves that the server created the token and that nobody changed it. The payload is encoded but not secret, so passwords and other private information must not be stored there.

The access token is kept only in React memory. It is not saved in local storage, so it disappears when the page is fully refreshed. The refresh token is stored as an HTTP-only cookie, meaning JavaScript cannot read it. On refresh, the old refresh token is marked as used and a new one is created. If somebody tries to use the old token again, the whole token family is revoked and the request is rejected.

Logging out revokes the refresh token and stores the access-token ID in the revoked-token table until the access token expires. The JWT validator checks this table, so a revoked access token cannot be used again.

Password recovery sends a one-time password by email. The code has an expiry time and is marked as used after successful verification. Two-factor authentication is optional: a logged-in user can set up a TOTP authenticator application, verify the code, and receive recovery codes. Login then requires the second factor when 2FA is enabled.

Authentication forms are checked in both places. The React frontend gives quick feedback to the user. The backend also validates required fields, email format, password length and strength, password confirmation, and 2FA code format. Server-side validation is important because a person could bypass the frontend and call the API directly.

### Database, ERD, and ACID

I chose PostgreSQL because it is reliable and works well with relational data. It supports indexes, transactions, connections from many users, backups, replication, and partitioning for larger databases. For example, this project adds indexes for product category and price because those fields are used for browsing and filtering. If the platform grows, read replicas can help with product browsing, and partitioning can help with very large tables.

ACID means Atomicity, Consistency, Isolation, and Durability. Atomicity means that all parts of one database action succeed or none of them do. Consistency means the database rules stay valid. Isolation means users doing actions at the same time do not corrupt each other's data. Durability means saved data stays saved even after a crash. These rules matter in e-commerce because actions like stock updates, account registration, and token rotation must not leave half-finished data.

The ERD above shows the tables, their main attributes, primary keys, foreign keys, and how they connect. For example, one category can have many products, one product can have many images, one user can have many refresh tokens, and roles are connected to users through the `USER_ROLES` join table. A circle/crow's-foot relationship means zero or many related records, while a bar means one related record.

### Product catalog, search, filters, and images

Each product has an ID, name, description, price, stock quantity, category, images, weight, and dimensions in both metric and imperial units. Categories can have parent and child categories, such as Electronics and Laptops, so browsing is easier.

Search uses the `query` parameter and looks through product names and descriptions. PostgreSQL receives the filtering through Spring Data JPA specifications. The search also supports category, minimum price, maximum price, and in-stock filters. These are the main facets shown in the shop page.

Products can be sorted by price, rating, newest, and relevance. Relevance only makes sense when a search word exists. An exact name match is ranked first, then a partial name match, and then a description match. This makes a product with a matching name appear before one that only mentions the word in its description.

Images are uploaded as multipart files. The backend saves the image file in persistent storage and saves the image metadata, product relationship, sort order, primary-image value, and URL in PostgreSQL. The backend also provides an endpoint for serving image files.

### Testing approach

I use automated tests while changing important logic and manual tests for the user interface and complete flows. The current automated tests check registration validation and CAPTCHA rejection, password hashing during registration, refresh-token rotation and reuse rejection, and the product catalog filter/sort request handling. I run them with:

```bash
cd backend
./mvnw test
```

### Security-critical manual test checklist

Run these tests against an environment configured with test-only Google OAuth and reCAPTCHA credentials. Do not use production accounts or secrets.

1. **CAPTCHA verification:** Open registration and confirm the reCAPTCHA v3 flow completes without interrupting a legitimate registration. Submit the form with a missing, expired, or deliberately invalid CAPTCHA token and confirm registration is refused with a useful error, no account is created, and the user can obtain a fresh token and retry.
2. **Google OAuth2:** Start the Google sign-in flow and confirm the browser is redirected to the expected Google consent screen. Sign in with a test account, grant consent, and confirm the callback returns to the application as the correct authenticated user. Repeat the flow for an existing user, cancel consent, and deny access; each failure path must return safely to the application without an authenticated session or a server error.
3. **Two-factor authentication:** Register and sign in with a test user, enable 2FA, scan the generated QR code with an authenticator app, and verify a current TOTP code to activate it. Log out and sign in again: verify that the password step alone cannot access protected pages, a valid current TOTP code completes login, and an invalid or expired code is rejected. Verify a recovery code works once and cannot be reused.

Continue to manually check registration validation, refresh behavior, logout, protected routes, and product search/filtering after authentication changes.

### Architecture and scalability

The application uses a separate React frontend, Spring Boot REST backend, and PostgreSQL database. This keeps the user interface, business logic, and data storage separate. The frontend can be served independently, and the backend can be scaled to more instances behind a load balancer. Stateless JWT access tokens support this because the backend does not need to keep a server session for every user. PostgreSQL indexes and transaction support help the catalog and security data stay fast and consistent as the number of users and products grows.

### Docker

The application is containerized with Docker Compose. Docker starts PostgreSQL, the Spring Boot backend, and the React frontend, so Docker Desktop is the only runtime prerequisite on the host computer. The database and product-image folders use Docker volumes, so data remains available after containers are stopped and started again.

---

## Simple answers for cart, checkout, testing, and PCI DSS

### 1. Student can explain CIA (Confidentiality, Integrity, Availability) principles.

CIA stands for confidentiality, integrity and availability. These are the three main ideas behind security.

1. Confidentiality means only right people can see sensitive information. For example, a user's password or personal data should not be exposed to others.
2. Integrity means data is protected from being changed or damaged by unauthorized people. This helps make sure orders or account details are correct.
3. Availability means the system is available when it is needed. If a website is down or solw, customers cannot use the functionality.


### 2. Student can explain the importance of semantic HTML for accessibility.

Semantic HTML means using tags that clearly describe the meaning of the content, not just using generic elements like ```<p>``` or ```<div>``` all the time. For example, for headings use ```<h1>```, ```<h2>```. For buttons a real button elements and for forms use labels and inputs. This is important for accessibility because screen readers and assistive technologies undderstand structure better when the code is clear. In our project semantic HTML helps make pages easier to understand, improves user experience and supports accessibility standards. 

### 3. Student can explain their approach to testing, integration of automated and usage of manual tests throughout the development process.

My testing approach is to use both automated tests and manual checks. Automated tests are used to check important logic quickly and repeatedly, such as validations, security rules, order calculations and API begavior. Manual testing is used to check the real user experience in browser and make sure everything works well.

Testing is part of the development process, not just something at the end. For example I use automated tests for backend logic, such as registration, security and orders. I used manual tests for user flows and verifying that UI looks and behaves as needed.

### 4. Automated tests exist for Unit, API integration, User flow and Security tests. Ask the student to explain and demonstrate the functionality of the tests.

Run the tests with -
Run them with:

```bash
cd backend
./mvnw test
```

### 5.Student has identified potential bottlenecks and can propose solutions.

A bottleneck is a part where system can get slow or overloaded. 

My bottlenecks could be:
- Large catalog filtering can be slow, si indexes and pagination cal help more.
- Image files can take time to load, need to limit the sixe of the image to something 400kB or less.
- Payment system can slow down the app bc of long logic flow. This system can be separated to microservice.


