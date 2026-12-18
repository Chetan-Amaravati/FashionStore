package com.fashionstore.util;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * In-memory token-bucket rate limiter keyed by client IP / email identifier.
 */
public class RateLimiter {

    private final int maxTokens;
    private final double refillTokensPerSecond;
    private final Map<String, Bucket> buckets = new ConcurrentHashMap<>();

    public RateLimiter(int maxTokens, double refillTokensPerSecond) {
        this.maxTokens = maxTokens;
        this.refillTokensPerSecond = refillTokensPerSecond;
    }

    public boolean tryConsume(String key) {
        if (key == null || key.isBlank()) {
            return true;
        }
        long nowNanos = System.nanoTime();
        Bucket bucket = buckets.computeIfAbsent(key, k -> new Bucket(maxTokens, nowNanos));
        synchronized (bucket) {
            double elapsedSeconds = (nowNanos - bucket.lastRefillNanos) / 1_000_000_000.0;
            if (elapsedSeconds > 0) {
                bucket.tokens = Math.min(maxTokens, bucket.tokens + elapsedSeconds * refillTokensPerSecond);
                bucket.lastRefillNanos = nowNanos;
            }
            if (bucket.tokens >= 1.0) {
                bucket.tokens -= 1.0;
                return true;
            }
            return false;
        }
    }

    public void reset(String key) {
        if (key != null) {
            buckets.remove(key);
        }
    }

    private static final class Bucket {
        double tokens;
        long lastRefillNanos;

        Bucket(double tokens, long lastRefillNanos) {
            this.tokens = tokens;
            this.lastRefillNanos = lastRefillNanos;
        }
    }
}
