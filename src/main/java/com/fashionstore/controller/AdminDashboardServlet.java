package com.fashionstore.controller;

import com.fashionstore.config.ServiceRegistry;
import com.fashionstore.service.CatalogService;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;

@WebServlet(urlPatterns = {"/admin", "/admin/dashboard"})
public class AdminDashboardServlet extends HttpServlet {

    private CatalogService catalogService;

    @Override
    public void init() {
        catalogService = ServiceRegistry.from(getServletContext()).getCatalogService();
    }

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        request.setAttribute("productCount", catalogService.getAllProducts().size());
        request.setAttribute("categoryCount", catalogService.getAllCategories().size());
        request.getRequestDispatcher("/WEB-INF/views/admin/dashboard.jsp").forward(request, response);
    }
}
