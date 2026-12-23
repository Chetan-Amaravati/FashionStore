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
    <meta name="description" content="${fn:escapeXml(product.description)}" />
    <meta property="og:title" content="${fn:escapeXml(product.name)} — FashionStore" />
    <meta property="og:description" content="${fn:escapeXml(product.description)}" />
    <meta property="og:type" content="product" />
    <meta property="og:image" content="${fn:startsWith(product.imagePath, 'http') ? fn:escapeXml(product.imagePath) : pageContext.request.contextPath.concat(fn:escapeXml(product.imagePath))}" />
    <link rel="icon" type="image/svg+xml" href="${pageContext.request.contextPath}/assets/images/favicon.svg" />
    <title><c:out value="${product.name}" /> — FashionStore</title>

    <link rel="stylesheet" href="${pageContext.request.contextPath}/assets/css/base.css?v=${fn:escapeXml(applicationScope.assetVersion)}" />
    <link rel="stylesheet" href="${pageContext.request.contextPath}/assets/css/navbar.css?v=${fn:escapeXml(applicationScope.assetVersion)}" />
    <link rel="stylesheet" href="${pageContext.request.contextPath}/assets/css/products.css?v=${fn:escapeXml(applicationScope.assetVersion)}" />
    <link rel="stylesheet" href="${pageContext.request.contextPath}/assets/css/footer.css?v=${fn:escapeXml(applicationScope.assetVersion)}" />
</head>
<body data-ctx="${fn:escapeXml(pageContext.request.contextPath)}" data-auth="${not empty sessionScope.user}">

<jsp:include page="/WEB-INF/views/partials/navbar.jsp" />

<div id="main-content" tabindex="-1">
<main class="container" style="padding:40px 24px 80px;" id="product-detail-root"
      data-product-id="${product.productId}"
      data-base-price="${product.price}"
      data-variants="${fn:escapeXml(variantsJson)}">

    <nav class="breadcrumb-nav" aria-label="Breadcrumb">
        <a href="${pageContext.request.contextPath}/home">Home</a>
        <span>/</span>
        <a href="${pageContext.request.contextPath}/products?category=${fn:escapeXml(product.categorySlug)}">
            <c:out value="${product.categoryName}" />
        </a>
        <span>/</span>
        <strong><c:out value="${product.name}" /></strong>
    </nav>

    <c:if test="${not empty sessionScope.flashSuccess}">
        <div style="margin-bottom:20px;background:#ecfdf5;color:#065f46;padding:12px 16px;border-radius:8px;border:1px solid #a7f3d0;">
            <c:out value="${sessionScope.flashSuccess}" />
        </div>
        <c:remove var="flashSuccess" scope="session" />
    </c:if>
    <c:if test="${not empty sessionScope.flashError}">
        <div style="margin-bottom:20px;background:#fef2f2;color:#c0392b;padding:12px 16px;border-radius:8px;border:1px solid #fecaca;">
            <c:out value="${sessionScope.flashError}" />
        </div>
        <c:remove var="flashError" scope="session" />
    </c:if>

    <div style="display:grid;grid-template-columns:repeat(auto-fit,minmax(320px,1fr));gap:48px;background:#fff;padding:36px;border-radius:20px;box-shadow:var(--shadow-sm);">
        <div>
            <div style="border-radius:14px;overflow:hidden;background:var(--bg-cream);aspect-ratio:3/4;">
                <img id="main-product-image"
                     src="${fn:startsWith(product.imagePath, 'http') ? fn:escapeXml(product.imagePath) : pageContext.request.contextPath.concat(fn:escapeXml(product.imagePath))}"
                     alt="${fn:escapeXml(product.name)}"
                     style="width:100%;height:100%;object-fit:cover;" />
            </div>
            <c:if test="${fn:length(images) > 1}">
                <div style="display:flex;gap:12px;margin-top:14px;">
                    <c:forEach var="img" items="${images}" varStatus="st">
                        <c:set var="resolvedImg" value="${fn:startsWith(img.imagePath, 'http') ? fn:escapeXml(img.imagePath) : pageContext.request.contextPath.concat(fn:escapeXml(img.imagePath))}" />
                        <button type="button"
                                class="gallery-thumb ${st.first ? 'active' : ''}"
                                data-src="${resolvedImg}"
                                style="border:2px solid ${st.first ? 'var(--gold)' : 'transparent'};border-radius:8px;overflow:hidden;width:72px;height:86px;padding:0;cursor:pointer;background:#fff;">
                            <img src="${resolvedImg}"
                                 alt="${fn:escapeXml(img.altText)}"
                                 style="width:100%;height:100%;object-fit:cover;" />
                        </button>
                    </c:forEach>
                </div>
            </c:if>
        </div>

        <div>
            <div style="font-size:13px;text-transform:uppercase;letter-spacing:1.5px;color:var(--gold);font-weight:700;margin-bottom:8px;">
                <c:out value="${product.categoryName}" />
            </div>
            <h1 style="font-size:36px;margin-bottom:12px;"><c:out value="${product.name}" /></h1>

            <div style="display:flex;align-items:center;gap:14px;flex-wrap:wrap;margin-bottom:14px;">
                <span id="product-live-price" style="font-size:28px;font-weight:700;color:var(--gold);font-family:var(--font-heading);">
                    ₹ <fmt:formatNumber value="${not empty activeFlashSale ? activeFlashSale.salePrice : product.price}" minFractionDigits="2" maxFractionDigits="2" />
                </span>
                <span id="product-flash-box"
                      style="display:${not empty activeFlashSale ? 'inline-flex' : 'none'};align-items:center;gap:10px;">
                    <del id="product-original-price" style="color:#9ca3af;font-size:15px;">
                        ₹ <fmt:formatNumber value="${product.price}" minFractionDigits="2" maxFractionDigits="2" />
                    </del>
                    <span id="product-flash-timer" class="flash-countdown"
                          data-ends-at="${not empty activeFlashSale ? activeFlashSale.endsAt.time : ''}">
                        Flash Drop Live
                    </span>
                </span>
                <span id="variant-stock-badge" class="stock-badge in">Checking stock...</span>
            </div>

            <div class="social-proof-row">
                <span class="social-proof-pill">
                    <span class="live-pulse-dot"></span>
                    <span id="live-viewers-count"><c:out value="${activeViewers}" /></span> viewing now
                </span>
                <span class="social-proof-pill">
                    🔥 <span id="live-bought-24h"><c:out value="${bought24h}" /></span> bought in last 24h
                </span>
            </div>

            <c:if test="${product.reviewCount > 0}">
                <div style="margin-bottom:16px;font-size:14px;color:#555;">
                    ★ <fmt:formatNumber value="${product.avgRating}" minFractionDigits="1" maxFractionDigits="1" /> / 5.0
                    (<c:out value="${product.reviewCount}" /> verified reviews)
                </div>
            </c:if>

            <p style="color:#555;margin-bottom:24px;line-height:1.7;">
                <c:out value="${product.description}" />
            </p>

            <div style="margin-bottom:20px;">
                <label style="font-size:12px;font-weight:700;text-transform:uppercase;letter-spacing:1px;color:#666;">Select Size</label>
                <div id="size-options" class="swatch-group"></div>
            </div>

            <div style="margin-bottom:24px;">
                <label style="font-size:12px;font-weight:700;text-transform:uppercase;letter-spacing:1px;color:#666;">Select Color</label>
                <div id="color-options" class="swatch-group"></div>
            </div>

            <form action="${pageContext.request.contextPath}/cart" method="post" class="js-ajax-cart-form"
                  style="display:flex;gap:12px;align-items:center;flex-wrap:wrap;margin-bottom:20px;">
                <input type="hidden" name="_csrf" value="${fn:escapeXml(_csrfToken)}" />
                <input type="hidden" name="action" value="add" />
                <input type="hidden" name="productId" value="${product.productId}" />
                <input type="hidden" name="variantId" id="selected-variant-id" value="" />

                <label for="detail-quantity" style="font-size:13px;font-weight:600;">Qty</label>
                <input type="number" id="detail-quantity" name="quantity" value="1" min="1" max="20"
                       style="width:76px;padding:10px 12px;border:1px solid var(--border-light);border-radius:10px;" />

                <button type="submit" id="add-to-bag-btn" class="btn btn-gold">Add to Bag</button>

                <button type="button"
                        class="wishlist-heart-btn js-wishlist-toggle ${inWishlist ? 'active' : ''}"
                        data-product-id="${product.productId}"
                        aria-pressed="${inWishlist}">
                    ♥ <span class="js-wishlist-label"><c:out value="${inWishlist ? 'Saved in Wishlist' : 'Save to Wishlist'}" /></span>
                </button>
            </form>

            <div id="back-in-stock-box" class="back-in-stock-box" style="display:none;">
                <strong style="font-size:14px;display:block;margin-bottom:6px;">Out of stock? Get notified when it returns</strong>
                <form id="back-in-stock-form" style="display:flex;gap:8px;flex-wrap:wrap;">
                    <input type="hidden" id="bis-variant-id" value="" />
                    <input type="email" id="bis-email"
                           value="${not empty sessionScope.user ? fn:escapeXml(sessionScope.user.email) : ''}"
                           placeholder="you@example.com" required
                           style="flex:1;min-width:190px;padding:8px 12px;border:1px solid var(--border-light);border-radius:8px;" />
                    <button type="submit" class="btn btn-gold btn-sm">Notify Me</button>
                </form>
            </div>
        </div>
    </div>

    <!-- Reviews Section -->
    <section style="margin-top:48px;background:#fff;padding:32px;border-radius:18px;box-shadow:var(--shadow-sm);">
        <h3 style="margin-bottom:20px;">Customer Reviews (<c:out value="${fn:length(reviews)}" />)</h3>

        <c:if test="${canReview}">
            <form action="${pageContext.request.contextPath}/reviews" method="post"
                  style="background:var(--bg-cream);padding:20px;border-radius:12px;margin-bottom:24px;">
                <input type="hidden" name="_csrf" value="${fn:escapeXml(_csrfToken)}" />
                <input type="hidden" name="productId" value="${product.productId}" />
                <h4 style="margin-bottom:12px;font-size:18px;">Write a Verified Buyer Review</h4>
                <div style="display:grid;grid-template-columns:160px 1fr;gap:12px;margin-bottom:12px;">
                    <div>
                        <label for="rating" style="font-size:12px;font-weight:600;display:block;margin-bottom:4px;">Rating</label>
                        <select id="rating" name="rating" style="width:100%;padding:10px;border-radius:8px;border:1px solid var(--border-light);">
                            <option value="5">5 Stars — Exceptional</option>
                            <option value="4">4 Stars — Very Good</option>
                            <option value="3">3 Stars — Good</option>
                            <option value="2">2 Stars — Fair</option>
                            <option value="1">1 Star — Poor</option>
                        </select>
                    </div>
                    <div>
                        <label for="review-title" style="font-size:12px;font-weight:600;display:block;margin-bottom:4px;">Headline</label>
                        <input type="text" id="review-title" name="title" placeholder="Summarize your fit &amp; fabric impression"
                               style="width:100%;padding:10px;border-radius:8px;border:1px solid var(--border-light);" />
                    </div>
                </div>
                <div style="margin-bottom:12px;">
                    <label for="review-comment" style="font-size:12px;font-weight:600;display:block;margin-bottom:4px;">Review</label>
                    <textarea id="review-comment" name="comment" rows="3" required
                              style="width:100%;padding:10px;border-radius:8px;border:1px solid var(--border-light);"></textarea>
                </div>
                <button type="submit" class="btn btn-gold btn-sm">Submit Review</button>
            </form>
        </c:if>

        <c:choose>
            <c:when test="${not empty reviews}">
                <div style="display:grid;gap:16px;">
                    <c:forEach var="rev" items="${reviews}">
                        <div style="border-bottom:1px solid var(--border-light);padding-bottom:14px;">
                            <div style="display:flex;justify-content:space-between;align-items:center;">
                                <strong><c:out value="${rev.title}" /></strong>
                                <span style="color:var(--gold);font-weight:700;">★ <c:out value="${rev.rating}" />/5</span>
                            </div>
                            <div style="font-size:12px;color:#777;margin:4px 0 8px;">
                                By <c:out value="${rev.reviewerName}" />
                                <c:if test="${rev.verifiedPurchase}"> · Verified Purchase</c:if>
                            </div>
                            <p style="color:#444;"><c:out value="${rev.comment}" /></p>
                        </div>
                    </c:forEach>
                </div>
            </c:when>
            <c:otherwise>
                <p style="color:#777;">No reviews yet. Purchase this item to be the first verified reviewer.</p>
            </c:otherwise>
        </c:choose>
    </section>

    <!-- Related Products -->
    <c:if test="${not empty relatedProducts}">
        <section style="margin-top:48px;">
            <h3 style="margin-bottom:20px;">You May Also Like</h3>
            <div class="product-grid" style="grid-template-columns:repeat(auto-fill,minmax(220px,1fr));">
                <c:forEach var="rel" items="${relatedProducts}">
                    <div class="product-card">
                        <a href="${pageContext.request.contextPath}${rel.seoPath}" class="card-img" style="height:240px;">
                            <img src="${fn:startsWith(rel.imagePath, 'http') ? fn:escapeXml(rel.imagePath) : pageContext.request.contextPath.concat(fn:escapeXml(rel.imagePath))}"
                                 alt="${fn:escapeXml(rel.name)}"
                                 loading="lazy" decoding="async" />
                        </a>
                        <div class="card-body">
                            <h4><a href="${pageContext.request.contextPath}${rel.seoPath}"><c:out value="${rel.name}" /></a></h4>
                            <div class="price">₹ <fmt:formatNumber value="${rel.price}" minFractionDigits="2" maxFractionDigits="2" /></div>
                        </div>
                    </div>
                </c:forEach>
            </div>
        </section>
    </c:if>

    <!-- Recently Viewed -->
    <c:if test="${not empty recentlyViewed}">
        <section style="margin-top:40px;">
            <h3 style="margin-bottom:20px;">Recently Viewed</h3>
            <div class="product-grid" style="grid-template-columns:repeat(auto-fill,minmax(220px,1fr));">
                <c:forEach var="rv" items="${recentlyViewed}">
                    <div class="product-card">
                        <a href="${pageContext.request.contextPath}${rv.seoPath}" class="card-img" style="height:220px;">
                            <img src="${fn:startsWith(rv.imagePath, 'http') ? fn:escapeXml(rv.imagePath) : pageContext.request.contextPath.concat(fn:escapeXml(rv.imagePath))}"
                                 alt="${fn:escapeXml(rv.name)}"
                                 loading="lazy" decoding="async" />
                        </a>
                        <div class="card-body">
                            <h4><a href="${pageContext.request.contextPath}${rv.seoPath}"><c:out value="${rv.name}" /></a></h4>
                            <div class="price">₹ <fmt:formatNumber value="${rv.price}" minFractionDigits="2" maxFractionDigits="2" /></div>
                        </div>
                    </div>
                </c:forEach>
            </div>
        </section>
    </c:if>
</main>
</div>

<script src="${pageContext.request.contextPath}/assets/js/product-detail.js?v=${fn:escapeXml(applicationScope.assetVersion)}" defer></script>
<jsp:include page="/WEB-INF/views/partials/footer.jsp" />

</body>
</html>
