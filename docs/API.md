# FashionStore API Reference

All state-changing requests (`POST`, `PUT`, `DELETE`) except `/webhooks/razorpay` require a valid synchronizer CSRF token either in the request header `X-CSRF-Token` (available in `<meta name="csrf-token">`) or form parameter `_csrf`.

All JSON errors follow:
```json
{
  "error": "Human-readable message",
  "status": 400,
  "requestId": "6f3a9d22b10c"
}
```
*(Correlation header `X-Request-Id` is attached to every HTTP response.)*

---

## 1. Observability & SEO

| Method | Path | Auth | Description |
|---|---|---|---|
| `GET` | `/health` | Public | Liveness check (`status: UP`, HikariCP stats, `uptimeSeconds`, Caffeine `cache` hit stats). |
| `GET` | `/ready` | Public | Readiness check executing `SELECT 1` against MySQL (`200 READY` or `503 NOT_READY`). |
| `GET` | `/metrics` | Public | Prometheus exposition format metrics (`text/plain; version=0.0.4`), including JVM memory/GC/threads, `fashionstore_hikari_*`, `fashionstore_http_server_requests_seconds`, and `fashionstore_realtime_active_visitors`. |
| `GET` | `/sitemap.xml` | Public | Dynamically generated XML sitemap listing all active categories and `/product/{id}-{slug}` pages. |
| `GET` | `/robots.txt` | Public | Crawler directives referencing `/sitemap.xml`. |

---

## 2. Cart & Wishlist JSON API (`/api/cart/*`, `/api/wishlist/*`)

Protected by `AuthFilter` (returns `401` JSON when unauthenticated).

### `GET /api/cart`
Returns current user's variant-aware shopping cart and calculated summary.
```json
{
  "items": [
    {
      "cartId": 12,
      "productId": 1,
      "variantId": 4,
      "quantity": 2,
      "productName": "Tailored Oxford Cotton Shirt",
      "productSlug": "tailored-oxford-cotton-shirt",
      "price": 1899.0,
      "sizeName": "M",
      "colorName": "Ivory",
      "availableStock": 10
    }
  ],
  "itemCount": 2,
  "subtotal": 3798.0,
  "tax": 455.76,
  "shipping": 0.0,
  "total": 4253.76
}
```

### `POST /api/cart/add`
Body: `{ "productId": 1, "variantId": 4, "quantity": 1 }` (if `variantId` omitted, resolves default in-stock variant). Returns updated cart payload (`409` if stock exceeded).

### `POST /api/cart/update`
Body: `{ "cartId": 12, "quantity": 3 }`. Quantity `<= 0` removes item; `> stock` returns `409`.

### `POST /api/cart/remove`
Body: `{ "cartId": 12 }`.

### `POST /api/cart/clear`
Clears all items in the authenticated customer's bag.

### `POST /api/wishlist/toggle`
Body: `{ "productId": 11 }`. Toggles saved state and returns `{ "inWishlist": true }`.

---

## 3. Search Suggestions, Flash Sales & Back-in-Stock Alerts

### `GET /api/search/suggest?q={query}`
Fulltext + prefix product autocomplete (minimum 2 characters). Returns:
```json
{
  "query": "silk",
  "suggestions": [
    {
      "productId": 11,
      "name": "Silk Bias-Cut Midi Dress",
      "category": "Women",
      "price": 3654.15,
      "originalPrice": 4299.0,
      "imageUrl": "/assets/images/women-dress.jpg",
      "url": "/product/11-silk-bias-cut-midi-dress",
      "inStock": true
    }
  ]
}
```

### `GET /api/flash-sales/active`
Returns active flash sales alongside `serverTimeMs` for clock-drift synchronization:
```json
{
  "serverTimeMs": 1797875718677,
  "flashSales": [
    {
      "flashSaleId": 1,
      "title": "Atelier Midnight Flash Drop — 15% Off Featured Styles",
      "productId": 11,
      "discountPercent": 15.0,
      "startsAtEpochMs": 1797875118000,
      "endsAtEpochMs": 1797897318000
    }
  ]
}
```

### `POST /api/stock-alerts`
Body: `{ "variantId": 6, "email": "buyer@example.com" }` (`email` optional when logged in). Subscribes to automated restock alerts (triggers both persistent real-time notification and email when stock transitions `0 -> N`).

---

## 4. Payments & Razorpay Integration

### `POST /api/payments/razorpay/create-order` (`AuthFilter`)
Body:
```json
{
  "addressId": 1,
  "shippingMethod": "STANDARD",
  "couponCode": "WELCOME10",
  "idempotencyKey": "uuid-v4"
}
```
Creates transactional row-locked `Order` + Razorpay order reference; returns `{ "orderId", "razorpayOrderId", "razorpayKeyId", "amountPaise", "currency", "customerName", "customerEmail", "customerPhone" }`.

### `POST /api/payments/razorpay/verify` (`AuthFilter`)
Body: `{ "orderId": 4, "razorpay_order_id": "...", "razorpay_payment_id": "...", "razorpay_signature": "..." }`. Verifies HMAC-SHA256 signature server-side (`403` if invalid) and transitions order to `PAID`.

### `POST /webhooks/razorpay` (Public webhook, CSRF-exempt, signature-verified)
Verifies `X-Razorpay-Signature` header using `RAZORPAY_WEBHOOK_SECRET`, handles `payment.captured` and `payment.failed` idempotently.

---

## 5. Notifications & Support Chat

### `GET /api/notifications` (`AuthFilter`)
Returns `{ "notifications": [...], "unreadCount": 2 }`.

### `POST /api/notifications/read` (`AuthFilter`)
Body: `{ "notificationId": 15 }`. Marks a single notification read.

### `POST /api/notifications/read-all` (`AuthFilter`)
Marks all notifications for the current user read.

### `GET /api/chat/conversation` & `GET /api/chat/messages?conversationId={id}`
Creates or fetches the shopper's open support thread (works for authenticated customers and session guests).

### `POST /api/chat/message` & `POST /api/chat/read`
Sends a support message (`{ "conversationId": 1, "body": "..." }`) or emits `CHAT_READ` receipt.

---

## 6. Real-Time Protocol (WebSocket `/ws/realtime` & SSE `/api/realtime/stream`)

Clients connect to `ws(s)://<host>/ws/realtime` (session-authenticated via `HttpSessionConfigurator`) with automatic fallback to `GET /api/realtime/stream?channel=...`.

### Client -> Server WebSocket Frames
- `{"type":"PING"}` -> Server responds `{"type":"PONG","serverTimeMs":...}`
- `{"type":"SUBSCRIBE","channel":"product:11"}` or `"order:4"` or `"chat:1"` (order/user/admin channels enforce session authorization)
- `{"type":"UNSUBSCRIBE","channel":"product:11"}`
- `{"type":"CHAT_TYPING","conversationId":1,"typing":true}`

### Server -> Client Event Types
- `STOCK_UPDATE` (`product:{id}`, `global`): live variant & total stock updates
- `PRODUCT_PRESENCE` (`product:{id}`): `activeViewers`, `bought24h`
- `ORDER_STATUS` (`order:{id}`, `user:{id}`, `admin`): live status pill + timeline update
- `NOTIFICATION` (`user:{id}`): bell badge + toast notification
- `CART_SYNC` (`user:{id}`): cross-tab item count & low/zero-stock warnings
- `FLASH_SALE` (`global`): live start/end updates
- `CHAT_MESSAGE`, `CHAT_TYPING`, `CHAT_READ` (`chat:{id}`, `admin`)
- `ADMIN_DASHBOARD`, `ADMIN_VISITOR_COUNT`, `ADMIN_STOCK_UPDATE` (`admin`)

---

## 7. Admin Live Operations API (`/api/admin/live/*`, `AdminFilter`)

All require authenticated `ADMIN` session (`403` otherwise):
- `GET /api/admin/live/summary`: KPI snapshot (`ordersToday`, `revenueToday`, `lowStockCount`, `activeVisitors`), `recentOrders`, `lowStockVariants`, `conversations`.
- `GET /api/admin/live/chat-messages?conversationId={id}`: fetches & marks customer messages read.
- `POST /api/admin/live/order-status`: `{ "orderId", "status", "note" }`.
- `POST /api/admin/live/variant-stock`: `{ "variantId", "stockQuantity" }`.
- `POST /api/admin/live/flash-sale`: start `{ "action": "start", "title", "productId", "discountPercent", "durationMinutes" }` or end `{ "action": "end", "flashSaleId" }`.
- `POST /api/admin/live/chat-reply`: `{ "conversationId", "body" }`.
