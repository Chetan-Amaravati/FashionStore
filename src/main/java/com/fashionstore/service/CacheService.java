package com.fashionstore.service;

import com.fashionstore.model.Category;
import com.fashionstore.model.Color;
import com.fashionstore.model.Product;
import com.fashionstore.model.Size;
import com.github.benmanes.caffeine.cache.Cache;
import com.github.benmanes.caffeine.cache.Caffeine;
import com.github.benmanes.caffeine.cache.stats.CacheStats;

import java.time.Duration;
import java.util.List;
import java.util.Map;
import java.util.function.Supplier;

/**
 * In-memory Caffeine cache for hot catalog read paths (categories, filters, featured products, product detail),
 * invalidated automatically on admin mutations, stock updates, and reviews.
 */
public class CacheService {

    private final Cache<String, Object> catalogCache;
    private final Cache<Integer, Product> productCache;

    public CacheService() {
        this.catalogCache = Caffeine.newBuilder()
                .maximumSize(256)
                .expireAfterWrite(Duration.ofMinutes(10))
                .recordStats()
                .build();
        this.productCache = Caffeine.newBuilder()
                .maximumSize(512)
                .expireAfterWrite(Duration.ofMinutes(5))
                .recordStats()
                .build();
    }

    @SuppressWarnings("unchecked")
    public List<Category> getOrLoadCategories(Supplier<List<Category>> loader) {
        return (List<Category>) catalogCache.get("categories:all", k -> List.copyOf(loader.get()));
    }

    @SuppressWarnings("unchecked")
    public List<Size> getOrLoadSizes(Supplier<List<Size>> loader) {
        return (List<Size>) catalogCache.get("sizes:all", k -> List.copyOf(loader.get()));
    }

    @SuppressWarnings("unchecked")
    public List<Color> getOrLoadColors(Supplier<List<Color>> loader) {
        return (List<Color>) catalogCache.get("colors:all", k -> List.copyOf(loader.get()));
    }

    @SuppressWarnings("unchecked")
    public List<Product> getOrLoadFeatured(int limit, Supplier<List<Product>> loader) {
        return (List<Product>) catalogCache.get("featured:" + limit, k -> List.copyOf(loader.get()));
    }

    public Product getOrLoadProduct(int productId, Supplier<Product> loader) {
        Product cached = productCache.getIfPresent(productId);
        if (cached != null) {
            return cached;
        }
        Product loaded = loader.get();
        if (loaded != null) {
            productCache.put(productId, loaded);
        }
        return loaded;
    }

    public void invalidateProduct(int productId) {
        productCache.invalidate(productId);
        catalogCache.asMap().keySet().removeIf(k -> k.startsWith("featured:"));
    }

    public void invalidateAllCatalog() {
        catalogCache.invalidateAll();
        productCache.invalidateAll();
    }

    public Map<String, Object> getCacheStatsSummary() {
        CacheStats cStats = catalogCache.stats();
        CacheStats pStats = productCache.stats();
        return Map.of(
                "catalogSize", catalogCache.estimatedSize(),
                "catalogHitRate", Math.round(cStats.hitRate() * 1000.0) / 10.0,
                "productSize", productCache.estimatedSize(),
                "productHitRate", Math.round(pStats.hitRate() * 1000.0) / 10.0
        );
    }
}
