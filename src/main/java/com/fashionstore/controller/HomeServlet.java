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

@WebServlet(urlPatterns = {"", "/home"})
public class HomeServlet extends HttpServlet {

    private CatalogService catalogService;

    @Override
    public void init() {
        catalogService = ServiceRegistry.from(getServletContext()).getCatalogService();
    }

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        List<Product> featuredProducts = catalogService.getFeaturedProducts(8);
        request.setAttribute("featuredProducts", featuredProducts);
        request.getRequestDispatcher("/WEB-INF/views/home.jsp").forward(request, response);
    }
}
