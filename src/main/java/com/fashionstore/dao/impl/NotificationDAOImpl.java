package com.fashionstore.dao.impl;

import com.fashionstore.dao.NotificationDAO;
import com.fashionstore.exception.DataAccessException;
import com.fashionstore.model.Notification;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import javax.sql.DataSource;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

public class NotificationDAOImpl implements NotificationDAO {

    private static final Logger log = LoggerFactory.getLogger(NotificationDAOImpl.class);
    private final DataSource dataSource;

    public NotificationDAOImpl(DataSource dataSource) {
        this.dataSource = Objects.requireNonNull(dataSource, "dataSource must not be null");
    }

    @Override
    public Notification create(Notification notification) {
        String sql = "INSERT INTO notifications(user_id, type, title, message, link_url) VALUES (?, ?, ?, ?, ?)";
        try (Connection conn = dataSource.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setInt(1, notification.getUserId());
            ps.setString(2, notification.getType());
            ps.setString(3, notification.getTitle());
            ps.setString(4, notification.getMessage());
            ps.setString(5, notification.getLinkUrl());
            ps.executeUpdate();
            try (ResultSet keys = ps.getGeneratedKeys()) {
                if (keys.next()) {
                    notification.setNotificationId(keys.getLong(1));
                }
            }
            notification.setCreatedAt(new java.sql.Timestamp(System.currentTimeMillis()));
            return notification;
        } catch (SQLException e) {
            log.error("Failed to create notification userId={}", notification.getUserId(), e);
            throw new DataAccessException("Failed to create notification", e);
        }
    }

    @Override
    public List<Notification> getRecentForUser(int userId, int limit) {
        String sql = "SELECT notification_id, user_id, type, title, message, link_url, is_read, created_at "
                   + "FROM notifications WHERE user_id = ? ORDER BY created_at DESC, notification_id DESC LIMIT ?";
        List<Notification> list = new ArrayList<>();
        try (Connection conn = dataSource.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, userId);
            ps.setInt(2, Math.max(1, limit));
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    Notification n = new Notification();
                    n.setNotificationId(rs.getLong("notification_id"));
                    n.setUserId(rs.getInt("user_id"));
                    n.setType(rs.getString("type"));
                    n.setTitle(rs.getString("title"));
                    n.setMessage(rs.getString("message"));
                    n.setLinkUrl(rs.getString("link_url"));
                    n.setRead(rs.getBoolean("is_read"));
                    n.setCreatedAt(rs.getTimestamp("created_at"));
                    list.add(n);
                }
            }
            return list;
        } catch (SQLException e) {
            log.error("Failed to load notifications userId={}", userId, e);
            throw new DataAccessException("Failed to load notifications", e);
        }
    }

    @Override
    public int countUnread(int userId) {
        String sql = "SELECT COUNT(*) FROM notifications WHERE user_id = ? AND is_read = FALSE";
        try (Connection conn = dataSource.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, userId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? rs.getInt(1) : 0;
            }
        } catch (SQLException e) {
            log.error("Failed to count unread notifications userId={}", userId, e);
            throw new DataAccessException("Failed to count unread notifications", e);
        }
    }

    @Override
    public boolean markAsRead(long notificationId, int userId) {
        String sql = "UPDATE notifications SET is_read = TRUE WHERE notification_id = ? AND user_id = ?";
        try (Connection conn = dataSource.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, notificationId);
            ps.setInt(2, userId);
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            log.error("Failed to mark notificationId={} read", notificationId, e);
            throw new DataAccessException("Failed to mark notification read", e);
        }
    }

    @Override
    public void markAllAsRead(int userId) {
        String sql = "UPDATE notifications SET is_read = TRUE WHERE user_id = ? AND is_read = FALSE";
        try (Connection conn = dataSource.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, userId);
            ps.executeUpdate();
        } catch (SQLException e) {
            log.error("Failed to mark all notifications read for userId={}", userId, e);
            throw new DataAccessException("Failed to mark notifications read", e);
        }
    }
}
