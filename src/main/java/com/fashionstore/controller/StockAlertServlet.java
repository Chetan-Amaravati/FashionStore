package com.fashionstore.controller;

import com.fashionstore.config.ServiceRegistry;
import com.fashionstore.exception.NotFoundException;
import com.fashionstore.exception.ValidationException;
import com.fashionstore.model.User;
import com.fashionstore.service.BackInStockService;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;

import java.io.IOException;
import java.util.Map;

@WebServlet("/api/stock-alerts")
public class StockAlertServlet extends HttpServlet {

    private static final ObjectMapper MAPPER = new ObjectMapper();
    private BackInStockService backInStockService;

    @Override
    public void init() {
        backInStockService = ServiceRegistry.from(getServletContext()).getBackInStockService();
    }

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response) throws IOException {
        HttpSession session = request.getSession(false);
        User user = session != null ? (User) session.getAttribute("user") : null;
        response.setContentType("application/json");
        response.setCharacterEncoding("UTF-8");

        try {
            JsonNode body = request.getContentType() != null && request.getContentType().contains("json")
                    ? MAPPER.readTree(request.getInputStream())
                    : null;
            int variantId = body != null && body.hasNonNull("variantId")
                    ? body.get("variantId").asInt(-1)
                    : parseInt(request.getParameter("variantId"));
            String email = body != null && body.hasNonNull("email")
                    ? body.get("email").asText("")
                    : request.getParameter("email");
            if ((email == null || email.isBlank()) && user != null) {
                email = user.getEmail();
            }

            backInStockService.subscribe(user != null ? user.getUserId() : null, email, variantId);
            MAPPER.writeValue(response.getWriter(), Map.of(
                    "subscribed", true,
                    "message", "We'll notify you as soon as this variant is back in stock."
            ));
        } catch (ValidationException ex) {
            response.setStatus(HttpServletResponse.SC_BAD_REQUEST);
            MAPPER.writeValue(response.getWriter(), Map.of("error", ex.getMessage()));
        } catch (NotFoundException ex) {
            response.setStatus(HttpServletResponse.SC_NOT_FOUND);
            MAPPER.writeValue(response.getWriter(), Map.of("error", ex.getMessage()));
        }
    }

    private static int parseInt(String raw) {
        try {
            return raw != null ? Integer.parseInt(raw.trim()) : -1;
        } catch (NumberFormatException ex) {
            return -1;
        }
    }
}
