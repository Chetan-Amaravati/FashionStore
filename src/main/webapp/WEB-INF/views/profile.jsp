<%@ page contentType="text/html;charset=UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="fn" uri="jakarta.tags.functions" %>
<!DOCTYPE html>
<html lang="en">
<head>
    <meta charset="UTF-8" />
    <meta name="viewport" content="width=device-width, initial-scale=1.0" />
    <meta name="csrf-token" content="${fn:escapeXml(_csrfToken)}" />
    <title>My Profile — FashionStore</title>

    <link rel="stylesheet" href="${pageContext.request.contextPath}/assets/css/base.css" />
    <link rel="stylesheet" href="${pageContext.request.contextPath}/assets/css/navbar.css" />
    <link rel="stylesheet" href="${pageContext.request.contextPath}/assets/css/profile.css" />
</head>
<body>

<jsp:include page="/WEB-INF/views/partials/navbar.jsp" />

<c:set var="u" value="${not empty profileUser ? profileUser : sessionScope.user}" />

<section class="profile-page">
    <div class="profile-card">
        <c:if test="${not empty sessionScope.flashSuccess}">
            <div style="background:#ecfdf5;color:#065f46;padding:12px 16px;border-radius:8px;font-size:14px;margin-bottom:20px;text-align:center;border:1px solid #a7f3d0;">
                <c:out value="${sessionScope.flashSuccess}" />
            </div>
            <c:remove var="flashSuccess" scope="session" />
        </c:if>

        <div class="profile-header">
            <div class="profile-avatar">
                <c:out value="${fn:toUpperCase(fn:substring(u.name, 0, 1))}" />
            </div>
            <h2><c:out value="${u.name}" /></h2>
            <p>
                <c:choose>
                    <c:when test="${u.admin}">FashionStore Administrator</c:when>
                    <c:otherwise>FashionStore Customer</c:otherwise>
                </c:choose>
                ·
                <c:choose>
                    <c:when test="${u.emailVerified}">
                        <span style="color:#065f46;font-weight:600;">Email Verified</span>
                    </c:when>
                    <c:otherwise>
                        <span style="color:#b45309;font-weight:600;">Email Unverified</span>
                    </c:otherwise>
                </c:choose>
            </p>
            <c:if test="${not u.emailVerified}">
                <form action="${pageContext.request.contextPath}/auth" method="post" style="margin-top:12px;">
                    <input type="hidden" name="_csrf" value="${fn:escapeXml(_csrfToken)}" />
                    <input type="hidden" name="action" value="resend-verification" />
                    <button type="submit" class="btn btn-outline btn-sm">Resend Verification Email</button>
                </form>
            </c:if>
        </div>

        <div class="profile-details">
            <div class="detail-box">
                <span>Name</span>
                <h4><c:out value="${u.name}" /></h4>
            </div>
            <div class="detail-box">
                <span>Email</span>
                <h4><c:out value="${u.email}" /></h4>
            </div>
            <div class="detail-box">
                <span>Phone</span>
                <h4><c:out value="${u.phone}" /></h4>
            </div>
            <div class="detail-box">
                <span>Address</span>
                <h4><c:out value="${u.address}" /></h4>
            </div>
        </div>
    </div>
</section>

</body>
</html>
