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
    <title>Order Success — FashionStore</title>

    <link rel="stylesheet" href="${pageContext.request.contextPath}/assets/css/base.css?v=${fn:escapeXml(applicationScope.assetVersion)}" />
    <link rel="stylesheet" href="${pageContext.request.contextPath}/assets/css/navbar.css?v=${fn:escapeXml(applicationScope.assetVersion)}" />
    <style>
        .success-page { min-height: 80vh; display: flex; align-items: center; justify-content: center; background: var(--bg-cream); padding: 40px 20px; }
        .success-card { background: #fff; padding: 56px 44px; border-radius: 20px; text-align: center; max-width: 540px; width: 100%; box-shadow: var(--shadow-md); }
        .success-icon { font-size: 64px; margin-bottom: 18px; }
        .success-card h1 { font-size: 36px; margin-bottom: 12px; }
        .success-card p { color: #666; margin-bottom: 28px; font-size: 16px; }
    </style>
</head>
<body data-ctx="${fn:escapeXml(pageContext.request.contextPath)}" data-auth="${not empty sessionScope.user}">

<jsp:include page="/WEB-INF/views/partials/navbar.jsp" />

<section class="success-page">
    <div class="success-card">
        <div class="success-icon">✅</div>
        <h1>Order Placed Successfully</h1>
        <p>
            Thank you for shopping with FashionStore.
            <c:if test="${not empty sessionScope.lastOrderId}">
                Your order reference is <strong>#<c:out value="${sessionScope.lastOrderId}" /></strong>.
            </c:if>
        </p>
        <div style="display:flex;gap:12px;justify-content:center;flex-wrap:wrap;">
            <c:if test="${not empty sessionScope.lastOrderId}">
                <a href="${pageContext.request.contextPath}/orders/${sessionScope.lastOrderId}" class="btn btn-gold">
                    Track Order
                </a>
                <a href="${pageContext.request.contextPath}/orders/${sessionScope.lastOrderId}/invoice" class="btn btn-outline">
                    Download Invoice PDF
                </a>
            </c:if>
            <a href="${pageContext.request.contextPath}/products" class="btn btn-dark">Continue Shopping</a>
        </div>
    </div>
</section>

</body>
</html>
