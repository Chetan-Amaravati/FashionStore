package com.fashionstore.controller;

import com.fashionstore.config.ServiceRegistry;
import com.fashionstore.dto.CheckoutRequest;
import com.fashionstore.dto.CheckoutSummary;
import com.fashionstore.exception.ConflictException;
import com.fashionstore.exception.NotFoundException;
import com.fashionstore.exception.ValidationException;
import com.fashionstore.model.Address;
import com.fashionstore.model.Cart;
import com.fashionstore.model.Order;
import com.fashionstore.model.User;
import com.fashionstore.service.AddressService;
import com.fashionstore.service.CartService;
import com.fashionstore.service.OrderService;
import com.fashionstore.service.PaymentService;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.util.List;
import java.util.UUID;

@WebServlet("/checkout")
public class CheckoutServlet extends HttpServlet {

    private static final Logger log = LoggerFactory.getLogger(CheckoutServlet.class);
    private CartService cartService;
    private OrderService orderService;
    private AddressService addressService;
    private PaymentService paymentService;

    @Override
    public void init() {
        ServiceRegistry reg = ServiceRegistry.from(getServletContext());
        cartService = reg.getCartService();
        orderService = reg.getOrderService();
        addressService = reg.getAddressService();
        paymentService = reg.getPaymentService();
    }

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        HttpSession session = request.getSession(false);
        User user = (User) session.getAttribute("user");

        List<Cart> cartItems = cartService.getCartItems(user.getUserId());
        if (cartItems.isEmpty()) {
            session.setAttribute("flashError", "Your cart is empty. Add items before checking out.");
            response.sendRedirect(request.getContextPath() + "/cart");
            return;
        }

        String shippingMethod = "EXPRESS".equalsIgnoreCase(request.getParameter("shippingMethod"))
                ? "EXPRESS" : "STANDARD";
        String couponCode = request.getParameter("couponCode");
        CheckoutSummary summary = orderService.calculateSummary(cartItems, shippingMethod, couponCode);
        List<Address> addresses = addressService.getAddressesForUser(user.getUserId());

        String idempotencyKey = (String) session.getAttribute("checkoutIdempotencyKey");
        if (idempotencyKey == null || idempotencyKey.isBlank()) {
            idempotencyKey = UUID.randomUUID().toString();
            session.setAttribute("checkoutIdempotencyKey", idempotencyKey);
        }

        request.setAttribute("cartItems", cartItems);
        request.setAttribute("addresses", addresses);
        request.setAttribute("summary", summary);
        request.setAttribute("shippingMethod", shippingMethod);
        request.setAttribute("couponCode", couponCode);
        request.setAttribute("idempotencyKey", idempotencyKey);
        request.setAttribute("razorpayConfigured", paymentService.isRazorpayConfigured());
        request.setAttribute("razorpayKeyId", paymentService.getKeyId());
        request.getRequestDispatcher("/WEB-INF/views/checkout.jsp").forward(request, response);
    }

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        HttpSession session = request.getSession(false);
        User user = (User) session.getAttribute("user");

        Integer addressId = parseOptionalPositiveInt(request.getParameter("addressId"));
        String shippingMethod = request.getParameter("shippingMethod");
        String paymentMethod = request.getParameter("paymentMethod");
        String couponCode = request.getParameter("couponCode");
        String idempotencyKey = request.getParameter("idempotencyKey");

        try {
            if (addressId == null && "new".equals(request.getParameter("addressChoice"))) {
                Address addr = new Address();
                addr.setUserId(user.getUserId());
                addr.setLabel(request.getParameter("label"));
                addr.setRecipientName(request.getParameter("recipientName"));
                addr.setPhone(request.getParameter("phone"));
                addr.setLine1(request.getParameter("line1"));
                addr.setLine2(request.getParameter("line2"));
                addr.setCity(request.getParameter("city"));
                addr.setState(request.getParameter("state"));
                addr.setPostalCode(request.getParameter("postalCode"));
                addr.setDefaultAddress(true);
                addressId = addressService.addAddress(addr);
            }

            CheckoutRequest checkoutReq = new CheckoutRequest(
                    addressId,
                    request.getParameter("recipientName"),
                    request.getParameter("phone"),
                    request.getParameter("shippingAddress"),
                    shippingMethod,
                    paymentMethod,
                    couponCode,
                    idempotencyKey
            );

            Order order = orderService.placeOrder(user.getUserId(), checkoutReq);
            session.removeAttribute("checkoutIdempotencyKey");
            session.setAttribute("cartCount", 0);
            session.setAttribute("lastOrderId", order.getOrderId());
            response.sendRedirect(request.getContextPath() + "/order-success");
        } catch (ValidationException | ConflictException | NotFoundException ex) {
            log.warn("Checkout failed for userId={}: {}", user.getUserId(), ex.getMessage());
            request.setAttribute("error", ex.getMessage());
            doGet(request, response);
        }
    }

    private static Integer parseOptionalPositiveInt(String raw) {
        if (raw == null || raw.isBlank()) {
            return null;
        }
        try {
            int val = Integer.parseInt(raw.trim());
            return val > 0 ? val : null;
        } catch (NumberFormatException ex) {
            return null;
        }
    }
}
