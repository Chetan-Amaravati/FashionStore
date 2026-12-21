(function () {
    "use strict";

    let selectedConversationId = null;
    let chartSeries = [];
    let typingTimer = null;
    let lastTypingSent = false;

    function formatInr(val) {
        return "₹ " + Number(val || 0).toLocaleString("en-IN", {
            minimumFractionDigits: 2,
            maximumFractionDigits: 2
        });
    }

    function playOrderChime() {
        try {
            const AudioCtx = window.AudioContext || window.webkitAudioContext;
            if (!AudioCtx) return;
            const ctx = new AudioCtx();
            const now = ctx.currentTime;
            [523.25, 659.25, 783.99].forEach((freq, idx) => {
                const osc = ctx.createOscillator();
                const gain = ctx.createGain();
                osc.type = "sine";
                osc.frequency.value = freq;
                gain.gain.setValueAtTime(0.08, now + idx * 0.08);
                gain.gain.exponentialRampToValueAtTime(0.001, now + idx * 0.08 + 0.28);
                osc.connect(gain);
                gain.connect(ctx.destination);
                osc.start(now + idx * 0.08);
                osc.stop(now + idx * 0.08 + 0.3);
            });
        } catch (e) { /* audio autoplay may be blocked before interaction */ }
    }

    function seedInitialChart() {
        const rows = Array.from(document.querySelectorAll("#admin-recent-orders-body tr[data-order-id]"));
        chartSeries = rows.slice(0, 10).reverse().map((row) => ({
            label: "#" + row.dataset.orderId,
            amount: Number(row.dataset.total || 0)
        }));
        if (!chartSeries.length) {
            chartSeries = [{ label: "Live", amount: 0 }];
        }
        drawLiveChart();
    }

    function drawLiveChart() {
        const canvas = document.getElementById("admin-live-chart");
        if (!canvas || !canvas.getContext) return;
        const rect = canvas.getBoundingClientRect();
        const width = Math.max(320, Math.floor(rect.width || 600));
        const height = 210;
        if (canvas.width !== width) canvas.width = width;
        if (canvas.height !== height) canvas.height = height;

        const g = canvas.getContext("2d");
        g.clearRect(0, 0, width, height);

        const padL = 56, padR = 20, padT = 20, padB = 34;
        const plotW = width - padL - padR;
        const plotH = height - padT - padB;
        const maxVal = Math.max(500, ...chartSeries.map((d) => d.amount));

        g.strokeStyle = "#e5e7eb";
        g.lineWidth = 1;
        g.font = "11px sans-serif";
        g.fillStyle = "#6b7280";
        for (let i = 0; i <= 4; i++) {
            const y = padT + (plotH * i) / 4;
            g.beginPath();
            g.moveTo(padL, y);
            g.lineTo(width - padR, y);
            g.stroke();
            const val = Math.round(maxVal * (1 - i / 4));
            g.fillText("₹" + val, 6, y + 4);
        }

        const n = chartSeries.length;
        const slotW = plotW / Math.max(1, n);
        const barW = Math.min(36, slotW * 0.55);

        chartSeries.forEach((pt, idx) => {
            const x = padL + idx * slotW + (slotW - barW) / 2;
            const barH = Math.max(4, (pt.amount / maxVal) * plotH);
            const y = padT + plotH - barH;

            g.fillStyle = "#c9a96e";
            g.fillRect(x, y, barW, barH);

            g.fillStyle = "#1c1c1c";
            g.textAlign = "center";
            g.fillText(pt.label, x + barW / 2, height - 10);
        });
        g.textAlign = "left";
    }

    function updateKpis(payload) {
        const ordersEl = document.getElementById("kpi-orders-today");
        const revEl = document.getElementById("kpi-revenue-today");
        const lowEl = document.getElementById("kpi-low-stock");
        if (ordersEl && typeof payload.ordersToday === "number") {
            ordersEl.textContent = String(payload.ordersToday);
        }
        if (revEl && typeof payload.revenueToday === "number") {
            revEl.textContent = formatInr(payload.revenueToday);
        }
        if (lowEl && typeof payload.lowStockCount === "number") {
            lowEl.textContent = String(payload.lowStockCount);
        }
    }

    function prependLiveOrderRow(payload) {
        const tbody = document.getElementById("admin-recent-orders-body");
        if (!tbody || !payload.orderId) return;
        const existing = tbody.querySelector('tr[data-order-id="' + payload.orderId + '"]');
        if (existing) return;
        const emptyRow = tbody.querySelector(".admin-empty-row");
        if (emptyRow) emptyRow.remove();

        const tr = document.createElement("tr");
        tr.dataset.orderId = String(payload.orderId);
        tr.dataset.total = String(payload.totalAmount || 0);
        tr.className = "flash-highlight";

        const tdId = document.createElement("td");
        tdId.textContent = "#" + payload.orderId;

        const tdCust = document.createElement("td");
        tdCust.textContent = payload.customerName || "Customer";

        const tdTotal = document.createElement("td");
        tdTotal.textContent = formatInr(payload.totalAmount || 0);

        const tdStatus = document.createElement("td");
        const pill = document.createElement("span");
        pill.className = "status-pill " + (payload.orderStatus || "PLACED");
        pill.textContent = payload.orderStatus || "PLACED";
        tdStatus.appendChild(pill);

        const tdAction = document.createElement("td");
        const wrap = document.createElement("div");
        wrap.className = "admin-inline-actions";
        const sel = document.createElement("select");
        sel.className = "admin-status-select";
        ["PLACED", "PAID", "PACKED", "SHIPPED", "OUT_FOR_DELIVERY", "DELIVERED", "CANCELLED"].forEach((s) => {
            const opt = document.createElement("option");
            opt.value = s;
            opt.textContent = s;
            if (s === payload.orderStatus) opt.selected = true;
            sel.appendChild(opt);
        });
        const btn = document.createElement("button");
        btn.type = "button";
        btn.className = "btn btn-gold btn-sm js-admin-order-status-btn";
        btn.textContent = "Update";
        wrap.appendChild(sel);
        wrap.appendChild(btn);
        tdAction.appendChild(wrap);

        tr.appendChild(tdId);
        tr.appendChild(tdCust);
        tr.appendChild(tdTotal);
        tr.appendChild(tdStatus);
        tr.appendChild(tdAction);
        tbody.prepend(tr);
    }

    function updateAdminOrderRowStatus(orderId, status) {
        const row = document.querySelector('#admin-recent-orders-body tr[data-order-id="' + orderId + '"]');
        if (!row) return;
        const pill = row.querySelector(".status-pill");
        if (pill) {
            pill.className = "status-pill " + status + " flash-highlight";
            pill.textContent = status;
        }
        const sel = row.querySelector(".admin-status-select");
        if (sel) sel.value = status;
    }

    function initAdminRealtimeListeners() {
        const rt = window.FashionRealtime;
        if (!rt) return;

        rt.on("ADMIN_VISITOR_COUNT", (payload) => {
            const el = document.getElementById("kpi-active-visitors");
            if (el && typeof payload.activeVisitors === "number") {
                el.textContent = String(payload.activeVisitors);
            }
        });

        rt.on("ADMIN_DASHBOARD", (payload) => {
            updateKpis(payload);
            if (payload.event === "NEW_ORDER") {
                prependLiveOrderRow(payload);
                chartSeries.push({ label: "#" + payload.orderId, amount: Number(payload.totalAmount || 0) });
                if (chartSeries.length > 12) chartSeries.shift();
                drawLiveChart();
                playOrderChime();
                if (window.FashionStore) {
                    window.FashionStore.showToast(
                        "New Order #" + payload.orderId + " (" + formatInr(payload.totalAmount) + ")",
                        "success"
                    );
                }
            } else if (payload.orderId && payload.orderStatus) {
                updateAdminOrderRowStatus(payload.orderId, payload.orderStatus);
            }
        });

        rt.on("ADMIN_STOCK_UPDATE", (payload) => {
            const lowEl = document.getElementById("kpi-low-stock");
            if (lowEl && typeof payload.lowStockCount === "number") {
                lowEl.textContent = String(payload.lowStockCount);
            }
            const input = document.querySelector('#admin-low-stock-body tr[data-variant-id="' + payload.variantId + '"] .js-admin-stock-input');
            if (input) input.value = String(payload.stockQuantity);
        });

        rt.on("CHAT_MESSAGE", (payload) => {
            updateInboxFromMessage(payload);
        });

        rt.on("CHAT_TYPING", (payload) => {
            if (payload.senderRole === "CUSTOMER" && Number(payload.conversationId) === Number(selectedConversationId)) {
                const el = document.getElementById("admin-chat-typing");
                if (el) el.style.display = payload.typing ? "block" : "none";
            }
        });

        rt.on("CHAT_READ", (payload) => {
            if (payload.readerRole === "CUSTOMER" && Number(payload.conversationId) === Number(selectedConversationId)) {
                document.querySelectorAll("#admin-chat-thread .chat-bubble.admin .chat-meta")
                    .forEach((m) => { m.textContent = "Admin · Read ✓✓"; });
            }
        });
    }

    function initAdminActions() {
        const fs = window.FashionStore;
        if (!fs) return;
        const ctx = fs.getContextPath();

        // Order status updates
        document.getElementById("admin-recent-orders-body")?.addEventListener("click", async (e) => {
            const btn = e.target.closest(".js-admin-order-status-btn");
            if (!btn) return;
            const tr = btn.closest("tr[data-order-id]");
            const orderId = Number(tr.dataset.orderId);
            const status = tr.querySelector(".admin-status-select").value;
            btn.disabled = true;
            try {
                await fs.apiFetch(ctx + "/api/admin/live/order-status", {
                    method: "POST",
                    headers: { "Content-Type": "application/json" },
                    body: JSON.stringify({ orderId, status, note: "Updated by Admin dashboard" })
                });
                updateAdminOrderRowStatus(orderId, status);
                fs.showToast("Order #" + orderId + " moved to " + status, "success");
            } catch (err) {
                fs.showToast(err.message || "Could not update order", "error");
            } finally {
                btn.disabled = false;
            }
        });

        // Variant stock quick update
        document.getElementById("admin-low-stock-body")?.addEventListener("click", async (e) => {
            const btn = e.target.closest(".js-admin-stock-save-btn");
            if (!btn) return;
            const tr = btn.closest("tr[data-variant-id]");
            const variantId = Number(tr.dataset.variantId);
            const qty = Number(tr.querySelector(".js-admin-stock-input").value);
            btn.disabled = true;
            try {
                await fs.apiFetch(ctx + "/api/admin/live/variant-stock", {
                    method: "POST",
                    headers: { "Content-Type": "application/json" },
                    body: JSON.stringify({ variantId, stockQuantity: qty })
                });
                fs.showToast("Variant #" + variantId + " stock updated to " + qty, "success");
            } catch (err) {
                fs.showToast(err.message || "Stock update failed", "error");
            } finally {
                btn.disabled = false;
            }
        });

        // Start Flash Sale form
        const fsForm = document.getElementById("admin-flash-sale-form");
        if (fsForm) {
            fsForm.addEventListener("submit", async (e) => {
                e.preventDefault();
                const title = fsForm.querySelector('[name="title"]').value;
                const productId = Number(fsForm.querySelector('[name="productId"]').value) || null;
                const discountPercent = Number(fsForm.querySelector('[name="discountPercent"]').value);
                const durationMinutes = Number(fsForm.querySelector('[name="durationMinutes"]').value);
                try {
                    const res = await fs.apiFetch(ctx + "/api/admin/live/flash-sale", {
                        method: "POST",
                        headers: { "Content-Type": "application/json" },
                        body: JSON.stringify({ action: "start", title, productId, discountPercent, durationMinutes })
                    });
                    fs.showToast("Flash sale started live!", "success");
                    if (res.flashSale) prependFlashSaleRow(res.flashSale);
                    fsForm.reset();
                } catch (err) {
                    fs.showToast(err.message || "Could not start flash sale", "error");
                }
            });
        }

        // End Flash Sale buttons
        document.getElementById("admin-flash-sales-list")?.addEventListener("click", async (e) => {
            const btn = e.target.closest(".js-end-flash-sale");
            if (!btn) return;
            const row = btn.closest("[data-flash-sale-id]");
            const flashSaleId = Number(row.dataset.flashSaleId);
            try {
                await fs.apiFetch(ctx + "/api/admin/live/flash-sale", {
                    method: "POST",
                    headers: { "Content-Type": "application/json" },
                    body: JSON.stringify({ action: "end", flashSaleId })
                });
                row.remove();
                fs.showToast("Flash sale ended", "success");
            } catch (err) {
                fs.showToast(err.message || "Failed ending flash sale", "error");
            }
        });

        // Admin Chat Inbox
        const chatList = document.getElementById("admin-chat-list");
        if (chatList) {
            chatList.addEventListener("click", (e) => {
                const item = e.target.closest(".admin-conv-item");
                if (item) selectAdminConversation(Number(item.dataset.conversationId));
            });
            const firstConv = chatList.querySelector(".admin-conv-item");
            if (firstConv) selectAdminConversation(Number(firstConv.dataset.conversationId));
        }

        const replyForm = document.getElementById("admin-chat-reply-form");
        const replyInput = document.getElementById("admin-chat-reply-input");
        if (replyInput) {
            replyInput.addEventListener("input", () => {
                if (!selectedConversationId || !window.FashionRealtime) return;
                if (!lastTypingSent) {
                    lastTypingSent = true;
                    window.FashionRealtime.sendTyping(selectedConversationId, true);
                }
                clearTimeout(typingTimer);
                typingTimer = setTimeout(() => {
                    lastTypingSent = false;
                    window.FashionRealtime.sendTyping(selectedConversationId, false);
                }, 1500);
            });
        }
        if (replyForm && replyInput) {
            replyForm.addEventListener("submit", async (e) => {
                e.preventDefault();
                if (!selectedConversationId) return;
                const text = replyInput.value.trim();
                if (!text) return;
                replyInput.value = "";
                lastTypingSent = false;
                if (window.FashionRealtime) window.FashionRealtime.sendTyping(selectedConversationId, false);
                try {
                    const res = await fs.apiFetch(ctx + "/api/admin/live/chat-reply", {
                        method: "POST",
                        headers: { "Content-Type": "application/json" },
                        body: JSON.stringify({ conversationId: selectedConversationId, body: text })
                    });
                    if (res.message) appendAdminMessage(res.message);
                } catch (err) {
                    fs.showToast(err.message || "Could not send reply", "error");
                }
            });
        }
    }

    function prependFlashSaleRow(sale) {
        const list = document.getElementById("admin-flash-sales-list");
        if (!list) return;
        const row = document.createElement("div");
        row.className = "flash-sale-admin-row";
        row.dataset.flashSaleId = String(sale.flashSaleId);
        const span = document.createElement("span");
        span.textContent = sale.title + " (-" + Math.round(sale.discountPercent) + "%)";
        const btn = document.createElement("button");
        btn.type = "button";
        btn.className = "btn-remove js-end-flash-sale";
        btn.textContent = "End Now";
        row.appendChild(span);
        row.appendChild(btn);
        list.prepend(row);
    }

    async function selectAdminConversation(convId) {
        selectedConversationId = convId;
        document.querySelectorAll("#admin-chat-list .admin-conv-item").forEach((el) => {
            const active = Number(el.dataset.conversationId) === convId;
            el.classList.toggle("active", active);
            if (active) {
                const badge = el.querySelector(".conv-unread-badge");
                if (badge) badge.style.display = "none";
            }
        });

        const fs = window.FashionStore;
        if (!fs) return;
        try {
            const res = await fs.apiFetch(fs.getContextPath() + "/api/admin/live/chat-messages?conversationId=" + encodeURIComponent(convId));
            const thread = document.getElementById("admin-chat-thread");
            if (!thread) return;
            thread.innerHTML = "";
            (res.messages || []).forEach(appendAdminMessage);
            thread.scrollTop = thread.scrollHeight;
        } catch (e) { /* ignore */ }
    }

    function appendAdminMessage(msg) {
        const thread = document.getElementById("admin-chat-thread");
        if (!thread || !msg) return;
        if (thread.querySelector('[data-msg-id="' + msg.messageId + '"]')) return;
        const isAdminMsg = msg.senderRole === "ADMIN";
        const bubble = document.createElement("div");
        bubble.className = "chat-bubble " + (isAdminMsg ? "admin" : "customer");
        bubble.dataset.msgId = String(msg.messageId);
        const body = document.createElement("div");
        body.textContent = msg.body;
        const meta = document.createElement("div");
        meta.className = "chat-meta";
        meta.textContent = (isAdminMsg ? "Admin" : (msg.senderName || "Customer"))
            + (isAdminMsg ? (msg.readAt ? " · Read ✓✓" : " · Delivered ✓") : "");
        bubble.appendChild(body);
        bubble.appendChild(meta);
        thread.appendChild(bubble);
        thread.scrollTop = thread.scrollHeight;
    }

    function updateInboxFromMessage(payload) {
        if (!payload || !payload.message) return;
        const convId = Number(payload.conversationId);
        const list = document.getElementById("admin-chat-list");
        if (list) {
            let item = list.querySelector('.admin-conv-item[data-conversation-id="' + convId + '"]');
            if (!item) {
                item = document.createElement("button");
                item.type = "button";
                item.className = "admin-conv-item";
                item.dataset.conversationId = String(convId);
                const strong = document.createElement("strong");
                strong.textContent = payload.customerName || "Customer";
                const preview = document.createElement("div");
                preview.className = "conv-preview";
                item.appendChild(strong);
                item.appendChild(preview);
                list.prepend(item);
            }
            const prev = item.querySelector(".conv-preview");
            if (prev) prev.textContent = payload.message.body;
        }
        if (convId === Number(selectedConversationId)) {
            appendAdminMessage(payload.message);
        } else if (payload.message.senderRole === "CUSTOMER" && window.FashionStore) {
            window.FashionStore.showToast("New chat from " + (payload.customerName || "Customer"), "success");
        }
    }

    document.addEventListener("DOMContentLoaded", () => {
        if (!document.getElementById("admin-live-root")) return;
        seedInitialChart();
        initAdminRealtimeListeners();
        initAdminActions();
        window.addEventListener("resize", drawLiveChart);
    });
})();
