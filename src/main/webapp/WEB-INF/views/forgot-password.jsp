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
    <title>Forgot Password — FashionStore</title>

    <link rel="stylesheet" href="${pageContext.request.contextPath}/assets/css/base.css?v=${fn:escapeXml(applicationScope.assetVersion)}" />
    <link rel="stylesheet" href="${pageContext.request.contextPath}/assets/css/navbar.css?v=${fn:escapeXml(applicationScope.assetVersion)}" />
    <link rel="stylesheet" href="${pageContext.request.contextPath}/assets/css/auth.css?v=${fn:escapeXml(applicationScope.assetVersion)}" />
</head>
<body data-ctx="${fn:escapeXml(pageContext.request.contextPath)}" data-auth="${not empty sessionScope.user}">

<jsp:include page="/WEB-INF/views/partials/navbar.jsp" />

<section class="auth-page">
    <div class="auth-card">
        <h2>Reset Password</h2>
        <p class="auth-subtitle">Enter your email address to receive a single-use reset link</p>

        <c:if test="${not empty error}">
            <div class="auth-error"><c:out value="${error}" /></div>
        </c:if>

        <c:if test="${not empty success}">
            <div style="background:#ecfdf5;color:#065f46;padding:12px 16px;border-radius:8px;font-size:14px;margin-bottom:20px;text-align:center;border:1px solid #a7f3d0;">
                <c:out value="${success}" />
            </div>
        </c:if>

        <form action="${pageContext.request.contextPath}/forgot-password" method="post">
            <input type="hidden" name="_csrf" value="${fn:escapeXml(_csrfToken)}" />

            <div class="form-group">
                <label for="email">Email Address</label>
                <input type="email" id="email" name="email" autocomplete="email"
                       placeholder="you@example.com" required />
            </div>

            <button type="submit" class="btn btn-gold">Send Reset Link</button>
        </form>

        <div class="auth-footer">
            Remembered your password?
            <a href="${pageContext.request.contextPath}/login">Back to Sign In</a>
        </div>
    </div>
</section>

</body>
</html>
