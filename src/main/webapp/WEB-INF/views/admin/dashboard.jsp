<%@ page contentType="text/html;charset=UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="fn" uri="jakarta.tags.functions" %>
<!DOCTYPE html>
<html lang="en">
<head>
    <meta charset="UTF-8" />
    <meta name="viewport" content="width=device-width, initial-scale=1.0" />
    <meta name="csrf-token" content="${fn:escapeXml(_csrfToken)}" />
    <title>Admin Dashboard — FashionStore</title>

    <link rel="stylesheet" href="${pageContext.request.contextPath}/assets/css/base.css" />
    <link rel="stylesheet" href="${pageContext.request.contextPath}/assets/css/navbar.css" />
    <link rel="stylesheet" href="${pageContext.request.contextPath}/assets/css/profile.css" />
</head>
<body>

<jsp:include page="/WEB-INF/views/partials/navbar.jsp" />

<section class="profile-page">
    <div class="profile-card">
        <div class="profile-header">
            <h2>Admin Control Center</h2>
            <p>Signed in as <c:out value="${sessionScope.user.email}" /> (<c:out value="${sessionScope.user.role}" />)</p>
        </div>
        <div class="profile-details">
            <div class="detail-box">
                <span>Catalog Products</span>
                <h4><c:out value="${productCount}" /></h4>
            </div>
            <div class="detail-box">
                <span>Categories</span>
                <h4><c:out value="${categoryCount}" /></h4>
            </div>
        </div>
    </div>
</section>

</body>
</html>
