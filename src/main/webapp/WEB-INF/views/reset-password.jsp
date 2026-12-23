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
    <title>Set New Password — FashionStore</title>

    <link rel="stylesheet" href="${pageContext.request.contextPath}/assets/css/base.css?v=${fn:escapeXml(applicationScope.assetVersion)}" />
    <link rel="stylesheet" href="${pageContext.request.contextPath}/assets/css/navbar.css?v=${fn:escapeXml(applicationScope.assetVersion)}" />
    <link rel="stylesheet" href="${pageContext.request.contextPath}/assets/css/auth.css?v=${fn:escapeXml(applicationScope.assetVersion)}" />
</head>
<body data-ctx="${fn:escapeXml(pageContext.request.contextPath)}" data-auth="${not empty sessionScope.user}">

<jsp:include page="/WEB-INF/views/partials/navbar.jsp" />

<section class="auth-page">
    <div class="auth-card">
        <h2>Set New Password</h2>
        <p class="auth-subtitle">Choose a strong password for your account</p>

        <c:if test="${not empty error}">
            <div class="auth-error"><c:out value="${error}" /></div>
        </c:if>

        <c:choose>
            <c:when test="${tokenValid}">
                <form action="${pageContext.request.contextPath}/reset-password" method="post">
                    <input type="hidden" name="_csrf" value="${fn:escapeXml(_csrfToken)}" />
                    <input type="hidden" name="token" value="${fn:escapeXml(token)}" />

                    <div class="form-group">
                        <label for="password">New Password (min 8 chars, upper, lower &amp; digit)</label>
                        <input type="password" id="password" name="password" autocomplete="new-password"
                               minlength="8" required />
                    </div>

                    <div class="form-group">
                        <label for="confirmPassword">Confirm New Password</label>
                        <input type="password" id="confirmPassword" name="confirmPassword" autocomplete="new-password"
                               minlength="8" required />
                    </div>

                    <button type="submit" class="btn btn-gold">Update Password</button>
                </form>
            </c:when>
            <c:otherwise>
                <div style="text-align:center;">
                    <a href="${pageContext.request.contextPath}/forgot-password" class="btn btn-gold">Request New Link</a>
                </div>
            </c:otherwise>
        </c:choose>
    </div>
</section>

</body>
</html>
