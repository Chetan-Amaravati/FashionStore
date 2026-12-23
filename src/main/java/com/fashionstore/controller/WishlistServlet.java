package com.fashionstore.controller;

import com.fashionstore.config.ServiceRegistry;
import com.fashionstore.exception.NotFoundException;
import com.fashionstore.model.User;
import com.fashionstore.model.WishlistItem;
import com.fashionstore.service.WishlistService;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;

import java.io.IOException;
import java.util.List;
import java.util.Map;

@WebServlet(urlPatterns = {"/wishlist", "/api/wishlist/toggle"})
public class WishlistServlet extends HttpServlet {

    private static final ObjectMapper MAPPER = new ObjectMapper();
    private WishlistService wishlistService;

    @Override
    public void init() {
        wishlistService = ServiceRegistry.from(getServletContext()).getWishlistService();
    }

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        HttpSession session = request.getSession(false);
        User user = (User) session.getAttribute("user");

        List<WishlistItem> items = wishlistService.getWishlist(user.getUserId());
        request.setAttribute("wishlistItems", items);
        request.getRequestDispatcher("/WEB-INF/views/wishlist.jsp").forward(request, response);
    }

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response) throws IOException {
        HttpSession session = request.getSession(false);
        User user = (User) session.getAttribute("user");

        String uri = request.getRequestURI();
        boolean isApi = uri.contains("/api/wishlist/");
        int productId = extractProductId(request, isApi);

        if (productId <= 0) {
            if (isApi) {
                response.setStatus(HttpServletResponse.SC_BAD_REQUEST);
                response.setContentType("application/json");
                MAPPER.writeValue(response.getWriter(), Map.of("error", "Invalid productId"));
            } else {
                response.sendRedirect(request.getContextPath() + "/wishlist");
            }
            return;
        }

        try {
            if ("remove".equals(request.getParameter("action"))) {
                wishlistService.remove(user.getUserId(), productId);
                response.sendRedirect(request.getContextPath() + "/wishlist");
                return;
            }
            boolean forceAdd = isApi && "add".equalsIgnoreCase(request.getParameter("mode"));
            boolean saved;
            if (forceAdd) {
                saved = true;
                if (!wishlistService.isInWishlist(user.getUserId(), productId)) {
                    wishlistService.toggle(user.getUserId(), productId);
                }
            } else {
                saved = wishlistService.toggle(user.getUserId(), productId);
            }
            if (isApi) {
                response.setContentType("application/json");
                response.setCharacterEncoding("UTF-8");
                MAPPER.writeValue(response.getWriter(), Map.of("inWishlist", saved));
            } else {
                String returnTo = request.getParameter("returnTo");
                if (returnTo != null && returnTo.startsWith("/") && !returnTo.startsWith("//")) {
                    response.sendRedirect(request.getContextPath() + returnTo);
                } else {
                    response.sendRedirect(request.getContextPath() + "/wishlist");
                }
            }
        } catch (NotFoundException ex) {
            if (isApi) {
                response.setStatus(HttpServletResponse.SC_NOT_FOUND);
                response.setContentType("application/json");
                MAPPER.writeValue(response.getWriter(), Map.of("error", ex.getMessage()));
            } else {
                response.sendError(HttpServletResponse.SC_NOT_FOUND);
            }
        }
    }

    private static int extractProductId(HttpServletRequest request, boolean isApi) throws IOException {
        if (isApi && request.getContentType() != null && request.getContentType().contains("application/json")) {
            JsonNode node = MAPPER.readTree(request.getInputStream());
            if (node != null && node.hasNonNull("productId")) {
                return node.get("productId").asInt(-1);
            }
        }
        String raw = request.getParameter("productId");
        try {
            return raw != null ? Integer.parseInt(raw.trim()) : -1;
        } catch (NumberFormatException ex) {
            return -1;
        }
    }
}
