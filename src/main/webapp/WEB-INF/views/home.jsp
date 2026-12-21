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
    <meta name="description" content="FashionStore - Discover premium fashion, curated collections for men, women, kids and accessories." />
    <title>FashionStore — Discover Your Style</title>

    <link rel="stylesheet" href="${pageContext.request.contextPath}/assets/css/base.css" />
    <link rel="stylesheet" href="${pageContext.request.contextPath}/assets/css/navbar.css" />
    <link rel="stylesheet" href="${pageContext.request.contextPath}/assets/css/home.css" />
    <link rel="stylesheet" href="${pageContext.request.contextPath}/assets/css/footer.css" />
</head>
<body data-ctx="${fn:escapeXml(pageContext.request.contextPath)}" data-auth="${not empty sessionScope.user}">

<jsp:include page="/WEB-INF/views/partials/navbar.jsp" />

<section class="hero">
    <div class="hero-content">
        <h1>Discover Your Style</h1>
        <p>
            Explore curated collections of premium fashion.
            Timeless elegance meets modern design.
        </p>
        <a href="${pageContext.request.contextPath}/products" class="btn btn-gold">Shop Now</a>
    </div>
</section>

<section class="trending">
    <div class="container">
        <div class="section-heading">
            <h2>Trending Collections</h2>
            <p>Explore our curated categories</p>
            <div class="section-divider"></div>
        </div>

        <div class="trending-grid">
            <a href="${pageContext.request.contextPath}/products?category=men" class="trending-card">
                <img src="${pageContext.request.contextPath}/assets/images/men.jpg" alt="Men Collection" />
                <div class="overlay">
                    <h3>Men</h3>
                    <span>Explore Collection →</span>
                </div>
            </a>

            <a href="${pageContext.request.contextPath}/products?category=women" class="trending-card">
                <img src="${pageContext.request.contextPath}/assets/images/women.jpg" alt="Women Collection" />
                <div class="overlay">
                    <h3>Women</h3>
                    <span>Explore Collection →</span>
                </div>
            </a>

            <a href="${pageContext.request.contextPath}/products?category=accessories" class="trending-card">
                <img src="${pageContext.request.contextPath}/assets/images/accessories.jpg" alt="Accessories" />
                <div class="overlay">
                    <h3>Accessories</h3>
                    <span>Explore Collection →</span>
                </div>
            </a>
        </div>
    </div>
</section>

<section class="featured">
    <div class="container">
        <div class="section-heading">
            <h2>Featured Products</h2>
            <p>Handpicked styles just for you</p>
            <div class="section-divider"></div>
        </div>

        <div class="featured-grid">
            <c:forEach var="product" items="${featuredProducts}">
                <div class="product-card" style="display:flex;flex-direction:column;">
                    <a href="${pageContext.request.contextPath}${product.seoPath}" class="card-img">
                        <img src="${pageContext.request.contextPath}/assets/images/${fn:escapeXml(product.imageUrl)}"
                             alt="${fn:escapeXml(product.name)}" />
                    </a>
                    <div class="card-body" style="display:flex;flex-direction:column;flex:1;justify-content:space-between;">
                        <div>
                            <h4>
                                <a href="${pageContext.request.contextPath}${product.seoPath}">
                                    <c:out value="${product.name}" />
                                </a>
                            </h4>
                            <div class="price">₹ <fmt:formatNumber value="${product.price}" minFractionDigits="2" maxFractionDigits="2" /></div>
                        </div>
                        <form action="${pageContext.request.contextPath}/cart" method="post" class="js-ajax-cart-form">
                            <input type="hidden" name="_csrf" value="${fn:escapeXml(_csrfToken)}" />
                            <input type="hidden" name="action" value="add" />
                            <input type="hidden" name="productId" value="${product.productId}" />
                            <button type="submit" class="btn btn-gold btn-sm">Add to Cart</button>
                        </form>
                    </div>
                </div>
            </c:forEach>
        </div>
    </div>
</section>

<section class="newsletter">
    <div class="container">
        <div class="newsletter-box">
            <h2>Stay in Style</h2>
            <p>Browse our latest curated drops and timeless wardrobe staples.</p>
            <a href="${pageContext.request.contextPath}/products" class="btn btn-gold">Explore Collection</a>
        </div>
    </div>
</section>

<jsp:include page="/WEB-INF/views/partials/footer.jsp" />

</body>
</html>
