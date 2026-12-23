<%@ page contentType="text/html;charset=UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="fmt" uri="jakarta.tags.fmt" %>
<%@ taglib prefix="fn" uri="jakarta.tags.functions" %>
<!DOCTYPE html>
<html lang="en">
<head>
    <meta charset="UTF-8" />
    <meta name="viewport" content="width=device-width, initial-scale=1.0" />
    <meta name="csrf-token" content="${fn:escapeXml(_csrfToken)}" />
    <link rel="icon" type="image/svg+xml" href="${pageContext.request.contextPath}/assets/images/favicon.svg" />
    <title>Checkout — FashionStore</title>

    <link rel="stylesheet" href="${pageContext.request.contextPath}/assets/css/base.css?v=${fn:escapeXml(applicationScope.assetVersion)}" />
    <link rel="stylesheet" href="${pageContext.request.contextPath}/assets/css/navbar.css?v=${fn:escapeXml(applicationScope.assetVersion)}" />
    <link rel="stylesheet" href="${pageContext.request.contextPath}/assets/css/cart.css?v=${fn:escapeXml(applicationScope.assetVersion)}" />
    <link rel="stylesheet" href="${pageContext.request.contextPath}/assets/css/footer.css?v=${fn:escapeXml(applicationScope.assetVersion)}" />
</head>
<body data-ctx="${fn:escapeXml(pageContext.request.contextPath)}" data-auth="${not empty sessionScope.user}">

<jsp:include page="/WEB-INF/views/partials/navbar.jsp" />

<main class="container" style="padding:48px 24px 80px;">
    <h2 style="margin-bottom:28px;">Secure Checkout</h2>

    <c:if test="${not empty error}">
        <div style="margin-bottom:20px;background:#fef2f2;color:#c0392b;padding:12px 16px;border-radius:8px;border:1px solid #fecaca;">
            <c:out value="${error}" />
        </div>
    </c:if>

    <form id="checkout-form" action="${pageContext.request.contextPath}/checkout" method="post">
        <input type="hidden" name="_csrf" value="${fn:escapeXml(_csrfToken)}" />
        <input type="hidden" name="idempotencyKey" value="${fn:escapeXml(idempotencyKey)}" />
        <input type="hidden" name="addressChoice" id="address-choice-hidden" value="${empty addresses ? 'new' : 'saved'}" />

        <div class="cart-layout">
            <div style="display:grid;gap:24px;">
                <!-- 1. Delivery Address -->
                <div style="background:#fff;padding:28px;border-radius:14px;border:1px solid var(--border-light);">
                    <h3 style="font-size:20px;margin-bottom:16px;">1. Delivery Address</h3>

                    <c:forEach var="addr" items="${addresses}" varStatus="st">
                        <label style="display:flex;gap:12px;align-items:flex-start;padding:12px;border:1px solid var(--border-light);border-radius:10px;margin-bottom:10px;cursor:pointer;">
                            <input type="radio" name="addressId" value="${addr.addressId}"
                                   <c:if test="${addr.defaultAddress or st.first}">checked</c:if> />
                            <div>
                                <strong><c:out value="${addr.label}" /></strong> — <c:out value="${addr.recipientName}" /> (<c:out value="${addr.phone}" />)
                                <div style="font-size:13px;color:#666;"><c:out value="${addr.formatFull()}" /></div>
                            </div>
                        </label>
                    </c:forEach>

                    <label style="display:flex;gap:10px;align-items:center;padding:10px 12px;border:1px dashed var(--gold);border-radius:10px;cursor:pointer;">
                        <input type="radio" name="addressId" value="new" <c:if test="${empty addresses}">checked</c:if> />
                        <strong>Deliver to a new address</strong>
                    </label>

                    <div id="new-address-panel" style="margin-top:16px;">
                        <div style="display:grid;grid-template-columns:repeat(auto-fit,minmax(200px,1fr));gap:12px;">
                            <div>
                                <label style="font-size:12px;font-weight:600;">Label</label>
                                <input type="text" name="label" value="Home" style="width:100%;padding:10px;border:1px solid var(--border-light);border-radius:8px;" />
                            </div>
                            <div>
                                <label style="font-size:12px;font-weight:600;">Recipient Name</label>
                                <input type="text" name="recipientName" data-required-when-new="true"
                                       value="${fn:escapeXml(sessionScope.user.name)}"
                                       style="width:100%;padding:10px;border:1px solid var(--border-light);border-radius:8px;" />
                            </div>
                            <div>
                                <label style="font-size:12px;font-weight:600;">Phone</label>
                                <input type="tel" name="phone" data-required-when-new="true"
                                       value="${fn:escapeXml(sessionScope.user.phone)}"
                                       style="width:100%;padding:10px;border:1px solid var(--border-light);border-radius:8px;" />
                            </div>
                        </div>
                        <div style="margin-top:12px;">
                            <label style="font-size:12px;font-weight:600;">Address Line 1</label>
                            <input type="text" name="line1" data-required-when-new="true"
                                   value="${fn:escapeXml(sessionScope.user.address)}"
                                   style="width:100%;padding:10px;border:1px solid var(--border-light);border-radius:8px;" />
                        </div>
                        <div style="display:grid;grid-template-columns:repeat(auto-fit,minmax(160px,1fr));gap:12px;margin-top:12px;">
                            <div>
                                <label style="font-size:12px;font-weight:600;">City</label>
                                <input type="text" name="city" data-required-when-new="true" value="Bengaluru"
                                       style="width:100%;padding:10px;border:1px solid var(--border-light);border-radius:8px;" />
                            </div>
                            <div>
                                <label style="font-size:12px;font-weight:600;">State</label>
                                <input type="text" name="state" data-required-when-new="true" value="Karnataka"
                                       style="width:100%;padding:10px;border:1px solid var(--border-light);border-radius:8px;" />
                            </div>
                            <div>
                                <label style="font-size:12px;font-weight:600;">Postal Code</label>
                                <input type="text" name="postalCode" data-required-when-new="true" value="560001"
                                       style="width:100%;padding:10px;border:1px solid var(--border-light);border-radius:8px;" />
                            </div>
                        </div>
                    </div>
                </div>

                <!-- 2. Shipping Method -->
                <div style="background:#fff;padding:28px;border-radius:14px;border:1px solid var(--border-light);">
                    <h3 style="font-size:20px;margin-bottom:16px;">2. Shipping Method</h3>
                    <label style="display:flex;justify-content:space-between;padding:12px;border:1px solid var(--border-light);border-radius:10px;margin-bottom:10px;cursor:pointer;">
                        <span><input type="radio" name="shippingMethod" value="STANDARD" <c:if test="${shippingMethod ne 'EXPRESS'}">checked</c:if> /> Standard Delivery (3–5 days, free over ₹1,999)</span>
                        <strong>₹ 99.00 / FREE</strong>
                    </label>
                    <label style="display:flex;justify-content:space-between;padding:12px;border:1px solid var(--border-light);border-radius:10px;cursor:pointer;">
                        <span><input type="radio" name="shippingMethod" value="EXPRESS" <c:if test="${shippingMethod eq 'EXPRESS'}">checked</c:if> /> Express Courier (1–2 days)</span>
                        <strong>₹ 249.00</strong>
                    </label>
                </div>

                <!-- 3. Coupon & Payment Method -->
                <div style="background:#fff;padding:28px;border-radius:14px;border:1px solid var(--border-light);">
                    <h3 style="font-size:20px;margin-bottom:16px;">3. Coupon &amp; Payment</h3>

                    <div style="display:flex;gap:10px;margin-bottom:14px;">
                        <input type="text" id="couponCode" name="couponCode"
                               value="${fn:escapeXml(couponCode)}"
                               placeholder="Promo code (try WELCOME10 or FLAT250)"
                               style="flex:1;padding:10px 14px;border:1px solid var(--border-light);border-radius:8px;" />
                        <button type="button" id="apply-coupon-btn" class="btn btn-outline btn-sm">Apply</button>
                    </div>
                    <c:if test="${not empty summary.couponMessage()}">
                        <p style="font-size:13px;color:${not empty summary.appliedCoupon() ? '#065f46' : '#b45309'};margin-bottom:16px;">
                            <c:out value="${summary.couponMessage()}" />
                        </p>
                    </c:if>

                    <label style="display:flex;gap:10px;align-items:center;padding:12px;border:1px solid var(--border-light);border-radius:10px;margin-bottom:10px;cursor:pointer;">
                        <input type="radio" name="paymentMethod" value="COD" checked />
                        <span><strong>Cash on Delivery (COD)</strong> — Pay at your doorstep</span>
                    </label>
                    <label style="display:flex;gap:10px;align-items:center;padding:12px;border:1px solid var(--border-light);border-radius:10px;cursor:pointer;">
                        <input type="radio" name="paymentMethod" value="RAZORPAY" />
                        <span>
                            <strong>Razorpay Online</strong> (UPI, Cards, Netbanking)
                            <c:if test="${not razorpayConfigured}">
                                <small style="color:#888;">(requires RAZORPAY_KEY_ID / SECRET env)</small>
                            </c:if>
                        </span>
                    </label>
                </div>
            </div>

            <!-- Order Summary -->
            <aside class="cart-summary">
                <h3>Order Summary</h3>
                <div style="margin-bottom:16px;max-height:240px;overflow:auto;">
                    <c:forEach var="item" items="${cartItems}">
                        <div class="summary-row" style="font-size:13px;">
                            <span>
                                <c:out value="${item.productName}" /> (<c:out value="${item.sizeName}" />/<c:out value="${item.colorName}" />) × <c:out value="${item.quantity}" />
                            </span>
                            <span>₹ <fmt:formatNumber value="${item.price * item.quantity}" minFractionDigits="2" maxFractionDigits="2" /></span>
                        </div>
                    </c:forEach>
                </div>

                <div class="summary-row">
                    <span>Subtotal</span>
                    <span>₹ <fmt:formatNumber value="${summary.subtotal()}" minFractionDigits="2" maxFractionDigits="2" /></span>
                </div>
                <c:if test="${summary.discount() > 0}">
                    <div class="summary-row" style="color:#065f46;">
                        <span>Discount (<c:out value="${summary.appliedCoupon()}" />)</span>
                        <span>-₹ <fmt:formatNumber value="${summary.discount()}" minFractionDigits="2" maxFractionDigits="2" /></span>
                    </div>
                </c:if>
                <div class="summary-row">
                    <span>GST (12%)</span>
                    <span>₹ <fmt:formatNumber value="${summary.tax()}" minFractionDigits="2" maxFractionDigits="2" /></span>
                </div>
                <div class="summary-row">
                    <span>Shipping</span>
                    <span>
                        <c:choose>
                            <c:when test="${summary.shipping() == 0}">FREE</c:when>
                            <c:otherwise>₹ <fmt:formatNumber value="${summary.shipping()}" minFractionDigits="2" maxFractionDigits="2" /></c:otherwise>
                        </c:choose>
                    </span>
                </div>
                <div class="summary-row total">
                    <span>Total Payable</span>
                    <span class="amount">₹ <fmt:formatNumber value="${summary.total()}" minFractionDigits="2" maxFractionDigits="2" /></span>
                </div>

                <button type="submit" id="place-order-btn" class="btn btn-gold">Place Order</button>
            </aside>
        </div>
    </form>
</main>

<c:if test="${razorpayConfigured}">
    <script src="https://checkout.razorpay.com/v1/checkout.js" defer></script>
</c:if>
<script src="${pageContext.request.contextPath}/assets/js/checkout.js?v=${fn:escapeXml(applicationScope.assetVersion)}" defer></script>
<jsp:include page="/WEB-INF/views/partials/footer.jsp" />

</body>
</html>
