package com.fashionstore.controller;

import com.fashionstore.config.ServiceRegistry;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;

/**
 * Exposes Micrometer/Prometheus application and HikariCP metrics at GET /metrics.
 */
@WebServlet("/metrics")
public class MetricsServlet extends HttpServlet {

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response) throws IOException {
        ServiceRegistry registry = (ServiceRegistry) getServletContext().getAttribute(ServiceRegistry.CONTEXT_KEY);
        if (registry == null || registry.getMetricsService() == null) {
            response.setStatus(HttpServletResponse.SC_SERVICE_UNAVAILABLE);
            return;
        }
        response.setContentType("text/plain; version=0.0.4; charset=utf-8");
        response.setCharacterEncoding("UTF-8");
        response.getWriter().write(registry.getMetricsService().scrapePrometheus());
    }
}
