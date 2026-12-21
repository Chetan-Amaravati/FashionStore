package com.fashionstore.dao.impl;

import com.fashionstore.dao.RecentlyViewedDAO;
import com.fashionstore.exception.DataAccessException;
import com.fashionstore.model.Product;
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

public class RecentlyViewedDAOImpl implements RecentlyViewedDAO {

    private static final Logger log = LoggerFactory.getLogger(RecentlyViewedDAOImpl.class);
    private final DataSource dataSource;

    public RecentlyViewedDAOImpl(DataSource dataSource) {
        this.dataSource = Objects.requireNonNull(dataSource, "dataSource must not be null");
    }

    @Override
    public void recordView(int userId, int productId) {
        String sql = "INSERT INTO recently_viewed(user_id, product_id, viewed_at) VALUES (?, ?, CURRENT_TIMESTAMP) "
                   + "ON DUPLICATE KEY UPDATE viewed_at = CURRENT_TIMESTAMP";
        try (Connection conn = dataSource.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, userId);
            ps.setInt(2, productId);
            ps.executeUpdate();
        } catch (SQLException e) {
            log.error("Failed to record recently viewed userId={} productId={}", userId, productId, e);
            throw new DataAccessException("Failed to record view", e);
        }
    }

    @Override
    public List<Product> getRecentlyViewedProducts(int userId, int excludeProductId, int limit) {
        String sql = "SELECT p.product_id, p.name, p.slug, p.price, p.image_url, p.avg_rating, p.review_count "
                   + "FROM recently_viewed rv "
                   + "JOIN products p ON rv.product_id = p.product_id "
                   + "WHERE rv.user_id = ? AND rv.product_id <> ? AND p.active = TRUE "
                   + "ORDER BY rv.viewed_at DESC LIMIT ?";
        List<Product> list = new ArrayList<>();
        try (Connection conn = dataSource.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, userId);
            ps.setInt(2, excludeProductId);
            ps.setInt(3, Math.max(1, limit));
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    Product p = new Product();
                    p.setProductId(rs.getInt("product_id"));
                    p.setName(rs.getString("name"));
                    p.setSlug(rs.getString("slug"));
                    p.setPrice(rs.getDouble("price"));
                    p.setImageUrl(rs.getString("image_url"));
                    p.setAvgRating(rs.getDouble("avg_rating"));
                    p.setReviewCount(rs.getInt("review_count"));
                    list.add(p);
                }
            }
            return list;
        } catch (SQLException e) {
            log.error("Failed to load recently viewed for userId={}", userId, e);
            throw new DataAccessException("Failed to load recently viewed products", e);
        }
    }
}
