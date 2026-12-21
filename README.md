# FashionStore — Production Real-Time E-Commerce Application

**FashionStore** is a luxury fashion storefront and operations platform built cleanly on **Java 21**, **Jakarta EE 10** (Servlet 6.0, JSP, JSTL `jakarta.tags.*`, Jakarta WebSocket 2.1), **Apache Tomcat 10.1**, **MySQL 8 (plain JDBC + HikariCP + Flyway)**, and **vanilla JavaScript** (Fetch API, WebSockets, SSE fallback, HTML5 Canvas).

> **Deployment Status:** Live cloud deployment requires managed MySQL and cloud provider credentials (`RENDER_DEPLOY_HOOK_URL`, managed MySQL `DB_URL`/`DB_USER`/`DB_PASSWORD`). Ready-to-deploy `Dockerfile`, `docker-compose.yml`, `render.yaml`, and `.github/workflows/ci.yml` are included; see [DEPLOYMENT.md](DEPLOYMENT.md) to provision the public HTTPS/`wss://` endpoint in ~5 minutes.

---

## Architecture & Highlights

| Layer | Technologies & Patterns |
|---|---|
| **Runtime & Web** | Java 21, WAR (`ROOT.war`), Apache Tomcat 10.1, Servlet 6.0, JSP + JSTL 3.0 |
| **Data & Migrations** | MySQL 8, plain JDBC DAOs (`dao/` + `dao/impl/`), HikariCP pool, Flyway `V1`–`V7` |
| **Security** | BCrypt cost-12 + transparent legacy rehash, `AuthFilter`, `AdminFilter`, Synchronizer CSRF token (`CsrfFilter`), Token-bucket login/register rate limiting & lockout, `FS_SESSION` (`HttpOnly`, `SameSite=Lax`, configurable `Secure`), CSP / `X-Frame-Options` / HSTS (`SecurityHeadersFilter`), escaped JSTL `<c:out>` / `fn:escapeXml`, custom 400/403/404/500 pages |
| **E-Commerce Core** | Variant-aware cart (`variant_id`), row-locked (`SELECT ... FOR UPDATE`) & idempotent checkout, GST + shipping + coupons (`WELCOME10`, `FLAT250`), PDF invoices (OpenPDF), Wishlist, Verified-buyer Reviews, Recently Viewed, Razorpay SDK + HMAC verification + `/webhooks/razorpay` + Cash on Delivery |
| **Real-Time** | Internal `RealtimeEventService` bus + `RealtimeHub` -> `@ServerEndpoint("/ws/realtime")` (session-authenticated via `HttpSessionConfigurator`) + SSE fallback (`/api/realtime/stream`) + exponential backoff reconnect: live stock & variant disabling, live order tracking timeline, persistent notification bell, admin live dashboard + Canvas chart, viewer/24h-bought social proof, cross-tab cart sync, clock-synced flash sales, live customer/admin chat with typing & read receipts, FULLTEXT search suggestions, back-in-stock alerts |
| **Admin Panel** | `/admin/*`: Live telemetry dashboard, Product CRUD + multipart image upload with thumbnails (disk `UPLOAD_DIR` or S3-compatible AWSv4 upload), Bulk CSV import/template, Categories/Sizes/Colors/Coupons CRUD, Order search + CSV export (formula-injection safe), User role/disable governance, Immutable `admin_audit_logs` |
| **Performance & Ops** | Caffeine in-memory catalog caching with admin/review invalidation, GZIP + immutable cache-control filter (`CompressionCacheFilter`), Dark mode + ARIA skip links + lazy images, `sitemap.xml` & `robots.txt`, Prometheus `/metrics`, `/health`, `/ready`, request-id MDC logging, JaCoCo >= 70% service coverage gate |

> **Horizontal Scaling Note:** Real-time events currently fan out inside `InMemoryRealtimeEventService`. For multi-instance scaling behind a load balancer, swap in a Redis Pub/Sub `RealtimeEventService` implementation (or enable sticky sessions for WebSocket upgrades while broadcasting domain events via Redis channels) with zero changes to servlets or services.

---

## Quick Start (Docker Compose)

```bash
cp .env.example .env
# Edit .env if desired (local defaults work out of the box)
docker compose up --build
```

- Storefront: `http://localhost:8080/home`
- Admin Dashboard: `http://localhost:8080/admin/dashboard` (default `ADMIN_BOOTSTRAP_EMAIL` / `ADMIN_BOOTSTRAP_PASSWORD` from `.env`)
- Readiness & Metrics: `http://localhost:8080/ready`, `http://localhost:8080/metrics`
- Adminer DB UI: `http://localhost:8081` (`mysql` host, `root`/`root`)

## Local Development (Maven + Standalone Tomcat 10.1)

```powershell
# Run full test suite (Unit + MySQL Integration + ConcurrentCheckoutIT + JaCoCo >= 70%)
mvn clean verify

# Build and deploy ROOT.war to Tomcat 10.1 on http://localhost:8080
$env:ADMIN_BOOTSTRAP_EMAIL="admin@fashionstore.local"
$env:ADMIN_BOOTSTRAP_PASSWORD="ChangeMeAdmin123!"
.\scripts\run-local.ps1 -Build
```

## Documentation

- [DEPLOYMENT.md](DEPLOYMENT.md) — Environment variable reference, Render + Managed MySQL deployment guide (`https://` & `wss://`), backups, and rollback
- [docs/API.md](docs/API.md) — Full HTTP JSON, webhook, WebSocket, and SSE API specification
- [docs/VERIFICATION_REPORT.md](docs/VERIFICATION_REPORT.md) — Automated test suites, concurrency proof, JaCoCo metrics, and live feature verification results
