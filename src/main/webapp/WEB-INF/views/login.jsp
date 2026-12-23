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
    <title>Login — FashionStore</title>

    <link rel="stylesheet" href="${pageContext.request.contextPath}/assets/css/base.css?v=${fn:escapeXml(applicationScope.assetVersion)}" />
    <link rel="stylesheet" href="${pageContext.request.contextPath}/assets/css/navbar.css?v=${fn:escapeXml(applicationScope.assetVersion)}" />
    <link rel="stylesheet" href="${pageContext.request.contextPath}/assets/css/auth.css?v=${fn:escapeXml(applicationScope.assetVersion)}" />
</head>
<body data-ctx="${fn:escapeXml(pageContext.request.contextPath)}" data-auth="${not empty sessionScope.user}">

<jsp:include page="/WEB-INF/views/partials/navbar.jsp" />

<section class="auth-page">
    <div class="auth-card">
        <h2>Welcome Back</h2>
        <p class="auth-subtitle">Sign in to your account</p>

        <c:if test="${not empty sessionScope.flashSuccess}">
            <div style="background:#ecfdf5;color:#065f46;padding:12px 16px;border-radius:8px;font-size:14px;margin-bottom:20px;text-align:center;border:1px solid #a7f3d0;">
                <c:out value="${sessionScope.flashSuccess}" />
            </div>
            <c:remove var="flashSuccess" scope="session" />
        </c:if>

        <c:if test="${empty sessionScope.flashSuccess and param.registered eq '1'}">
            <div class="auth-success" style="background:#ecfdf5;color:#065f46;padding:12px 16px;border-radius:8px;font-size:14px;margin-bottom:20px;text-align:center;border:1px solid #a7f3d0;">
                Account created! Please sign in to continue.
            </div>
        </c:if>

        <c:if test="${not empty error}">
            <div class="auth-error"><c:out value="${error}" /></div>
        </c:if>

        <form action="${pageContext.request.contextPath}/auth" method="post">
            <input type="hidden" name="_csrf" value="${fn:escapeXml(_csrfToken)}" />
            <input type="hidden" name="action" value="login" />
            <c:if test="${not empty next or not empty param.next}">
                <input type="hidden" name="next" value="${fn:escapeXml(not empty next ? next : param.next)}" />
            </c:if>

            <div class="form-group">
                <label for="email">Email</label>
                <input type="email" id="email" name="email" autocomplete="email"
                       value="${fn:escapeXml(prevEmail)}"
                       placeholder="you@example.com" required />
            </div>

            <div class="form-group">
                <label for="password">Password</label>
                <input type="password" id="password" name="password" autocomplete="current-password"
                       placeholder="Enter your password" required />
            </div>

            <div style="text-align:right;margin-bottom:14px;font-size:13px;">
                <a href="${pageContext.request.contextPath}/forgot-password" style="color:var(--gold);font-weight:600;">
                    Forgot password?
                </a>
            </div>

            <button type="submit" class="btn btn-gold">Sign In</button>
        </form>

        <div class="auth-footer">
            Don't have an account?
            <a href="${pageContext.request.contextPath}/register">Create one</a>
        </div>
    </div>
</section>

</body>
</html>
