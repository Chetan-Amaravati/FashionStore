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
    <title>Shop — FashionStore</title>

    <link rel="stylesheet" href="${pageContext.request.contextPath}/assets/css/base.css" />
    <link rel="stylesheet" href="${pageContext.request.contextPath}/assets/css/navbar.css" />
    <link rel="stylesheet" href="${pageContext.request.contextPath}/assets/css/products.css" />
    <link rel="stylesheet" href="${pageContext.request.contextPath}/assets/css/footer.css" />
</head>
<body>

<jsp:include page="/WEB-INF/views/partials/navbar.jsp" />

<section class="products-page">
    <div class="container">
        <div class="products-page-title">
            <h2>Our Collection</h2>
        </div>

        <div class="products-layout">
            <aside class="filter-sidebar">
                <h3>Filters</h3>
                <form action="${pageContext.request.contextPath}/products" method="get">
                    <div class="filter-group">
                        <label for="keyword">Keyword</label>
                        <input type="text" id="keyword" name="keyword"
                               value="${fn:escapeXml(selectedKeyword)}"
                               placeholder="Search styles..." />
                    </div>

                    <div class="filter-group">
                        <label for="category">Category</label>
                        <select name="category" id="category">
                            <option value="">All Categories</option>
                            <c:forEach var="cat" items="${categories}">
                                <option value="${fn:escapeXml(fn:toLowerCase(cat.categoryName))}"
                                        <c:if test="${fn:toLowerCase(selectedCategory) eq fn:toLowerCase(cat.categoryName) or selectedCategoryId eq cat.categoryId.toString()}">selected</c:if>>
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

                    <button type="submit" class="btn btn-gold btn-sm">Apply Filters</button>
                    <a href="${pageContext.request.contextPath}/products"
                       class="btn btn-outline btn-sm" style="display:block;margin-top:10px;">Reset</a>
                </form>
            </aside>

            <div class="product-grid">
                <c:choose>
                    <c:when test="${not empty productList}">
                        <c:forEach var="product" items="${productList}">
                            <div class="product-card" style="display:flex;flex-direction:column;">
                                <div class="card-img">
                                    <img src="${pageContext.request.contextPath}/assets/images/${fn:escapeXml(product.imageUrl)}"
                                         alt="${fn:escapeXml(product.name)}" />
                                </div>
                                <div class="card-body" style="display:flex;flex-direction:column;flex:1;justify-content:space-between;">
                                    <div>
                                        <h4><c:out value="${product.name}" /></h4>
                                        <div class="price">₹ <fmt:formatNumber value="${product.price}" minFractionDigits="2" maxFractionDigits="2" /></div>
                                    </div>
                                    <form action="${pageContext.request.contextPath}/cart" method="post">
                                        <input type="hidden" name="_csrf" value="${fn:escapeXml(_csrfToken)}" />
                                        <input type="hidden" name="action" value="add" />
                                        <input type="hidden" name="productId" value="${product.productId}" />
                                        <button type="submit" class="btn btn-gold btn-sm">Add to Cart</button>
                                    </form>
                                </div>
                            </div>
                        </c:forEach>
                    </c:when>
                    <c:otherwise>
                        <div class="cart-empty" style="grid-column:1/-1;">
                            <div class="empty-icon">🛒</div>
                            <h3>No products found</h3>
                            <p>Try adjusting your filters to find what you're looking for.</p>
                        </div>
                    </c:otherwise>
                </c:choose>
            </div>
        </div>
    </div>
</section>

<jsp:include page="/WEB-INF/views/partials/footer.jsp" />

</body>
</html>
