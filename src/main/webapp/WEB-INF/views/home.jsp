<%@ page contentType="text/html;charset=UTF-8" %>

<%@ page import="java.util.*" %>
<%@ page import="com.fashionstore.model.Product" %>

<!DOCTYPE html>
<html lang="en">

<head>

    <meta charset="UTF-8" />

    <meta name="viewport"
          content="width=device-width, initial-scale=1.0" />

    <meta name="description"
          content="FashionStore - Discover premium fashion, curated collections for men, women and accessories." />

    <title>FashionStore — Discover Your Style</title>

    <link rel="stylesheet"
          href="<%=request.getContextPath()%>/assets/css/base.css" />

    <link rel="stylesheet"
          href="<%=request.getContextPath()%>/assets/css/navbar.css" />

    <link rel="stylesheet"
          href="<%=request.getContextPath()%>/assets/css/home.css" />

    <link rel="stylesheet"
          href="<%=request.getContextPath()%>/assets/css/footer.css" />

</head>

<body>

<jsp:include page="/WEB-INF/views/partials/navbar.jsp" />

<!-- Hero Section -->

<section class="hero">

    <div class="hero-content">

        <h1>Discover Your Style</h1>

        <p>
            Explore curated collections of premium fashion.
            Timeless elegance meets modern design.
        </p>

        <a href="<%=request.getContextPath()%>/products"
           class="btn btn-gold">

           Shop Now

        </a>

    </div>

</section>

<!-- Trending Collection -->

<section class="trending">

    <div class="container">

        <div class="section-heading">

            <h2>Trending Collections</h2>

            <p>Explore our curated categories</p>

            <div class="section-divider"></div>

        </div>

        <div class="trending-grid">

            <a href="<%=request.getContextPath()%>/products?category=men"
               class="trending-card">

                <img src="<%=request.getContextPath()%>/assets/images/men.jpg"
                     alt="Men Collection" />

                <div class="overlay">

                    <h3>Men</h3>

                    <span>Explore Collection →</span>

                </div>

            </a>

            <a href="<%=request.getContextPath()%>/products?category=women"
               class="trending-card">

                <img src="<%=request.getContextPath()%>/assets/images/women.jpg"
                     alt="Women Collection" />

                <div class="overlay">

                    <h3>Women</h3>

                    <span>Explore Collection →</span>

                </div>

            </a>

            <a href="<%=request.getContextPath()%>/products?category=accessories"
               class="trending-card">

                <img src="<%=request.getContextPath()%>/assets/images/accessories.jpg"
                     alt="Accessories" />

                <div class="overlay">

                    <h3>Accessories</h3>

                    <span>Explore Collection →</span>

                </div>

            </a>

        </div>

    </div>

</section>

<!-- Featured Products -->

<section class="featured">

    <div class="container">

        <div class="section-heading">

            <h2>Featured Products</h2>

            <p>Handpicked styles just for you</p>

            <div class="section-divider"></div>

        </div>

        <div class="featured-grid">

            <%
            List<Product> featuredProducts =
            (List<Product>) request.getAttribute("featuredProducts");

            if(featuredProducts != null){

                for(Product product : featuredProducts){
            %>

            <div class="product-card">

                <div class="card-img">

                    <img src="<%=request.getContextPath()%>/assets/images/<%=product.getImageUrl()%>"
                         alt="<%=product.getName()%>" />

                </div>

                <div class="card-body">

                    <h4>
                        <%=product.getName()%>
                    </h4>

                    <div class="price">

                        ₹ <%=product.getPrice()%>

                    </div>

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
            }
            %>

        </div>

    </div>

</section>

<!-- Newsletter -->

<section class="newsletter">

    <div class="container">

        <div class="newsletter-box">

            <h2>Stay in Style</h2>

            <p>
                Subscribe to get exclusive deals and
                early access to new collections.
            </p>

            <form class="newsletter-form"
                  action="#"
                  method="post">

                <input type="email"
                       name="email"
                       placeholder="Enter your email"
                       required />

                <button type="submit"
                        class="btn btn-gold">

                    Subscribe

                </button>

            </form>

        </div>

    </div>

</section>

<jsp:include page="/WEB-INF/views/partials/footer.jsp" />

</body>

</html>