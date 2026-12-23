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
    <meta name="description" content="Browse curated men's, women's, kids' apparel and accessories at FashionStore." />
    <meta property="og:title" content="Shop Curated Collections — FashionStore" />
    <meta property="og:description" content="Filter by category, size, color, price and availability with live inventory." />
    <meta property="og:type" content="website" />
    <link rel="icon" type="image/svg+xml" href="${pageContext.request.contextPath}/assets/images/favicon.svg" />
    <title>Shop — FashionStore</title>

    <link rel="stylesheet" href="${pageContext.request.contextPath}/assets/css/base.css?v=${fn:escapeXml(applicationScope.assetVersion)}" />
    <link rel="stylesheet" href="${pageContext.request.contextPath}/assets/css/navbar.css?v=${fn:escapeXml(applicationScope.assetVersion)}" />
    <link rel="stylesheet" href="${pageContext.request.contextPath}/assets/css/products.css?v=${fn:escapeXml(applicationScope.assetVersion)}" />
    <link rel="stylesheet" href="${pageContext.request.contextPath}/assets/css/footer.css?v=${fn:escapeXml(applicationScope.assetVersion)}" />
</head>
<body data-ctx="${fn:escapeXml(pageContext.request.contextPath)}" data-auth="${not empty sessionScope.user}">

<jsp:include page="/WEB-INF/views/partials/navbar.jsp" />

<section class="products-page" id="main-content" tabindex="-1">
    <div class="container">
        <div class="collection-hero">
            <div class="products-page-title">
                <div class="collection-eyebrow">Atelier Season 2026 · Curated Edit</div>
                <h2>Our Collection</h2>
                <c:if test="${not empty pagedProducts}">
                    <p class="collection-count">
                        Showing <strong><c:out value="${fn:length(productList)}" /></strong> of
                        <strong><c:out value="${pagedProducts.totalItems()}" /></strong> signature pieces
                    </p>
                </c:if>
            </div>

            <nav class="collection-pills" aria-label="Quick category filter">
                <a href="${pageContext.request.contextPath}/products"
                   class="collection-pill ${empty selectedCategory and empty selectedCategoryId ? 'active' : ''}">
                    All Collections
                </a>
                <c:forEach var="cat" items="${categories}">
                    <c:set var="isCatActive"
                           value="${fn:toLowerCase(selectedCategory) eq fn:toLowerCase(cat.categoryName) or fn:toLowerCase(selectedCategory) eq fn:toLowerCase(cat.slug) or selectedCategoryId eq cat.categoryId.toString()}" />
                    <a href="${pageContext.request.contextPath}/products?category=${fn:escapeXml(cat.slug)}"
                       class="collection-pill ${isCatActive ? 'active' : ''}">
                        <c:out value="${cat.categoryName}" />
                    </a>
                </c:forEach>
            </nav>
        </div>

        <c:if test="${not empty filterError}">
            <div style="margin-bottom:20px;background:#fef2f2;color:#c0392b;padding:12px 16px;border-radius:10px;border:1px solid #fecaca;">
                <c:out value="${filterError}" />
            </div>
        </c:if>

        <div class="products-layout">
            <aside class="filter-sidebar">
                <h3>Filters &amp; Sort</h3>
                <form action="${pageContext.request.contextPath}/products" method="get">
                    <div class="filter-group">
                        <label for="keyword">Keyword</label>
                        <input type="text" id="keyword" name="keyword"
                               value="${fn:escapeXml(selectedKeyword)}"
                               placeholder="Search garments, fabrics..." />
                    </div>

                    <div class="filter-group">
                        <label for="category">Category</label>
                        <select name="category" id="category">
                            <option value="">All Categories</option>
                            <c:forEach var="cat" items="${categories}">
                                <option value="${fn:escapeXml(cat.slug)}"
                                        <c:if test="${fn:toLowerCase(selectedCategory) eq fn:toLowerCase(cat.categoryName) or fn:toLowerCase(selectedCategory) eq fn:toLowerCase(cat.slug) or selectedCategoryId eq cat.categoryId.toString()}">selected</c:if>>
                                    <c:out value="${cat.categoryName}" />
                                </option>
                            </c:forEach>
                        </select>
                    </div>

                    <div class="filter-group">
                        <label for="size">Size</label>
                        <select name="size" id="size">
                            <option value="">All Sizes</option>
                            <c:forEach var="sz" items="${sizes}">
                                <option value="${fn:escapeXml(sz.sizeName)}"
                                        <c:if test="${selectedSize eq sz.sizeName}">selected</c:if>>
                                    <c:out value="${sz.sizeName}" />
                                </option>
                            </c:forEach>
                        </select>
                    </div>

                    <div class="filter-group">
                        <label for="color">Color</label>
                        <select name="color" id="color">
                            <option value="">All Colors</option>
                            <c:forEach var="clr" items="${colors}">
                                <option value="${fn:escapeXml(clr.colorName)}"
                                        <c:if test="${selectedColor eq clr.colorName}">selected</c:if>>
                                    <c:out value="${clr.colorName}" />
                                </option>
                            </c:forEach>
                        </select>
                    </div>

                    <div class="filter-group">
                        <label for="sort">Sort By</label>
                        <select name="sort" id="sort">
                            <option value="default" <c:if test="${selectedSort eq 'default'}">selected</c:if>>Featured</option>
                            <option value="newest" <c:if test="${selectedSort eq 'newest'}">selected</c:if>>Newest</option>
                            <option value="price_asc" <c:if test="${selectedSort eq 'price_asc'}">selected</c:if>>Price: Low to High</option>
                            <option value="price_desc" <c:if test="${selectedSort eq 'price_desc'}">selected</c:if>>Price: High to Low</option>
                            <option value="popular" <c:if test="${selectedSort eq 'popular'}">selected</c:if>>Most Popular</option>
                            <option value="rating" <c:if test="${selectedSort eq 'rating'}">selected</c:if>>Highest Rated</option>
                        </select>
                    </div>

                    <div class="filter-group">
                        <label for="minPrice">Price Range (₹)</label>
                        <div class="filter-price-row">
                            <input type="number" id="minPrice" name="minPrice" min="0"
                                   aria-label="Minimum price"
                                   value="${fn:escapeXml(selectedMinPrice)}"
                                   placeholder="Min" />
                            <input type="number" id="maxPrice" name="maxPrice" min="0"
                                   aria-label="Maximum price"
                                   value="${fn:escapeXml(selectedMaxPrice)}"
                                   placeholder="Max" />
                        </div>
                    </div>

                    <div class="filter-group">
                        <div class="filter-check-row">
                            <input type="checkbox" id="inStock" name="inStock" value="true"
                                   <c:if test="${selectedInStock}">checked</c:if> />
                            <label for="inStock">In-Stock Only</label>
                        </div>
                    </div>

                    <button type="submit" class="btn btn-gold btn-sm">Apply Filters</button>
                    <a href="${pageContext.request.contextPath}/products"
                       class="btn btn-outline btn-sm" style="display:block;margin-top:8px;">Reset All</a>
                </form>
            </aside>

            <div>
                <div class="product-grid">
                    <c:choose>
                        <c:when test="${not empty productList}">
                            <c:forEach var="product" items="${productList}">
                                <article class="product-card" data-product-id="${product.productId}">
                                    <div class="card-media">
                                        <a href="${pageContext.request.contextPath}${product.seoPath}" class="card-img">
                                            <img src="${fn:startsWith(product.imagePath, 'http') ? fn:escapeXml(product.imagePath) : pageContext.request.contextPath.concat(fn:escapeXml(product.imagePath))}"
                                                 alt="${fn:escapeXml(product.name)}"
                                                 loading="lazy" decoding="async" />
                                        </a>
                                        <c:choose>
                                            <c:when test="${product.totalStock <= 0}">
                                                <span class="card-badge-stock out js-card-stock-badge">Out of Stock</span>
                                            </c:when>
                                            <c:when test="${product.totalStock <= 5}">
                                                <span class="card-badge-stock low js-card-stock-badge">Only <c:out value="${product.totalStock}" /> left</span>
                                            </c:when>
                                            <c:otherwise>
                                                <span class="card-badge-stock in js-card-stock-badge">In Stock</span>
                                            </c:otherwise>
                                        </c:choose>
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
                                            <div class="card-meta-line">
                                                <span><c:out value="${product.categoryName}" /></span>
                                                <c:if test="${product.reviewCount > 0}">
                                                    <span class="card-rating">
                                                        ★ <fmt:formatNumber value="${product.avgRating}" minFractionDigits="1" maxFractionDigits="1" />
                                                        (<c:out value="${product.reviewCount}" />)
                                                    </span>
                                                </c:if>
                                            </div>
                                            <h4>
                                                <a href="${pageContext.request.contextPath}${product.seoPath}">
                                                    <c:out value="${product.name}" />
                                                </a>
                                            </h4>
                                            <div class="price">₹ <fmt:formatNumber value="${product.price}" minFractionDigits="2" maxFractionDigits="2" /></div>
                                        </div>

                                        <div class="card-actions">
                                            <form action="${pageContext.request.contextPath}/cart" method="post"
                                                  class="js-ajax-cart-form" style="flex:1;">
                                                <input type="hidden" name="_csrf" value="${fn:escapeXml(_csrfToken)}" />
                                                <input type="hidden" name="action" value="add" />
                                                <input type="hidden" name="productId" value="${product.productId}" />
                                                <button type="submit" class="btn btn-dark btn-sm js-card-quick-add" style="width:100%;"
                                                        <c:if test="${product.totalStock <= 0}">disabled</c:if>>
                                                    <c:choose>
                                                        <c:when test="${product.totalStock <= 0}">Sold Out</c:when>
                                                        <c:otherwise>Quick Add</c:otherwise>
                                                    </c:choose>
                                                </button>
                                            </form>
                                            <a href="${pageContext.request.contextPath}${product.seoPath}"
                                               class="btn btn-outline btn-sm" style="width:auto;"
                                               title="Choose size and color">Options</a>
                                        </div>
                                    </div>
                                </article>
                            </c:forEach>
                        </c:when>
                        <c:otherwise>
                            <div class="cart-empty" style="grid-column:1/-1;">
                                <div class="empty-icon">◆</div>
                                <h3>No pieces match these filters</h3>
                                <p>Try clearing a filter or exploring all seasonal collections.</p>
                            </div>
                        </c:otherwise>
                    </c:choose>
                </div>

                <c:if test="${not empty pagedProducts and pagedProducts.totalPages() > 1}">
                    <nav class="pagination-bar" aria-label="Product pagination">
                        <c:forEach var="pNum" begin="1" end="${pagedProducts.totalPages()}">
                            <c:url var="pageUrl" value="/products">
                                <c:param name="page" value="${pNum}" />
                                <c:if test="${not empty selectedKeyword}"><c:param name="keyword" value="${selectedKeyword}" /></c:if>
                                <c:if test="${not empty selectedCategory}"><c:param name="category" value="${selectedCategory}" /></c:if>
                                <c:if test="${not empty selectedSize}"><c:param name="size" value="${selectedSize}" /></c:if>
                                <c:if test="${not empty selectedColor}"><c:param name="color" value="${selectedColor}" /></c:if>
                                <c:if test="${not empty selectedMinPrice}"><c:param name="minPrice" value="${selectedMinPrice}" /></c:if>
                                <c:if test="${not empty selectedMaxPrice}"><c:param name="maxPrice" value="${selectedMaxPrice}" /></c:if>
                                <c:if test="${not empty selectedSort}"><c:param name="sort" value="${selectedSort}" /></c:if>
                                <c:if test="${selectedInStock}"><c:param name="inStock" value="true" /></c:if>
                            </c:url>
                            <a href="${pageUrl}" class="page-link ${pNum eq pagedProducts.page() ? 'active' : ''}">
                                <c:out value="${pNum}" />
                            </a>
                        </c:forEach>
                    </nav>
                </c:if>
            </div>
        </div>
    </div>
</section>

<jsp:include page="/WEB-INF/views/partials/footer.jsp" />

</body>
</html>
