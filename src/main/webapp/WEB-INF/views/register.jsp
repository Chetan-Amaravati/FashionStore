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
    <title>Register — FashionStore</title>

    <link rel="stylesheet" href="${pageContext.request.contextPath}/assets/css/base.css?v=${fn:escapeXml(applicationScope.assetVersion)}" />
    <link rel="stylesheet" href="${pageContext.request.contextPath}/assets/css/navbar.css?v=${fn:escapeXml(applicationScope.assetVersion)}" />
    <link rel="stylesheet" href="${pageContext.request.contextPath}/assets/css/auth.css?v=${fn:escapeXml(applicationScope.assetVersion)}" />
</head>
<body data-ctx="${fn:escapeXml(pageContext.request.contextPath)}" data-auth="${not empty sessionScope.user}">

<jsp:include page="/WEB-INF/views/partials/navbar.jsp" />

<section class="auth-page">
    <div class="auth-card">
        <h2>Create Account</h2>
        <p class="auth-subtitle">Join FashionStore today</p>

        <c:if test="${not empty error}">
            <div class="auth-error"><c:out value="${error}" /></div>
        </c:if>

        <form action="${pageContext.request.contextPath}/auth" method="post">
            <input type="hidden" name="_csrf" value="${fn:escapeXml(_csrfToken)}" />
            <input type="hidden" name="action" value="register" />

            <div class="form-group">
                <label for="name">Full Name</label>
                <input type="text" id="name" name="name" autocomplete="name"
                       value="${fn:escapeXml(prevName)}"
                       placeholder="John Doe" required />
            </div>

            <div class="form-group">
                <label for="email">Email</label>
                <input type="email" id="email" name="email" autocomplete="email"
                       value="${fn:escapeXml(prevEmail)}"
                       placeholder="you@example.com" required />
            </div>

            <div class="form-group">
                <label for="phone">Phone</label>
                <input type="tel" id="phone" name="phone" autocomplete="tel"
                       value="${fn:escapeXml(prevPhone)}"
                       placeholder="+91 9876543210" />
            </div>

            <div class="form-group">
                <label for="address">Address</label>
                <input type="text" id="address" name="address" autocomplete="street-address"
                       value="${fn:escapeXml(prevAddress)}"
                       placeholder="Enter your address" required />
            </div>

            <div class="form-group">
                <label for="password">Password (min 8 chars, upper, lower &amp; digit)</label>
                <input type="password" id="password" name="password" autocomplete="new-password"
                       minlength="8"
                       placeholder="Create a strong password" required />
            </div>

            <button type="submit" class="btn btn-gold">Create Account</button>
        </form>

        <div class="auth-footer">
            Already have an account?
            <a href="${pageContext.request.contextPath}/login">Sign in</a>
        </div>
    </div>
</section>

</body>
</html>
