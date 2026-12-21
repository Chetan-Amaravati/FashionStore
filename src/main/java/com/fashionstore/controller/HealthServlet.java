package com.fashionstore.controller;

import com.fashionstore.config.DataSourceProvider;
import com.fashionstore.config.ServiceRegistry;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.util.LinkedHashMap;
import java.util.Map;

@WebServlet(urlPatterns = {"/health", "/ready"})
public class HealthServlet extends HttpServlet {

    private static final ObjectMapper MAPPER = new ObjectMapper();

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response) throws IOException {
        response.setContentType("application/json");
        response.setCharacterEncoding("UTF-8");

        Map<String, Object> body = new LinkedHashMap<>();
        String uri = request.getRequestURI();

        ServiceRegistry registry = (ServiceRegistry) getServletContext().getAttribute(ServiceRegistry.CONTEXT_KEY);
        if (registry == null) {
            response.setStatus(HttpServletResponse.SC_SERVICE_UNAVAILABLE);
            body.put("status", "DOWN");
            body.put("reason", "Application registry not initialized");
            MAPPER.writeValue(response.getWriter(), body);
            return;
        }

        DataSourceProvider dsp = registry.getDataSourceProvider();
        DataSourceProvider.PoolStats stats = dsp.getPoolStats();

        if (uri.endsWith("/ready")) {
            try (Connection conn = dsp.getDataSource().getConnection();
                 PreparedStatement ps = conn.prepareStatement("SELECT 1");
                 ResultSet rs = ps.executeQuery()) {
                boolean dbOk = rs.next();
                body.put("status", dbOk ? "READY" : "NOT_READY");
                body.put("database", dbOk ? "UP" : "DOWN");
                response.setStatus(dbOk ? HttpServletResponse.SC_OK : HttpServletResponse.SC_SERVICE_UNAVAILABLE);
            } catch (Exception ex) {
                response.setStatus(HttpServletResponse.SC_SERVICE_UNAVAILABLE);
                body.put("status", "NOT_READY");
                body.put("database", "DOWN");
            }
        } else {
            body.put("status", "UP");
            response.setStatus(HttpServletResponse.SC_OK);
        }

        Map<String, Integer> pool = new LinkedHashMap<>();
        pool.put("activeConnections", stats.activeConnections());
        pool.put("idleConnections", stats.idleConnections());
        pool.put("totalConnections", stats.totalConnections());
        pool.put("threadsAwaiting", stats.threadsAwaiting());
        body.put("hikariPool", pool);

        if (registry.getMetricsService() != null) {
            body.put("uptimeSeconds", registry.getMetricsService().getUptimeSeconds());
        }
        if (registry.getCacheService() != null) {
            body.put("cache", registry.getCacheService().getCacheStatsSummary());
        }

        MAPPER.writeValue(response.getWriter(), body);
    }
}
