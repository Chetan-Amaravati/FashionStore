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
    <title>Admin Audit Log — FashionStore</title>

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
        <form action="${pageContext.request.contextPath}/admin/audit" method="get" style="display:flex;gap:10px;align-items:center;">
            <label for="entityType" style="font-size:13px;font-weight:700;">Filter Entity:</label>
            <select id="entityType" name="entityType" style="padding:8px 12px;border:1px solid var(--border-light);border-radius:8px;">
                <option value="">All Entities</option>
                <c:forEach var="et" items="${fn:split('PRODUCT,VARIANT,CATEGORY,SIZE,COLOR,COUPON,ORDER,USER,FLASH_SALE', ',')}">
                    <option value="${et}" ${selectedEntityType == et ? 'selected' : ''}><c:out value="${et}" /></option>
                </c:forEach>
            </select>
            <button type="submit" class="btn btn-gold btn-sm">Apply</button>
        </form>
    </div>

    <div class="admin-panel-card">
        <table class="cart-table">
            <thead>
            <tr>
                <th>Time</th>
                <th>Admin</th>
                <th>Action</th>
                <th>Entity</th>
                <th>Details</th>
                <th>IP Address</th>
            </tr>
            </thead>
            <tbody>
            <c:forEach var="log" items="${auditLogs}">
                <tr>
                    <td><fmt:formatDate value="${log.createdAt}" pattern="dd MMM yyyy HH:mm:ss" /></td>
                    <td><c:out value="${log.adminEmail}" /></td>
                    <td><strong><c:out value="${log.action}" /></strong></td>
                    <td><c:out value="${log.entityType}" /> #<c:out value="${log.entityId}" /></td>
                    <td><c:out value="${log.details}" /></td>
                    <td><code><c:out value="${log.ipAddress}" /></code></td>
                </tr>
            </c:forEach>
            </tbody>
        </table>
    </div>
</main>

</body>
</html>
