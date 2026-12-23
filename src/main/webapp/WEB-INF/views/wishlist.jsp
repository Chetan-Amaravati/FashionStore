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
    <title>My Wishlist — FashionStore</title>

    <link rel="stylesheet" href="${pageContext.request.contextPath}/assets/css/base.css?v=${fn:escapeXml(applicationScope.assetVersion)}" />
    <link rel="stylesheet" href="${pageContext.request.contextPath}/assets/css/navbar.css?v=${fn:escapeXml(applicationScope.assetVersion)}" />
    <link rel="stylesheet" href="${pageContext.request.contextPath}/assets/css/products.css?v=${fn:escapeXml(applicationScope.assetVersion)}" />
    <link rel="stylesheet" href="${pageContext.request.contextPath}/assets/css/footer.css?v=${fn:escapeXml(applicationScope.assetVersion)}" />
</head>
<body data-ctx="${fn:escapeXml(pageContext.request.contextPath)}" data-auth="${not empty sessionScope.user}">

<jsp:include page="/WEB-INF/views/partials/navbar.jsp" />

<main class="container" style="padding:48px 24px 80px;">
    <h2 style="margin-bottom:28px;">Saved Wishlist</h2>

    <c:choose>
        <c:when test="${not empty wishlistItems}">
            <div class="product-grid" style="grid-template-columns:repeat(auto-fill,minmax(250px,1fr));">
                <c:forEach var="w" items="${wishlistItems}">
                    <div class="product-card" style="display:flex;flex-direction:column;">
                        <a href="${pageContext.request.contextPath}${w.seoPath}" class="card-img">
                            <img src="${fn:startsWith(w.imagePath, 'http') ? fn:escapeXml(w.imagePath) : pageContext.request.contextPath.concat(fn:escapeXml(w.imagePath))}"
                                 alt="${fn:escapeXml(w.productName)}"
                                 loading="lazy" decoding="async" />
                        </a>
                        <div class="card-body" style="display:flex;flex-direction:column;flex:1;justify-content:space-between;">
                            <div>
                                <h4>
                                    <a href="${pageContext.request.contextPath}${w.seoPath}">
                                        <c:out value="${w.productName}" />
                                    </a>
                                </h4>
                                <div class="price">₹ <fmt:formatNumber value="${w.currentPrice}" minFractionDigits="2" maxFractionDigits="2" /></div>
                                <c:if test="${w.currentPrice < w.savedPrice}">
                                    <div class="stock-badge in" style="margin-bottom:10px;">Price Dropped!</div>
                                </c:if>
                            </div>
                            <div style="display:flex;gap:8px;flex-wrap:wrap;">
                                <form action="${pageContext.request.contextPath}/cart" method="post" class="js-ajax-cart-form" style="flex:1;">
                                    <input type="hidden" name="_csrf" value="${fn:escapeXml(_csrfToken)}" />
                                    <input type="hidden" name="action" value="add" />
                                    <input type="hidden" name="productId" value="${w.productId}" />
                                    <button type="submit" class="btn btn-gold btn-sm" <c:if test="${w.totalStock <= 0}">disabled</c:if>>
                                        Add to Bag
                                    </button>
                                </form>
                                <form action="${pageContext.request.contextPath}/wishlist" method="post">
                                    <input type="hidden" name="_csrf" value="${fn:escapeXml(_csrfToken)}" />
                                    <input type="hidden" name="action" value="remove" />
                                    <input type="hidden" name="productId" value="${w.productId}" />
                                    <button type="submit" class="btn-remove">Remove</button>
                                </form>
                            </div>
                        </div>
                    </div>
                </c:forEach>
            </div>
        </c:when>
        <c:otherwise>
            <div class="cart-empty">
                <div class="empty-icon">♡</div>
                <h3>Your wishlist is empty</h3>
                <p>Save your favorite styles to track price drops and availability.</p>
                <a href="${pageContext.request.contextPath}/products" class="btn btn-gold">Explore Collection</a>
            </div>
        </c:otherwise>
    </c:choose>
</main>

<jsp:include page="/WEB-INF/views/partials/footer.jsp" />

</body>
</html>
