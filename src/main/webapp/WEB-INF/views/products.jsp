<%@ page contentType="text/html;charset=UTF-8" %>

<%@ page import="java.util.*" %>
<%@ page import="com.fashionstore.model.Product" %>

<!DOCTYPE html>
<html lang="en">

<head>

    <meta charset="UTF-8" />

    <meta name="viewport"
          content="width=device-width, initial-scale=1.0" />

    <title>Shop — FashionStore</title>

    <!-- CSS -->

    <link rel="stylesheet"
          href="<%=request.getContextPath()%>/assets/css/base.css" />

    <link rel="stylesheet"
          href="<%=request.getContextPath()%>/assets/css/navbar.css" />

    <link rel="stylesheet"
          href="<%=request.getContextPath()%>/assets/css/products.css" />

    <link rel="stylesheet"
          href="<%=request.getContextPath()%>/assets/css/footer.css" />

</head>

<body>

<!-- NAVBAR -->

<jsp:include page="/WEB-INF/views/partials/navbar.jsp" />

<!-- PRODUCTS PAGE -->

<section class="products-page">

    <div class="container">

        <!-- PAGE TITLE -->

        <div class="products-page-title">

            <h2>Our Collection</h2>

        </div>

        <!-- MAIN LAYOUT -->

        <div class="products-layout">

            <!-- FILTER SIDEBAR -->

            <aside class="filter-sidebar">

                <h3>Filters</h3>

                <form action="<%=request.getContextPath()%>/products"
                      method="get">

                    <!-- CATEGORY -->

                    <div class="filter-group">

                        <label for="category">

                            Category

                        </label>

                        <select name="category"
                                id="category">

                            <option value="">
                                All Categories
                            </option>

                            <option value="men">
                                Men
                            </option>

                            <option value="women">
                                Women
                            </option>

                            <option value="accessories">
                                Accessories
                            </option>

                            <option value="kids">
                                Kids
                            </option>

                        </select>

                    </div>

                    <!-- SIZE -->

                    <div class="filter-group">

                        <label for="size">

                            Size

                        </label>

                        <select name="size"
                                id="size">

                            <option value="">
                                All Sizes
                            </option>

                            <option value="S">S</option>

                            <option value="M">M</option>

                            <option value="L">L</option>

                            <option value="XL">XL</option>

                        </select>

                    </div>

                    <!-- PRICE -->

                    <div class="filter-group">

                        <label>

                            Price Range

                        </label>

                        <div class="filter-price-row">

                            <input type="number"
                                   name="minPrice"
                                   placeholder="Min" />

                            <input type="number"
                                   name="maxPrice"
                                   placeholder="Max" />

                        </div>

                    </div>

                    <!-- BUTTON -->

                    <button type="submit"
                            class="btn btn-gold btn-sm">

                        Apply Filters

                    </button>

                </form>

            </aside>

            <!-- PRODUCT GRID -->

            <div class="product-grid">

                <%

                List<Product> products =
                (List<Product>) request.getAttribute("productList");

                if(products != null && !products.isEmpty()){

                    for(Product product : products){

                %>

                <!-- PRODUCT CARD -->

                <div class="product-card">

                    <!-- IMAGE -->

                    <div class="card-img">

                        <img src="<%=request.getContextPath()%>/assets/images/<%=product.getImageUrl()%>"
                             alt="<%=product.getName()%>" />

                    </div>

                    <!-- BODY -->

                    <div class="card-body">

                        <h4>

                            <%=product.getName()%>

                        </h4>

                        <div class="price">

                            ₹ <%=product.getPrice()%>

                        </div>

                        <!-- ADD TO CART -->

                        <form action="<%=request.getContextPath()%>/cart"
                              method="post">

                            <input type="hidden"
                                   name="action"
                                   value="add" />

                            <input type="hidden"
                                   name="productId"
                                   value="<%=product.getProductId()%>" />

                            <button type="submit"
                                    class="btn btn-gold btn-sm">

                                Add to Cart

                            </button>

                        </form>

                    </div>

                </div>

                <%
                    }
                } else {
                %>

                <!-- EMPTY -->

                <div class="cart-empty"
                     style="grid-column:1/-1;">

                    <div class="empty-icon">

                        🛒

                    </div>

                    <h3>No products found</h3>

                    <p>

                        Try adjusting your filters
                        to find what you're looking for.

                    </p>

                </div>

                <%
                }
                %>

            </div>

        </div>

    </div>

</section>

<!-- FOOTER -->

<jsp:include page="/WEB-INF/views/partials/footer.jsp" />

</body>

</html>