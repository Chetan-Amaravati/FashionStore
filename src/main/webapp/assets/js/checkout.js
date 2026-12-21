(function () {
    "use strict";

    document.addEventListener("DOMContentLoaded", () => {
        const form = document.getElementById("checkout-form");
        if (!form || !window.FashionStore) return;

        const { getContextPath, apiFetch, showToast } = window.FashionStore;
        const submitBtn = document.getElementById("place-order-btn");
        const shippingRadios = form.querySelectorAll('input[name="shippingMethod"]');
        const applyCouponBtn = document.getElementById("apply-coupon-btn");
        const couponInput = document.getElementById("couponCode");

        function reloadSummary() {
            const selectedShip = form.querySelector('input[name="shippingMethod"]:checked');
            const shipVal = selectedShip ? selectedShip.value : "STANDARD";
            const code = couponInput ? couponInput.value.trim() : "";
            const params = new URLSearchParams();
            params.set("shippingMethod", shipVal);
            if (code) params.set("couponCode", code);
            window.location.href = getContextPath() + "/checkout?" + params.toString();
        }

        shippingRadios.forEach((radio) => {
            radio.addEventListener("change", reloadSummary);
        });
        if (applyCouponBtn) {
            applyCouponBtn.addEventListener("click", reloadSummary);
        }

        // Address toggle when user chooses saved vs new address
        const addressRadios = form.querySelectorAll('input[name="addressId"]');
        const newAddressFields = document.getElementById("new-address-panel");
        const addressChoiceInput = document.getElementById("address-choice-hidden");
        function syncNewAddressVisibility() {
            if (!newAddressFields) return;
            const checked = form.querySelector('input[name="addressId"]:checked');
            const usingNew = !checked || checked.value === "new";
            newAddressFields.style.display = usingNew ? "block" : "none";
            if (addressChoiceInput) addressChoiceInput.value = usingNew ? "new" : "saved";
            newAddressFields.querySelectorAll("[data-required-when-new]").forEach((inp) => {
                inp.required = usingNew;
            });
        }
        addressRadios.forEach((r) => r.addEventListener("change", syncNewAddressVisibility));
        syncNewAddressVisibility();

        form.addEventListener("submit", async (e) => {
            const payMethod = form.querySelector('input[name="paymentMethod"]:checked');
            if (!payMethod || payMethod.value !== "RAZORPAY") {
                if (submitBtn) {
                    submitBtn.disabled = true;
                    submitBtn.textContent = "Processing Order...";
                }
                return;
            }

            e.preventDefault();
            if (submitBtn) {
                submitBtn.disabled = true;
                submitBtn.textContent = "Starting Payment...";
            }

            try {
                const selectedAddr = form.querySelector('input[name="addressId"]:checked');
                const addressIdVal = selectedAddr && selectedAddr.value !== "new" ? Number(selectedAddr.value) : null;
                const payload = {
                    addressId: addressIdVal,
                    recipientName: form.querySelector('[name="recipientName"]') ? form.querySelector('[name="recipientName"]').value : "",
                    phone: form.querySelector('[name="phone"]') ? form.querySelector('[name="phone"]').value : "",
                    shippingAddress: buildInlineAddress(form),
                    shippingMethod: (form.querySelector('input[name="shippingMethod"]:checked') || {}).value || "STANDARD",
                    couponCode: couponInput ? couponInput.value.trim() : "",
                    idempotencyKey: form.querySelector('[name="idempotencyKey"]').value
                };

                const orderRes = await apiFetch(getContextPath() + "/api/payments/razorpay/create-order", {
                    method: "POST",
                    headers: { "Content-Type": "application/json" },
                    body: JSON.stringify(payload)
                });

                if (typeof window.Razorpay !== "function") {
                    throw new Error("Razorpay Checkout script failed to load.");
                }

                const options = {
                    key: orderRes.razorpayKeyId,
                    amount: orderRes.amountPaise,
                    currency: orderRes.currency,
                    name: "FashionStore",
                    description: "Order #" + orderRes.orderId,
                    order_id: orderRes.razorpayOrderId,
                    prefill: {
                        name: orderRes.customerName,
                        email: orderRes.customerEmail,
                        contact: orderRes.customerPhone
                    },
                    handler: async function (rzpResponse) {
                        try {
                            const verifyRes = await apiFetch(getContextPath() + "/api/payments/razorpay/verify", {
                                method: "POST",
                                headers: { "Content-Type": "application/json" },
                                body: JSON.stringify({
                                    orderId: orderRes.orderId,
                                    razorpay_order_id: rzpResponse.razorpay_order_id,
                                    razorpay_payment_id: rzpResponse.razorpay_payment_id,
                                    razorpay_signature: rzpResponse.razorpay_signature
                                })
                            });
                            window.location.href = verifyRes.redirectUrl || (getContextPath() + "/order-success");
                        } catch (verifyErr) {
                            showToast(verifyErr.message || "Payment verification failed", "error");
                            if (submitBtn) {
                                submitBtn.disabled = false;
                                submitBtn.textContent = "Place Order";
                            }
                        }
                    },
                    modal: {
                        ondismiss: function () {
                            showToast("Payment cancelled. You can retry from your order page.", "error");
                            window.location.href = getContextPath() + "/orders/" + orderRes.orderId;
                        }
                    }
                };
                const rzp = new window.Razorpay(options);
                rzp.open();
            } catch (err) {
                showToast(err.message || "Unable to initiate Razorpay payment", "error");
                if (submitBtn) {
                    submitBtn.disabled = false;
                    submitBtn.textContent = "Place Order";
                }
            }
        });

        function buildInlineAddress(f) {
            const parts = ["line1", "line2", "city", "state", "postalCode"]
                .map((n) => (f.querySelector('[name="' + n + '"]') ? f.querySelector('[name="' + n + '"]').value.trim() : ""))
                .filter(Boolean);
            return parts.join(", ");
        }
    });
})();
