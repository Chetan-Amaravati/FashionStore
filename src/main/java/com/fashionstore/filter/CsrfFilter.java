package com.fashionstore.filter;

import com.fashionstore.util.CsrfUtil;
import com.fashionstore.util.StatelessTokenUtil;
import jakarta.servlet.Filter;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.ServletRequest;
import jakarta.servlet.ServletResponse;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.util.Set;

/**
 * Synchronizer-token CSRF protection filter for all state-changing HTTP methods.
 */
public class CsrfFilter implements Filter {

    private static final Logger log = LoggerFactory.getLogger(CsrfFilter.class);
    private static final Set<String> SAFE_METHODS = Set.of("GET", "HEAD", "OPTIONS", "TRACE");

    @Override
    public void doFilter(ServletRequest req, ServletResponse res, FilterChain chain)
            throws IOException, ServletException {
        HttpServletRequest request = (HttpServletRequest) req;
        HttpServletResponse response = (HttpServletResponse) res;

        String path = getAppPath(request);
        if (isStaticOrProbePath(path)) {
            chain.doFilter(req, res);
            return;
        }

        if (SAFE_METHODS.contains(request.getMethod().toUpperCase())) {
            HttpSession session = request.getSession(true);
            String token = CsrfUtil.getOrCreateToken(request, session);
            request.setAttribute(CsrfUtil.REQUEST_ATTR, token);
            if (!StatelessTokenUtil.verifyCsrfCookieMatches(request, token)) {
                StatelessTokenUtil.setCsrfCookie(request, response, token);
            }
            chain.doFilter(req, res);
            return;
        }

        if (path.startsWith("/webhooks/")) {
            chain.doFilter(req, res);
            return;
        }

        if (!CsrfUtil.isValid(request)) {
            log.warn("Blocked CSRF request {} {}", request.getMethod(), path);
            if (isJsonRequest(request, path)) {
                response.setStatus(HttpServletResponse.SC_FORBIDDEN);
                response.setContentType("application/json");
                response.setCharacterEncoding("UTF-8");
                response.getWriter().write("{\"error\":\"Invalid or missing CSRF token\"}");
            } else {
                response.sendError(HttpServletResponse.SC_FORBIDDEN, "Invalid or missing CSRF token");
            }
            return;
        }

        HttpSession session = request.getSession(false);
        if (session != null) {
            request.setAttribute(CsrfUtil.REQUEST_ATTR, CsrfUtil.getOrCreateToken(request, session));
        }
        chain.doFilter(req, res);
    }

    private static String getAppPath(HttpServletRequest request) {
        String ctx = request.getContextPath();
        String uri = request.getRequestURI();
        return (ctx != null && !ctx.isEmpty() && uri.startsWith(ctx)) ? uri.substring(ctx.length()) : uri;
    }

    private static boolean isStaticOrProbePath(String path) {
        return path.startsWith("/assets/")
                || path.startsWith("/uploads/")
                || path.equals("/favicon.ico")
                || path.equals("/health")
                || path.equals("/ready")
                || path.equals("/metrics")
                || path.equals("/sitemap.xml")
                || path.equals("/robots.txt");
    }

    private static boolean isJsonRequest(HttpServletRequest request, String path) {
        String accept = request.getHeader("Accept");
        String xrw = request.getHeader("X-Requested-With");
        return path.startsWith("/api/")
                || "XMLHttpRequest".equalsIgnoreCase(xrw)
                || (accept != null && accept.contains("application/json"));
    }
}
