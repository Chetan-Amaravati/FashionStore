(function () {
    "use strict";

    const RECONNECT_DELAYS = [1000, 2000, 4000, 8000, 15000];
    const listeners = new Map();
    const desiredChannels = new Set();
    const recentEvents = new Map();

    let ctx = "";
    let isAuth = false;
    let isAdmin = false;
    let ws = null;
    let sse = null;
    let reconnectAttempt = 0;
    let reconnectTimer = null;
    let heartbeatTimer = null;
    let pollTimer = null;
    let serverOffsetMs = 0;
    let activeFlashSales = [];
    let flashTimerHandle = null;
    let chatState = { conversationId: null, open: false, typingTimer: null, lastTypingSent: false };

    function readMeta() {
        const meta = document.getElementById("fs-realtime-meta");
        const body = document.body;
        ctx = (meta && meta.dataset.ctx !== undefined) ? meta.dataset.ctx
            : (body && body.dataset.ctx !== undefined ? body.dataset.ctx : "");
        isAuth = ((meta && meta.dataset.auth) || (body && body.dataset.auth)) === "true";
        isAdmin = ((meta && meta.dataset.admin) || (body && body.dataset.admin)) === "true";
    }

    function on(eventType, handler) {
        if (!listeners.has(eventType)) {
            listeners.set(eventType, new Set());
        }
        listeners.get(eventType).add(handler);
        return () => listeners.get(eventType).delete(handler);
    }

    function emitLocal(eventType, payload) {
        const set = listeners.get(eventType);
        if (set) {
            set.forEach((fn) => {
                try { fn(payload); } catch (e) { /* ignore handler errors */ }
            });
        }
    }

    function getServerNowMs() {
        return Date.now() + serverOffsetMs;
    }

    function updateClockOffset(serverTimeMs) {
        if (typeof serverTimeMs === "number" && serverTimeMs > 0) {
            serverOffsetMs = serverTimeMs - Date.now();
        }
    }

    function setConnectionStatus(label, stateClass) {
        const pill = document.getElementById("rt-status-indicator");
        if (!pill) return;
        pill.textContent = label;
        pill.className = "rt-status-pill " + (stateClass || "");
    }

    function discoverPageChannels() {
        const prodRoot = document.getElementById("product-detail-root");
        if (prodRoot && prodRoot.dataset.productId) {
            desiredChannels.add("product:" + prodRoot.dataset.productId);
        }
        const orderRoot = document.getElementById("order-tracking-root");
        if (orderRoot && orderRoot.dataset.orderId) {
            desiredChannels.add("order:" + orderRoot.dataset.orderId);
        }
    }

    function subscribe(channel) {
        if (!channel) return;
        desiredChannels.add(channel);
        if (ws && ws.readyState === WebSocket.OPEN) {
            ws.send(JSON.stringify({ type: "SUBSCRIBE", channel }));
        }
    }

    function sendTyping(conversationId, typing) {
        if (!conversationId) return;
        if (ws && ws.readyState === WebSocket.OPEN) {
            ws.send(JSON.stringify({ type: "CHAT_TYPING", conversationId, typing: Boolean(typing) }));
        }
    }

    function isDuplicateEvent(type, payload) {
        const key = type + "|" + JSON.stringify(payload || {});
        const now = Date.now();
        for (const [k, ts] of recentEvents.entries()) {
            if (now - ts > 1500) {
                recentEvents.delete(k);
            }
        }
        if (recentEvents.has(key)) {
            return true;
        }
        recentEvents.set(key, now);
        return false;
    }

    function handleIncomingEnvelope(envelope) {
        if (!envelope || !envelope.type) return;
        if (envelope.serverTimeMs) {
            updateClockOffset(envelope.serverTimeMs);
        }
        if (envelope.type === "CONNECTED" || envelope.type === "PONG") {
            reconnectAttempt = 0;
            setConnectionStatus("Live", "connected");
            return;
        }
        const payload = envelope.payload || envelope;
        if (isDuplicateEvent(envelope.type, payload)) {
            return;
        }
        emitLocal(envelope.type, payload);
        handleBuiltInEvent(envelope.type, payload);
    }

    function handleBuiltInEvent(type, payload) {
        switch (type) {
            case "NOTIFICATION":
                handleNotificationEvent(payload);
                break;
            case "STOCK_UPDATE":
                handleCatalogCardStockUpdate(payload);
                break;
            case "CART_SYNC":
                handleCartSyncEvent(payload);
                break;
            case "ORDER_STATUS":
                handleOrderStatusEvent(payload);
                break;
            case "FLASH_SALE":
                refreshFlashSales();
                break;
            case "CHAT_MESSAGE":
                handleCustomerChatMessage(payload);
                break;
            case "CHAT_TYPING":
                handleCustomerChatTyping(payload);
                break;
            case "CHAT_READ":
                handleCustomerChatRead(payload);
                break;
            default:
                break;
        }
    }

    /* ---------------- Transport: WebSocket + SSE + Polling ---------------- */

    function connectWebSocket() {
        clearTimeout(reconnectTimer);
        if (!("WebSocket" in window)) {
            startSseFallback();
            return;
        }

        const proto = window.location.protocol === "https:" ? "wss:" : "ws:";
        const wsUrl = proto + "//" + window.location.host + ctx + "/ws/realtime";
        setConnectionStatus(reconnectAttempt > 0 ? "Reconnecting..." : "Connecting...", "connecting");

        try {
            ws = new WebSocket(wsUrl);
        } catch (err) {
            scheduleReconnect();
            return;
        }

        ws.addEventListener("open", () => {
            stopSseFallback();
            setConnectionStatus("Connecting...", "connecting");
            desiredChannels.forEach((ch) => {
                if (ws && ws.readyState === WebSocket.OPEN) {
                    ws.send(JSON.stringify({ type: "SUBSCRIBE", channel: ch }));
                }
            });
            startHeartbeat();
            resyncAfterReconnect();
        });

        ws.addEventListener("message", (evt) => {
            try {
                handleIncomingEnvelope(JSON.parse(evt.data));
            } catch (e) { /* ignore malformed frame */ }
        });

        ws.addEventListener("close", () => {
            stopHeartbeat();
            setConnectionStatus("Reconnecting...", "offline");
            if (reconnectAttempt >= 2 && !sse) {
                startSseFallback();
            }
            scheduleReconnect();
        });

        ws.addEventListener("error", () => {
            if (ws) {
                try { ws.close(); } catch (e) { /* ignore */ }
            }
        });
    }

    function scheduleReconnect() {
        clearTimeout(reconnectTimer);
        const delay = RECONNECT_DELAYS[Math.min(reconnectAttempt, RECONNECT_DELAYS.length - 1)];
        reconnectAttempt += 1;
        reconnectTimer = setTimeout(connectWebSocket, delay);
    }

    function startHeartbeat() {
        stopHeartbeat();
        heartbeatTimer = setInterval(() => {
            if (ws && ws.readyState === WebSocket.OPEN) {
                ws.send(JSON.stringify({ type: "PING" }));
            }
        }, 25000);
    }

    function stopHeartbeat() {
        clearInterval(heartbeatTimer);
        heartbeatTimer = null;
    }

    function startSseFallback() {
        if (sse || !("EventSource" in window)) {
            startPollingFallback();
            return;
        }
        const params = new URLSearchParams();
        desiredChannels.forEach((ch) => params.append("channel", ch));
        const qs = params.toString();
        const url = ctx + "/api/realtime/stream" + (qs ? "?" + qs : "");
        try {
            sse = new EventSource(url);
            ["CONNECTED", "STOCK_UPDATE", "ORDER_STATUS", "NOTIFICATION", "CART_SYNC",
             "PRODUCT_PRESENCE", "FLASH_SALE", "CHAT_MESSAGE", "CHAT_TYPING",
             "CHAT_READ", "ADMIN_DASHBOARD", "ADMIN_VISITOR_COUNT", "ADMIN_STOCK_UPDATE"]
                .forEach((evtName) => {
                    sse.addEventListener(evtName, (evt) => {
                        setConnectionStatus("Live (SSE)", "connected");
                        try {
                            const data = JSON.parse(evt.data);
                            if (evtName === "CONNECTED") {
                                updateClockOffset(data.serverTimeMs);
                            } else {
                                handleIncomingEnvelope(data);
                            }
                        } catch (e) { /* ignore */ }
                    });
                });
            sse.onerror = () => {
                stopSseFallback();
                startPollingFallback();
            };
        } catch (err) {
            startPollingFallback();
        }
    }

    function stopSseFallback() {
        if (sse) {
            sse.close();
            sse = null;
        }
        clearInterval(pollTimer);
        pollTimer = null;
    }

    function startPollingFallback() {
        if (pollTimer) return;
        pollTimer = setInterval(() => {
            refreshFlashSales();
            if (isAuth) loadNotifications();
        }, 12000);
    }

    function markSessionUnauthenticated() {
        isAuth = false;
        if (document.body) {
            document.body.dataset.auth = "false";
        }
        const meta = document.getElementById("fs-realtime-meta");
        if (meta) {
            meta.dataset.auth = "false";
        }
    }

    function resyncAfterReconnect() {
        refreshFlashSales();
        if (isAuth) {
            loadNotifications();
            if (window.FashionStore && document.body.dataset.auth === "true") {
                window.FashionStore.apiFetch(ctx + "/api/cart")
                    .then((res) => window.FashionStore.updateCartBadge(res.itemCount))
                    .catch((err) => {
                        if (err && err.status === 401) {
                            markSessionUnauthenticated();
                        }
                    });
            }
        }
        if (chatState.conversationId) {
            loadCustomerChatMessages(chatState.conversationId);
        }
        emitLocal("RECONNECTED", { at: Date.now() });
    }

    /* ---------------- Feature: Notifications Bell ---------------- */

    function initNotificationBell() {
        const bellBtn = document.getElementById("notif-bell-btn");
        const dropdown = document.getElementById("notif-dropdown");
        const readAllBtn = document.getElementById("notif-read-all-btn");
        if (!isAuth || !bellBtn || !dropdown) return;

        bellBtn.addEventListener("click", (e) => {
            e.stopPropagation();
            const opening = !dropdown.classList.contains("open");
            dropdown.classList.toggle("open", opening);
            bellBtn.setAttribute("aria-expanded", String(opening));
            if (opening) loadNotifications();
        });

        document.addEventListener("click", (e) => {
            if (!e.target.closest(".notif-wrapper")) {
                dropdown.classList.remove("open");
                bellBtn.setAttribute("aria-expanded", "false");
            }
        });

        if (readAllBtn && window.FashionStore) {
            readAllBtn.addEventListener("click", async () => {
                try {
                    await window.FashionStore.apiFetch(ctx + "/api/notifications/read-all", { method: "POST" });
                    updateNotificationBadge(0);
                    document.querySelectorAll("#notif-list .notif-item.unread").forEach((el) => el.classList.remove("unread"));
                } catch (err) { /* ignore */ }
            });
        }

        loadNotifications();
    }

    async function loadNotifications() {
        if (!isAuth || !window.FashionStore) return;
        try {
            const res = await window.FashionStore.apiFetch(ctx + "/api/notifications");
            updateNotificationBadge(res.unreadCount || 0);
            renderNotificationList(res.notifications || []);
        } catch (err) {
            if (err && err.status === 401) {
                markSessionUnauthenticated();
            }
        }
    }

    function updateNotificationBadge(count) {
        const badge = document.getElementById("notif-unread-badge");
        if (!badge) return;
        const n = Number(count) || 0;
        badge.textContent = n > 99 ? "99+" : String(n);
        badge.style.display = n > 0 ? "inline-flex" : "none";
    }

    function renderNotificationList(items) {
        const list = document.getElementById("notif-list");
        if (!list) return;
        list.innerHTML = "";
        if (!items.length) {
            const empty = document.createElement("div");
            empty.className = "notif-empty";
            empty.textContent = "You're all caught up!";
            list.appendChild(empty);
            return;
        }
        items.forEach((n) => list.appendChild(buildNotificationNode(n)));
    }

    function buildNotificationNode(n) {
        const item = document.createElement("a");
        item.className = "notif-item" + (n.read ? "" : " unread");
        item.href = n.linkUrl ? (n.linkUrl.startsWith("http") ? n.linkUrl : ctx + n.linkUrl) : "#";

        const title = document.createElement("div");
        title.className = "notif-item-title";
        title.textContent = n.title || "Update";

        const msg = document.createElement("div");
        msg.className = "notif-item-msg";
        msg.textContent = n.message || "";

        item.appendChild(title);
        item.appendChild(msg);

        item.addEventListener("click", (e) => {
            if (!n.linkUrl) e.preventDefault();
            if (!n.read && n.notificationId && window.FashionStore) {
                window.FashionStore.apiFetch(ctx + "/api/notifications/read", {
                    method: "POST",
                    headers: { "Content-Type": "application/json" },
                    body: JSON.stringify({ notificationId: n.notificationId })
                }).then((res) => updateNotificationBadge(res.unreadCount)).catch(() => {});
                item.classList.remove("unread");
            }
        });
        return item;
    }

    function handleNotificationEvent(payload) {
        updateNotificationBadge(payload.unreadCount);
        const list = document.getElementById("notif-list");
        if (list) {
            const empty = list.querySelector(".notif-empty");
            if (empty) empty.remove();
            const node = buildNotificationNode({
                notificationId: payload.notificationId,
                title: payload.title,
                message: payload.message,
                linkUrl: payload.linkUrl,
                read: false
            });
            list.prepend(node);
        }
        if (window.FashionStore && payload.title) {
            window.FashionStore.showToast(payload.title + (payload.message ? " — " + payload.message : ""), "success");
        }
    }

    /* ---------------- Feature: Cart Sync Across Tabs ---------------- */

    function handleCatalogCardStockUpdate(payload) {
        if (!payload || !payload.productId || typeof payload.totalStock !== "number") return;
        const total = Number(payload.totalStock);
        document.querySelectorAll('.product-card[data-product-id="' + payload.productId + '"]').forEach((card) => {
            const badge = card.querySelector(".js-card-stock-badge");
            if (badge) {
                if (total <= 0) {
                    badge.className = "card-badge-stock out js-card-stock-badge";
                    badge.textContent = "Out of Stock";
                } else if (total <= 5) {
                    badge.className = "card-badge-stock low js-card-stock-badge";
                    badge.textContent = "Only " + total + " left";
                } else {
                    badge.className = "card-badge-stock in js-card-stock-badge";
                    badge.textContent = "In Stock";
                }
            }
            const btn = card.querySelector(".js-card-quick-add");
            if (btn) {
                btn.disabled = total <= 0;
                btn.textContent = total <= 0 ? "Sold Out" : "Quick Add";
            }
        });
    }

    function handleCartSyncEvent(payload) {
        if (window.FashionStore && typeof payload.itemCount === "number") {
            window.FashionStore.updateCartBadge(payload.itemCount);
        }
        if (payload.warning) {
            const warnEl = document.getElementById("cart-live-warning");
            if (warnEl) {
                warnEl.textContent = payload.warning;
                warnEl.style.display = "block";
            }
            if (window.FashionStore) {
                window.FashionStore.showToast(payload.warning, "error");
            }
        }
        document.dispatchEvent(new CustomEvent("fs:cart-sync", { detail: payload }));
    }

    /* ---------------- Feature: Live Order Tracking ---------------- */

    function handleOrderStatusEvent(payload) {
        if (!payload || !payload.orderId) return;
        const orderIdStr = String(payload.orderId);

        // Update /orders list row badge if present
        const rowPill = document.querySelector('tr[data-order-id="' + orderIdStr + '"] .status-pill');
        if (rowPill) {
            rowPill.className = "status-pill " + payload.status;
            rowPill.textContent = payload.status;
        }

        // Update /orders/{id} detail page
        const root = document.getElementById("order-tracking-root");
        if (root && String(root.dataset.orderId) === orderIdStr) {
            const statusPill = document.getElementById("live-order-status");
            if (statusPill) {
                statusPill.className = "status-pill " + payload.status + " flash-highlight";
                statusPill.textContent = payload.status;
            }
            if (payload.cancellable === false) {
                const cancelForm = root.querySelector('form[action*="/cancel"]');
                if (cancelForm) cancelForm.style.display = "none";
            }
            const timeline = document.getElementById("order-timeline-list");
            if (timeline) {
                const li = document.createElement("li");
                li.className = "timeline-item flash-highlight";

                const top = document.createElement("div");
                const pill = document.createElement("span");
                pill.className = "status-pill " + payload.status;
                pill.textContent = payload.status;
                const time = document.createElement("span");
                time.className = "timeline-time";
                time.textContent = new Date(payload.timestampMs || Date.now()).toLocaleString();
                top.appendChild(pill);
                top.appendChild(time);

                const noteDiv = document.createElement("div");
                noteDiv.className = "timeline-note";
                noteDiv.textContent = payload.note || ("Status updated to " + payload.status);

                li.appendChild(top);
                li.appendChild(noteDiv);
                timeline.appendChild(li);
                li.scrollIntoView({ behavior: "smooth", block: "nearest" });
            }
            if (window.FashionStore) {
                window.FashionStore.showToast("Order #" + orderIdStr + " updated to " + payload.status, "success");
            }
        }
    }

    /* ---------------- Feature: Server-Synchronized Flash Sales ---------------- */

    async function refreshFlashSales() {
        try {
            const res = await fetch(ctx + "/api/flash-sales/active", { credentials: "same-origin" });
            if (!res.ok) return;
            const data = await res.json();
            updateClockOffset(data.serverTimeMs);
            activeFlashSales = data.flashSales || [];
            renderFlashSaleBanner();
            updateProductDetailFlashPrice();
            updateGridFlashSalePrices();
        } catch (err) { /* ignore */ }
    }

    function formatRemaining(ms) {
        if (ms <= 0) return "00:00:00";
        const totalSec = Math.floor(ms / 1000);
        const h = Math.floor(totalSec / 3600);
        const m = Math.floor((totalSec % 3600) / 60);
        const s = totalSec % 60;
        return [h, m, s].map((v) => String(v).padStart(2, "0")).join(":");
    }

    function renderFlashSaleBanner() {
        const banner = document.getElementById("flash-sale-banner");
        const titleEl = document.getElementById("flash-sale-title");
        const linkEl = document.getElementById("flash-sale-link");
        const cdEl = document.getElementById("flash-sale-countdown");
        if (!banner || !cdEl || !titleEl) return;

        const now = getServerNowMs();
        const valid = activeFlashSales.filter((fs) => Number(fs.endsAt) > now);
        if (!valid.length) {
            banner.style.display = "none";
            clearInterval(flashTimerHandle);
            flashTimerHandle = null;
            return;
        }

        const sale = valid[0];
        titleEl.textContent = sale.title + " (" + Math.round(sale.discountPercent) + "% OFF)";
        if (linkEl) {
            linkEl.href = sale.productId && sale.productSlug
                ? ctx + "/product/" + sale.productId + "-" + sale.productSlug
                : ctx + "/products";
            linkEl.textContent = sale.productId ? "Shop Drop →" : "Shop Sale →";
        }
        banner.style.display = "flex";

        const tick = () => {
            const currentNow = getServerNowMs();
            const remaining = Number(sale.endsAt) - currentNow;
            if (remaining <= 0) {
                refreshFlashSales();
                return;
            }
            cdEl.textContent = formatRemaining(remaining);
            const pdTimer = document.getElementById("product-flash-timer");
            if (pdTimer && pdTimer.dataset.endsAt) {
                const pdRem = Number(pdTimer.dataset.endsAt) - currentNow;
                pdTimer.textContent = pdRem > 0 ? "Ends in " + formatRemaining(pdRem) : "Flash sale ended";
            }
        };
        clearInterval(flashTimerHandle);
        flashTimerHandle = setInterval(tick, 1000);
        tick();
    }

    function updateProductDetailFlashPrice() {
        const root = document.getElementById("product-detail-root");
        const priceEl = document.getElementById("product-live-price");
        const flashWrap = document.getElementById("product-flash-box");
        const pdTimer = document.getElementById("product-flash-timer");
        const origEl = document.getElementById("product-original-price");
        if (!root || !priceEl) return;

        const pid = Number(root.dataset.productId);
        const basePrice = Number(root.dataset.basePrice);
        if (!basePrice) return;

        const now = getServerNowMs();
        const matching = activeFlashSales.filter((fs) =>
            (fs.productId === null || Number(fs.productId) === pid) && Number(fs.endsAt) > now
        );
        if (!matching.length) {
            priceEl.textContent = "₹ " + basePrice.toLocaleString("en-IN", { minimumFractionDigits: 2, maximumFractionDigits: 2 });
            if (flashWrap) flashWrap.style.display = "none";
            return;
        }
        const best = matching.reduce((a, b) => (b.discountPercent > a.discountPercent ? b : a));
        const salePrice = Math.round(basePrice * (1 - best.discountPercent / 100) * 100) / 100;
        priceEl.textContent = "₹ " + salePrice.toLocaleString("en-IN", { minimumFractionDigits: 2, maximumFractionDigits: 2 });
        if (origEl) {
            origEl.textContent = "₹ " + basePrice.toLocaleString("en-IN", { minimumFractionDigits: 2, maximumFractionDigits: 2 });
        }
        if (pdTimer) {
            pdTimer.dataset.endsAt = String(best.endsAt);
            pdTimer.textContent = "Ends in " + formatRemaining(Number(best.endsAt) - now);
        }
        if (flashWrap) flashWrap.style.display = "inline-flex";
    }

    function updateGridFlashSalePrices() {
        const now = getServerNowMs();
        const valid = activeFlashSales.filter((fs) => Number(fs.endsAt) > now);
        document.querySelectorAll(".product-card[data-product-id]").forEach((card) => {
            const pid = Number(card.dataset.productId);
            const priceEl = card.querySelector(".card-price, .price");
            if (!priceEl) return;

            if (!priceEl.dataset.basePrice) {
                const parsed = Number(priceEl.textContent.replace(/[^0-9.]/g, ""));
                if (parsed > 0) priceEl.dataset.basePrice = String(parsed);
            }
            const basePrice = Number(priceEl.dataset.basePrice);
            if (!basePrice) return;

            const matching = valid.filter((fs) => fs.productId === null || Number(fs.productId) === pid);
            if (!matching.length) {
                priceEl.textContent = "₹ " + basePrice.toLocaleString("en-IN", { minimumFractionDigits: 2, maximumFractionDigits: 2 });
                return;
            }
            const best = matching.reduce((a, b) => (b.discountPercent > a.discountPercent ? b : a));
            const salePrice = Math.round(basePrice * (1 - best.discountPercent / 100) * 100) / 100;
            priceEl.textContent = "";
            priceEl.appendChild(document.createTextNode(
                "₹ " + salePrice.toLocaleString("en-IN", { minimumFractionDigits: 2, maximumFractionDigits: 2 }) + " "
            ));
            const tag = document.createElement("span");
            tag.className = "card-flash-tag";
            tag.textContent = "-" + Math.round(best.discountPercent) + "%";
            priceEl.appendChild(tag);
        });
    }

    /* ---------------- Feature: Search Autocomplete ---------------- */

    function initSearchSuggest() {
        const input = document.getElementById("navbar-search-input");
        const dropdown = document.getElementById("search-suggest-dropdown");
        if (!input || !dropdown) return;

        let debounceTimer = null;
        let controller = null;

        input.addEventListener("input", () => {
            const q = input.value.trim();
            clearTimeout(debounceTimer);
            if (q.length < 2) {
                dropdown.classList.remove("open");
                dropdown.innerHTML = "";
                return;
            }
            debounceTimer = setTimeout(async () => {
                if (controller) controller.abort();
                controller = new AbortController();
                try {
                    const res = await fetch(ctx + "/api/search/suggest?q=" + encodeURIComponent(q), {
                        credentials: "same-origin",
                        signal: controller.signal
                    });
                    if (!res.ok) return;
                    const data = await res.json();
                    renderSuggestions(dropdown, data.suggestions || []);
                } catch (e) { /* aborted or offline */ }
            }, 220);
        });

        input.addEventListener("keydown", (e) => {
            if (e.key === "Escape") {
                dropdown.classList.remove("open");
            }
        });

        document.addEventListener("click", (e) => {
            if (!e.target.closest(".navbar-search")) {
                dropdown.classList.remove("open");
            }
        });
    }

    function renderSuggestions(dropdown, items) {
        dropdown.innerHTML = "";
        if (!items.length) {
            const empty = document.createElement("div");
            empty.className = "suggest-empty";
            empty.textContent = "No matching items found";
            dropdown.appendChild(empty);
            dropdown.classList.add("open");
            return;
        }
        items.forEach((s) => {
            const a = document.createElement("a");
            a.className = "suggest-item";
            a.href = ctx + s.url;

            const img = document.createElement("img");
            const rawImg = s.imageUrl || "men.jpg";
            img.src = rawImg.startsWith("http") ? rawImg : (rawImg.startsWith("/") ? ctx + rawImg : ctx + "/assets/images/" + rawImg);
            img.alt = s.name || "";

            const info = document.createElement("div");
            info.className = "suggest-info";

            const name = document.createElement("div");
            name.className = "suggest-name";
            name.textContent = s.name;

            const sub = document.createElement("div");
            sub.className = "suggest-sub";
            sub.textContent = (s.category || "") + " · ₹" + Number(s.price).toFixed(2)
                + (s.inStock ? "" : " (Out of Stock)");

            info.appendChild(name);
            info.appendChild(sub);
            a.appendChild(img);
            a.appendChild(info);
            dropdown.appendChild(a);
        });
        dropdown.classList.add("open");
    }

    /* ---------------- Feature: Live Customer Support Chat Widget ---------------- */

    function initCustomerChatWidget() {
        const root = document.getElementById("support-chat-widget");
        if (!root) return;

        const fab = document.getElementById("chat-fab-btn");
        const panel = document.getElementById("chat-widget-panel");
        const closeBtn = document.getElementById("chat-close-btn");
        const form = document.getElementById("chat-send-form");
        const input = document.getElementById("chat-message-input");

        async function openChat() {
            chatState.open = true;
            panel.classList.add("open");
            fab.setAttribute("aria-expanded", "true");
            if (!chatState.conversationId) {
                try {
                    const res = await window.FashionStore.apiFetch(ctx + "/api/chat/conversation");
                    if (res.conversation) {
                        chatState.conversationId = res.conversation.conversationId;
                        subscribe("chat:" + chatState.conversationId);
                    }
                    renderChatMessages(res.messages || []);
                    markChatRead();
                } catch (e) { /* ignore */ }
            } else {
                markChatRead();
            }
        }

        if (fab && panel) {
            fab.addEventListener("click", () => {
                if (panel.classList.contains("open")) {
                    chatState.open = false;
                    panel.classList.remove("open");
                    fab.setAttribute("aria-expanded", "false");
                } else {
                    openChat();
                }
            });
        }

        if (closeBtn && panel) {
            closeBtn.addEventListener("click", () => {
                chatState.open = false;
                panel.classList.remove("open");
                if (fab) fab.setAttribute("aria-expanded", "false");
            });
        }

        if (input) {
            input.addEventListener("input", () => {
                if (!chatState.conversationId) return;
                if (!chatState.lastTypingSent) {
                    chatState.lastTypingSent = true;
                    sendTyping(chatState.conversationId, true);
                }
                clearTimeout(chatState.typingTimer);
                chatState.typingTimer = setTimeout(() => {
                    chatState.lastTypingSent = false;
                    sendTyping(chatState.conversationId, false);
                }, 1500);
            });
        }

        if (form && input) {
            form.addEventListener("submit", async (e) => {
                e.preventDefault();
                const text = input.value.trim();
                if (!text) return;
                input.value = "";
                if (chatState.conversationId) {
                    chatState.lastTypingSent = false;
                    sendTyping(chatState.conversationId, false);
                }
                try {
                    const res = await window.FashionStore.apiFetch(ctx + "/api/chat/message", {
                        method: "POST",
                        headers: { "Content-Type": "application/json" },
                        body: JSON.stringify({
                            conversationId: chatState.conversationId || -1,
                            body: text
                        })
                    });
                    if (res.conversationId && !chatState.conversationId) {
                        chatState.conversationId = res.conversationId;
                        subscribe("chat:" + chatState.conversationId);
                    }
                    if (res.message) {
                        appendChatMessageIfMissing(res.message);
                    }
                } catch (err) {
                    if (window.FashionStore) window.FashionStore.showToast(err.message || "Chat error", "error");
                }
            });
        }
    }

    async function loadCustomerChatMessages(convId) {
        if (!window.FashionStore || !convId) return;
        try {
            const res = await window.FashionStore.apiFetch(ctx + "/api/chat/messages?conversationId=" + encodeURIComponent(convId));
            renderChatMessages(res.messages || []);
        } catch (e) { /* ignore */ }
    }

    function markChatRead() {
        if (!chatState.conversationId || !window.FashionStore) return;
        window.FashionStore.apiFetch(ctx + "/api/chat/read", {
            method: "POST",
            headers: { "Content-Type": "application/json" },
            body: JSON.stringify({ conversationId: chatState.conversationId })
        }).catch(() => {});
    }

    function renderChatMessages(messages) {
        const container = document.getElementById("chat-messages-list");
        if (!container) return;
        container.innerHTML = "";
        if (!messages.length) {
            const welcome = document.createElement("div");
            welcome.className = "chat-welcome";
            welcome.textContent = "Hi! Need styling help, sizing advice, or order support? Send us a message.";
            container.appendChild(welcome);
            return;
        }
        messages.forEach(appendChatMessageIfMissing);
        container.scrollTop = container.scrollHeight;
    }

    function appendChatMessageIfMissing(msg) {
        const container = document.getElementById("chat-messages-list");
        if (!container || !msg) return;
        if (container.querySelector('[data-msg-id="' + msg.messageId + '"]')) {
            return;
        }
        const welcome = container.querySelector(".chat-welcome");
        if (welcome) welcome.remove();

        const isAdminMsg = msg.senderRole === "ADMIN";
        const bubble = document.createElement("div");
        bubble.className = "chat-bubble " + (isAdminMsg ? "admin" : "customer");
        bubble.dataset.msgId = String(msg.messageId);

        const body = document.createElement("div");
        body.textContent = msg.body;

        const meta = document.createElement("div");
        meta.className = "chat-meta";
        const receipt = !isAdminMsg ? (msg.readAt ? " · Read ✓✓" : " · Delivered ✓") : "";
        meta.textContent = (isAdminMsg ? "Stylist" : "You") + receipt;

        bubble.appendChild(body);
        bubble.appendChild(meta);
        container.appendChild(bubble);
        container.scrollTop = container.scrollHeight;
    }

    function handleCustomerChatMessage(payload) {
        if (!payload || !payload.message || !chatState.conversationId) return;
        if (Number(payload.conversationId) !== Number(chatState.conversationId)) return;
        appendChatMessageIfMissing(payload.message);
        if (chatState.open && payload.message.senderRole === "ADMIN") {
            markChatRead();
        }
    }

    function handleCustomerChatTyping(payload) {
        if (!payload || !chatState.conversationId) return;
        if (Number(payload.conversationId) !== Number(chatState.conversationId)) return;
        if (payload.senderRole !== "ADMIN") return;
        const el = document.getElementById("chat-typing-indicator");
        if (el) {
            el.style.display = payload.typing ? "block" : "none";
        }
    }

    function handleCustomerChatRead(payload) {
        if (!payload || !chatState.conversationId) return;
        if (Number(payload.conversationId) !== Number(chatState.conversationId)) return;
        if (payload.readerRole === "ADMIN") {
            document.querySelectorAll("#chat-messages-list .chat-bubble.customer .chat-meta")
                .forEach((m) => { m.textContent = "You · Read ✓✓"; });
        }
    }

    window.FashionRealtime = {
        on,
        subscribe,
        sendTyping,
        getServerNowMs,
        refreshFlashSales
    };

    document.addEventListener("DOMContentLoaded", () => {
        readMeta();
        discoverPageChannels();
        initNotificationBell();
        initSearchSuggest();
        initCustomerChatWidget();
        refreshFlashSales();
        connectWebSocket();
    });
})();
