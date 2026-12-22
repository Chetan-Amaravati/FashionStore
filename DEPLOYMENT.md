# FashionStore Deployment Guide

This guide covers containerized local execution (`docker compose up`), production deployment on **Render** (Docker Web Service with native WebSockets `wss://`) + a managed **MySQL 8** database (Aiven / Railway / TiDB Cloud), backups, and rollbacks.

---

## 1. Environment Variables Reference

| Variable | Required | Default | Description |
|---|---|---|---|
| `DB_URL` | **Yes** | `jdbc:mysql://localhost:3306/fashion_store?useSSL=false&allowPublicKeyRetrieval=true&serverTimezone=UTC` | JDBC connection URL (`useSSL=true` recommended for cloud MySQL) |
| `DB_USER` | **Yes** | `root` | MySQL username |
| `DB_PASSWORD` | **Yes** | `root` | MySQL password |
| `DB_POOL_SIZE` | No | `10` | HikariCP max pool size |
| `APP_BASE_URL` | **Yes** | `http://localhost:8080` | Public canonical URL (`https://...`), used for verification/reset links and `sitemap.xml` |
| `APP_ENV` | No | `development` | Set to `production` in cloud environments |
| `COOKIE_SECURE` | Recommended | `false` (or `true` when `APP_BASE_URL` is `https://`) | Enforces `Secure` flag on `FS_SESSION` cookie |
| `ADMIN_BOOTSTRAP_EMAIL` | Recommended | `admin@fashionstore.local` | Auto-bootstraps/syncs an `ADMIN` account on startup |
| `ADMIN_BOOTSTRAP_PASSWORD` | Recommended | `""` | Password for initial/synced admin bootstrap |
| `SMTP_HOST` | Optional | `""` | SMTP server host for email verification, password reset & back-in-stock alerts (logs dev link when empty) |
| `SMTP_PORT` | Optional | `587` | SMTP STARTTLS port |
| `SMTP_USER` | Optional | `""` | SMTP username |
| `SMTP_PASSWORD` | Optional | `""` | SMTP password |
| `SMTP_FROM` | Optional | `no-reply@fashionstore.local` | Sender address |
| `SMTP_TLS` | No | `true` | Enable STARTTLS |
| `RAZORPAY_KEY_ID` | Optional | `""` | Razorpay test/live Key ID |
| `RAZORPAY_KEY_SECRET` | Optional | `""` | Razorpay Key Secret (for order creation & signature verification) |
| `RAZORPAY_WEBHOOK_SECRET` | Optional | `""` | Secret configured on Razorpay `/webhooks/razorpay` |
| `UPLOAD_DIR` | No | `./uploads` (`/app/uploads` in Docker) | Local/mounted persistent volume path for uploaded product images |
| `S3_ENDPOINT` | Optional | `""` | S3-compatible endpoint URL (AWS S3 / Cloudflare R2 / MinIO) |
| `S3_BUCKET` | Optional | `""` | Target object storage bucket |
| `S3_ACCESS_KEY` | Optional | `""` | S3 access key |
| `S3_SECRET_KEY` | Optional | `""` | S3 secret key |
| `S3_REGION` | No | `ap-south-1` | Bucket region |

---

## 2. Cloud Deployment Option A: Render + Managed MySQL 8

Render's Docker runtime provides automatic TLS termination (`https://` and `wss://` WebSockets), persistent disk mounts, and always-on JVM processes.

### Step A: Provision Managed MySQL 8
1. Create a MySQL 8.0 database on **Aiven for MySQL** (free/starter tier) or **Railway MySQL**.
2. Create a database named `fashion_store` (Flyway automatically creates and migrates tables `V1` through `V7` on boot).
3. Copy the host, port, username, password, and form:
   ```text
   DB_URL=jdbc:mysql://<HOST>:<PORT>/fashion_store?useSSL=true&requireSSL=true&serverTimezone=UTC
   ```

### Step B: Provision Render Web Service
1. Push this repository to GitHub (the included [render.yaml](render.yaml) configures the Docker service, `/ready` health check, and env var list).
2. In Render Dashboard: **New + -> Blueprint** (select repo) or **New Web Service -> Docker**.
3. Set secrets: `DB_URL`, `DB_USER`, `DB_PASSWORD`, `APP_BASE_URL` (e.g. `https://fashionstore-web.onrender.com`), `COOKIE_SECURE=true`, `ADMIN_BOOTSTRAP_EMAIL`, `ADMIN_BOOTSTRAP_PASSWORD`, and optional `SMTP_*` / `RAZORPAY_*` / `S3_*`.
4. *(Recommended for persistent uploads on single instance)* Either configure `S3_*` (e.g. Cloudflare R2 / S3) OR attach a Render Persistent Disk mounted at `/app/uploads`.
5. Configure **GitHub Actions CI/CD**:
   - In GitHub Repository Settings -> Secrets -> Actions, add `RENDER_DEPLOY_HOOK_URL` (found under Render Service -> Settings -> Deploy Hook).
   - Pushing to `main` automatically runs `mvn verify` (unit tests + MySQL IT + concurrency test + Testcontainers + JaCoCo >= 70%), pushes `ghcr.io/<owner>/<repo>:latest` & `:<sha>`, and triggers Render deployment.

### Reverse Proxy, HTTPS, `wss://`, and Multi-Instance Scaling Notes
- **Proxy Headers (`RemoteIpValve`):** The production `Dockerfile` injects Tomcat's `RemoteIpValve` trusting `X-Forwarded-Proto` and `X-Forwarded-For`. As a result, `request.isSecure()` returns `true` behind TLS proxies, enabling `Strict-Transport-Security` (HSTS) and secure session cookies, while [realtime.js](src/main/webapp/assets/js/realtime.js) automatically upgrades WebSockets to `wss://` when loaded over `https://`.
- **Scaling Beyond One Instance:** Because `InMemoryRealtimeEventService` holds WebSocket/SSE subscriptions in JVM memory, deploy either as a single instance (with `1` replica or sticky sessions) OR swap in a Redis Pub/Sub implementation of `RealtimeEventService` so `order`, `stock`, `chat`, and `flash_sale` events fan out across all Tomcat nodes.

---

## 3. Cloud Deployment Option B: Vercel Container Runtime (`Dockerfile.vercel`)

Vercel supports deploying this Java 21 + Apache Tomcat 10.1 WAR as an autoscaling OCI container using [Dockerfile.vercel](Dockerfile.vercel) and [.vercelignore](.vercelignore):

1. **Provision Managed MySQL 8:** Vercel Marketplace does not currently include a free managed MySQL add-on, so first create an external public MySQL 8 instance (e.g. **Aiven for MySQL**, **TiDB Cloud Serverless**, or **Railway MySQL**) and note `DB_URL`, `DB_USER`, and `DB_PASSWORD`.
2. **Set Vercel Environment Variables:** Add `PORT=8080`, `DB_URL`, `DB_USER`, `DB_PASSWORD`, `APP_BASE_URL=https://<your-project>.vercel.app`, `ADMIN_BOOTSTRAP_EMAIL`, and `ADMIN_BOOTSTRAP_PASSWORD` (`COOKIE_SECURE=true` is enabled in `Dockerfile.vercel`).
3. **Deploy:** Run `vercel deploy --prod` from the project root.
4. **Architectural Notes for Vercel:** Container functions scale to zero after idle periods (5 min in production, max 300s duration on Hobby) and have an ephemeral filesystem outside `/tmp`, so configure `S3_*` for persistent admin uploads and expect SSE/WebSocket clients to reconnect automatically on cold starts or instance swaps.

---

## 4. Database Backup & Recovery

Run automated daily backups against managed MySQL:
```bash
mysqldump --single-transaction --routines --triggers --set-gtid-purged=OFF \
  -h "$DB_HOST" -P "$DB_PORT" -u "$DB_USER" -p"$DB_PASSWORD" fashion_store \
  | gzip > "fashion_store_$(date +%Y%m%d_%H%M%S).sql.gz"
```

Restore to a clean schema:
```bash
gunzip -c fashion_store_YYYYMMDD_HHMMSS.sql.gz | \
  mysql -h "$DB_HOST" -P "$DB_PORT" -u "$DB_USER" -p"$DB_PASSWORD" fashion_store
```

---

## 5. Rollback Procedure

1. **Application Rollback (Zero-Schema-Break):** Every release pushes a content-addressed Docker tag `ghcr.io/<owner>/fashionstore:<git-sha>`. In Render Dashboard -> Events / Deploys, click **Rollback to this deploy** (or redeploy the prior `<git-sha>` tag).
2. **Database Safety:** Flyway migrations `V1`–`V7` are strictly additive/forward-only (`CREATE TABLE`, `ADD COLUMN`, `CREATE INDEX`). Rolling back the WAR one version remains schema-compatible without destructive down-migrations. If a migration ever needs reverting, restore the pre-deploy `mysqldump` snapshot into a fresh DB instance and update `DB_URL`.
