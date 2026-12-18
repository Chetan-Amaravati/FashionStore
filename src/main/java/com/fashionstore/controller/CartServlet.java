package com.fashionstore.controller;

import com.fashionstore.config.ServiceRegistry;
import com.fashionstore.exception.ConflictException;
import com.fashionstore.exception.NotFoundException;
import com.fashionstore.exception.ValidationException;
import com.fashionstore.model.Cart;
import com.fashionstore.model.User;
import com.fashionstore.service.CartService;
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

    @Override
    public void init() {
        cartService = ServiceRegistry.from(getServletContext()).getCartService();
    }

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response)
            throws IOException {
        HttpSession session = request.getSession(false);
        User user = session != null ? (User) session.getAttribute("user") : null;
        if (user == null) {
            response.sendRedirect(request.getContextPath() + "/login");
            return;
        }

        String action = request.getParameter("action");
        if (action == null || action.isBlank()) {
            action = "add";
        }

        try {
            switch (action) {
                case "add" -> {
                    int productId = parseRequiredPositiveInt(request.getParameter("productId"), "productId");
                    int quantity = parsePositiveIntOrDefault(request.getParameter("quantity"), 1);
                    cartService.addToCart(user.getUserId(), productId, quantity);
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
        User user = session != null ? (User) session.getAttribute("user") : null;
        if (user == null) {
            response.sendRedirect(request.getContextPath() + "/login");
            return;
        }

        String action = request.getParameter("action");
        if ("remove".equals(action)) {
            try {
                int cartId = parseRequiredPositiveInt(request.getParameter("cartId"), "cartId");
                cartService.removeFromCart(user.getUserId(), cartId);
            } catch (ValidationException ex) {
                session.setAttribute("flashError", ex.getMessage());
            }
            response.sendRedirect(request.getContextPath() + "/cart");
            return;
        }

        List<Cart> cartItems = cartService.getCartItems(user.getUserId());
        request.setAttribute("cartItems", cartItems);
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
