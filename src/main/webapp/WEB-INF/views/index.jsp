<%@ page contentType="text/html;charset=UTF-8" %>
<%@ page import="java.util.*, com.fashionstore.model.Product" %>

<!DOCTYPE html>
<html>
<head>
    <title>Fashion Store</title>

    <link rel="stylesheet" href="<%=request.getContextPath()%>/assets/css/style.css">
</head>

<body>

<!-- ================= NAVBAR ================= -->
<jsp:include page="partials/navbar.jsp" />

<!-- ================= MAIN CONTAINER ================= -->
<div class="main-container">

    <!-- ================= FILTER SECTION ================= -->
    <div class="filters">

        <form action="products" method="get">

            <h3>Filters</h3>

            <!-- CATEGORY -->
            <label>Category</label>
            <select name="categoryId">
                <option value="">All</option>
                <option value="1">Men</option>
                <option value="2">Women</option>
                <option value="3">Kids</option>
            </select>

            <!-- SIZE -->
            <label>Size</label>
            <select name="size">
                <option value="">All</option>
                <option value="S">S</option>
                <option value="M">M</option>
                <option value="L">L</option>
            </select>

            <!-- PRICE -->
            <label>Min Price</label>
            <input type="number" name="minPrice">

            <label>Max Price</label>
            <input type="number" name="maxPrice">

            <button type="submit">Apply Filters</button>

        </form>

    </div>

    <!-- ================= PRODUCT GRID ================= -->
    <div class="product-grid">

        <%
            List<Product> list = (List<Product>) request.getAttribute("productList");

            if (list != null && !list.isEmpty()) {
                for (Product p : list) {
        %>

        <div class="card">

            <!-- IMAGE -->
            <img src="<%=request.getContextPath()%>/assets/images/<%=p.getImageUrl()%>" width="150">

            <!-- NAME -->
            <h3><%=p.getName()%></h3>

            <!-- PRICE -->
            <p class="price">₹ <%=p.getPrice()%></p>

            <!-- BUTTON -->
		    <form action="cart" method="post">
		    	<input type="hidden" name="productId" value="<%=p.getProductId()%>">
		    	<button class="btn" type="submit">Add to Cart</button>
			</form>

        </div>

        <%
                }
            } else {
        %>

        <p>No products available</p>

        <%
            }
        %>

    </div>

</div>

<!-- ================= FOOTER ================= -->
<jsp:include page="partials/footer.jsp" />

</body>
</html>