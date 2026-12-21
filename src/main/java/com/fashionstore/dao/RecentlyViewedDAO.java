package com.fashionstore.dao;

import com.fashionstore.model.Product;

import java.util.List;

public interface RecentlyViewedDAO {

    void recordView(int userId, int productId);

    List<Product> getRecentlyViewedProducts(int userId, int excludeProductId, int limit);
}
