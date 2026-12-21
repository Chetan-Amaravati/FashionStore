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
import java.sql.Timestamp;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

public class UserDAOImpl implements UserDAO {

    private static final Logger log = LoggerFactory.getLogger(UserDAOImpl.class);
    private static final String USER_COLUMNS =
            "user_id, name, email, password, phone, address, role, email_verified, enabled, "
          + "password_needs_rehash, failed_login_attempts, locked_until, created_at";

    private final DataSource dataSource;

    public UserDAOImpl(DataSource dataSource) {
        this.dataSource = Objects.requireNonNull(dataSource, "dataSource must not be null");
    }

    @Override
    public boolean registerUser(User user) {
        String sql = "INSERT INTO users(name, email, password, phone, address, role, email_verified, enabled, password_needs_rehash) "
                   + "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?)";
        try (Connection conn = dataSource.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, user.getName());
            ps.setString(2, user.getEmail());
            ps.setString(3, user.getPassword());
            ps.setString(4, user.getPhone());
            ps.setString(5, user.getAddress());
            ps.setString(6, user.getRole() != null ? user.getRole() : "CUSTOMER");
            ps.setBoolean(7, user.isEmailVerified());
            ps.setBoolean(8, user.isEnabled());
            ps.setBoolean(9, user.isPasswordNeedsRehash());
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
    public User getUserById(int userId) {
        String sql = "SELECT " + USER_COLUMNS + " FROM users WHERE user_id = ?";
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
        String sql = "SELECT " + USER_COLUMNS + " FROM users WHERE email = ?";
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
        String sql = "SELECT " + USER_COLUMNS + " FROM users WHERE phone = ?";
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
    public boolean updatePassword(int userId, String passwordHash) {
        return upgradePasswordHash(userId, passwordHash);
    }

    @Override
    public boolean upgradePasswordHash(int userId, String bcryptHash) {
        String sql = "UPDATE users SET password = ?, password_needs_rehash = FALSE WHERE user_id = ?";
        try (Connection conn = dataSource.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, bcryptHash);
            ps.setInt(2, userId);
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            log.error("Failed to update password hash for userId={}", userId, e);
            throw new DataAccessException("Failed to update password", e);
        }
    }

    @Override
    public boolean markEmailVerified(int userId) {
        String sql = "UPDATE users SET email_verified = TRUE WHERE user_id = ?";
        try (Connection conn = dataSource.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, userId);
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            log.error("Failed to mark email verified for userId={}", userId, e);
            throw new DataAccessException("Failed to verify email", e);
        }
    }

    @Override
    public void recordFailedLogin(int userId, int attempts, Timestamp lockedUntil) {
        String sql = "UPDATE users SET failed_login_attempts = ?, locked_until = ? WHERE user_id = ?";
        try (Connection conn = dataSource.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, attempts);
            ps.setTimestamp(2, lockedUntil);
            ps.setInt(3, userId);
            ps.executeUpdate();
        } catch (SQLException e) {
            log.error("Failed to record failed login for userId={}", userId, e);
            throw new DataAccessException("Failed to update login state", e);
        }
    }

    @Override
    public void resetFailedLogins(int userId) {
        String sql = "UPDATE users SET failed_login_attempts = 0, locked_until = NULL WHERE user_id = ?";
        try (Connection conn = dataSource.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, userId);
            ps.executeUpdate();
        } catch (SQLException e) {
            log.error("Failed to reset failed logins for userId={}", userId, e);
            throw new DataAccessException("Failed to reset login state", e);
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

    @Override
    public List<User> listAllUsers(String keyword, int limit) {
        boolean hasQuery = keyword != null && !keyword.isBlank();
        String sql = "SELECT " + USER_COLUMNS + " FROM users "
                   + (hasQuery ? "WHERE LOWER(name) LIKE ? OR LOWER(email) LIKE ? OR phone LIKE ? " : "")
                   + "ORDER BY user_id DESC LIMIT ?";
        List<User> list = new ArrayList<>();
        try (Connection conn = dataSource.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            int idx = 1;
            if (hasQuery) {
                String pat = "%" + keyword.trim().toLowerCase() + "%";
                ps.setString(idx++, pat);
                ps.setString(idx++, pat);
                ps.setString(idx++, "%" + keyword.trim() + "%");
            }
            ps.setInt(idx, Math.max(1, Math.min(500, limit)));
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    list.add(extractUser(rs));
                }
            }
            return list;
        } catch (SQLException e) {
            log.error("Failed to list users for admin", e);
            throw new DataAccessException("Failed to list users", e);
        }
    }

    @Override
    public boolean updateRoleAndStatus(int userId, String role, boolean enabled) {
        String sql = "UPDATE users SET role = ?, enabled = ? WHERE user_id = ?";
        try (Connection conn = dataSource.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, role);
            ps.setBoolean(2, enabled);
            ps.setInt(3, userId);
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            log.error("Failed to update role/enabled for userId={}", userId, e);
            throw new DataAccessException("Failed to update user permissions", e);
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
        user.setRole(rs.getString("role"));
        user.setEmailVerified(rs.getBoolean("email_verified"));
        user.setEnabled(rs.getBoolean("enabled"));
        user.setPasswordNeedsRehash(rs.getBoolean("password_needs_rehash"));
        user.setFailedLoginAttempts(rs.getInt("failed_login_attempts"));
        user.setLockedUntil(rs.getTimestamp("locked_until"));
        user.setCreatedAt(rs.getTimestamp("created_at"));
        return user;
    }
}
