package com.fashionstore.filter;

import com.fashionstore.model.User;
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

/**
 * Enforces ADMIN role authorization on all /admin/* and /api/admin/* endpoints.
 */
public class AdminFilter implements Filter {

    private static final Logger log = LoggerFactory.getLogger(AdminFilter.class);

    @Override
    public void doFilter(ServletRequest req, ServletResponse res, FilterChain chain)
            throws IOException, ServletException {
        HttpServletRequest request = (HttpServletRequest) req;
        HttpServletResponse response = (HttpServletResponse) res;

        HttpSession session = request.getSession(false);
        User user = session != null ? (User) session.getAttribute("user") : null;
        String path = request.getRequestURI();
        String ctx = request.getContextPath();
        String relPath = (ctx != null && !ctx.isEmpty() && path.startsWith(ctx)) ? path.substring(ctx.length()) : path;

        if (user == null) {
            if (relPath.startsWith("/api/")) {
                response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
                response.setContentType("application/json");
                response.setCharacterEncoding("UTF-8");
                response.getWriter().write("{\"error\":\"Authentication required\"}");
            } else {
                response.sendRedirect(request.getContextPath() + "/login");
            }
            return;
        }

        if (!user.isAdmin()) {
            log.warn("Forbidden admin access attempt by userId={} role={} path={}",
                    user.getUserId(), user.getRole(), relPath);
            if (relPath.startsWith("/api/")) {
                response.setStatus(HttpServletResponse.SC_FORBIDDEN);
                response.setContentType("application/json");
                response.setCharacterEncoding("UTF-8");
                response.getWriter().write("{\"error\":\"Administrator privileges required\"}");
            } else {
                response.sendError(HttpServletResponse.SC_FORBIDDEN, "Administrator privileges required");
            }
            return;
        }

        chain.doFilter(req, res);
    }
}
