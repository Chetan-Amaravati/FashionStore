package com.fashionstore.controller;

import com.fashionstore.config.ServiceRegistry;
import com.fashionstore.dto.PagedResult;
import com.fashionstore.exception.ValidationException;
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
import java.util.Set;

@WebServlet("/products")
public class ProductServlet extends HttpServlet {

    private static final int DEFAULT_PAGE_SIZE = 12;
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
        String keyword = firstNonBlank(request.getParameter("keyword"), request.getParameter("search"));
        String category = request.getParameter("category");
        String categoryId = request.getParameter("categoryId");
        String size = request.getParameter("size");
        String color = request.getParameter("color");
        String minPrice = request.getParameter("minPrice");
        String maxPrice = request.getParameter("maxPrice");
        String sortBy = firstNonBlank(request.getParameter("sort"), "default");
        boolean inStockOnly = "true".equalsIgnoreCase(request.getParameter("inStock"))
                || "1".equals(request.getParameter("inStock"));
        int page = parsePage(request.getParameter("page"));

        PagedResult<Product> paged;
        try {
            paged = catalogService.browseCatalog(
                    keyword, category, categoryId, size, color,
                    minPrice, maxPrice, inStockOnly, sortBy, page, DEFAULT_PAGE_SIZE
            );
        } catch (ValidationException ex) {
            request.setAttribute("filterError", ex.getMessage());
            paged = catalogService.browseCatalog(
                    keyword, category, categoryId, size, color,
                    null, null, inStockOnly, sortBy, page, DEFAULT_PAGE_SIZE
            );
        }

        request.setAttribute("pagedProducts", paged);
        request.setAttribute("productList", paged.items());
        request.setAttribute("categories", catalogService.getAllCategories());
        request.setAttribute("sizes", catalogService.getAllSizes());
        request.setAttribute("colors", catalogService.getAllColors());
        request.setAttribute("selectedKeyword", keyword);
        request.setAttribute("selectedCategory", category);
        request.setAttribute("selectedCategoryId", categoryId);
        request.setAttribute("selectedSize", size);
        request.setAttribute("selectedColor", color);
        request.setAttribute("selectedMinPrice", minPrice);
        request.setAttribute("selectedMaxPrice", maxPrice);
        request.setAttribute("selectedSort", sortBy);
        request.setAttribute("selectedInStock", inStockOnly);

        HttpSession session = request.getSession(false);
        User user = session != null ? (User) session.getAttribute("user") : null;
        Set<Integer> wishlistedIds = user != null
                ? wishlistService.getWishlistProductIds(user.getUserId())
                : Set.of();
        request.setAttribute("wishlistedIds", wishlistedIds);

        request.getRequestDispatcher("/WEB-INF/views/products.jsp").forward(request, response);
    }

    private static int parsePage(String raw) {
        if (raw == null || raw.isBlank()) {
            return 1;
        }
        try {
            return Math.max(1, Integer.parseInt(raw.trim()));
        } catch (NumberFormatException ex) {
            return 1;
        }
    }

    private static String firstNonBlank(String primary, String fallback) {
        if (primary != null && !primary.isBlank()) {
            return primary.trim();
        }
        return (fallback != null && !fallback.isBlank()) ? fallback.trim() : null;
    }
}
