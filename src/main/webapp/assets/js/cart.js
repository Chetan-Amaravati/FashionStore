(function () {
    "use strict";

    function formatInr(amount) {
        return "₹ " + Number(amount || 0).toLocaleString("en-IN", {
            minimumFractionDigits: 2,
            maximumFractionDigits: 2
        });
    }

    document.addEventListener("DOMContentLoaded", () => {
        const cartContainer = document.getElementById("cart-page-root");
        if (!cartContainer || !window.FashionStore) return;

        const { getContextPath, apiFetch, showToast, updateCartBadge } = window.FashionStore;

        async function mutateCart(endpoint, payload) {
            try {
                const res = await apiFetch(getContextPath() + endpoint, {
                    method: "POST",
                    headers: { "Content-Type": "application/json" },
                    body: JSON.stringify(payload)
                });
                updateCartBadge(res.itemCount);
                if (!res.items || res.items.length === 0) {
                    window.location.reload();
                    return;
                }
                const byId = new Map(res.items.map((item) => [item.cartId, item]));
                document.querySelectorAll("tr[data-cart-id]").forEach((row) => {
                    const id = Number(row.dataset.cartId);
                    const item = byId.get(id);
                    if (!item) {
                        row.remove();
                        return;
                    }
                    const qtyVal = row.querySelector(".js-qty-value");
                    const subEl = row.querySelector(".js-line-subtotal");
                    if (qtyVal) qtyVal.textContent = String(item.quantity);
                    if (subEl) subEl.textContent = formatInr(item.price * item.quantity);
                    const incBtn = row.querySelector(".js-qty-inc");
                    if (incBtn) {
                        incBtn.disabled = item.quantity >= item.availableStock || item.quantity >= 20;
                    }
                });

                const subEl = document.getElementById("summary-subtotal");
                const taxEl = document.getElementById("summary-tax");
                const shipEl = document.getElementById("summary-shipping");
                const totalEl = document.getElementById("summary-total");
                if (subEl) subEl.textContent = formatInr(res.subtotal);
                if (taxEl) taxEl.textContent = formatInr(res.tax);
                if (shipEl) shipEl.textContent = Number(res.shipping) === 0 ? "FREE" : formatInr(res.shipping);
                if (totalEl) totalEl.textContent = formatInr(res.total);

                if (res.message) showToast(res.message, "success");
            } catch (err) {
                showToast(err.message || "Could not update cart", "error");
            }
        }

        cartContainer.addEventListener("click", (e) => {
            const decBtn = e.target.closest(".js-qty-dec");
            if (decBtn) {
                const row = decBtn.closest("tr[data-cart-id]");
                const cartId = Number(row.dataset.cartId);
                const current = Number(row.querySelector(".js-qty-value").textContent) || 1;
                if (current <= 1) {
                    mutateCart("/api/cart/remove", { cartId });
                } else {
                    mutateCart("/api/cart/update", { cartId, quantity: current - 1 });
                }
                return;
            }

            const incBtn = e.target.closest(".js-qty-inc");
            if (incBtn) {
                const row = incBtn.closest("tr[data-cart-id]");
                const cartId = Number(row.dataset.cartId);
                const current = Number(row.querySelector(".js-qty-value").textContent) || 1;
                mutateCart("/api/cart/update", { cartId, quantity: current + 1 });
                return;
            }

            const removeBtn = e.target.closest(".js-remove-item");
            if (removeBtn) {
                e.preventDefault();
                const row = removeBtn.closest("tr[data-cart-id]");
                const cartId = Number(row.dataset.cartId);
                mutateCart("/api/cart/remove", { cartId });
            }
        });

        document.addEventListener("fs:cart-sync", async (e) => {
            try {
                const res = await apiFetch(getContextPath() + "/api/cart");
                updateCartBadge(res.itemCount);
                const currentCount = document.querySelectorAll("tr[data-cart-id]").length;
                if (!res.items || res.items.length === 0 || res.items.length !== currentCount) {
                    window.location.reload();
                    return;
                }
                const byId = new Map(res.items.map((item) => [item.cartId, item]));
                document.querySelectorAll("tr[data-cart-id]").forEach((row) => {
                    const item = byId.get(Number(row.dataset.cartId));
                    if (!item) return;
                    const qtyVal = row.querySelector(".js-qty-value");
                    const subEl = row.querySelector(".js-line-subtotal");
                    if (qtyVal) qtyVal.textContent = String(item.quantity);
                    if (subEl) subEl.textContent = formatInr(item.price * item.quantity);
                });
                const subEl = document.getElementById("summary-subtotal");
                const taxEl = document.getElementById("summary-tax");
                const shipEl = document.getElementById("summary-shipping");
                const totalEl = document.getElementById("summary-total");
                if (subEl) subEl.textContent = formatInr(res.subtotal);
                if (taxEl) taxEl.textContent = formatInr(res.tax);
                if (shipEl) shipEl.textContent = Number(res.shipping) === 0 ? "FREE" : formatInr(res.shipping);
                if (totalEl) totalEl.textContent = formatInr(res.total);
            } catch (err) { /* ignore */ }
        });
    });
})();
