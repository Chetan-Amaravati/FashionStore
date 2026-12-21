package com.fashionstore.service;

import com.fashionstore.dao.OrderDAO;
import com.fashionstore.dao.ReviewDAO;
import com.fashionstore.exception.ConflictException;
import com.fashionstore.exception.UnauthorizedException;
import com.fashionstore.exception.ValidationException;
import com.fashionstore.model.ProductReview;
import com.fashionstore.util.ValidationUtil;

import java.util.List;
import java.util.Objects;

/**
 * Verified-buyer product reviews and ratings service.
 */
public class ReviewService {

    private final ReviewDAO reviewDAO;
    private final OrderDAO orderDAO;
    private final CacheService cacheService;

    public ReviewService(ReviewDAO reviewDAO, OrderDAO orderDAO) {
        this(reviewDAO, orderDAO, null);
    }

    public ReviewService(ReviewDAO reviewDAO, OrderDAO orderDAO, CacheService cacheService) {
        this.reviewDAO = Objects.requireNonNull(reviewDAO, "reviewDAO must not be null");
        this.orderDAO = Objects.requireNonNull(orderDAO, "orderDAO must not be null");
        this.cacheService = cacheService;
    }

    public List<ProductReview> getReviews(int productId) {
        return reviewDAO.getReviewsForProduct(productId);
    }

    public boolean canUserReview(int userId, int productId) {
        return orderDAO.hasUserPurchasedProduct(userId, productId)
                && !reviewDAO.hasUserReviewed(userId, productId);
    }

    public void submitReview(int userId, int productId, int rating, String title, String comment) {
        if (rating < 1 || rating > 5) {
            throw new ValidationException("Rating must be between 1 and 5 stars");
        }
        String cleanComment = ValidationUtil.trimToNull(comment);
        if (cleanComment == null || cleanComment.length() < 5 || cleanComment.length() > 1500) {
            throw new ValidationException("Review comment must be between 5 and 1500 characters");
        }
        String cleanTitle = ValidationUtil.trimToNull(title);
        if (cleanTitle != null && cleanTitle.length() > 150) {
            cleanTitle = cleanTitle.substring(0, 150);
        }

        if (!orderDAO.hasUserPurchasedProduct(userId, productId)) {
            throw new UnauthorizedException("Only verified buyers of this product can leave a review");
        }
        if (reviewDAO.hasUserReviewed(userId, productId)) {
            throw new ConflictException("You have already reviewed this product");
        }

        ProductReview review = new ProductReview();
        review.setProductId(productId);
        review.setUserId(userId);
        review.setRating(rating);
        review.setTitle(cleanTitle != null ? cleanTitle : "Verified Purchase Review");
        review.setComment(cleanComment);
        review.setVerifiedPurchase(true);

        reviewDAO.addReviewAndRefreshProductStats(review);
        if (cacheService != null) {
            cacheService.invalidateProduct(productId);
        }
    }
}
