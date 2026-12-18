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

import java.io.IOException;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;

/**
 * Enforces an authenticated user session for protected customer routes and APIs.
 */
public class AuthFilter implements Filter {

    @Override
    public void doFilter(ServletRequest req, ServletResponse res, FilterChain chain)
            throws IOException, ServletException {
        HttpServletRequest request = (HttpServletRequest) req;
        HttpServletResponse response = (HttpServletResponse) res;

        HttpSession session = request.getSession(false);
        User user = session != null ? (User) session.getAttribute("user") : null;

        if (user == null) {
            String path = request.getRequestURI();
            String ctx = request.getContextPath();
            String relPath = (ctx != null && !ctx.isEmpty() && path.startsWith(ctx)) ? path.substring(ctx.length()) : path;

            if (relPath.startsWith("/api/")) {
                response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
                response.setContentType("application/json");
                response.setCharacterEncoding("UTF-8");
                response.getWriter().write("{\"error\":\"Authentication required\"}");
            } else {
                String query = request.getQueryString();
                String target = relPath + (query != null ? "?" + query : "");
                String encoded = URLEncoder.encode(target, StandardCharsets.UTF_8);
                response.sendRedirect(request.getContextPath() + "/login?next=" + encoded);
            }
            return;
        }

        chain.doFilter(req, res);
    }
}
