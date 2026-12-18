package com.fashionstore.controller;

import com.fashionstore.config.ServiceRegistry;
import com.fashionstore.model.Product;
import com.fashionstore.service.CatalogService;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;
import java.util.List;

@WebServlet("/products")
public class ProductServlet extends HttpServlet {

    private CatalogService catalogService;

    @Override
    public void init() {
        catalogService = ServiceRegistry.from(getServletContext()).getCatalogService();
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

        List<Product> products = catalogService.browseProducts(
                keyword, category, categoryId, size, color, minPrice, maxPrice
        );

        request.setAttribute("productList", products);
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

        request.getRequestDispatcher("/WEB-INF/views/products.jsp").forward(request, response);
    }

    private static String firstNonBlank(String primary, String fallback) {
        if (primary != null && !primary.isBlank()) {
            return primary.trim();
        }
        return (fallback != null && !fallback.isBlank()) ? fallback.trim() : null;
    }
}
