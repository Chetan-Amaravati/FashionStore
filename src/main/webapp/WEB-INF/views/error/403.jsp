<%@ page contentType="text/html;charset=UTF-8" %>
<%@ taglib prefix="fn" uri="jakarta.tags.functions" %>
<!DOCTYPE html>
<html lang="en">
<head>
    <meta charset="UTF-8" />
    <meta name="viewport" content="width=device-width, initial-scale=1.0" />
    <meta name="csrf-token" content="${fn:escapeXml(_csrfToken)}" />
    <link rel="icon" type="image/svg+xml" href="${pageContext.request.contextPath}/assets/images/favicon.svg" />
    <title>403 Access Denied — FashionStore</title>
    <link rel="stylesheet" href="${pageContext.request.contextPath}/assets/css/base.css?v=${fn:escapeXml(applicationScope.assetVersion)}" />
    <link rel="stylesheet" href="${pageContext.request.contextPath}/assets/css/navbar.css?v=${fn:escapeXml(applicationScope.assetVersion)}" />
</head>
<body data-ctx="${fn:escapeXml(pageContext.request.contextPath)}" data-auth="${not empty sessionScope.user}">
<jsp:include page="/WEB-INF/views/partials/navbar.jsp" />
<main class="container" style="padding:100px 24px;text-align:center;">
    <h1 style="font-size:64px;color:var(--gold);">403</h1>
    <h2 style="margin:12px 0;">Access Denied</h2>
    <p style="color:#666;margin-bottom:28px;">You do not have permission to access this resource or your security token expired.</p>
    <a href="${pageContext.request.contextPath}/home" class="btn btn-gold">Return Home</a>
</main>
</body>
</html>
