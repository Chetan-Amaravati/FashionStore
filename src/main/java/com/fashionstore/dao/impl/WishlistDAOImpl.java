package com.fashionstore.dao.impl;

import com.fashionstore.dao.WishlistDAO;
import com.fashionstore.exception.DataAccessException;
import com.fashionstore.model.WishlistItem;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import javax.sql.DataSource;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;

public class WishlistDAOImpl implements WishlistDAO {

    private static final Logger log = LoggerFactory.getLogger(WishlistDAOImpl.class);
    private final DataSource dataSource;

    public WishlistDAOImpl(DataSource dataSource) {
        this.dataSource = Objects.requireNonNull(dataSource, "dataSource must not be null");
    }

    @Override
    public List<WishlistItem> getWishlistByUser(int userId) {
        String sql = "SELECT w.wishlist_id, w.user_id, w.product_id, w.saved_price, w.created_at, "
                   + "p.name, p.slug, p.price AS current_price, p.image_url, "
                   + "COALESCE((SELECT SUM(pv.stock_quantity) FROM product_variants pv WHERE pv.product_id = p.product_id), 0) AS total_stock "
                   + "FROM wishlists w "
                   + "JOIN products p ON w.product_id = p.product_id "
                   + "WHERE w.user_id = ? ORDER BY w.created_at DESC";
        List<WishlistItem> items = new ArrayList<>();
        try (Connection conn = dataSource.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, userId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    WishlistItem w = new WishlistItem();
                    w.setWishlistId(rs.getInt("wishlist_id"));
                    w.setUserId(rs.getInt("user_id"));
                    w.setProductId(rs.getInt("product_id"));
                    w.setSavedPrice(rs.getDouble("saved_price"));
                    w.setCreatedAt(rs.getTimestamp("created_at"));
                    w.setProductName(rs.getString("name"));
                    w.setProductSlug(rs.getString("slug"));
                    w.setCurrentPrice(rs.getDouble("current_price"));
                    w.setImageUrl(rs.getString("image_url"));
                    w.setTotalStock(rs.getInt("total_stock"));
                    items.add(w);
                }
            }
            return items;
        } catch (SQLException e) {
            log.error("Failed to fetch wishlist for userId={}", userId, e);
            throw new DataAccessException("Failed to fetch wishlist", e);
        }
    }

    @Override
    public Set<Integer> getWishlistProductIdsByUser(int userId) {
        String sql = "SELECT product_id FROM wishlists WHERE user_id = ?";
        Set<Integer> ids = new HashSet<>();
        try (Connection conn = dataSource.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, userId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    ids.add(rs.getInt(1));
                }
            }
            return ids;
        } catch (SQLException e) {
            log.error("Failed to fetch wishlist IDs for userId={}", userId, e);
            throw new DataAccessException("Failed to fetch wishlist IDs", e);
        }
    }

    @Override
    public boolean isInWishlist(int userId, int productId) {
        String sql = "SELECT 1 FROM wishlists WHERE user_id = ? AND product_id = ? LIMIT 1";
        try (Connection conn = dataSource.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, userId);
            ps.setInt(2, productId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next();
            }
        } catch (SQLException e) {
            log.error("Failed to check wishlist userId={} productId={}", userId, productId, e);
            throw new DataAccessException("Failed to check wishlist", e);
        }
    }

    @Override
    public boolean toggleWishlist(int userId, int productId, double currentPrice) {
        if (isInWishlist(userId, productId)) {
            removeFromWishlist(userId, productId);
            return false;
        }
        String sql = "INSERT INTO wishlists(user_id, product_id, saved_price) VALUES (?, ?, ?) "
                   + "ON DUPLICATE KEY UPDATE saved_price = VALUES(saved_price)";
        try (Connection conn = dataSource.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, userId);
            ps.setInt(2, productId);
            ps.setDouble(3, currentPrice);
            ps.executeUpdate();
            return true;
        } catch (SQLException e) {
            log.error("Failed to add wishlist userId={} productId={}", userId, productId, e);
            throw new DataAccessException("Failed to update wishlist", e);
        }
    }

    @Override
    public boolean removeFromWishlist(int userId, int productId) {
        String sql = "DELETE FROM wishlists WHERE user_id = ? AND product_id = ?";
        try (Connection conn = dataSource.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, userId);
            ps.setInt(2, productId);
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            log.error("Failed to remove wishlist userId={} productId={}", userId, productId, e);
            throw new DataAccessException("Failed to remove wishlist item", e);
        }
    }

    @Override
    public List<Integer> findUserIdsWishlistingProduct(int productId) {
        String sql = "SELECT DISTINCT user_id FROM wishlists WHERE product_id = ?";
        List<Integer> userIds = new ArrayList<>();
        try (Connection conn = dataSource.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, productId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    userIds.add(rs.getInt(1));
                }
            }
            return userIds;
        } catch (SQLException e) {
            log.error("Failed to find wishlist users for productId={}", productId, e);
            throw new DataAccessException("Failed to query wishlist subscribers", e);
        }
    }
}
