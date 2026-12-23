<%@ page contentType="text/html;charset=UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="fmt" uri="jakarta.tags.fmt" %>
<%@ taglib prefix="fn" uri="jakarta.tags.functions" %>
<!DOCTYPE html>
<html lang="en">
<head>
    <meta charset="UTF-8" />
    <meta name="viewport" content="width=device-width, initial-scale=1.0" />
    <meta name="csrf-token" content="${fn:escapeXml(_csrfToken)}" />
    <link rel="icon" type="image/svg+xml" href="${pageContext.request.contextPath}/assets/images/favicon.svg" />
    <title>Admin Catalog &amp; Coupons — FashionStore</title>

    <link rel="stylesheet" href="${pageContext.request.contextPath}/assets/css/base.css?v=${fn:escapeXml(applicationScope.assetVersion)}" />
    <link rel="stylesheet" href="${pageContext.request.contextPath}/assets/css/navbar.css?v=${fn:escapeXml(applicationScope.assetVersion)}" />
    <link rel="stylesheet" href="${pageContext.request.contextPath}/assets/css/cart.css?v=${fn:escapeXml(applicationScope.assetVersion)}" />
</head>
<body data-ctx="${fn:escapeXml(pageContext.request.contextPath)}"
      data-auth="${not empty sessionScope.user}"
      data-admin="${not empty sessionScope.user and sessionScope.user.admin}">

<jsp:include page="/WEB-INF/views/partials/navbar.jsp" />

<main class="container admin-live-page">
    <jsp:include page="/WEB-INF/views/admin/_nav.jsp" />

    <div class="admin-grid-2">
        <!-- Categories -->
        <div class="admin-panel-card">
            <h3 style="margin-bottom:12px;">Categories</h3>
            <form action="${pageContext.request.contextPath}/admin/catalog" method="post" style="display:flex;gap:8px;margin-bottom:14px;">
                <input type="hidden" name="_csrf" value="${fn:escapeXml(_csrfToken)}" />
                <input type="hidden" name="action" value="create_category" />
                <input type="text" name="categoryName" placeholder="New category name" required
                       style="flex:1;padding:8px 12px;border:1px solid var(--border-light);border-radius:8px;" />
                <button type="submit" class="btn btn-gold btn-sm">Add Category</button>
            </form>
            <table class="cart-table">
                <thead><tr><th>Name</th><th>Slug</th><th>Action</th></tr></thead>
                <tbody>
                <c:forEach var="cat" items="${categories}">
                    <tr>
                        <td><c:out value="${cat.categoryName}" /></td>
                        <td><code><c:out value="${cat.slug}" /></code></td>
                        <td>
                            <form action="${pageContext.request.contextPath}/admin/catalog" method="post" style="display:inline;">
                                <input type="hidden" name="_csrf" value="${fn:escapeXml(_csrfToken)}" />
                                <input type="hidden" name="action" value="delete_category" />
                                <input type="hidden" name="categoryId" value="${cat.categoryId}" />
                                <button type="submit" class="btn-remove">Delete</button>
                            </form>
                        </td>
                    </tr>
                </c:forEach>
                </tbody>
            </table>
        </div>

        <!-- Sizes & Colors -->
        <div style="display:grid;gap:20px;">
            <div class="admin-panel-card">
                <h3 style="margin-bottom:12px;">Sizes</h3>
                <form action="${pageContext.request.contextPath}/admin/catalog" method="post" style="display:flex;gap:8px;margin-bottom:12px;">
                    <input type="hidden" name="_csrf" value="${fn:escapeXml(_csrfToken)}" />
                    <input type="hidden" name="action" value="create_size" />
                    <input type="text" name="sizeName" placeholder="e.g. 3XL" required maxlength="20"
                           style="flex:1;padding:8px 12px;border:1px solid var(--border-light);border-radius:8px;" />
                    <button type="submit" class="btn btn-gold btn-sm">Add Size</button>
                </form>
                <div style="display:flex;gap:8px;flex-wrap:wrap;">
                    <c:forEach var="s" items="${sizes}">
                        <form action="${pageContext.request.contextPath}/admin/catalog" method="post" style="display:inline-flex;align-items:center;gap:4px;background:var(--bg-cream);padding:5px 10px;border-radius:999px;">
                            <input type="hidden" name="_csrf" value="${fn:escapeXml(_csrfToken)}" />
                            <input type="hidden" name="action" value="delete_size" />
                            <input type="hidden" name="sizeId" value="${s.sizeId}" />
                            <strong><c:out value="${s.sizeName}" /></strong>
                            <button type="submit" class="btn-remove" style="padding:1px 6px;">×</button>
                        </form>
                    </c:forEach>
                </div>
            </div>

            <div class="admin-panel-card">
                <h3 style="margin-bottom:12px;">Colors</h3>
                <form action="${pageContext.request.contextPath}/admin/catalog" method="post" style="display:flex;gap:8px;margin-bottom:12px;">
                    <input type="hidden" name="_csrf" value="${fn:escapeXml(_csrfToken)}" />
                    <input type="hidden" name="action" value="create_color" />
                    <input type="text" name="colorName" placeholder="Color name (e.g. Sage)" required
                           style="flex:1;padding:8px 12px;border:1px solid var(--border-light);border-radius:8px;" />
                    <input type="color" name="hexCode" value="#7A9A7E" style="height:38px;width:48px;border:1px solid var(--border-light);border-radius:8px;" />
                    <button type="submit" class="btn btn-gold btn-sm">Add Color</button>
                </form>
                <div style="display:flex;gap:8px;flex-wrap:wrap;">
                    <c:forEach var="col" items="${colors}">
                        <form action="${pageContext.request.contextPath}/admin/catalog" method="post" style="display:inline-flex;align-items:center;gap:6px;background:var(--bg-cream);padding:5px 10px;border-radius:999px;">
                            <input type="hidden" name="_csrf" value="${fn:escapeXml(_csrfToken)}" />
                            <input type="hidden" name="action" value="delete_color" />
                            <input type="hidden" name="colorId" value="${col.colorId}" />
                            <span class="color-dot" style="background-color:${fn:escapeXml(col.hexCode)};"></span>
                            <span><c:out value="${col.colorName}" /></span>
                            <button type="submit" class="btn-remove" style="padding:1px 6px;">×</button>
                        </form>
                    </c:forEach>
                </div>
            </div>
        </div>
    </div>

    <!-- Coupons Management -->
    <div class="admin-panel-card">
        <h3 style="margin-bottom:12px;">Promotional Coupons</h3>
        <form action="${pageContext.request.contextPath}/admin/catalog" method="post"
              style="display:grid;grid-template-columns:repeat(auto-fit,minmax(140px,1fr));gap:10px;margin-bottom:18px;">
            <input type="hidden" name="_csrf" value="${fn:escapeXml(_csrfToken)}" />
            <input type="hidden" name="action" value="create_coupon" />
            <input type="text" name="code" placeholder="Code (e.g. LUXE20)" required
                   style="padding:8px 12px;border:1px solid var(--border-light);border-radius:8px;" />
            <select name="discountType" style="padding:8px 12px;border:1px solid var(--border-light);border-radius:8px;">
                <option value="PERCENT">Percent (%)</option>
                <option value="FIXED">Flat Amount (₹)</option>
            </select>
            <input type="number" step="0.01" min="1" name="discountValue" placeholder="Discount Value" required
                   style="padding:8px 12px;border:1px solid var(--border-light);border-radius:8px;" />
            <input type="number" step="0.01" min="0" name="minOrderAmount" value="0" placeholder="Min Order ₹"
                   style="padding:8px 12px;border:1px solid var(--border-light);border-radius:8px;" />
            <input type="number" step="0.01" min="0" name="maxDiscount" placeholder="Max Cap ₹ (opt)"
                   style="padding:8px 12px;border:1px solid var(--border-light);border-radius:8px;" />
            <input type="number" min="1" name="usageLimit" placeholder="Usage limit (opt)"
                   style="padding:8px 12px;border:1px solid var(--border-light);border-radius:8px;" />
            <button type="submit" class="btn btn-gold btn-sm">Create Coupon</button>
        </form>

        <table class="cart-table">
            <thead><tr><th>Code</th><th>Discount</th><th>Min Order</th><th>Usage</th><th>Status</th><th>Actions</th></tr></thead>
            <tbody>
            <c:forEach var="cp" items="${coupons}">
                <tr>
                    <td><strong><c:out value="${cp.code}" /></strong></td>
                    <td>
                        <c:choose>
                            <c:when test="${cp.discountType == 'PERCENT'}"><fmt:formatNumber value="${cp.discountValue}" maxFractionDigits="0" />%</c:when>
                            <c:otherwise>₹ <fmt:formatNumber value="${cp.discountValue}" minFractionDigits="2" maxFractionDigits="2" /></c:otherwise>
                        </c:choose>
                    </td>
                    <td>₹ <fmt:formatNumber value="${cp.minOrderAmount}" minFractionDigits="0" maxFractionDigits="2" /></td>
                    <td><c:out value="${cp.usedCount}" /> / <c:out value="${not empty cp.usageLimit ? cp.usageLimit : '∞'}" /></td>
                    <td><span class="stock-badge ${cp.active ? 'in' : 'out'}"><c:out value="${cp.active ? 'ACTIVE' : 'DISABLED'}" /></span></td>
                    <td style="display:flex;gap:8px;">
                        <form action="${pageContext.request.contextPath}/admin/catalog" method="post" style="display:inline;">
                            <input type="hidden" name="_csrf" value="${fn:escapeXml(_csrfToken)}" />
                            <input type="hidden" name="action" value="toggle_coupon" />
                            <input type="hidden" name="couponId" value="${cp.couponId}" />
                            <input type="hidden" name="active" value="${!cp.active}" />
                            <button type="submit" class="btn btn-gold btn-sm"><c:out value="${cp.active ? 'Disable' : 'Enable'}" /></button>
                        </form>
                        <form action="${pageContext.request.contextPath}/admin/catalog" method="post" style="display:inline;">
                            <input type="hidden" name="_csrf" value="${fn:escapeXml(_csrfToken)}" />
                            <input type="hidden" name="action" value="delete_coupon" />
                            <input type="hidden" name="couponId" value="${cp.couponId}" />
                            <button type="submit" class="btn-remove">Delete</button>
                        </form>
                    </td>
                </tr>
            </c:forEach>
            </tbody>
        </table>
    </div>
</main>

</body>
</html>
