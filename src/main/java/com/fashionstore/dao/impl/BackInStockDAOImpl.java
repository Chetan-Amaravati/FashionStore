package com.fashionstore.dao.impl;

import com.fashionstore.dao.BackInStockDAO;
import com.fashionstore.exception.DataAccessException;
import com.fashionstore.model.BackInStockSubscription;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import javax.sql.DataSource;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Types;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.stream.Collectors;

public class BackInStockDAOImpl implements BackInStockDAO {

    private static final Logger log = LoggerFactory.getLogger(BackInStockDAOImpl.class);
    private final DataSource dataSource;

    public BackInStockDAOImpl(DataSource dataSource) {
        this.dataSource = Objects.requireNonNull(dataSource, "dataSource must not be null");
    }

    @Override
    public void subscribe(Integer userId, String email, int variantId) {
        String sql = "INSERT INTO back_in_stock_subscriptions(user_id, email, variant_id, notified_at) "
                   + "VALUES (?, ?, ?, NULL) "
                   + "ON DUPLICATE KEY UPDATE user_id = COALESCE(VALUES(user_id), user_id), notified_at = NULL";
        try (Connection conn = dataSource.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            if (userId != null) {
                ps.setInt(1, userId);
            } else {
                ps.setNull(1, Types.INTEGER);
            }
            ps.setString(2, email);
            ps.setInt(3, variantId);
            ps.executeUpdate();
        } catch (SQLException e) {
            log.error("Failed to save back-in-stock subscription variantId={} email={}", variantId, email, e);
            throw new DataAccessException("Failed to subscribe for stock alert", e);
        }
    }

    @Override
    public List<BackInStockSubscription> findPendingByVariant(int variantId) {
        String sql = "SELECT subscription_id, user_id, email, variant_id, notified_at, created_at "
                   + "FROM back_in_stock_subscriptions WHERE variant_id = ? AND notified_at IS NULL";
        List<BackInStockSubscription> list = new ArrayList<>();
        try (Connection conn = dataSource.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, variantId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    BackInStockSubscription s = new BackInStockSubscription();
                    s.setSubscriptionId(rs.getLong("subscription_id"));
                    int uid = rs.getInt("user_id");
                    s.setUserId(rs.wasNull() ? null : uid);
                    s.setEmail(rs.getString("email"));
                    s.setVariantId(rs.getInt("variant_id"));
                    s.setNotifiedAt(rs.getTimestamp("notified_at"));
                    s.setCreatedAt(rs.getTimestamp("created_at"));
                    list.add(s);
                }
            }
            return list;
        } catch (SQLException e) {
            log.error("Failed to load pending back-in-stock subscriptions variantId={}", variantId, e);
            throw new DataAccessException("Failed to load stock alert subscribers", e);
        }
    }

    @Override
    public void markNotified(List<Long> subscriptionIds) {
        if (subscriptionIds == null || subscriptionIds.isEmpty()) {
            return;
        }
        String placeholders = subscriptionIds.stream().map(id -> "?").collect(Collectors.joining(","));
        String sql = "UPDATE back_in_stock_subscriptions SET notified_at = CURRENT_TIMESTAMP "
                   + "WHERE subscription_id IN (" + placeholders + ")";
        try (Connection conn = dataSource.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            for (int i = 0; i < subscriptionIds.size(); i++) {
                ps.setLong(i + 1, subscriptionIds.get(i));
            }
            ps.executeUpdate();
        } catch (SQLException e) {
            log.error("Failed to mark back-in-stock notifications sent", e);
            throw new DataAccessException("Failed to update stock alert records", e);
        }
    }
}
