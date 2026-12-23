<%@ page contentType="text/html;charset=UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="fn" uri="jakarta.tags.functions" %>
<!DOCTYPE html>
<html lang="en">
<head>
    <meta charset="UTF-8" />
    <meta name="viewport" content="width=device-width, initial-scale=1.0" />
    <meta name="csrf-token" content="${fn:escapeXml(_csrfToken)}" />
    <link rel="icon" type="image/svg+xml" href="${pageContext.request.contextPath}/assets/images/favicon.svg" />
    <title>Admin Users — FashionStore</title>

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
        <form action="${pageContext.request.contextPath}/admin/users" method="get" style="display:flex;gap:10px;">
            <input type="text" name="keyword" value="${fn:escapeXml(keyword)}" placeholder="Search users by name, email, or phone..."
                   style="flex:1;padding:9px 12px;border:1px solid var(--border-light);border-radius:8px;" />
            <button type="submit" class="btn btn-gold btn-sm">Search</button>
        </form>
    </div>

    <div class="admin-panel-card">
        <table class="cart-table">
            <thead>
            <tr>
                <th>ID</th>
                <th>Name</th>
                <th>Email</th>
                <th>Role</th>
                <th>Account Status</th>
                <th>Manage Access</th>
            </tr>
            </thead>
            <tbody>
            <c:forEach var="u" items="${users}">
                <tr>
                    <td>#<c:out value="${u.userId}" /></td>
                    <td><strong><c:out value="${u.name}" /></strong></td>
                    <td><c:out value="${u.email}" /></td>
                    <td><span class="status-pill"><c:out value="${u.role}" /></span></td>
                    <td>
                        <span class="stock-badge ${u.enabled ? 'in' : 'out'}">
                            <c:out value="${u.enabled ? 'ENABLED' : 'DISABLED'}" />
                        </span>
                    </td>
                    <td>
                        <form action="${pageContext.request.contextPath}/admin/users" method="post" class="admin-inline-actions">
                            <input type="hidden" name="_csrf" value="${fn:escapeXml(_csrfToken)}" />
                            <input type="hidden" name="userId" value="${u.userId}" />
                            <select name="role" class="admin-status-select">
                                <option value="CUSTOMER" ${u.role == 'CUSTOMER' ? 'selected' : ''}>CUSTOMER</option>
                                <option value="ADMIN" ${u.role == 'ADMIN' ? 'selected' : ''}>ADMIN</option>
                            </select>
                            <select name="enabled" class="admin-status-select">
                                <option value="true" ${u.enabled ? 'selected' : ''}>Enabled</option>
                                <option value="false" ${!u.enabled ? 'selected' : ''}>Disabled</option>
                            </select>
                            <button type="submit" class="btn btn-gold btn-sm">Save</button>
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
