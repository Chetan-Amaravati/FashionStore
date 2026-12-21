package com.fashionstore.dao.impl;

import com.fashionstore.dao.ReviewDAO;
import com.fashionstore.exception.DataAccessException;
import com.fashionstore.model.ProductReview;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import javax.sql.DataSource;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

public class ReviewDAOImpl implements ReviewDAO {

    private static final Logger log = LoggerFactory.getLogger(ReviewDAOImpl.class);
    private final DataSource dataSource;

    public ReviewDAOImpl(DataSource dataSource) {
        this.dataSource = Objects.requireNonNull(dataSource, "dataSource must not be null");
    }

    @Override
    public List<ProductReview> getReviewsForProduct(int productId) {
        String sql = "SELECT r.review_id, r.product_id, r.user_id, u.name AS reviewer_name, "
                   + "r.rating, r.title, r.comment, r.verified_purchase, r.created_at "
                   + "FROM product_reviews r "
                   + "JOIN users u ON r.user_id = u.user_id "
                   + "WHERE r.product_id = ? ORDER BY r.created_at DESC";
        List<ProductReview> list = new ArrayList<>();
        try (Connection conn = dataSource.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, productId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    ProductReview r = new ProductReview();
                    r.setReviewId(rs.getInt("review_id"));
                    r.setProductId(rs.getInt("product_id"));
                    r.setUserId(rs.getInt("user_id"));
                    r.setReviewerName(rs.getString("reviewer_name"));
                    r.setRating(rs.getInt("rating"));
                    r.setTitle(rs.getString("title"));
                    r.setComment(rs.getString("comment"));
                    r.setVerifiedPurchase(rs.getBoolean("verified_purchase"));
                    r.setCreatedAt(rs.getTimestamp("created_at"));
                    list.add(r);
                }
            }
            return list;
        } catch (SQLException e) {
            log.error("Failed to fetch reviews for productId={}", productId, e);
            throw new DataAccessException("Failed to load reviews", e);
        }
    }

    @Override
    public boolean hasUserReviewed(int userId, int productId) {
        String sql = "SELECT 1 FROM product_reviews WHERE user_id = ? AND product_id = ? LIMIT 1";
        try (Connection conn = dataSource.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, userId);
            ps.setInt(2, productId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next();
            }
        } catch (SQLException e) {
            log.error("Failed to check review userId={} productId={}", userId, productId, e);
            throw new DataAccessException("Failed to check review status", e);
        }
    }

    @Override
    public void addReviewAndRefreshProductStats(ProductReview review) {
        String insertSql = "INSERT INTO product_reviews(product_id, user_id, rating, title, comment, verified_purchase) "
                         + "VALUES (?, ?, ?, ?, ?, ?)";
        String statsSql = "UPDATE products SET "
                        + "avg_rating = COALESCE((SELECT ROUND(AVG(rating), 2) FROM product_reviews WHERE product_id = ?), 0), "
                        + "review_count = (SELECT COUNT(*) FROM product_reviews WHERE product_id = ?) "
                        + "WHERE product_id = ?";
        try (Connection conn = dataSource.getConnection()) {
            boolean prev = conn.getAutoCommit();
            conn.setAutoCommit(false);
            try {
                try (PreparedStatement ps = conn.prepareStatement(insertSql)) {
                    ps.setInt(1, review.getProductId());
                    ps.setInt(2, review.getUserId());
                    ps.setInt(3, review.getRating());
                    ps.setString(4, review.getTitle());
                    ps.setString(5, review.getComment());
                    ps.setBoolean(6, review.isVerifiedPurchase());
                    ps.executeUpdate();
                }
                try (PreparedStatement ps = conn.prepareStatement(statsSql)) {
                    ps.setInt(1, review.getProductId());
                    ps.setInt(2, review.getProductId());
                    ps.setInt(3, review.getProductId());
                    ps.executeUpdate();
                }
                conn.commit();
            } catch (SQLException e) {
                conn.rollback();
                throw e;
            } finally {
                conn.setAutoCommit(prev);
            }
        } catch (SQLException e) {
            log.error("Failed to submit review productId={} userId={}", review.getProductId(), review.getUserId(), e);
            throw new DataAccessException("Failed to submit product review", e);
        }
    }
}
