# FashionStore — Real-Time E-Commerce Platform

[![FashionStore CI/CD](https://github.com/Chetan-Amaravati/FashionStore/actions/workflows/ci.yml/badge.svg)](https://github.com/Chetan-Amaravati/FashionStore/actions/workflows/ci.yml)
[![Live Demo](https://img.shields.io/badge/Live%20Demo-Vercel-000000?logo=vercel)](https://fashionstore-live.vercel.app)
[![Java 21](https://img.shields.io/badge/Java-21-ED8B00?logo=openjdk)](pom.xml)
[![Jakarta EE 10](https://img.shields.io/badge/Jakarta%20EE-10%20(Tomcat%2010.1)-F89820)](Dockerfile)
[![MySQL 8](https://img.shields.io/badge/MySQL-8%20(JDBC%20%2B%20Flyway)-4479A1?logo=mysql&logoColor=white)](src/main/resources/db/migration)

**FashionStore** is a production-hardened, real-time e-commerce storefront and operations platform built cleanly on **Java 21**, **Jakarta EE 10** (Servlet 6.0, JSP, JSTL `jakarta.tags.*`, Jakarta WebSocket 2.1), **Apache Tomcat 10.1**, **MySQL 8** (plain JDBC DAO architecture + HikariCP + Flyway `V1`–`V8`), and **vanilla JavaScript** (Fetch API, WebSockets, SSE fallback, HTML5 Canvas).

> **Live Website:** **[https://fashionstore-live.vercel.app](https://fashionstore-live.vercel.app)**  
> **Health & Readiness:** [`/ready`](https://fashionstore-live.vercel.app/ready) · **Storefront:** [`/home`](https://fashionstore-live.vercel.app/home) · **Catalog:** [`/products`](https://fashionstore-live.vercel.app/products)  
> *(Hosted on Vercel Container Runtime via `Dockerfile.vercel` connected to Aiven Managed MySQL 8.4)*

---

## Table of Contents

1. [Architecture & Tech Stack](#architecture--tech-stack)
2. [Features Implemented](#features-implemented)
3. [Repository Structure](#repository-structure)
4. [Quick Start (Local & Docker)](#quick-start-local--docker)
5. [Cloud Deployment (Vercel & Render)](#cloud-deployment-vercel--render)
6. [Testing, Concurrency & CI/CD](#testing-concurrency--cicd)
7. [Documentation](#documentation)

---

## Architecture & Tech Stack

| Layer | Technologies & Patterns |
|---|---|
| **Backend Runtime** | Java 21, WAR (`ROOT.war`), Apache Tomcat 10.1, Jakarta Servlet 6.0, JSP + JSTL 3.0 |
| **Database & Pooling** | MySQL 8 / 8.4, plain JDBC DAOs (`dao/` + `dao/impl/`), HikariCP connection pool, Flyway migrations (`V1`–`V8`) |
| **Frontend** | Server-rendered JSP views (`WEB-INF/views/`), editorial CSS variables + responsive grid + dark mode, vanilla JS (`realtime.js`, Fetch API, Canvas charts, WebSocket + SSE) |
| **Security** | BCrypt (cost 12) + legacy rehash on login, `AuthFilter`, `AdminFilter`, synchronizer CSRF protection (`CsrfFilter`), login/register rate limiting & lockout, `FS_SESSION` (`HttpOnly`, `SameSite=Lax`, configurable `Secure`), CSP / `X-Frame-Options` / `Referrer-Policy` / HSTS (`SecurityHeadersFilter`), strict JSTL `<c:out>` / `fn:escapeXml` escaping, custom 400/403/404/500 pages |
| **Performance & Ops** | Caffeine in-memory catalog cache with automatic invalidation, GZIP + immutable asset cache headers (`CompressionCacheFilter`), lazy-loaded product photography, `sitemap.xml` & `robots.txt`, Prometheus `/metrics`, `/health`, `/ready`, request-id MDC logging |

> **Horizontal Scaling Note:** Real-time events fan out inside `InMemoryRealtimeEventService`. To scale horizontally across multiple always-on Tomcat nodes, swap in a Redis Pub/Sub implementation of `RealtimeEventService` (or enable sticky WebSocket routing alongside Redis broadcast channels) without changing servlets or services.

---

## Features Implemented

### Core E-Commerce & Catalog
- **Curated Multi-Category Storefront:** 32 seeded products across Men, Women, Kids, and Accessories with unique per-product photography (`V8__unique_product_images.sql`), multi-image product gallery, multi-filter search (keyword, category, size, color, price range, in-stock), sorting, pagination, and SEO URLs (`/product/{id}-{slug}`).
- **Variant-Aware Cart & AJAX Sync:** Size/color variants with live stock validation, AJAX `/api/cart/*` endpoints updating navbar counts live, wishlist persistence, recently viewed items, and verified-buyer product reviews/ratings.
- **Transactional, Idempotent Checkout:** `SELECT ... FOR UPDATE` row locking prevents overselling under concurrent checkouts; idempotency keys prevent duplicate order submissions; supports multi-address management, GST calculation, shipping rules, coupon codes (`WELCOME10`, `FLAT250`), PDF invoice generation (OpenPDF), and customer cancellation (`PLACED` / `PAID` restores stock automatically).
- **Payments:** Cash on Delivery (COD) enabled by default, plus optional Razorpay Java SDK integration with server-side HMAC signature verification and `/webhooks/razorpay` support.

### Real-Time Capabilities (`@ServerEndpoint("/ws/realtime")` + SSE Fallback)
1. **Live Inventory & Variant Availability:** Out-of-stock variants disable live across viewers and show low-stock `"Only N left"` badges without page reload.
2. **Live Order Tracking:** Admin order status transitions (`PLACED → PAID → PACKED → SHIPPED → OUT_FOR_DELIVERY → DELIVERED`, `CANCELLED`, `RETURNED`) update customer `/orders/{id}` timelines immediately.
3. **Persistent Notifications:** Navbar notification bell (`notifications` table) with unread count and mark-as-read actions for order status changes, price drops, flash sales, and back-in-stock alerts.
4. **Live Admin Operations Dashboard:** Streaming KPI counters (orders today, revenue today, low-stock items, active visitors), instant order rows, and a live HTML5 Canvas revenue/order chart.
5. **Social Proof Counters:** Live `"N viewing now"` and `"N bought in last 24h"` indicators on product detail pages.
6. **Cross-Tab Cart Synchronization:** Cart updates, stock warnings, and badge counts broadcast live across logged-in tabs.
7. **Server-Synchronized Flash Sales:** Clock-drift-adjusted countdown banners and live price updates across storefront grids and product pages.
8. **Live Customer Support Chat:** Floating chat widget on storefront pages with typing indicators, `Delivered` / `Read` receipts, persisted history, and an Admin support inbox inside `/admin/dashboard` (backed by `/api/chat/*`).
9. **FULLTEXT Search Autocomplete:** Debounced live search suggestions backed by `/api/search/suggest` and MySQL `FULLTEXT` indexing.
10. **Back-in-Stock Alerts:** Users can subscribe to out-of-stock variants and receive real-time in-app notifications plus email alerts when restocked.

### Admin Governance (`/admin/*`)
- Full product, variant, category, size, color, and coupon CRUD with thumbnail-generating image uploads (`UPLOAD_DIR` or optional S3-compatible bucket).
- Bulk CSV product import/template & formula-safe order CSV exports.
- Order management with live status progression, user role/enable governance, support chat inbox, and immutable `admin_audit_logs`.

---

## Repository Structure

```text
├── .github/workflows/ci.yml        # GitHub Actions CI/CD (Maven verify, MySQL 8, GHCR image)
├── docs/
│   ├── API.md                      # JSON, Webhook, WebSocket & SSE endpoint specification
│   └── VERIFICATION_REPORT.md      # Test coverage, concurrency proof & live smoke results
├── scripts/run-local.ps1           # Local WAR build & standalone Tomcat 10.1 launcher
├── src/
│   ├── main/
│   │   ├── java/com/fashionstore/  # config, controller, dao, dto, exception, filter, listener, model, service, util, websocket
│   │   ├── resources/
│   │   │   └── db/migration/       # Flyway V1__baseline.sql .. V8__unique_product_images.sql
│   │   └── webapp/
│   │       ├── assets/             # css, js, catalog photography (`catalog/prod-1.jpg`..`prod-32.jpg`)
│   │       └── WEB-INF/views/      # Customer, checkout, auth, error & admin JSP pages
│   └── test/java/com/fashionstore/ # Unit (JUnit 5 + Mockito) & Integration (MySQL + Concurrency + Testcontainers)
├── Dockerfile                      # Multi-stage Docker image (Tomcat 10.1 + JRE 21 on port 8080)
├── Dockerfile.vercel               # Vercel Container Runtime image (dynamic $PORT support)
├── docker-compose.yml              # Local stack: App (8080) + MySQL 8 (3306) + Adminer (8081)
├── render.yaml                     # Render Blueprint Docker deployment config
├── vercel.json                     # Vercel Services container ingress config
└── DEPLOYMENT.md                   # Complete environment variable, backup & rollback guide
```

---

## Quick Start (Local & Docker)

### Option 1: Docker Compose (Recommended Local Setup)

```bash
cp .env.example .env
# Review defaults in .env (works out of the box locally)
docker compose up --build
```

- **Storefront:** `http://localhost:8080/home`
- **Catalog:** `http://localhost:8080/products`
- **Admin Dashboard:** `http://localhost:8080/admin/dashboard` *(credentials configured in `.env`)*
- **Health & Metrics:** `http://localhost:8080/ready` · `http://localhost:8080/metrics`
- **Adminer DB UI:** `http://localhost:8081` (`mysql` / `root` / `root`)

### Option 2: Local Maven + Standalone Tomcat 10.1 (Windows PowerShell)

```powershell
# Run full unit + integration + concurrency suite with JaCoCo >= 70% gate
mvn clean verify

# Build ROOT.war and start Apache Tomcat 10.1 at http://localhost:8080
$env:ADMIN_BOOTSTRAP_EMAIL="admin@fashionstore.local"
$env:ADMIN_BOOTSTRAP_PASSWORD="ChangeMeAdmin123!"
.\scripts\run-local.ps1 -Build
```

---

## Cloud Deployment (Vercel & Render)

FashionStore supports two containerized cloud deployment paths detailed in [DEPLOYMENT.md](DEPLOYMENT.md):

1. **Vercel Container Runtime (`Dockerfile.vercel` + `vercel.json`):** Currently live at **[https://fashionstore-live.vercel.app](https://fashionstore-live.vercel.app)** using Aiven Managed MySQL 8.4 (`fashion_store` schema). *(Note: Vercel containers scale to zero when idle and recycle in-memory sessions; configure `S3_*` for persistent admin uploads if adding products beyond the 32 seeded assets.)*
2. **Render Blueprint (`render.yaml` + `Dockerfile`):** Ideal for always-on single-instance WebSocket connections, persistent `/app/uploads` disks, and automatic deploys triggered from `.github/workflows/ci.yml` (`RENDER_DEPLOY_HOOK_URL`).

---

## Testing, Concurrency & CI/CD

- **Unit Tests (JUnit 5 + Mockito):** `48` unit tests covering `UserService`, `CartService`, `CatalogService`, `OrderService`, `PaymentService`, `AdminService`, real-time messaging/notifications, caching/compression, and security filters (`AuthFilter`, `AdminFilter`, `CsrfFilter`, `SecurityHeadersFilter`).
- **Integration & Oversell Concurrency Proof (`MySqlSmokeIT` & `ConcurrentCheckoutIT`):** Executes Flyway `V1`–`V8` on clean MySQL 8 schemas and proves with `8` concurrent buyer threads racing for `2` remaining units via `CountDownLatch` and `SELECT ... FOR UPDATE` that exactly `2` orders succeed and `0` oversells occur.
- **Coverage Gate:** Enforced `>= 70%` instruction coverage via JaCoCo (`71.8%` achieved on `com.fashionstore.service`).

---

## Documentation

- [DEPLOYMENT.md](DEPLOYMENT.md) — Environment variable reference, Vercel (`Dockerfile.vercel`) & Render + Managed MySQL setup, backups, and rollback runbook
- [docs/API.md](docs/API.md) — Full HTTP JSON, Razorpay webhook, WebSocket, and SSE API specification
- [docs/VERIFICATION_REPORT.md](docs/VERIFICATION_REPORT.md) — Automated test suite breakdown, concurrency verification, and live production smoke-test results
