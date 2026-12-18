<%@ page contentType="text/html;charset=UTF-8" %>

<%@ page import="java.util.*" %>
<%@ page import="com.fashionstore.model.Cart" %>

<!DOCTYPE html>
<html lang="en">

<head>

    <meta charset="UTF-8" />

    <meta name="viewport"
          content="width=device-width, initial-scale=1.0" />

    <title>Cart — FashionStore</title>

    <link rel="stylesheet"
          href="<%=request.getContextPath()%>/assets/css/base.css" />

    <link rel="stylesheet"
          href="<%=request.getContextPath()%>/assets/css/navbar.css" />

    <link rel="stylesheet"
          href="<%=request.getContextPath()%>/assets/css/cart.css" />

    <link rel="stylesheet"
          href="<%=request.getContextPath()%>/assets/css/footer.css" />

</head>

<body>

<jsp:include page="/WEB-INF/views/partials/navbar.jsp" />

<section class="cart-page">

    <div class="container">

        <div class="cart-page-title">

            <h2>Shopping Cart</h2>

        </div>

        <%
            String flashError = (String) session.getAttribute("flashError");
            if (flashError != null) {
                session.removeAttribute("flashError");
        %>
        <div class="auth-error" style="margin-bottom:20px;background:#fef2f2;color:#c0392b;padding:12px 16px;border-radius:8px;border:1px solid #fecaca;">
            <%= flashError %>
        </div>
        <%
            }
        %>

        <%
            List<Cart> cartList =
            (List<Cart>) request.getAttribute("cartItems");

            double total = 0;
        %>

        <%
            if(cartList != null && !cartList.isEmpty()){
        %>

        <div class="cart-layout">

            <table class="cart-table">

                <thead>

                    <tr>

                        <th>Product</th>

                        <th>Price</th>

                        <th>Quantity</th>

                        <th>Subtotal</th>

                        <th>Action</th>

                    </tr>

                </thead>

                <tbody>

                <%
                    for(Cart item : cartList){

                        double subtotal =
                        item.getPrice() * item.getQuantity();

                        total += subtotal;
                %>

                    <tr>

                        <td>

                            <div class="cart-item-info">

                                <div>

                                    <div class="item-name">

                                        <%=item.getProductName()%>

                                    </div>

                                </div>

                            </div>

                        </td>

                        <td class="cart-price">

                            ₹ <%=item.getPrice()%>

                        </td>

                        <td>

                            <span class="cart-qty">

                                <%=item.getQuantity()%>

                            </span>

                        </td>

                        <td class="cart-price">

                            ₹ <%=subtotal%>

                        </td>

                        <td>

                            <a href="<%=request.getContextPath()%>/cart?action=remove&cartId=<%=item.getCartId()%>"
                               class="btn-remove">

                               Remove

                            </a>

                        </td>

                    </tr>

                <%
                    }
                %>

                </tbody>

            </table>

            <div class="cart-summary">

                <h3>Order Summary</h3>

                <div class="summary-row">

                    <span>Total</span>

                    <span class="amount">

                        ₹ <%=total%>

                    </span>

                </div>

                <a href="<%=request.getContextPath()%>/order?action=checkout"
                   class="btn btn-gold">

                    Proceed to Checkout

                </a>

                <a href="<%=request.getContextPath()%>/products"
                   class="btn btn-outline btn-sm mt-2"
                   style="display:block; text-align:center; margin-top:15px;">

                    Continue Shopping

                </a>

            </div>

        </div>

        <%
            } else {
        %>

        <div class="cart-empty">

            <div class="empty-icon">

                🛒

            </div>

            <h3>Your cart is empty</h3>

            <p>
                Looks like you haven't added anything to your cart yet.
            </p>

            <a href="<%=request.getContextPath()%>/products"
               class="btn btn-gold">

                Start Shopping

            </a>

        </div>

        <%
            }
        %>

    </div>

</section>

<jsp:include page="/WEB-INF/views/partials/footer.jsp" />

</body>

</html>