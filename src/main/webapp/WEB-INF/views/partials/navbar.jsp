<%@ page contentType="text/html;charset=UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="fn" uri="jakarta.tags.functions" %>

<nav class="navbar">
    <div class="navbar-logo">
        <a href="${pageContext.request.contextPath}/">
            <span class="logo-icon">◆</span>
            FashionStore
        </a>
    </div>

    <button class="navbar-toggle" type="button" aria-label="Toggle navigation">☰</button>

    <div class="navbar-center">
        <a href="${pageContext.request.contextPath}/home">Home</a>
        <a href="${pageContext.request.contextPath}/products">Shop</a>
        <a href="${pageContext.request.contextPath}/cart">
            Cart
            <span id="nav-cart-count" class="cart-badge"
                  style="display:${not empty sessionScope.cartCount and sessionScope.cartCount > 0 ? 'inline-flex' : 'none'};">
                <c:out value="${not empty sessionScope.cartCount ? sessionScope.cartCount : 0}" />
            </span>
        </a>
        <c:if test="${not empty sessionScope.user}">
            <a href="${pageContext.request.contextPath}/wishlist">Wishlist</a>
            <a href="${pageContext.request.contextPath}/orders">Orders</a>
        </c:if>
        <c:if test="${not empty sessionScope.user and sessionScope.user.admin}">
            <a href="${pageContext.request.contextPath}/admin/dashboard">Admin</a>
        </c:if>
    </div>

    <div class="navbar-right">
        <div class="navbar-search">
            <span class="search-icon" aria-hidden="true">🔍</span>
            <form action="${pageContext.request.contextPath}/products" method="get">
                <input type="text"
                       name="keyword"
                       aria-label="Search products"
                       value="${fn:escapeXml(selectedKeyword)}"
                       placeholder="Search products..." />
            </form>
        </div>

        <a href="${pageContext.request.contextPath}/profile"
           class="profile-icon-link"
           aria-label="Profile">
            <span class="profile-icon">👤</span>
        </a>

        <div class="navbar-auth">
            <c:choose>
                <c:when test="${not empty sessionScope.user}">
                    <form action="${pageContext.request.contextPath}/logout" method="post" style="display:inline;">
                        <input type="hidden" name="_csrf" value="${fn:escapeXml(_csrfToken)}" />
                        <button type="submit" class="btn-nav-gold">Logout</button>
                    </form>
                </c:when>
                <c:otherwise>
                    <a href="${pageContext.request.contextPath}/login">Login</a>
                    <a href="${pageContext.request.contextPath}/register" class="btn-nav-gold">Register</a>
                </c:otherwise>
            </c:choose>
        </div>
    </div>
</nav>
<script src="${pageContext.request.contextPath}/assets/js/store.js" defer></script>
