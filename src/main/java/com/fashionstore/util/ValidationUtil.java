package com.fashionstore.util;

import com.fashionstore.exception.ValidationException;

import java.util.regex.Pattern;

/**
 * Server-side input validation and sanitization helpers.
 */
public final class ValidationUtil {

    private static final Pattern EMAIL_PATTERN =
            Pattern.compile("^[A-Za-z0-9+_.-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$");
    private static final Pattern PHONE_DIGITS = Pattern.compile("^[0-9]{10,15}$");
    private static final Pattern HAS_UPPER = Pattern.compile(".*[A-Z].*");
    private static final Pattern HAS_LOWER = Pattern.compile(".*[a-z].*");
    private static final Pattern HAS_DIGIT = Pattern.compile(".*[0-9].*");

    private ValidationUtil() {
    }

    public static String requireName(String raw, String fieldLabel) {
        String clean = trimToNull(raw);
        if (clean == null || clean.length() < 2 || clean.length() > 100) {
            throw new ValidationException(fieldLabel + " must be between 2 and 100 characters");
        }
        return clean;
    }

    public static String requireEmail(String raw) {
        String clean = trimToNull(raw);
        if (clean == null || clean.length() > 150 || !EMAIL_PATTERN.matcher(clean).matches()) {
            throw new ValidationException("Please enter a valid email address");
        }
        return clean.toLowerCase();
    }

    public static void requireStrongPassword(String password) {
        if (password == null || password.length() < 8 || password.length() > 128) {
            throw new ValidationException("Password must be between 8 and 128 characters");
        }
        if (!HAS_UPPER.matcher(password).matches()
                || !HAS_LOWER.matcher(password).matches()
                || !HAS_DIGIT.matcher(password).matches()) {
            throw new ValidationException("Password must include uppercase, lowercase, and at least one digit");
        }
    }

    public static String requirePhone(String raw) {
        String clean = trimToNull(raw);
        if (clean == null) {
            return "";
        }
        String digits = clean.replaceAll("[\\s+()-]", "");
        if (!PHONE_DIGITS.matcher(digits).matches()) {
            throw new ValidationException("Phone number must contain 10 to 15 digits");
        }
        return clean;
    }

    public static String requireAddress(String raw) {
        String clean = trimToNull(raw);
        if (clean == null || clean.length() < 5 || clean.length() > 500) {
            throw new ValidationException("Address must be between 5 and 500 characters");
        }
        return clean;
    }

    public static int requireQuantity(int quantity, int max) {
        if (quantity < 1 || quantity > max) {
            throw new ValidationException("Quantity must be between 1 and " + max);
        }
        return quantity;
    }

    public static void validatePriceBounds(Double minPrice, Double maxPrice) {
        if (minPrice != null && minPrice < 0) {
            throw new ValidationException("Minimum price cannot be negative");
        }
        if (maxPrice != null && maxPrice < 0) {
            throw new ValidationException("Maximum price cannot be negative");
        }
        if (minPrice != null && maxPrice != null && minPrice > maxPrice) {
            throw new ValidationException("Minimum price cannot exceed maximum price");
        }
    }

    public static String trimToNull(String raw) {
        if (raw == null) {
            return null;
        }
        String trimmed = raw.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }
}
