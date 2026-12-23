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
    <meta property="og:title" content="FashionStore — Discover Your Style" />
    <meta property="og:description" content="Curated contemporary luxury apparel for men, women, kids and accessories." />
    <meta property="og:type" content="website" />
    <meta property="og:image" content="${pageContext.request.contextPath}/assets/images/men.jpg" />
    <link rel="icon" type="image/svg+xml" href="${pageContext.request.contextPath}/assets/images/favicon.svg" />
    <title>FashionStore — Discover Your Style</title>

    <link rel="stylesheet" href="${pageContext.request.contextPath}/assets/css/base.css?v=${fn:escapeXml(applicationScope.assetVersion)}" />
    <link rel="stylesheet" href="${pageContext.request.contextPath}/assets/css/navbar.css?v=${fn:escapeXml(applicationScope.assetVersion)}" />
    <link rel="stylesheet" href="${pageContext.request.contextPath}/assets/css/home.css?v=${fn:escapeXml(applicationScope.assetVersion)}" />
    <link rel="stylesheet" href="${pageContext.request.contextPath}/assets/css/footer.css?v=${fn:escapeXml(applicationScope.assetVersion)}" />
</head>
<body data-ctx="${fn:escapeXml(pageContext.request.contextPath)}" data-auth="${not empty sessionScope.user}">

<jsp:include page="/WEB-INF/views/partials/navbar.jsp" />

<section class="hero" id="main-content" tabindex="-1">
    <div class="hero-content">
        <p class="hero-eyebrow">New season · Curated for you</p>
        <h1>Wear what feels like you.</h1>
        <p>
            Discover considered essentials, statement pieces and everyday classics
            selected for effortless style.
        </p>
        <div class="hero-actions">
            <a href="${pageContext.request.contextPath}/products" class="btn btn-gold">Shop the collection</a>
            <a href="${pageContext.request.contextPath}/products?sort=newest" class="btn btn-hero-secondary">Explore new arrivals</a>
        </div>
    </div>
</section>

<section class="service-strip" aria-label="Store benefits">
    <div class="container service-grid">
        <div class="service-item">
            <span class="service-icon" aria-hidden="true">↗</span>
            <div><strong>Easy returns</strong><small>Simple 30-day returns</small></div>
        </div>
        <div class="service-item">
            <span class="service-icon" aria-hidden="true">◇</span>
            <div><strong>Secure checkout</strong><small>Protected payments</small></div>
        </div>
        <div class="service-item">
            <span class="service-icon" aria-hidden="true">✦</span>
            <div><strong>Curated quality</strong><small>Styles selected with care</small></div>
        </div>
        <div class="service-item">
            <span class="service-icon" aria-hidden="true">⌁</span>
            <div><strong>Fast support</strong><small>Help when you need it</small></div>
        </div>
    </div>
</section>

<section class="trending">
    <div class="container">
        <div class="section-heading">
            <p class="section-kicker">Explore the edit</p>
            <h2>Shop by collection</h2>
            <p>Find the pieces that fit your world</p>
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

            <a href="${pageContext.request.contextPath}/products?category=kids" class="trending-card">
                <img src="${pageContext.request.contextPath}/assets/images/kids-fashion.jpg" alt="Kids Collection" />
                <div class="overlay">
                    <h3>Kids</h3>
                    <span>Explore Collection →</span>
                </div>
            </a>
        </div>
    </div>
</section>

<section class="featured">
    <div class="container">
        <div class="section-heading">
            <p class="section-kicker">Just for you</p>
            <h2>Featured pieces</h2>
            <p>Handpicked styles with an effortless point of view</p>
            <div class="section-divider"></div>
        </div>

        <div class="featured-grid">
            <c:forEach var="product" items="${featuredProducts}">
                <div class="product-card" data-product-id="${product.productId}">
                    <div class="card-img">
                        <a href="${pageContext.request.contextPath}${product.seoPath}" style="display:block;width:100%;height:100%;">
                            <img src="${fn:startsWith(product.imagePath, 'http') ? fn:escapeXml(product.imagePath) : pageContext.request.contextPath.concat(fn:escapeXml(product.imagePath))}"
                                 alt="${fn:escapeXml(product.name)}"
                                 loading="lazy" decoding="async" />
                        </a>
                        <c:set var="isWished" value="${wishlistedIds != null and wishlistedIds.contains(product.productId)}" />
                        <button type="button"
                                class="card-wishlist-btn js-wishlist-toggle ${isWished ? 'active' : ''}"
                                data-product-id="${product.productId}"
                                aria-pressed="${isWished}"
                                title="${isWished ? 'Remove from Wishlist' : 'Save to Wishlist'}"
                                aria-label="Save ${fn:escapeXml(product.name)} to Wishlist">
                            ♥
                        </button>
                    </div>
                    <div class="card-body">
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
                            <button type="submit" class="btn btn-gold btn-sm js-card-quick-add">Add to Cart</button>
                        </form>
                    </div>
                </div>
            </c:forEach>
        </div>
        <div class="featured-action">
            <a href="${pageContext.request.contextPath}/products" class="btn btn-outline">View all products</a>
        </div>
    </div>
</section>

<section class="newsletter">
    <div class="container">
        <div class="newsletter-box">
            <p class="newsletter-kicker">The next chapter</p>
            <h2>Refresh your wardrobe.</h2>
            <p>Browse the latest curated drops and timeless staples.</p>
            <a href="${pageContext.request.contextPath}/products?sort=newest" class="btn btn-gold">Discover new arrivals</a>
        </div>
    </div>
</section>

<jsp:include page="/WEB-INF/views/partials/footer.jsp" />

</body>
</html>
