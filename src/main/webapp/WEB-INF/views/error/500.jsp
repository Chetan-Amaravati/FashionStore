<%@ page contentType="text/html;charset=UTF-8" %>
<%@ taglib prefix="fn" uri="jakarta.tags.functions" %>
<!DOCTYPE html>
<html lang="en">
<head>
    <meta charset="UTF-8" />
    <meta name="viewport" content="width=device-width, initial-scale=1.0" />
    <meta name="csrf-token" content="${fn:escapeXml(_csrfToken)}" />
    <title>500 Server Error — FashionStore</title>
    <link rel="stylesheet" href="${pageContext.request.contextPath}/assets/css/base.css" />
    <link rel="stylesheet" href="${pageContext.request.contextPath}/assets/css/navbar.css" />
</head>
<body>
<jsp:include page="/WEB-INF/views/partials/navbar.jsp" />
<main class="container" style="padding:100px 24px;text-align:center;">
    <h1 style="font-size:64px;color:var(--gold);">500</h1>
    <h2 style="margin:12px 0;">Something Went Wrong</h2>
    <p style="color:#666;margin-bottom:28px;">An unexpected server error occurred. Our team has been notified.</p>
    <a href="${pageContext.request.contextPath}/home" class="btn btn-gold">Return Home</a>
</main>
</body>
</html>
