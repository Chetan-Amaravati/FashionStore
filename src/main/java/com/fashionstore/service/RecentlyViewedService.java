package com.fashionstore.service;

import com.fashionstore.dao.RecentlyViewedDAO;
import com.fashionstore.model.Product;

import java.util.List;
import java.util.Objects;

/**
 * Records and queries recently viewed products per customer.
 */
public class RecentlyViewedService {

    private final RecentlyViewedDAO recentlyViewedDAO;

    public RecentlyViewedService(RecentlyViewedDAO recentlyViewedDAO) {
        this.recentlyViewedDAO = Objects.requireNonNull(recentlyViewedDAO, "recentlyViewedDAO must not be null");
    }

    public void recordView(int userId, int productId) {
        recentlyViewedDAO.recordView(userId, productId);
    }

    public List<Product> getRecentlyViewed(int userId, int excludeProductId, int limit) {
        return recentlyViewedDAO.getRecentlyViewedProducts(userId, excludeProductId, limit);
    }
}
