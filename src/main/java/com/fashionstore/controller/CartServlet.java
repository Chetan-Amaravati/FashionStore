package com.fashionstore.controller;

import com.fashionstore.config.ServiceRegistry;
import com.fashionstore.dto.CheckoutSummary;
import com.fashionstore.exception.ConflictException;
import com.fashionstore.exception.NotFoundException;
import com.fashionstore.exception.ValidationException;
import com.fashionstore.model.Cart;
import com.fashionstore.model.User;
import com.fashionstore.service.CartService;
import com.fashionstore.service.OrderService;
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

@WebServlet("/cart")
public class CartServlet extends HttpServlet {

    private static final Logger log = LoggerFactory.getLogger(CartServlet.class);
    private CartService cartService;
    private OrderService orderService;

    @Override
    public void init() {
        ServiceRegistry reg = ServiceRegistry.from(getServletContext());
        cartService = reg.getCartService();
        orderService = reg.getOrderService();
    }

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response) throws IOException {
        HttpSession session = request.getSession(false);
        User user = (User) session.getAttribute("user");

        String action = request.getParameter("action");
        if (action == null || action.isBlank()) {
            action = "add";
        }

        try {
            switch (action) {
                case "add" -> {
                    Integer variantId = parseOptionalPositiveInt(request.getParameter("variantId"));
                    Integer productId = parseOptionalPositiveInt(request.getParameter("productId"));
                    int quantity = parsePositiveIntOrDefault(request.getParameter("quantity"), 1);
                    cartService.addVariantToCart(user.getUserId(), productId, variantId, quantity);
                }
                case "update" -> {
                    int cartId = parseRequiredPositiveInt(request.getParameter("cartId"), "cartId");
                    int quantity = parseRequiredPositiveInt(request.getParameter("quantity"), "quantity");
                    cartService.updateQuantity(user.getUserId(), cartId, quantity);
                }
                case "remove" -> {
                    int cartId = parseRequiredPositiveInt(request.getParameter("cartId"), "cartId");
                    cartService.removeFromCart(user.getUserId(), cartId);
                }
                case "clear" -> cartService.clearCart(user.getUserId());
                default -> throw new ValidationException("Unsupported cart action");
            }
            session.setAttribute("cartCount", cartService.getTotalItemCount(user.getUserId()));
        } catch (ValidationException | NotFoundException | ConflictException ex) {
            log.warn("Cart action failed userId={} action={} reason={}", user.getUserId(), action, ex.getMessage());
            session.setAttribute("flashError", ex.getMessage());
        }

        response.sendRedirect(request.getContextPath() + "/cart");
    }

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        HttpSession session = request.getSession(false);
        User user = (User) session.getAttribute("user");

        List<Cart> cartItems = cartService.getCartItems(user.getUserId());
        int totalCount = cartItems.stream().mapToInt(Cart::getQuantity).sum();
        session.setAttribute("cartCount", totalCount);

        CheckoutSummary summary = orderService.calculateSummary(cartItems, "STANDARD", null);
        request.setAttribute("cartItems", cartItems);
        request.setAttribute("summary", summary);
        request.getRequestDispatcher("/WEB-INF/views/cart.jsp").forward(request, response);
    }

    private static int parseRequiredPositiveInt(String raw, String field) {
        if (raw == null || raw.isBlank()) {
            throw new ValidationException("Missing required parameter: " + field);
        }
        try {
            int val = Integer.parseInt(raw.trim());
            if (val <= 0) {
                throw new ValidationException("Invalid value for " + field);
            }
            return val;
        } catch (NumberFormatException ex) {
            throw new ValidationException("Invalid numeric value for " + field);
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
            throw new ValidationException("Invalid numeric parameter");
        }
    }

    private static int parsePositiveIntOrDefault(String raw, int defaultValue) {
        if (raw == null || raw.isBlank()) {
            return defaultValue;
        }
        try {
            int val = Integer.parseInt(raw.trim());
            return val > 0 ? val : defaultValue;
        } catch (NumberFormatException ex) {
            throw new ValidationException("Invalid quantity value");
        }
    }
}
