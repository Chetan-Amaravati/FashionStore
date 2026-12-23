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
    <title>Email Verification — FashionStore</title>

    <link rel="stylesheet" href="${pageContext.request.contextPath}/assets/css/base.css?v=${fn:escapeXml(applicationScope.assetVersion)}" />
    <link rel="stylesheet" href="${pageContext.request.contextPath}/assets/css/navbar.css?v=${fn:escapeXml(applicationScope.assetVersion)}" />
    <link rel="stylesheet" href="${pageContext.request.contextPath}/assets/css/auth.css?v=${fn:escapeXml(applicationScope.assetVersion)}" />
</head>
<body data-ctx="${fn:escapeXml(pageContext.request.contextPath)}" data-auth="${not empty sessionScope.user}">

<jsp:include page="/WEB-INF/views/partials/navbar.jsp" />

<section class="auth-page">
    <div class="auth-card" style="text-align:center;">
        <c:choose>
            <c:when test="${verified}">
                <h2>Email Verified</h2>
                <p class="auth-subtitle">Your email address has been confirmed.</p>
                <a href="${pageContext.request.contextPath}/products" class="btn btn-gold">Start Shopping</a>
            </c:when>
            <c:otherwise>
                <h2>Invalid Verification Link</h2>
                <p class="auth-subtitle">This link may have expired or already been used.</p>
                <a href="${pageContext.request.contextPath}/login" class="btn btn-gold">Sign In</a>
            </c:otherwise>
        </c:choose>
    </div>
</section>

</body>
</html>
