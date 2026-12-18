<%@ page contentType="text/html;charset=UTF-8" %>

<footer class="site-footer">
    <div class="container">
        <div class="footer-grid">
            <div class="footer-brand">
                <h3>◆ FashionStore</h3>
                <p>
                    Curating premium fashion for the modern individual.
                    Discover timeless elegance and contemporary style.
                </p>
            </div>

            <div class="footer-col">
                <h4>Shop</h4>
                <ul>
                    <li><a href="${pageContext.request.contextPath}/products?category=men">Men</a></li>
                    <li><a href="${pageContext.request.contextPath}/products?category=women">Women</a></li>
                    <li><a href="${pageContext.request.contextPath}/products?category=kids">Kids</a></li>
                    <li><a href="${pageContext.request.contextPath}/products?category=accessories">Accessories</a></li>
                </ul>
            </div>

            <div class="footer-col">
                <h4>Account</h4>
                <ul>
                    <li><a href="${pageContext.request.contextPath}/profile">Profile</a></li>
                    <li><a href="${pageContext.request.contextPath}/cart">Shopping Cart</a></li>
                    <li><a href="${pageContext.request.contextPath}/forgot-password">Reset Password</a></li>
                </ul>
            </div>

            <div class="footer-col">
                <h4>Support</h4>
                <ul>
                    <li><a href="${pageContext.request.contextPath}/products">All Collections</a></li>
                    <li><a href="${pageContext.request.contextPath}/health">Service Status</a></li>
                </ul>
            </div>
        </div>

        <div class="footer-bottom">
            © 2026 FashionStore. All rights reserved.
        </div>
    </div>
</footer>
