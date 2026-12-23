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
    <title>My Orders — FashionStore</title>

    <link rel="stylesheet" href="${pageContext.request.contextPath}/assets/css/base.css?v=${fn:escapeXml(applicationScope.assetVersion)}" />
    <link rel="stylesheet" href="${pageContext.request.contextPath}/assets/css/navbar.css?v=${fn:escapeXml(applicationScope.assetVersion)}" />
    <link rel="stylesheet" href="${pageContext.request.contextPath}/assets/css/cart.css?v=${fn:escapeXml(applicationScope.assetVersion)}" />
    <link rel="stylesheet" href="${pageContext.request.contextPath}/assets/css/footer.css?v=${fn:escapeXml(applicationScope.assetVersion)}" />
</head>
<body data-ctx="${fn:escapeXml(pageContext.request.contextPath)}" data-auth="${not empty sessionScope.user}">

<jsp:include page="/WEB-INF/views/partials/navbar.jsp" />

<main class="container" style="padding:48px 24px 80px;">
    <h2 style="margin-bottom:28px;">My Orders</h2>

    <c:choose>
        <c:when test="${not empty orders}">
            <table class="cart-table">
                <thead>
                <tr>
                    <th>Order #</th>
                    <th>Date</th>
                    <th>Status</th>
                    <th>Payment</th>
                    <th>Total</th>
                    <th>Actions</th>
                </tr>
                </thead>
                <tbody>
                <c:forEach var="ord" items="${orders}">
                    <tr data-order-id="${ord.orderId}">
                        <td data-label="Order #"><strong>#<c:out value="${ord.orderId}" /></strong></td>
                        <td data-label="Date"><fmt:formatDate value="${ord.createdAt}" pattern="dd MMM yyyy HH:mm" /></td>
                        <td data-label="Status">
                            <span class="status-pill ${fn:escapeXml(ord.orderStatus)}"><c:out value="${ord.orderStatus}" /></span>
                        </td>
                        <td data-label="Payment"><c:out value="${ord.paymentMethod}" /> (<c:out value="${ord.paymentStatus}" />)</td>
                        <td data-label="Total" class="cart-price">
                            ₹ <fmt:formatNumber value="${ord.totalAmount}" minFractionDigits="2" maxFractionDigits="2" />
                        </td>
                        <td data-label="Actions" style="display:flex;gap:8px;flex-wrap:wrap;">
                            <a href="${pageContext.request.contextPath}/orders/${ord.orderId}" class="btn btn-gold btn-sm">Track / View</a>
                            <a href="${pageContext.request.contextPath}/orders/${ord.orderId}/invoice" class="btn btn-outline btn-sm">Invoice PDF</a>
                        </td>
                    </tr>
                </c:forEach>
                </tbody>
            </table>
        </c:when>
        <c:otherwise>
            <div class="cart-empty">
                <div class="empty-icon">📦</div>
                <h3>No orders placed yet</h3>
                <p>Explore our curated fashion collection and place your first order.</p>
                <a href="${pageContext.request.contextPath}/products" class="btn btn-gold">Shop Collection</a>
            </div>
        </c:otherwise>
    </c:choose>
</main>

<jsp:include page="/WEB-INF/views/partials/footer.jsp" />

</body>
</html>
