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
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;

import java.io.IOException;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@WebServlet("/api/cart/*")
public class ApiCartServlet extends HttpServlet {

    private static final ObjectMapper MAPPER = new ObjectMapper();
    private CartService cartService;
    private OrderService orderService;

    @Override
    public void init() {
        ServiceRegistry reg = ServiceRegistry.from(getServletContext());
        cartService = reg.getCartService();
        orderService = reg.getOrderService();
    }

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response) throws IOException {
        HttpSession session = request.getSession(false);
        User user = (User) session.getAttribute("user");
        writeCartPayload(response, session, user.getUserId(), null);
    }

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response) throws IOException {
        HttpSession session = request.getSession(false);
        User user = (User) session.getAttribute("user");
        String path = request.getPathInfo() != null ? request.getPathInfo() : "";

        try {
            JsonNode json = readJsonBodyIfPresent(request);
            switch (path) {
                case "/add" -> {
                    Integer productId = getIntParam(request, json, "productId");
                    Integer variantId = getIntParam(request, json, "variantId");
                    Integer qty = getIntParam(request, json, "quantity");
                    cartService.addVariantToCart(user.getUserId(), productId, variantId, qty != null ? qty : 1);
                    writeCartPayload(response, session, user.getUserId(), "Added to your bag");
                }
                case "/update" -> {
                    Integer cartId = getIntParam(request, json, "cartId");
                    Integer qty = getIntParam(request, json, "quantity");
                    if (cartId == null || qty == null) {
                        throw new ValidationException("cartId and quantity are required");
                    }
                    cartService.updateQuantity(user.getUserId(), cartId, qty);
                    writeCartPayload(response, session, user.getUserId(), "Cart updated");
                }
                case "/remove" -> {
                    Integer cartId = getIntParam(request, json, "cartId");
                    if (cartId == null) {
                        throw new ValidationException("cartId is required");
                    }
                    cartService.removeFromCart(user.getUserId(), cartId);
                    writeCartPayload(response, session, user.getUserId(), "Item removed");
                }
                case "/clear" -> {
                    cartService.clearCart(user.getUserId());
                    writeCartPayload(response, session, user.getUserId(), "Cart cleared");
                }
                default -> writeError(response, HttpServletResponse.SC_NOT_FOUND, "Unknown cart API endpoint");
            }
        } catch (ValidationException ex) {
            writeError(response, HttpServletResponse.SC_BAD_REQUEST, ex.getMessage());
        } catch (NotFoundException ex) {
            writeError(response, HttpServletResponse.SC_NOT_FOUND, ex.getMessage());
        } catch (ConflictException ex) {
            writeError(response, HttpServletResponse.SC_CONFLICT, ex.getMessage());
        }
    }

    private void writeCartPayload(HttpServletResponse response, HttpSession session, int userId, String message)
            throws IOException {
        List<Cart> items = cartService.getCartItems(userId);
        int itemCount = items.stream().mapToInt(Cart::getQuantity).sum();
        session.setAttribute("cartCount", itemCount);
        CheckoutSummary summary = orderService.calculateSummary(items, "STANDARD", null);

        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("items", items);
        payload.put("itemCount", itemCount);
        payload.put("subtotal", summary.subtotal());
        payload.put("tax", summary.tax());
        payload.put("shipping", summary.shipping());
        payload.put("total", summary.total());
        if (message != null) {
            payload.put("message", message);
        }

        response.setContentType("application/json");
        response.setCharacterEncoding("UTF-8");
        MAPPER.writeValue(response.getWriter(), payload);
    }

    private static void writeError(HttpServletResponse response, int status, String message) throws IOException {
        response.setStatus(status);
        response.setContentType("application/json");
        response.setCharacterEncoding("UTF-8");
        MAPPER.writeValue(response.getWriter(), Map.of("error", message));
    }

    private static JsonNode readJsonBodyIfPresent(HttpServletRequest request) throws IOException {
        String ct = request.getContentType();
        if (ct != null && ct.toLowerCase().contains("application/json")) {
            return MAPPER.readTree(request.getInputStream());
        }
        return null;
    }

    private static Integer getIntParam(HttpServletRequest request, JsonNode json, String key) {
        if (json != null && json.hasNonNull(key)) {
            if (json.get(key).isInt()) {
                return json.get(key).asInt();
            }
            String text = json.get(key).asText("").trim();
            if (!text.isEmpty()) {
                try {
                    return Integer.parseInt(text);
                } catch (NumberFormatException ex) {
                    throw new ValidationException("Invalid integer for " + key);
                }
            }
        }
        String raw = request.getParameter(key);
        if (raw == null || raw.isBlank()) {
            return null;
        }
        try {
            return Integer.parseInt(raw.trim());
        } catch (NumberFormatException ex) {
            throw new ValidationException("Invalid integer for " + key);
        }
    }
}
