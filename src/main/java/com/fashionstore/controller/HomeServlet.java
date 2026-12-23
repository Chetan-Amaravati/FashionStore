package com.fashionstore.controller;

import com.fashionstore.config.ServiceRegistry;
import com.fashionstore.model.Product;
import com.fashionstore.model.User;
import com.fashionstore.service.CatalogService;
import com.fashionstore.service.WishlistService;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;

import java.io.IOException;
import java.util.List;
import java.util.Set;

@WebServlet(urlPatterns = {"", "/home"})
public class HomeServlet extends HttpServlet {

    private CatalogService catalogService;
    private WishlistService wishlistService;

    @Override
    public void init() {
        ServiceRegistry reg = ServiceRegistry.from(getServletContext());
        catalogService = reg.getCatalogService();
        wishlistService = reg.getWishlistService();
    }

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        List<Product> featuredProducts = catalogService.getFeaturedProducts(8);
        HttpSession session = request.getSession(false);
        User user = session != null ? (User) session.getAttribute("user") : null;
        Set<Integer> wishlistedIds = user != null
                ? wishlistService.getWishlistProductIds(user.getUserId())
                : Set.of();

        request.setAttribute("featuredProducts", featuredProducts);
        request.setAttribute("wishlistedIds", wishlistedIds);
        request.getRequestDispatcher("/WEB-INF/views/home.jsp").forward(request, response);
    }
}
