package com.fashionstore.util;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpSession;
import jakarta.servlet.http.Part;

import java.io.InputStream;
import java.nio.charset.StandardCharsets;

/**
 * Synchronizer-token CSRF helper stored in HttpSession and validated in constant time.
 */
public final class CsrfUtil {

    public static final String SESSION_ATTR = "com.fashionstore.CSRF_TOKEN";
    public static final String REQUEST_ATTR = "_csrfToken";
    public static final String PARAM_NAME = "_csrf";
    public static final String HEADER_NAME = "X-CSRF-Token";

    private CsrfUtil() {
    }

    public static String getOrCreateToken(HttpSession session) {
        String token = (String) session.getAttribute(SESSION_ATTR);
        if (token == null || token.isBlank()) {
            token = PasswordUtil.generateRandomToken(32);
            session.setAttribute(SESSION_ATTR, token);
        }
        return token;
    }

    /**
     * Resolves the active session's CSRF token, first adopting an existing valid signed
     * {@code FS_CSRF} cookie so concurrent tabs or load-balanced containers never overwrite
     * a live token that is already embedded in the user's open HTML forms and meta tags.
     */
    public static String getOrCreateToken(HttpServletRequest request, HttpSession session) {
        String token = (String) session.getAttribute(SESSION_ATTR);
        if (token != null && !token.isBlank()) {
            return token;
        }
        String existingCookieToken = StatelessTokenUtil.extractValidCsrfToken(request);
        if (existingCookieToken != null && !existingCookieToken.isBlank()) {
            session.setAttribute(SESSION_ATTR, existingCookieToken);
            return existingCookieToken;
        }
        token = PasswordUtil.generateRandomToken(32);
        session.setAttribute(SESSION_ATTR, token);
        return token;
    }

    public static String rotateToken(HttpSession session) {
        String token = PasswordUtil.generateRandomToken(32);
        session.setAttribute(SESSION_ATTR, token);
        return token;
    }

    public static boolean isValid(HttpServletRequest request) {
        HttpSession session = request.getSession(false);
        String expected = session != null ? (String) session.getAttribute(SESSION_ATTR) : null;
        String provided = request.getHeader(HEADER_NAME);
        if (provided == null || provided.isBlank()) {
            provided = request.getParameter(PARAM_NAME);
        }
        if ((provided == null || provided.isBlank()) && isMultipart(request)) {
            provided = extractMultipartCsrf(request);
        }
        if (provided == null || provided.isBlank()) {
            return false;
        }
        if (expected != null && !expected.isBlank() && PasswordUtil.constantTimeEquals(expected, provided)) {
            return true;
        }
        // Fallback across stateless/recycled container instances using HMAC-signed HttpOnly FS_CSRF cookie
        if (StatelessTokenUtil.verifyCsrfCookieMatches(request, provided)) {
            HttpSession active = request.getSession(true);
            active.setAttribute(SESSION_ATTR, provided);
            return true;
        }
        return false;
    }

    private static boolean isMultipart(HttpServletRequest request) {
        String ct = request.getContentType();
        return ct != null && ct.toLowerCase().startsWith("multipart/form-data");
    }

    private static String extractMultipartCsrf(HttpServletRequest request) {
        try {
            Part part = request.getPart(PARAM_NAME);
            if (part == null) {
                return null;
            }
            try (InputStream in = part.getInputStream()) {
                return new String(in.readNBytes(128), StandardCharsets.UTF_8).trim();
            }
        } catch (Exception ex) {
            return null;
        }
    }
}
