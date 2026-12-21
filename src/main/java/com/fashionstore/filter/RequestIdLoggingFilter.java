package com.fashionstore.filter;

import com.fashionstore.config.ServiceRegistry;
import jakarta.servlet.Filter;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.ServletRequest;
import jakarta.servlet.ServletResponse;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.slf4j.MDC;

import java.io.IOException;
import java.util.UUID;

/**
 * Assigns a correlation request ID to SLF4J MDC, records Prometheus request metrics and structured
 * HTTP access timing logs, and acts as the global exception safety net.
 */
public class RequestIdLoggingFilter implements Filter {

    private static final Logger log = LoggerFactory.getLogger(RequestIdLoggingFilter.class);
    public static final String REQUEST_ID_HEADER = "X-Request-Id";
    private static final String MDC_KEY = "requestId";

    @Override
    public void doFilter(ServletRequest req, ServletResponse res, FilterChain chain)
            throws IOException, ServletException {
        HttpServletRequest request = (HttpServletRequest) req;
        HttpServletResponse response = (HttpServletResponse) res;

        String requestId = request.getHeader(REQUEST_ID_HEADER);
        if (requestId == null || requestId.isBlank() || requestId.length() > 64) {
            requestId = UUID.randomUUID().toString().replace("-", "").substring(0, 12);
        }

        MDC.put(MDC_KEY, requestId);
        request.setAttribute("fs.requestId", requestId);
        response.setHeader(REQUEST_ID_HEADER, requestId);
        long startNanos = System.nanoTime();
        try {
            chain.doFilter(req, res);
        } catch (Throwable ex) {
            log.error("Unhandled failure during {} {}", request.getMethod(), request.getRequestURI(), ex);
            if (!response.isCommitted()) {
                String accept = request.getHeader("Accept");
                String uri = request.getRequestURI();
                if ((uri != null && uri.contains("/api/")) || (accept != null && accept.contains("application/json"))) {
                    response.setStatus(HttpServletResponse.SC_INTERNAL_SERVER_ERROR);
                    response.setContentType("application/json");
                    response.setCharacterEncoding("UTF-8");
                    response.getWriter().write("{\"status\":500,\"error\":\"Internal Server Error\",\"requestId\":\"" + requestId + "\"}");
                } else {
                    response.sendError(HttpServletResponse.SC_INTERNAL_SERVER_ERROR);
                }
            }
        } finally {
            long durationNanos = System.nanoTime() - startNanos;
            long durationMs = durationNanos / 1_000_000L;
            String uri = request.getRequestURI();
            ServiceRegistry reg = (ServiceRegistry) req.getServletContext().getAttribute(ServiceRegistry.CONTEXT_KEY);
            if (reg != null && reg.getMetricsService() != null && uri != null && !uri.contains("/assets/")) {
                reg.getMetricsService().recordHttpRequest(
                        request.getMethod(), normalizeUriGroup(uri, request.getContextPath()),
                        response.getStatus(), durationNanos);
            }
            if (uri != null && !uri.contains("/assets/")) {
                log.info("{} {} -> {} ({} ms)", request.getMethod(), uri, response.getStatus(), durationMs);
            }
            MDC.remove(MDC_KEY);
        }
    }

    private static String normalizeUriGroup(String uri, String ctx) {
        String p = (ctx != null && !ctx.isEmpty() && uri.startsWith(ctx)) ? uri.substring(ctx.length()) : uri;
        if (p.startsWith("/product/")) return "/product/{slug}";
        if (p.startsWith("/orders/")) return "/orders/{id}";
        if (p.startsWith("/uploads/")) return "/uploads/{file}";
        return p;
    }
}
