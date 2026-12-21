<%@ page contentType="text/html;charset=UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="fn" uri="jakarta.tags.functions" %>

<a href="#main-content" class="skip-link">Skip to main content</a>

<span id="fs-realtime-meta" hidden
      data-ctx="${fn:escapeXml(pageContext.request.contextPath)}"
      data-auth="${not empty sessionScope.user}"
      data-admin="${not empty sessionScope.user and sessionScope.user.admin}"
      data-user-id="${not empty sessionScope.user ? sessionScope.user.userId : ''}"></span>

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
                       id="navbar-search-input"
                       name="keyword"
                       autocomplete="off"
                       aria-label="Search products"
                       value="${fn:escapeXml(selectedKeyword)}"
                       placeholder="Search products..." />
            </form>
            <div id="search-suggest-dropdown" class="search-suggest-dropdown" role="listbox" aria-label="Search suggestions"></div>
        </div>

        <span id="rt-status-indicator" class="rt-status-pill" title="Real-time connection status">Live</span>

        <button type="button"
                id="theme-toggle-btn"
                class="theme-toggle-btn"
                aria-label="Toggle dark mode"
                aria-pressed="false"
                title="Switch to dark mode">🌙</button>

        <c:if test="${not empty sessionScope.user}">
            <div class="notif-wrapper">
                <button type="button"
                        id="notif-bell-btn"
                        class="notif-btn"
                        aria-label="Notifications"
                        aria-expanded="false">
                    🔔
                    <span id="notif-unread-badge" class="notif-badge" style="display:none;">0</span>
                </button>
                <div id="notif-dropdown" class="notif-dropdown">
                    <div class="notif-dropdown-header">
                        <span>Notifications</span>
                        <button type="button" id="notif-read-all-btn" class="notif-read-all">Mark all read</button>
                    </div>
                    <div id="notif-list" class="notif-list">
                        <div class="notif-empty">Loading updates...</div>
                    </div>
                </div>
            </div>
        </c:if>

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

<div id="flash-sale-banner" class="flash-sale-banner" style="display:none;">
    <span>⚡ <strong id="flash-sale-title">Flash Sale</strong></span>
    <span id="flash-sale-countdown" class="flash-countdown">00:00:00</span>
    <a id="flash-sale-link" class="flash-sale-link" href="${pageContext.request.contextPath}/products">Shop Drop →</a>
</div>

<script src="${pageContext.request.contextPath}/assets/js/store.js?v=${fn:escapeXml(applicationScope.assetVersion)}" defer></script>
<script src="${pageContext.request.contextPath}/assets/js/realtime.js?v=${fn:escapeXml(applicationScope.assetVersion)}" defer></script>

<c:if test="${empty sessionScope.user or not sessionScope.user.admin}">
    <jsp:include page="/WEB-INF/views/partials/chat-widget.jsp" />
</c:if>
