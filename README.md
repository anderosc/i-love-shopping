# I Love Shopping - B2C E-Commerce Platform

A modern, secure, full-stack Business-to-Consumer (B2C) e-commerce platform built with Spring Boot, PostgreSQL, and React + TypeScript.

---

## Table of Contents
1. [Project Overview](#-project-overview)
2. [Architecture & Tech Stack](#-architecture--tech-stack)
3. [Key Features](#-key-features)
4. [Entity Relationship Diagram (ERD)](#-entity-relationship-diagram-erd)
5. [Security & Authentication](#-security--authentication)
6. [Installation & Setup](#-installation--setup)
7. [API Endpoints](#-api-endpoints)
8. [Testing Guide](#-testing-guide)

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

```mermaid
erDiagram
    USERS ||--o{ USER_ROLES : has
    ROLES ||--o{ USER_ROLES : assigned_to
    USERS ||--o| USER_2FA : configures
    USERS ||--o{ USER_2FA_RECOVERY_CODES : owns
    USERS ||--o{ REFRESH_TOKENS : owns
    USERS ||--o{ PASSWORD_RESET_TOKENS : requests

    CATEGORIES ||--o{ CATEGORIES : "parent / subcategories"
    CATEGORIES ||--o{ PRODUCTS : categorizes
    PRODUCTS ||--o{ PRODUCT_IMAGES : contains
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
        uuid brand_id
        varchar name
        varchar slug UK
        varchar sku UK
        text description
        decimal price
        decimal rating
        varchar brand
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

### Docker setup

Docker Compose runs PostgreSQL, the Spring Boot backend, and the production React frontend. Java, Maven, Node.js, npm, and PostgreSQL are installed inside the containers.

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
```

Run the backend:
```bash
cd backend
./mvnw spring-boot:run
```
The backend starts at `http://localhost:8080`.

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
The application will be accessible at `http://localhost:5173`.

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
