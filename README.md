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
8. [Testing Approach](#testing-approach)
9. [Manual Test Checklist](#security-critical-manual-test-checklist)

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

---

## Entity Relationship Diagram (ERD)

> **Note on `PRODUCTS.brand_id` / `BRANDS`:** the `brands` table and `Brand` entity exist and are managed through their own CRUD endpoints, but no foreign key or JPA relationship ties `products.brand_id` to `brands.id` (the types don't even match: UUID vs bigint). Brand is stored on `PRODUCTS` only as the free-text `brand` column. The diagram below keeps `BRANDS` disconnected to reflect this — it is not wired up.
>
> **Note on `ATTRIBUTES` / `ATTRIBUTE_OPTIONS`:** the dynamic attribute system defines attributes and their options, but there is no join entity linking them to `PRODUCTS` yet, so they are drawn disconnected from the rest of the schema as well.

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

    CATEGORIES ||--o{ CATEGORIES : "parent / subcategories"
    CATEGORIES ||--o{ PRODUCTS : categorizes
    PRODUCTS ||--o{ PRODUCT_IMAGES : contains
    PRODUCTS ||--o{ CART_ITEMS : "added to"
    PRODUCTS ||--o{ ORDER_ITEMS : "ordered as"
    CARTS ||--o{ CART_ITEMS : contains
    ORDERS ||--o{ ORDER_ITEMS : contains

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
        uuid brand_id "unused, no FK to BRANDS"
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

    BRANDS {
        bigint id PK
        varchar name UK
        varchar slug UK
        text description
        text logo_url
        timestamp created_at
        timestamp updated_at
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
        decimal total
        varchar contact_email
        varchar contact_phone
        varchar shipping_first_name
        varchar shipping_last_name
        varchar shipping_address_line_1
        varchar shipping_city
        varchar shipping_postal_code
        varchar shipping_country_code
        varchar payment_method
        varchar payment_reference
        timestamp created_at
    }

    ORDER_ITEMS {
        bigint id PK
        bigint order_id FK
        bigint product_id FK
        varchar product_name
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
   Copy-Item .env.example .env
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
3. Build and start the complete application:
   ```powershell
   docker compose up --build -d
   ```

The frontend is available at `http://localhost:5173` and the backend at `http://localhost:8080`. Stop the stack with `docker compose down`; add `-v` only when you intentionally want to remove the database and uploaded-image volumes.

#### Optional backend-only HTTPS with a self-signed certificate

If you already have a self-signed certificate packaged as a Java keystore, you can run the backend over HTTPS by setting these values in the root `.env` file:

```env
SERVER_SSL_ENABLED=true
SERVER_PORT=8443
SERVER_SSL_KEY_STORE=/run/secrets/backend.p12
SERVER_SSL_KEY_STORE_PASSWORD=changeit
SERVER_SSL_KEY_STORE_TYPE=PKCS12
SERVER_SSL_KEY_ALIAS=backend
COOKIE_SECURE=true
VITE_BACKEND_URL=https://localhost:8443
```

Mount the keystore into the backend container with a volume or bind mount that matches `SERVER_SSL_KEY_STORE`. The frontend can stay on HTTP unless you also terminate TLS there.

If you enable backend HTTPS, also set `VITE_BACKEND_URL` to the matching `https://localhost:8443` value so the browser talks to the same scheme and port.

#### Full local HTTPS for frontend and backend

To run the whole local application over HTTPS, generate one local self-signed `PKCS12` certificate and use it for both Spring Boot and the Vite dev server:

```powershell
.\scripts\generate-local-tls.ps1 -TrustCertificate
```

Then configure `backend/.env`:

```env
SERVER_SSL_ENABLED=true
SERVER_PORT=8443
SERVER_SSL_KEY_STORE=file:../.tls/localhost.pfx
SERVER_SSL_KEY_STORE_PASSWORD=changeit
SERVER_SSL_KEY_STORE_TYPE=PKCS12
SERVER_SSL_KEY_ALIAS=localhost
SERVER_SSL_KEY_PASSWORD=changeit
COOKIE_SECURE=true
FRONTEND_URL=https://localhost:5173
GOOGLE_REDIRECT_URI=https://localhost:8443/login/oauth2/code/google
```

And configure `frontend/.env`:

```env
VITE_BACKEND_URL=https://localhost:8443
VITE_RECAPTCHA_SITE_KEY=your_recaptcha_v3_site_key
VITE_STRIPE_PUBLISHABLE_KEY=your_stripe_publishable_key
VITE_DEV_SERVER_HTTPS=true
VITE_DEV_SERVER_PFX_PATH=../.tls/localhost.pfx
VITE_DEV_SERVER_PFX_PASSPHRASE=changeit
```

Start the backend and frontend normally. The frontend will then be available at `https://localhost:5173` and the backend at `https://localhost:8443`.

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
GOOGLE_REDIRECT_URI=http://localhost:8080/login/oauth2/code/google

MAIL_HOST=smtp.gmail.com
MAIL_PORT=587
MAIL_PROVIDER=your_email@gmail.com
MAIL_PASSWORD=your_app_password

RECAPTCHA_SECRET_KEY=your_recaptcha_v3_secret_key
STRIPE_SECRET_KEY=sk_test_your_stripe_secret_key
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
VITE_BACKEND_URL=http://localhost:8080
VITE_RECAPTCHA_SITE_KEY=your_recaptcha_v3_site_key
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

Run frontend linting & build verification:
```bash
cd frontend
npm run lint
npm run build
```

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

I chose PostgreSQL because it is reliable and works well with relational data. It supports indexes, transactions, connections from many users, backups, replication, and partitioning for larger databases. For example, this project adds indexes for product category, brand, and price because those fields are used for browsing and filtering. If the platform grows, read replicas can help with product browsing, and partitioning can help with very large tables.

ACID means Atomicity, Consistency, Isolation, and Durability. Atomicity means that all parts of one database action succeed or none of them do. Consistency means the database rules stay valid. Isolation means users doing actions at the same time do not corrupt each other's data. Durability means saved data stays saved even after a crash. These rules matter in e-commerce because actions like stock updates, account registration, and token rotation must not leave half-finished data.

The ERD above shows the tables, their main attributes, primary keys, foreign keys, and how they connect. For example, one category can have many products, one product can have many images, one user can have many refresh tokens, and roles are connected to users through the `USER_ROLES` join table. A circle/crow's-foot relationship means zero or many related records, while a bar means one related record.

### Product catalog, search, filters, and images

Each product has an ID, name, description, price, stock quantity, category, brand, images, weight, and dimensions in both metric and imperial units. Categories can have parent and child categories, such as Electronics and Laptops, so browsing is easier.

Search uses the `query` parameter and looks through product names and descriptions. PostgreSQL receives the filtering through Spring Data JPA specifications. The search also supports category, brand, minimum price, maximum price, and in-stock filters. These are the main facets shown in the shop page.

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
