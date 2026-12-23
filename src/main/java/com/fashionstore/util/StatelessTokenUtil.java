package com.fashionstore.util;

import com.fashionstore.config.AppConfig;
import com.fashionstore.model.User;
import jakarta.servlet.http.Cookie;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.Instant;
import java.util.Base64;

/**
 * Cryptographic HMAC-SHA256 stateless token helpers for cross-instance CSRF double-submit cookies
 * and session hydration across autoscaling/ephemeral container instances.
 */
public final class StatelessTokenUtil {

    public static final String CSRF_COOKIE_NAME = "FS_CSRF";
    public static final String AUTH_COOKIE_NAME = "FS_AUTH";
    private static final long AUTH_TTL_SECONDS = 24L * 60 * 60; // 24 hours persistent session hydration
    private static final int CSRF_MAX_AGE_SECONDS = 12 * 60 * 60;
    private static final byte[] SIGNING_KEY = deriveSigningKey();

    private StatelessTokenUtil() {
    }

    private static byte[] deriveSigningKey() {
        String configured = AppConfig.get("SESSION_SECRET", "");
        String material = !configured.isBlank()
                ? configured
                : "fs-hmac-v1|" + AppConfig.getDbPassword() + "|" + AppConfig.get("ADMIN_BOOTSTRAP_PASSWORD", "dev");
        try {
            return MessageDigest.getInstance("SHA-256").digest(material.getBytes(StandardCharsets.UTF_8));
        } catch (NoSuchAlgorithmException ex) {
            throw new IllegalStateException("SHA-256 unavailable", ex);
        }
    }

    public static String signValue(String rawValue) {
        if (rawValue == null || rawValue.isBlank()) {
            return "";
        }
        String sig = hmacBase64Url(rawValue);
        return rawValue + "." + sig;
    }

    public static String verifySignedValue(String signedValue) {
        if (signedValue == null || signedValue.isBlank()) {
            return null;
        }
        int dot = signedValue.lastIndexOf('.');
        if (dot <= 0 || dot >= signedValue.length() - 1) {
            return null;
        }
        String raw = signedValue.substring(0, dot);
        String providedSig = signedValue.substring(dot + 1);
        String expectedSig = hmacBase64Url(raw);
        return PasswordUtil.constantTimeEquals(expectedSig, providedSig) ? raw : null;
    }

    public static void setCsrfCookie(HttpServletRequest request, HttpServletResponse response, String token) {
        if (response == null || token == null || token.isBlank()) {
            return;
        }
        String signed = signValue(token);
        writeCookie(request, response, CSRF_COOKIE_NAME, signed, CSRF_MAX_AGE_SECONDS);
    }

    public static String extractValidCsrfToken(HttpServletRequest request) {
        if (request == null) {
            return null;
        }
        String signed = readCookie(request, CSRF_COOKIE_NAME);
        return verifySignedValue(signed);
    }

    public static boolean verifyCsrfCookieMatches(HttpServletRequest request, String providedToken) {
        if (request == null || providedToken == null || providedToken.isBlank()) {
            return false;
        }
        String verifiedRaw = extractValidCsrfToken(request);
        return verifiedRaw != null && PasswordUtil.constantTimeEquals(verifiedRaw, providedToken);
    }

    public static void setAuthCookie(HttpServletRequest request, HttpServletResponse response, User user) {
        if (response == null || user == null || user.getUserId() <= 0) {
            return;
        }
        long expEpochSec = Instant.now().getEpochSecond() + AUTH_TTL_SECONDS;
        String payloadRaw = user.getUserId() + ":" + expEpochSec;
        String encoded = Base64.getUrlEncoder().withoutPadding()
                .encodeToString(payloadRaw.getBytes(StandardCharsets.UTF_8));
        String signed = signValue(encoded);
        writeCookie(request, response, AUTH_COOKIE_NAME, signed, (int) AUTH_TTL_SECONDS);
    }

    public static Integer verifyAuthUserId(HttpServletRequest request) {
        String signed = readCookie(request, AUTH_COOKIE_NAME);
        String encoded = verifySignedValue(signed);
        if (encoded == null) {
            return null;
        }
        try {
            String decoded = new String(Base64.getUrlDecoder().decode(encoded), StandardCharsets.UTF_8);
            String[] parts = decoded.split(":");
            if (parts.length != 2) {
                return null;
            }
            int userId = Integer.parseInt(parts[0]);
            long expEpochSec = Long.parseLong(parts[1]);
            if (userId <= 0 || Instant.now().getEpochSecond() > expEpochSec) {
                return null;
            }
            return userId;
        } catch (Exception ex) {
            return null;
        }
    }

    public static void clearCookie(HttpServletRequest request, HttpServletResponse response, String name) {
        writeCookie(request, response, name, "", 0);
    }

    public static String readCookie(HttpServletRequest request, String name) {
        Cookie[] cookies = request.getCookies();
        if (cookies == null || name == null) {
            return null;
        }
        for (Cookie cookie : cookies) {
            if (name.equals(cookie.getName())) {
                return cookie.getValue();
            }
        }
        return null;
    }

    private static void writeCookie(HttpServletRequest request, HttpServletResponse response,
                                    String name, String value, int maxAgeSeconds) {
        Cookie cookie = new Cookie(name, value);
        String ctx = request != null ? request.getContextPath() : "";
        cookie.setPath((ctx == null || ctx.isEmpty()) ? "/" : ctx);
        cookie.setHttpOnly(true);
        cookie.setMaxAge(maxAgeSeconds);
        cookie.setAttribute("SameSite", "Lax");
        boolean secure = AppConfig.getBoolean("COOKIE_SECURE", false)
                || (request != null && (request.isSecure()
                    || "https".equalsIgnoreCase(request.getHeader("X-Forwarded-Proto"))));
        cookie.setSecure(secure);
        response.addCookie(cookie);
    }

    private static String hmacBase64Url(String payload) {
        try {
            Mac mac = Mac.getInstance("HmacSHA256");
            mac.init(new SecretKeySpec(SIGNING_KEY, "HmacSHA256"));
            byte[] digest = mac.doFinal(payload.getBytes(StandardCharsets.UTF_8));
            return Base64.getUrlEncoder().withoutPadding().encodeToString(digest);
        } catch (Exception ex) {
            throw new IllegalStateException("HMAC computation failed", ex);
        }
    }
}
