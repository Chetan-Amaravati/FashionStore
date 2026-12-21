(function () {
    "use strict";

    function getContextPath() {
        const body = document.body;
        return body && body.dataset.ctx ? body.dataset.ctx : "";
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

    function initAjaxQuickAdd() {
        document.addEventListener("submit", async (e) => {
            const form = e.target;
            if (!form.classList || !form.classList.contains("js-ajax-cart-form")) {
                return;
            }
            if (document.body.dataset.auth !== "true") {
                return; // Let standard POST redirect cleanly to /login
            }
            e.preventDefault();
            const btn = form.querySelector('button[type="submit"]');
            if (btn) btn.disabled = true;

            const payload = {
                productId: form.querySelector('[name="productId"]') ? form.querySelector('[name="productId"]').value : null,
                variantId: form.querySelector('[name="variantId"]') ? form.querySelector('[name="variantId"]').value : null,
                quantity: form.querySelector('[name="quantity"]') ? form.querySelector('[name="quantity"]').value : 1
            };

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
                    window.location.href = getContextPath() + "/login";
                    return;
                }
                showToast(err.message || "Could not add item", "error");
            } finally {
                if (btn) btn.disabled = false;
            }
        });
    }

    function initWishlistButtons() {
        document.addEventListener("click", async (e) => {
            const btn = e.target.closest(".js-wishlist-toggle");
            if (!btn) return;
            if (document.body.dataset.auth !== "true") {
                window.location.href = getContextPath() + "/login";
                return;
            }
            const productId = btn.dataset.productId;
            try {
                const res = await apiFetch(getContextPath() + "/api/wishlist/toggle", {
                    method: "POST",
                    headers: { "Content-Type": "application/json" },
                    body: JSON.stringify({ productId: Number(productId) })
                });
                const saved = Boolean(res.inWishlist);
                btn.classList.toggle("active", saved);
                btn.setAttribute("aria-pressed", String(saved));
                const label = btn.querySelector(".js-wishlist-label");
                if (label) {
                    label.textContent = saved ? "Saved in Wishlist" : "Save to Wishlist";
                }
                showToast(saved ? "Saved to wishlist" : "Removed from wishlist", "success");
            } catch (err) {
                showToast(err.message || "Could not update wishlist", "error");
            }
        });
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
        if (document.body.dataset.auth !== "true") return;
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
    });
})();
