(function () {
    "use strict";

    document.addEventListener("DOMContentLoaded", () => {
        const root = document.getElementById("product-detail-root");
        if (!root) return;

        let variants = [];
        try {
            variants = JSON.parse(root.dataset.variants || "[]");
        } catch (e) {
            variants = [];
        }

        const sizeContainer = document.getElementById("size-options");
        const colorContainer = document.getElementById("color-options");
        const stockStatusEl = document.getElementById("variant-stock-badge");
        const variantIdInput = document.getElementById("selected-variant-id");
        const qtyInput = document.getElementById("detail-quantity");
        const addBtn = document.getElementById("add-to-bag-btn");

        // Gallery thumbnails
        const mainImg = document.getElementById("main-product-image");
        document.querySelectorAll(".gallery-thumb").forEach((thumb) => {
            thumb.addEventListener("click", () => {
                if (mainImg && thumb.dataset.src) {
                    mainImg.src = thumb.dataset.src;
                }
                document.querySelectorAll(".gallery-thumb").forEach((t) => t.classList.remove("active"));
                thumb.classList.add("active");
            });
        });

        if (!variants.length) {
            if (stockStatusEl) stockStatusEl.textContent = "Currently unavailable";
            if (addBtn) addBtn.disabled = true;
            return;
        }

        const uniqueSizes = [];
        const sizeSeen = new Set();
        const uniqueColors = [];
        const colorSeen = new Set();
        variants.forEach((v) => {
            if (!sizeSeen.has(v.sizeId)) {
                sizeSeen.add(v.sizeId);
                uniqueSizes.push({ id: v.sizeId, name: v.sizeName });
            }
            if (!colorSeen.has(v.colorId)) {
                colorSeen.add(v.colorId);
                uniqueColors.push({ id: v.colorId, name: v.colorName, hex: v.colorHex || "#1C1C1C" });
            }
        });

        const firstInStock = variants.find((v) => v.stockQuantity > 0) || variants[0];
        let selectedSizeId = firstInStock.sizeId;
        let selectedColorId = firstInStock.colorId;

        function renderOptions() {
            if (sizeContainer) {
                sizeContainer.innerHTML = "";
                uniqueSizes.forEach((s) => {
                    const btn = document.createElement("button");
                    btn.type = "button";
                    btn.className = "swatch-btn" + (s.id === selectedSizeId ? " active" : "");
                    btn.textContent = s.name;
                    const anyStockForSize = variants.some((v) => v.sizeId === s.id && v.stockQuantity > 0);
                    if (!anyStockForSize) btn.classList.add("oos");
                    btn.addEventListener("click", () => {
                        selectedSizeId = s.id;
                        const exact = variants.find((v) => v.sizeId === selectedSizeId && v.colorId === selectedColorId);
                        if (!exact) {
                            const fallback = variants.find((v) => v.sizeId === selectedSizeId && v.stockQuantity > 0)
                                || variants.find((v) => v.sizeId === selectedSizeId);
                            if (fallback) selectedColorId = fallback.colorId;
                        }
                        renderOptions();
                        updateSelection();
                    });
                    sizeContainer.appendChild(btn);
                });
            }

            if (colorContainer) {
                colorContainer.innerHTML = "";
                uniqueColors.forEach((c) => {
                    const btn = document.createElement("button");
                    btn.type = "button";
                    btn.className = "color-swatch-btn" + (c.id === selectedColorId ? " active" : "");
                    btn.title = c.name;
                    btn.setAttribute("aria-label", "Color " + c.name);
                    const dot = document.createElement("span");
                    dot.className = "color-dot";
                    dot.style.backgroundColor = c.hex;
                    const text = document.createElement("span");
                    text.textContent = c.name;
                    btn.appendChild(dot);
                    btn.appendChild(text);

                    const match = variants.find((v) => v.sizeId === selectedSizeId && v.colorId === c.id);
                    if (!match || match.stockQuantity <= 0) {
                        btn.classList.add("oos");
                    }
                    btn.addEventListener("click", () => {
                        selectedColorId = c.id;
                        const exact = variants.find((v) => v.sizeId === selectedSizeId && v.colorId === selectedColorId);
                        if (!exact) {
                            const fallback = variants.find((v) => v.colorId === selectedColorId && v.stockQuantity > 0)
                                || variants.find((v) => v.colorId === selectedColorId);
                            if (fallback) selectedSizeId = fallback.sizeId;
                        }
                        renderOptions();
                        updateSelection();
                    });
                    colorContainer.appendChild(btn);
                });
            }
        }

        function updateSelection() {
            const match = variants.find((v) => v.sizeId === selectedSizeId && v.colorId === selectedColorId);
            if (!match) {
                if (variantIdInput) variantIdInput.value = "";
                if (stockStatusEl) {
                    stockStatusEl.textContent = "Combination unavailable";
                    stockStatusEl.className = "stock-badge out";
                }
                if (addBtn) {
                    addBtn.disabled = true;
                    addBtn.textContent = "Unavailable";
                }
                return;
            }

            if (variantIdInput) variantIdInput.value = String(match.variantId);
            root.dataset.activeVariantId = String(match.variantId);
            const stock = Number(match.stockQuantity) || 0;

            if (stock <= 0) {
                if (stockStatusEl) {
                    stockStatusEl.textContent = "Out of Stock";
                    stockStatusEl.className = "stock-badge out";
                }
                if (addBtn) {
                    addBtn.disabled = true;
                    addBtn.textContent = "Out of Stock";
                }
                if (qtyInput) qtyInput.value = "1";
            } else {
                const maxAllowed = Math.min(20, stock);
                if (qtyInput) {
                    qtyInput.max = String(maxAllowed);
                    if (Number(qtyInput.value) > maxAllowed) qtyInput.value = String(maxAllowed);
                    if (Number(qtyInput.value) < 1) qtyInput.value = "1";
                }
                if (stockStatusEl) {
                    stockStatusEl.textContent = stock <= 5
                        ? "Only " + stock + " left in stock!"
                        : "In Stock (" + stock + " available)";
                    stockStatusEl.className = stock <= 5 ? "stock-badge low" : "stock-badge in";
                }
                if (addBtn) {
                    addBtn.disabled = false;
                    addBtn.textContent = "Add to Bag";
                }
            }

            const bisBox = document.getElementById("back-in-stock-box");
            const bisVariantInput = document.getElementById("bis-variant-id");
            if (bisBox) {
                bisBox.style.display = stock <= 0 ? "block" : "none";
            }
            if (bisVariantInput) {
                bisVariantInput.value = String(match.variantId);
            }
        }

        function initBackInStockForm() {
            const bisForm = document.getElementById("back-in-stock-form");
            if (!bisForm || !window.FashionStore) return;
            const { getContextPath, apiFetch, showToast } = window.FashionStore;
            bisForm.addEventListener("submit", async (e) => {
                e.preventDefault();
                const variantId = Number(document.getElementById("bis-variant-id")?.value);
                const email = document.getElementById("bis-email")?.value || "";
                try {
                    const res = await apiFetch(getContextPath() + "/api/stock-alerts", {
                        method: "POST",
                        headers: { "Content-Type": "application/json" },
                        body: JSON.stringify({ variantId, email })
                    });
                    showToast(res.message || "Subscribed to restock alert!", "success");
                } catch (err) {
                    showToast(err.message || "Could not subscribe", "error");
                }
            });
        }

        function initRealtimeListeners() {
            if (!window.FashionRealtime) return;
            const pid = Number(root.dataset.productId);
            window.FashionRealtime.on("STOCK_UPDATE", (payload) => {
                if (Number(payload.productId) !== pid) return;
                const v = variants.find((item) => Number(item.variantId) === Number(payload.variantId));
                if (v) {
                    v.stockQuantity = Number(payload.stockQuantity);
                    renderOptions();
                    updateSelection();
                    if (window.FashionStore && Number(root.dataset.activeVariantId) === Number(payload.variantId)) {
                        window.FashionStore.showToast(
                            v.stockQuantity <= 0
                                ? "This variant just went out of stock!"
                                : "Live stock updated: " + v.stockQuantity + " left",
                            v.stockQuantity <= 0 ? "error" : "success"
                        );
                    }
                }
            });
            window.FashionRealtime.on("PRODUCT_PRESENCE", (payload) => {
                if (Number(payload.productId) !== pid) return;
                const viewersEl = document.getElementById("live-viewers-count");
                if (viewersEl && typeof payload.activeViewers === "number") {
                    viewersEl.textContent = String(Math.max(1, payload.activeViewers));
                }
                const boughtEl = document.getElementById("live-bought-24h");
                if (boughtEl && typeof payload.bought24h === "number") {
                    boughtEl.textContent = String(payload.bought24h);
                }
            });
        }

        renderOptions();
        updateSelection();
        initBackInStockForm();
        initRealtimeListeners();
    });
})();
