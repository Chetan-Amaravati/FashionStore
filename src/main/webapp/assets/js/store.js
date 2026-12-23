(function () {
    "use strict";

    function getContextPath() {
        const body = document.body;
        if (body && body.dataset && body.dataset.ctx !== undefined) {
            return body.dataset.ctx;
        }
        const meta = document.getElementById("fs-realtime-meta");
        return meta && meta.dataset && meta.dataset.ctx ? meta.dataset.ctx : "";
    }

    function isAuthenticated() {
        if (document.body && document.body.dataset && document.body.dataset.auth === "true") {
            return true;
        }
        const meta = document.getElementById("fs-realtime-meta");
        return Boolean(meta && meta.dataset && meta.dataset.auth === "true");
    }

    function redirectToLogin(pendingKey, pendingPayload) {
        try {
            if (pendingKey && pendingPayload) {
                sessionStorage.setItem(pendingKey, JSON.stringify(pendingPayload));
            }
        } catch (e) { /* storage disabled */ }
        const nextUrl = window.location.pathname + window.location.search;
        window.location.href = getContextPath() + "/login?next=" + encodeURIComponent(nextUrl);
    }

    function getCsrfToken() {
        const meta = document.querySelector('meta[name="csrf-token"]');
        return meta ? meta.getAttribute("content") : "";
    }

    async function apiFetch(url, options) {
        const opts = Object.assign({ credentials: "same-origin" }, options || {});
        const headers = new Headers(opts.headers || {});
        const method = (opts.method || "GET").toUpperCase();
        if (method !== "GET" && method !== "HEAD") {
            headers.set("X-CSRF-Token", getCsrfToken());
        }
        if (!headers.has("Accept")) {
            headers.set("Accept", "application/json");
        }
        opts.headers = headers;

        const response = await fetch(url, opts);
        let data = null;
        const ct = response.headers.get("content-type") || "";
        if (ct.includes("application/json")) {
            data = await response.json();
        }
        if (!response.ok) {
            const errMsg = data && data.error ? data.error : "Request failed (" + response.status + ")";
            const err = new Error(errMsg);
            err.status = response.status;
            err.data = data;
            throw err;
        }
        return data;
    }

    function ensureToastContainer() {
        let el = document.getElementById("fs-toast-container");
        if (!el) {
            el = document.createElement("div");
            el.id = "fs-toast-container";
            el.className = "fs-toast-container";
            document.body.appendChild(el);
        }
        return el;
    }

    function showToast(message, type) {
        const container = ensureToastContainer();
        const toast = document.createElement("div");
        toast.className = "fs-toast " + (type === "error" ? "fs-toast-error" : "fs-toast-success");
        toast.textContent = message;
        container.appendChild(toast);
        requestAnimationFrame(() => toast.classList.add("visible"));
        setTimeout(() => {
            toast.classList.remove("visible");
            setTimeout(() => toast.remove(), 300);
        }, 3200);
    }

    function updateCartBadge(count) {
        const badge = document.getElementById("nav-cart-count");
        if (!badge) return;
        const num = Number(count) || 0;
        badge.textContent = String(num);
        badge.style.display = num > 0 ? "inline-flex" : "none";
    }

    function initNavbarToggle() {
        const toggle = document.querySelector(".navbar-toggle");
        const center = document.querySelector(".navbar-center");
        if (toggle && center) {
            toggle.addEventListener("click", () => {
                center.classList.toggle("open");
            });
        }
    }

    function syncWishlistButtonsState(productId, saved) {
        document.querySelectorAll('.js-wishlist-toggle[data-product-id="' + productId + '"]').forEach((target) => {
            target.classList.toggle("active", saved);
            target.setAttribute("aria-pressed", String(saved));
            target.title = saved ? "Remove from Wishlist" : "Save to Wishlist";
            const label = target.querySelector(".js-wishlist-label");
            if (label) {
                label.textContent = saved ? "Saved in Wishlist" : "Save to Wishlist";
            }
        });
    }

    function initAjaxQuickAdd() {
        document.addEventListener("submit", async (e) => {
            const form = e.target;
            if (!form.classList || !form.classList.contains("js-ajax-cart-form")) {
                return;
            }
            e.preventDefault();
            const payload = {
                productId: form.querySelector('[name="productId"]') ? form.querySelector('[name="productId"]').value : null,
                variantId: form.querySelector('[name="variantId"]') ? form.querySelector('[name="variantId"]').value : null,
                quantity: form.querySelector('[name="quantity"]') ? form.querySelector('[name="quantity"]').value : 1
            };
            if (!isAuthenticated()) {
                redirectToLogin("fs.pendingCartAdd", payload);
                return;
            }

            const btn = form.querySelector('button[type="submit"]');
            const origText = btn ? btn.textContent : "";
            if (btn) {
                btn.disabled = true;
                btn.setAttribute("aria-busy", "true");
                btn.textContent = "Adding...";
            }

            try {
                const res = await apiFetch(getContextPath() + "/api/cart/add", {
                    method: "POST",
                    headers: { "Content-Type": "application/json" },
                    body: JSON.stringify(payload)
                });
                updateCartBadge(res.itemCount);
                showToast(res.message || "Added to shopping bag", "success");
            } catch (err) {
                if (err.status === 401) {
                    redirectToLogin("fs.pendingCartAdd", payload);
                    return;
                }
                showToast(err.message || "Could not add item", "error");
            } finally {
                if (btn) {
                    btn.disabled = false;
                    btn.removeAttribute("aria-busy");
                    btn.textContent = origText;
                }
            }
        });
    }

    function initWishlistButtons() {
        document.addEventListener("click", async (e) => {
            const btn = e.target.closest(".js-wishlist-toggle");
            if (!btn) return;
            e.preventDefault();
            e.stopPropagation();

            const productId = btn.dataset.productId;
            if (!isAuthenticated()) {
                redirectToLogin("fs.pendingWishlist", { productId: Number(productId) });
                return;
            }
            if (btn.dataset.busy === "1") return;
            btn.dataset.busy = "1";
            btn.disabled = true;

            try {
                const res = await apiFetch(getContextPath() + "/api/wishlist/toggle", {
                    method: "POST",
                    headers: { "Content-Type": "application/json" },
                    body: JSON.stringify({ productId: Number(productId) })
                });
                const saved = Boolean(res.inWishlist);
                syncWishlistButtonsState(productId, saved);
                showToast(saved ? "Saved to wishlist" : "Removed from wishlist", "success");
            } catch (err) {
                if (err.status === 401) {
                    redirectToLogin("fs.pendingWishlist", { productId: Number(productId) });
                    return;
                }
                showToast(err.message || "Could not update wishlist", "error");
            } finally {
                delete btn.dataset.busy;
                btn.disabled = false;
            }
        });
    }

    async function replayPendingActions() {
        if (!isAuthenticated()) return;
        try {
            const rawCart = sessionStorage.getItem("fs.pendingCartAdd");
            if (rawCart) {
                sessionStorage.removeItem("fs.pendingCartAdd");
                const payload = JSON.parse(rawCart);
                if (payload && (payload.productId || payload.variantId)) {
                    const res = await apiFetch(getContextPath() + "/api/cart/add", {
                        method: "POST",
                        headers: { "Content-Type": "application/json" },
                        body: JSON.stringify(payload)
                    });
                    updateCartBadge(res.itemCount);
                    showToast(res.message || "Added your item to shopping bag", "success");
                }
            }
        } catch (err) { /* ignore replay failure */ }

        try {
            const rawWish = sessionStorage.getItem("fs.pendingWishlist");
            if (rawWish) {
                sessionStorage.removeItem("fs.pendingWishlist");
                const payload = JSON.parse(rawWish);
                if (payload && payload.productId) {
                    const res = await apiFetch(getContextPath() + "/api/wishlist/toggle?mode=add", {
                        method: "POST",
                        headers: { "Content-Type": "application/json" },
                        body: JSON.stringify({ productId: Number(payload.productId) })
                    });
                    syncWishlistButtonsState(payload.productId, Boolean(res.inWishlist));
                    showToast("Saved to wishlist", "success");
                }
            }
        } catch (err) { /* ignore replay failure */ }
    }

    function initThemeToggle() {
        const html = document.documentElement;
        const btn = document.getElementById("theme-toggle-btn");
        const applyTheme = (theme) => {
            if (theme === "dark") {
                html.setAttribute("data-theme", "dark");
            } else {
                html.removeAttribute("data-theme");
            }
            if (btn) {
                btn.setAttribute("aria-pressed", String(theme === "dark"));
                btn.textContent = theme === "dark" ? "☀️" : "🌙";
                btn.title = theme === "dark" ? "Switch to light mode" : "Switch to dark mode";
            }
        };

        let saved = "light";
        try {
            saved = localStorage.getItem("fs_theme")
                || (window.matchMedia && window.matchMedia("(prefers-color-scheme: dark)").matches ? "dark" : "light");
        } catch (e) { /* storage disabled */ }
        applyTheme(saved);

        if (btn) {
            btn.addEventListener("click", () => {
                const next = html.getAttribute("data-theme") === "dark" ? "light" : "dark";
                applyTheme(next);
                try { localStorage.setItem("fs_theme", next); } catch (e) { /* ignore */ }
            });
        }
    }

    function initLazyImageSkeletons() {
        document.querySelectorAll('img[loading="lazy"]').forEach((img) => {
            if (img.complete) return;
            img.classList.add("skeleton-shimmer");
            const clear = () => img.classList.remove("skeleton-shimmer");
            img.addEventListener("load", clear, { once: true });
            img.addEventListener("error", clear, { once: true });
        });
    }

    function refreshCartBadgeOnLoad() {
        if (!isAuthenticated()) return;
        apiFetch(getContextPath() + "/api/cart")
            .then((res) => updateCartBadge(res.itemCount))
            .catch(() => {});
    }

    window.FashionStore = {
        getContextPath,
        getCsrfToken,
        apiFetch,
        showToast,
        updateCartBadge
    };

    document.addEventListener("DOMContentLoaded", () => {
        initThemeToggle();
        initNavbarToggle();
        initAjaxQuickAdd();
        initWishlistButtons();
        initLazyImageSkeletons();
        refreshCartBadgeOnLoad();
        replayPendingActions();
    });
})();
