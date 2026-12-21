package com.fashionstore.dao;

import com.fashionstore.model.ProductReview;

import java.util.List;

public interface ReviewDAO {

    List<ProductReview> getReviewsForProduct(int productId);

    boolean hasUserReviewed(int userId, int productId);

    void addReviewAndRefreshProductStats(ProductReview review);
}
