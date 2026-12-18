package com.fashionstore.util;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpSession;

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

    public static String rotateToken(HttpSession session) {
        String token = PasswordUtil.generateRandomToken(32);
        session.setAttribute(SESSION_ATTR, token);
        return token;
    }

    public static boolean isValid(HttpServletRequest request) {
        HttpSession session = request.getSession(false);
        if (session == null) {
            return false;
        }
        String expected = (String) session.getAttribute(SESSION_ATTR);
        if (expected == null || expected.isBlank()) {
            return false;
        }
        String provided = request.getHeader(HEADER_NAME);
        if (provided == null || provided.isBlank()) {
            provided = request.getParameter(PARAM_NAME);
        }
        return PasswordUtil.constantTimeEquals(expected, provided);
    }
}
