package com.fashionstore.dao.impl;

import com.fashionstore.dao.UserDAO;
import com.fashionstore.exception.DataAccessException;
import com.fashionstore.model.User;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import javax.sql.DataSource;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.Objects;

public class UserDAOImpl implements UserDAO {

    private static final Logger log = LoggerFactory.getLogger(UserDAOImpl.class);
    private final DataSource dataSource;

    public UserDAOImpl(DataSource dataSource) {
        this.dataSource = Objects.requireNonNull(dataSource, "dataSource must not be null");
    }

    @Override
    public boolean registerUser(User user) {
        String sql = "INSERT INTO users(name, email, password, phone, address) VALUES (?, ?, ?, ?, ?)";
        try (Connection conn = dataSource.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, user.getName());
            ps.setString(2, user.getEmail());
            ps.setString(3, user.getPassword());
            ps.setString(4, user.getPhone());
            ps.setString(5, user.getAddress());
            int rows = ps.executeUpdate();
            if (rows > 0) {
                try (ResultSet keys = ps.getGeneratedKeys()) {
                    if (keys.next()) {
                        user.setUserId(keys.getInt(1));
                    }
                }
                return true;
            }
            return false;
        } catch (SQLException e) {
            log.error("Failed to register user with email={}", user.getEmail(), e);
            throw new DataAccessException("Failed to register user", e);
        }
    }

    @Override
    public User loginUser(String email, String password) {
        String sql = "SELECT user_id, name, email, password, phone, address, created_at "
                   + "FROM users WHERE email = ? AND password = ?";
        try (Connection conn = dataSource.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, email);
            ps.setString(2, password);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? extractUser(rs) : null;
            }
        } catch (SQLException e) {
            log.error("Failed to authenticate user email={}", email, e);
            throw new DataAccessException("Failed to authenticate user", e);
        }
    }

    @Override
    public User getUserById(int userId) {
        String sql = "SELECT user_id, name, email, password, phone, address, created_at "
                   + "FROM users WHERE user_id = ?";
        try (Connection conn = dataSource.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, userId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? extractUser(rs) : null;
            }
        } catch (SQLException e) {
            log.error("Failed to load user userId={}", userId, e);
            throw new DataAccessException("Failed to load user by ID", e);
        }
    }

    @Override
    public User getUserByEmail(String email) {
        String sql = "SELECT user_id, name, email, password, phone, address, created_at "
                   + "FROM users WHERE email = ?";
        try (Connection conn = dataSource.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, email);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? extractUser(rs) : null;
            }
        } catch (SQLException e) {
            log.error("Failed to load user email={}", email, e);
            throw new DataAccessException("Failed to load user by email", e);
        }
    }

    @Override
    public User getUserByPhone(String phone) {
        String sql = "SELECT user_id, name, email, password, phone, address, created_at "
                   + "FROM users WHERE phone = ?";
        try (Connection conn = dataSource.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, phone);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? extractUser(rs) : null;
            }
        } catch (SQLException e) {
            log.error("Failed to load user phone={}", phone, e);
            throw new DataAccessException("Failed to load user by phone", e);
        }
    }

    @Override
    public boolean updateUser(User user) {
        String sql = "UPDATE users SET name = ?, email = ?, phone = ?, address = ? WHERE user_id = ?";
        try (Connection conn = dataSource.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, user.getName());
            ps.setString(2, user.getEmail());
            ps.setString(3, user.getPhone());
            ps.setString(4, user.getAddress());
            ps.setInt(5, user.getUserId());
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            log.error("Failed to update user userId={}", user.getUserId(), e);
            throw new DataAccessException("Failed to update user profile", e);
        }
    }

    @Override
    public boolean updatePassword(int userId, String newPassword) {
        String sql = "UPDATE users SET password = ? WHERE user_id = ?";
        try (Connection conn = dataSource.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, newPassword);
            ps.setInt(2, userId);
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            log.error("Failed to update password for userId={}", userId, e);
            throw new DataAccessException("Failed to update password", e);
        }
    }

    @Override
    public boolean emailExists(String email) {
        String sql = "SELECT 1 FROM users WHERE email = ? LIMIT 1";
        try (Connection conn = dataSource.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, email);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next();
            }
        } catch (SQLException e) {
            log.error("Failed to check email existence email={}", email, e);
            throw new DataAccessException("Failed to check email existence", e);
        }
    }

    private User extractUser(ResultSet rs) throws SQLException {
        User user = new User();
        user.setUserId(rs.getInt("user_id"));
        user.setName(rs.getString("name"));
        user.setEmail(rs.getString("email"));
        user.setPassword(rs.getString("password"));
        user.setPhone(rs.getString("phone"));
        user.setAddress(rs.getString("address"));
        user.setCreatedAt(rs.getTimestamp("created_at"));
        return user;
    }
}
