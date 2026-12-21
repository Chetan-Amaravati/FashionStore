<%@ page contentType="text/html;charset=UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>

<div style="display:flex;justify-content:space-between;align-items:center;flex-wrap:wrap;gap:12px;margin-bottom:20px;">
    <div>
        <h2>Admin Control Center</h2>
        <p style="color:#6b7280;font-size:14px;">
            Signed in as <c:out value="${sessionScope.user.email}" /> · Store Operations &amp; Real-Time Telemetry
        </p>
    </div>
    <nav class="admin-subnav" aria-label="Admin sections">
        <a href="${pageContext.request.contextPath}/admin/dashboard">Live Dashboard</a>
        <a href="${pageContext.request.contextPath}/admin/products">Products &amp; CSV</a>
        <a href="${pageContext.request.contextPath}/admin/catalog">Catalog &amp; Coupons</a>
        <a href="${pageContext.request.contextPath}/admin/orders">Orders &amp; Export</a>
        <a href="${pageContext.request.contextPath}/admin/users">Users</a>
        <a href="${pageContext.request.contextPath}/admin/audit">Audit Log</a>
        <a href="${pageContext.request.contextPath}/products">Storefront →</a>
    </nav>
</div>

<c:if test="${not empty sessionScope.flashSuccess}">
    <div style="margin-bottom:18px;background:#ecfdf5;color:#065f46;padding:12px 16px;border-radius:10px;border:1px solid #a7f3d0;">
        <c:out value="${sessionScope.flashSuccess}" />
    </div>
    <c:remove var="flashSuccess" scope="session" />
</c:if>
<c:if test="${not empty sessionScope.flashError}">
    <div style="margin-bottom:18px;background:#fef2f2;color:#c0392b;padding:12px 16px;border-radius:10px;border:1px solid #fecaca;">
        <c:out value="${sessionScope.flashError}" />
    </div>
    <c:remove var="flashError" scope="session" />
</c:if>
