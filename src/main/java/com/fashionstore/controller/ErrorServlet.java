package com.fashionstore.controller;

import jakarta.servlet.RequestDispatcher;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.slf4j.MDC;

import java.io.IOException;

/**
 * Renders safe, stack-trace-free error pages (400, 403, 404, 500) or JSON error envelopes.
 */
@WebServlet("/error")
public class ErrorServlet extends HttpServlet {

    private static final Logger log = LoggerFactory.getLogger(ErrorServlet.class);

    @Override
    protected void service(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        Integer statusAttr = (Integer) request.getAttribute(RequestDispatcher.ERROR_STATUS_CODE);
        Throwable throwable = (Throwable) request.getAttribute(RequestDispatcher.ERROR_EXCEPTION);
        String originalUri = (String) request.getAttribute(RequestDispatcher.ERROR_REQUEST_URI);

        int code = statusAttr != null ? statusAttr : parseCode(request.getParameter("code"));
        if (code < 400 || code > 599) {
            code = 500;
        }
        if (throwable != null) {
            log.error("Unhandled exception at uri={} status={}", originalUri, code, throwable);
        } else if (code >= 500) {
            log.error("Server error status={} uri={}", code, originalUri);
        }

        response.setStatus(code);

        String accept = request.getHeader("Accept");
        boolean wantsJson = (originalUri != null && originalUri.contains("/api/"))
                || (accept != null && accept.contains("application/json"));
        if (wantsJson) {
            String reqId = MDC.get("requestId");
            if (reqId == null) {
                Object attr = request.getAttribute("fs.requestId");
                reqId = attr != null ? attr.toString() : "";
            }
            response.setContentType("application/json");
            response.setCharacterEncoding("UTF-8");
            response.getWriter().write("{\"status\":" + code + ",\"error\":\"" + safeTitle(code)
                    + "\",\"requestId\":\"" + reqId + "\"}");
            return;
        }

        String view = switch (code) {
            case 400 -> "/WEB-INF/views/error/400.jsp";
            case 403 -> "/WEB-INF/views/error/403.jsp";
            case 404 -> "/WEB-INF/views/error/404.jsp";
            default -> "/WEB-INF/views/error/500.jsp";
        };
        request.getRequestDispatcher(view).forward(request, response);
    }

    private static int parseCode(String raw) {
        if (raw == null || raw.isBlank()) {
            return 500;
        }
        try {
            return Integer.parseInt(raw.trim());
        } catch (NumberFormatException ex) {
            return 500;
        }
    }

    private static String safeTitle(int code) {
        return switch (code) {
            case 400 -> "Bad Request";
            case 403 -> "Access Denied";
            case 404 -> "Not Found";
            default -> "Internal Server Error";
        };
    }
}
