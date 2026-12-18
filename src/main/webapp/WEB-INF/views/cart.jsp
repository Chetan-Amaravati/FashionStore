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
    <title>Cart — FashionStore</title>

    <link rel="stylesheet" href="${pageContext.request.contextPath}/assets/css/base.css" />
    <link rel="stylesheet" href="${pageContext.request.contextPath}/assets/css/navbar.css" />
    <link rel="stylesheet" href="${pageContext.request.contextPath}/assets/css/cart.css" />
    <link rel="stylesheet" href="${pageContext.request.contextPath}/assets/css/footer.css" />
</head>
<body>

<jsp:include page="/WEB-INF/views/partials/navbar.jsp" />

<section class="cart-page">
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

        <c:choose>
            <c:when test="${not empty cartItems}">
                <c:set var="total" value="0" />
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
                            <c:set var="subtotal" value="${item.price * item.quantity}" />
                            <c:set var="total" value="${total + subtotal}" />
                            <tr>
                                <td data-label="Product">
                                    <div class="cart-item-info">
                                        <div>
                                            <div class="item-name"><c:out value="${item.productName}" /></div>
                                        </div>
                                    </div>
                                </td>
                                <td data-label="Price" class="cart-price">
                                    ₹ <fmt:formatNumber value="${item.price}" minFractionDigits="2" maxFractionDigits="2" />
                                </td>
                                <td data-label="Quantity">
                                    <span class="cart-qty"><c:out value="${item.quantity}" /></span>
                                </td>
                                <td data-label="Subtotal" class="cart-price">
                                    ₹ <fmt:formatNumber value="${subtotal}" minFractionDigits="2" maxFractionDigits="2" />
                                </td>
                                <td data-label="Action">
                                    <form action="${pageContext.request.contextPath}/cart" method="post" style="display:inline;">
                                        <input type="hidden" name="_csrf" value="${fn:escapeXml(_csrfToken)}" />
                                        <input type="hidden" name="action" value="remove" />
                                        <input type="hidden" name="cartId" value="${item.cartId}" />
                                        <button type="submit" class="btn-remove">Remove</button>
                                    </form>
                                </td>
                            </tr>
                        </c:forEach>
                        </tbody>
                    </table>

                    <div class="cart-summary">
                        <h3>Order Summary</h3>
                        <div class="summary-row total">
                            <span>Total</span>
                            <span class="amount">₹ <fmt:formatNumber value="${total}" minFractionDigits="2" maxFractionDigits="2" /></span>
                        </div>

                        <form action="${pageContext.request.contextPath}/order" method="post">
                            <input type="hidden" name="_csrf" value="${fn:escapeXml(_csrfToken)}" />
                            <input type="hidden" name="action" value="checkout" />
                            <button type="submit" class="btn btn-gold">Proceed to Checkout</button>
                        </form>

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

<jsp:include page="/WEB-INF/views/partials/footer.jsp" />

</body>
</html>
