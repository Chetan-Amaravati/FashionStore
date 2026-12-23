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
    <title>Admin Orders &amp; Export — FashionStore</title>

    <link rel="stylesheet" href="${pageContext.request.contextPath}/assets/css/base.css?v=${fn:escapeXml(applicationScope.assetVersion)}" />
    <link rel="stylesheet" href="${pageContext.request.contextPath}/assets/css/navbar.css?v=${fn:escapeXml(applicationScope.assetVersion)}" />
    <link rel="stylesheet" href="${pageContext.request.contextPath}/assets/css/cart.css?v=${fn:escapeXml(applicationScope.assetVersion)}" />
</head>
<body data-ctx="${fn:escapeXml(pageContext.request.contextPath)}"
      data-auth="${not empty sessionScope.user}"
      data-admin="${not empty sessionScope.user and sessionScope.user.admin}">

<jsp:include page="/WEB-INF/views/partials/navbar.jsp" />

<main class="container admin-live-page">
    <jsp:include page="/WEB-INF/views/admin/_nav.jsp" />

    <div class="admin-panel-card" style="margin-bottom:20px;">
        <div style="display:flex;justify-content:space-between;align-items:center;flex-wrap:wrap;gap:12px;">
            <form action="${pageContext.request.contextPath}/admin/orders" method="get" style="display:flex;gap:10px;flex-wrap:wrap;flex:1;">
                <input type="text" name="keyword" value="${fn:escapeXml(keyword)}" placeholder="Search Order #, Name, or Phone..."
                       style="min-width:220px;flex:1;padding:9px 12px;border:1px solid var(--border-light);border-radius:8px;" />
                <select name="status" style="padding:9px 12px;border:1px solid var(--border-light);border-radius:8px;">
                    <option value="">All Statuses</option>
                    <c:forEach var="st" items="${fn:split('PLACED,PAID,PACKED,SHIPPED,OUT_FOR_DELIVERY,DELIVERED,CANCELLED,RETURNED', ',')}">
                        <option value="${st}" ${selectedStatus == st ? 'selected' : ''}><c:out value="${st}" /></option>
                    </c:forEach>
                </select>
                <button type="submit" class="btn btn-gold btn-sm">Filter Orders</button>
            </form>

            <a href="${pageContext.request.contextPath}/admin/orders?action=export&amp;status=${fn:escapeXml(selectedStatus)}&amp;keyword=${fn:escapeXml(keyword)}"
               class="btn btn-gold btn-sm">Export Orders CSV</a>
        </div>
    </div>

    <div class="admin-panel-card">
        <table class="cart-table">
            <thead>
            <tr>
                <th>Order #</th>
                <th>Customer</th>
                <th>Payment</th>
                <th>Total</th>
                <th>Status</th>
                <th>Update Status (Live Broadcast)</th>
            </tr>
            </thead>
            <tbody>
            <c:forEach var="ord" items="${orders}">
                <tr>
                    <td data-label="Order #"><strong>#<c:out value="${ord.orderId}" /></strong></td>
                    <td data-label="Customer">
                        <c:out value="${ord.shippingName}" />
                        <div style="font-size:12px;color:#777;"><c:out value="${ord.shippingPhone}" /></div>
                    </td>
                    <td data-label="Payment"><c:out value="${ord.paymentMethod}" /> (<c:out value="${ord.paymentStatus}" />)</td>
                    <td data-label="Total">₹ <fmt:formatNumber value="${ord.totalAmount}" minFractionDigits="2" maxFractionDigits="2" /></td>
                    <td data-label="Status"><span class="status-pill ${fn:escapeXml(ord.orderStatus)}"><c:out value="${ord.orderStatus}" /></span></td>
                    <td data-label="Update">
                        <form action="${pageContext.request.contextPath}/admin/orders" method="post" class="admin-inline-actions" style="flex-wrap:wrap;">
                            <input type="hidden" name="_csrf" value="${fn:escapeXml(_csrfToken)}" />
                            <input type="hidden" name="orderId" value="${ord.orderId}" />
                            <select name="status" class="admin-status-select">
                                <c:forEach var="st" items="${fn:split('PLACED,PAID,PACKED,SHIPPED,OUT_FOR_DELIVERY,DELIVERED,CANCELLED,RETURNED', ',')}">
                                    <option value="${st}" ${ord.orderStatus == st ? 'selected' : ''}><c:out value="${st}" /></option>
                                </c:forEach>
                            </select>
                            <input type="text" name="note" placeholder="Optional tracking note"
                                   style="padding:6px 10px;border:1px solid var(--border-light);border-radius:8px;font-size:12px;" />
                            <button type="submit" class="btn btn-gold btn-sm">Apply</button>
                        </form>
                    </td>
                </tr>
            </c:forEach>
            </tbody>
        </table>
    </div>
</main>

</body>
</html>
