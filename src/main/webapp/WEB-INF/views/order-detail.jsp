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
    <title>Order #<c:out value="${order.orderId}" /> — FashionStore</title>

    <link rel="stylesheet" href="${pageContext.request.contextPath}/assets/css/base.css?v=${fn:escapeXml(applicationScope.assetVersion)}" />
    <link rel="stylesheet" href="${pageContext.request.contextPath}/assets/css/navbar.css?v=${fn:escapeXml(applicationScope.assetVersion)}" />
    <link rel="stylesheet" href="${pageContext.request.contextPath}/assets/css/cart.css?v=${fn:escapeXml(applicationScope.assetVersion)}" />
    <link rel="stylesheet" href="${pageContext.request.contextPath}/assets/css/footer.css?v=${fn:escapeXml(applicationScope.assetVersion)}" />
</head>
<body data-ctx="${fn:escapeXml(pageContext.request.contextPath)}" data-auth="${not empty sessionScope.user}"
      data-order-id="${order.orderId}">

<jsp:include page="/WEB-INF/views/partials/navbar.jsp" />

<main class="container" style="padding:48px 24px 80px;" id="order-tracking-root" data-order-id="${order.orderId}">
    <nav class="breadcrumb-nav">
        <a href="${pageContext.request.contextPath}/profile">Profile</a>
        <span>/</span>
        <a href="${pageContext.request.contextPath}/orders">Orders</a>
        <span>/</span>
        <strong>Order #<c:out value="${order.orderId}" /></strong>
    </nav>

    <c:if test="${not empty sessionScope.flashSuccess}">
        <div style="margin-bottom:20px;background:#ecfdf5;color:#065f46;padding:12px 16px;border-radius:8px;border:1px solid #a7f3d0;">
            <c:out value="${sessionScope.flashSuccess}" />
        </div>
        <c:remove var="flashSuccess" scope="session" />
    </c:if>
    <c:if test="${not empty sessionScope.flashError}">
        <div style="margin-bottom:20px;background:#fef2f2;color:#c0392b;padding:12px 16px;border-radius:8px;border:1px solid #fecaca;">
            <c:out value="${sessionScope.flashError}" />
        </div>
        <c:remove var="flashError" scope="session" />
    </c:if>

    <div style="display:flex;justify-content:space-between;align-items:center;flex-wrap:wrap;gap:16px;margin-bottom:28px;">
        <div>
            <h2>Order #<c:out value="${order.orderId}" /></h2>
            <p style="color:#777;font-size:14px;">
                Placed on <fmt:formatDate value="${order.createdAt}" pattern="dd MMM yyyy HH:mm" />
                · Status: <span id="live-order-status" class="status-pill ${fn:escapeXml(order.orderStatus)}"><c:out value="${order.orderStatus}" /></span>
            </p>
        </div>
        <div style="display:flex;gap:12px;flex-wrap:wrap;">
            <a href="${pageContext.request.contextPath}/orders/${order.orderId}/invoice" class="btn btn-gold btn-sm">Download Invoice (PDF)</a>
            <c:if test="${order.cancellable}">
                <form action="${pageContext.request.contextPath}/orders/${order.orderId}/cancel" method="post" style="display:inline;">
                    <input type="hidden" name="_csrf" value="${fn:escapeXml(_csrfToken)}" />
                    <input type="hidden" name="reason" value="Cancelled by customer from order details" />
                    <button type="submit" class="btn-remove">Cancel Order</button>
                </form>
            </c:if>
        </div>
    </div>

    <div class="cart-layout">
        <div style="display:grid;gap:24px;">
            <div style="background:#fff;padding:24px;border-radius:14px;border:1px solid var(--border-light);">
                <h3 style="font-size:20px;margin-bottom:16px;">Order Items</h3>
                <table class="cart-table">
                    <thead>
                    <tr>
                        <th>Item</th>
                        <th>Variant</th>
                        <th>Qty</th>
                        <th>Unit Price</th>
                        <th>Line Total</th>
                    </tr>
                    </thead>
                    <tbody>
                    <c:forEach var="item" items="${items}">
                        <tr>
                            <td data-label="Item"><c:out value="${item.productName}" /></td>
                            <td data-label="Variant">
                                <c:out value="${not empty item.sizeName ? item.sizeName : '-'}" /> /
                                <c:out value="${not empty item.colorName ? item.colorName : '-'}" />
                            </td>
                            <td data-label="Qty"><c:out value="${item.quantity}" /></td>
                            <td data-label="Unit Price">₹ <fmt:formatNumber value="${item.price}" minFractionDigits="2" maxFractionDigits="2" /></td>
                            <td data-label="Line Total" class="cart-price">
                                ₹ <fmt:formatNumber value="${item.price * item.quantity}" minFractionDigits="2" maxFractionDigits="2" />
                            </td>
                        </tr>
                    </c:forEach>
                    </tbody>
                </table>
            </div>

            <div style="background:#fff;padding:24px;border-radius:14px;border:1px solid var(--border-light);">
                <h3 style="font-size:20px;margin-bottom:16px;">Order Status Timeline</h3>
                <ul class="timeline-list" id="order-timeline-list">
                    <c:forEach var="h" items="${history}">
                        <li class="timeline-item">
                            <div>
                                <span class="status-pill ${fn:escapeXml(h.status)}"><c:out value="${h.status}" /></span>
                                <span style="font-size:12px;color:#777;margin-left:8px;">
                                    <fmt:formatDate value="${h.createdAt}" pattern="dd MMM yyyy HH:mm:ss" />
                                </span>
                            </div>
                            <div style="font-size:14px;color:#444;margin-top:4px;"><c:out value="${h.note}" /></div>
                        </li>
                    </c:forEach>
                </ul>
            </div>
        </div>

        <aside class="cart-summary">
            <h3>Summary &amp; Delivery</h3>
            <div class="summary-row"><span>Subtotal</span><span>₹ <fmt:formatNumber value="${order.subtotalAmount}" minFractionDigits="2" maxFractionDigits="2" /></span></div>
            <c:if test="${order.discountAmount > 0}">
                <div class="summary-row" style="color:#065f46;"><span>Discount</span><span>-₹ <fmt:formatNumber value="${order.discountAmount}" minFractionDigits="2" maxFractionDigits="2" /></span></div>
            </c:if>
            <div class="summary-row"><span>GST (12%)</span><span>₹ <fmt:formatNumber value="${order.taxAmount}" minFractionDigits="2" maxFractionDigits="2" /></span></div>
            <div class="summary-row"><span>Shipping (<c:out value="${order.shippingMethod}" />)</span><span>₹ <fmt:formatNumber value="${order.shippingAmount}" minFractionDigits="2" maxFractionDigits="2" /></span></div>
            <div class="summary-row total"><span>Total</span><span class="amount">₹ <fmt:formatNumber value="${order.totalAmount}" minFractionDigits="2" maxFractionDigits="2" /></span></div>

            <div style="margin-top:20px;padding-top:16px;border-top:1px solid var(--border-light);font-size:13px;color:#555;">
                <div><strong>Ship To:</strong> <c:out value="${order.shippingName}" /></div>
                <div><c:out value="${order.shippingPhone}" /></div>
                <div><c:out value="${order.shippingAddress}" /></div>
                <div style="margin-top:10px;"><strong>Payment:</strong> <c:out value="${order.paymentMethod}" /> (<c:out value="${order.paymentStatus}" />)</div>
            </div>
        </aside>
    </div>
</main>

<jsp:include page="/WEB-INF/views/partials/footer.jsp" />

</body>
</html>
