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
    <title>Shopping Cart — FashionStore</title>

    <link rel="stylesheet" href="${pageContext.request.contextPath}/assets/css/base.css?v=${fn:escapeXml(applicationScope.assetVersion)}" />
    <link rel="stylesheet" href="${pageContext.request.contextPath}/assets/css/navbar.css?v=${fn:escapeXml(applicationScope.assetVersion)}" />
    <link rel="stylesheet" href="${pageContext.request.contextPath}/assets/css/cart.css?v=${fn:escapeXml(applicationScope.assetVersion)}" />
    <link rel="stylesheet" href="${pageContext.request.contextPath}/assets/css/footer.css?v=${fn:escapeXml(applicationScope.assetVersion)}" />
</head>
<body data-ctx="${fn:escapeXml(pageContext.request.contextPath)}" data-auth="${not empty sessionScope.user}">

<jsp:include page="/WEB-INF/views/partials/navbar.jsp" />

<section class="cart-page" id="cart-page-root">
    <div class="container">
        <div class="cart-page-title">
            <h2>Shopping Cart</h2>
        </div>

        <c:if test="${not empty sessionScope.flashError}">
            <div style="margin-bottom:20px;background:#fef2f2;color:#c0392b;padding:12px 16px;border-radius:8px;border:1px solid #fecaca;">
                <c:out value="${sessionScope.flashError}" />
            </div>
            <c:remove var="flashError" scope="session" />
        </c:if>

        <div id="cart-live-warning"
             style="display:none;margin-bottom:20px;background:#fef3c7;color:#92400e;padding:12px 16px;border-radius:8px;border:1px solid #fde68a;"></div>

        <c:choose>
            <c:when test="${not empty cartItems}">
                <div class="cart-layout">
                    <table class="cart-table">
                        <thead>
                        <tr>
                            <th>Product</th>
                            <th>Price</th>
                            <th>Quantity</th>
                            <th>Subtotal</th>
                            <th>Action</th>
                        </tr>
                        </thead>
                        <tbody>
                        <c:forEach var="item" items="${cartItems}">
                            <tr data-cart-id="${item.cartId}" data-variant-id="${item.variantId}">
                                <td data-label="Product">
                                    <div class="cart-item-info">
                                        <img src="${fn:startsWith(item.imagePath, 'http') ? fn:escapeXml(item.imagePath) : pageContext.request.contextPath.concat(fn:escapeXml(item.imagePath))}"
                                             alt="${fn:escapeXml(item.productName)}" />
                                        <div>
                                            <div class="item-name">
                                                <a href="${pageContext.request.contextPath}/product/${item.productId}-${fn:escapeXml(item.productSlug)}">
                                                    <c:out value="${item.productName}" />
                                                </a>
                                            </div>
                                            <div class="item-size">
                                                Size: <strong><c:out value="${item.sizeName}" /></strong> ·
                                                Color: <strong><c:out value="${item.colorName}" /></strong>
                                            </div>
                                            <c:if test="${item.availableStock < item.quantity}">
                                                <div class="stock-badge out" style="margin-top:4px;">
                                                    Only <c:out value="${item.availableStock}" /> left in stock
                                                </div>
                                            </c:if>
                                        </div>
                                    </div>
                                </td>
                                <td data-label="Price" class="cart-price">
                                    ₹ <fmt:formatNumber value="${item.price}" minFractionDigits="2" maxFractionDigits="2" />
                                </td>
                                <td data-label="Quantity">
                                    <div class="qty-stepper">
                                        <button type="button" class="js-qty-dec" aria-label="Decrease quantity">−</button>
                                        <span class="js-qty-value"><c:out value="${item.quantity}" /></span>
                                        <button type="button" class="js-qty-inc" aria-label="Increase quantity"
                                                <c:if test="${item.quantity >= item.availableStock or item.quantity >= 20}">disabled</c:if>>+</button>
                                    </div>
                                </td>
                                <td data-label="Subtotal" class="cart-price js-line-subtotal">
                                    ₹ <fmt:formatNumber value="${item.price * item.quantity}" minFractionDigits="2" maxFractionDigits="2" />
                                </td>
                                <td data-label="Action">
                                    <form action="${pageContext.request.contextPath}/cart" method="post" style="display:inline;">
                                        <input type="hidden" name="_csrf" value="${fn:escapeXml(_csrfToken)}" />
                                        <input type="hidden" name="action" value="remove" />
                                        <input type="hidden" name="cartId" value="${item.cartId}" />
                                        <button type="submit" class="btn-remove js-remove-item">Remove</button>
                                    </form>
                                </td>
                            </tr>
                        </c:forEach>
                        </tbody>
                    </table>

                    <div class="cart-summary">
                        <h3>Order Summary</h3>
                        <div class="summary-row">
                            <span>Subtotal</span>
                            <span id="summary-subtotal">₹ <fmt:formatNumber value="${summary.subtotal()}" minFractionDigits="2" maxFractionDigits="2" /></span>
                        </div>
                        <div class="summary-row">
                            <span>Estimated GST (12%)</span>
                            <span id="summary-tax">₹ <fmt:formatNumber value="${summary.tax()}" minFractionDigits="2" maxFractionDigits="2" /></span>
                        </div>
                        <div class="summary-row">
                            <span>Standard Shipping</span>
                            <span id="summary-shipping">
                                <c:choose>
                                    <c:when test="${summary.shipping() == 0}">FREE</c:when>
                                    <c:otherwise>₹ <fmt:formatNumber value="${summary.shipping()}" minFractionDigits="2" maxFractionDigits="2" /></c:otherwise>
                                </c:choose>
                            </span>
                        </div>
                        <div class="summary-row total">
                            <span>Estimated Total</span>
                            <span class="amount" id="summary-total">
                                ₹ <fmt:formatNumber value="${summary.total()}" minFractionDigits="2" maxFractionDigits="2" />
                            </span>
                        </div>

                        <a href="${pageContext.request.contextPath}/checkout" class="btn btn-gold">
                            Proceed to Checkout
                        </a>

                        <a href="${pageContext.request.contextPath}/products"
                           class="btn btn-outline btn-sm mt-2"
                           style="display:block; text-align:center; margin-top:15px;">
                            Continue Shopping
                        </a>
                    </div>
                </div>
            </c:when>
            <c:otherwise>
                <div class="cart-empty">
                    <div class="empty-icon">🛒</div>
                    <h3>Your cart is empty</h3>
                    <p>Looks like you haven't added anything to your cart yet.</p>
                    <a href="${pageContext.request.contextPath}/products" class="btn btn-gold">Start Shopping</a>
                </div>
            </c:otherwise>
        </c:choose>
    </div>
</section>

<script src="${pageContext.request.contextPath}/assets/js/cart.js?v=${fn:escapeXml(applicationScope.assetVersion)}" defer></script>
<jsp:include page="/WEB-INF/views/partials/footer.jsp" />

</body>
</html>
