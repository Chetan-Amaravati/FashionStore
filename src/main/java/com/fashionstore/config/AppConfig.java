package com.fashionstore.config;

/**
 * Central application configuration read from environment variables or JVM system properties,
 * with safe local development defaults.
 */
public final class AppConfig {

    private static final String DEFAULT_DB_URL =
            "jdbc:mysql://localhost:3306/fashion_store?useSSL=false&allowPublicKeyRetrieval=true&serverTimezone=UTC";
    private static final String DEFAULT_DB_USER = "root";
    private static final String DEFAULT_DB_PASSWORD = "root";
    private static final int DEFAULT_DB_POOL_SIZE = 10;

    private AppConfig() {
    }

    public static String get(String key, String defaultValue) {
        String sysProp = System.getProperty(key);
        if (sysProp != null && !sysProp.isBlank()) {
            return sysProp.trim();
        }
        String env = System.getenv(key);
        if (env != null && !env.isBlank()) {
            return env.trim();
        }
        return defaultValue;
    }

    public static int getInt(String key, int defaultValue) {
        String raw = get(key, null);
        if (raw == null) {
            return defaultValue;
        }
        try {
            return Integer.parseInt(raw);
        } catch (NumberFormatException ex) {
            return defaultValue;
        }
    }

    public static boolean getBoolean(String key, boolean defaultValue) {
        String raw = get(key, null);
        if (raw == null) {
            return defaultValue;
        }
        return Boolean.parseBoolean(raw);
    }

    public static String getDbUrl() {
        return get("DB_URL", DEFAULT_DB_URL);
    }

    public static String getDbUser() {
        return get("DB_USER", DEFAULT_DB_USER);
    }

    public static String getDbPassword() {
        return get("DB_PASSWORD", DEFAULT_DB_PASSWORD);
    }

    public static int getDbPoolSize() {
        return Math.max(2, getInt("DB_POOL_SIZE", DEFAULT_DB_POOL_SIZE));
    }

    public static String getAppBaseUrl() {
        return get("APP_BASE_URL", "http://localhost:8080");
    }
}
