package com.fashionstore.dao.impl;

import com.fashionstore.dao.UserTokenDAO;
import com.fashionstore.exception.DataAccessException;
import com.fashionstore.model.UserToken;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import javax.sql.DataSource;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.util.Objects;
import java.util.Optional;

public class UserTokenDAOImpl implements UserTokenDAO {

    private static final Logger log = LoggerFactory.getLogger(UserTokenDAOImpl.class);
    private final DataSource dataSource;

    public UserTokenDAOImpl(DataSource dataSource) {
        this.dataSource = Objects.requireNonNull(dataSource, "dataSource must not be null");
    }

    @Override
    public void createToken(int userId, String tokenHash, String tokenType, Timestamp expiresAt) {
        String sql = "INSERT INTO user_tokens (user_id, token_hash, token_type, expires_at) VALUES (?, ?, ?, ?)";
        try (Connection conn = dataSource.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, userId);
            ps.setString(2, tokenHash);
            ps.setString(3, tokenType);
            ps.setTimestamp(4, expiresAt);
            ps.executeUpdate();
        } catch (SQLException e) {
            log.error("Failed to create token for userId={} type={}", userId, tokenType, e);
            throw new DataAccessException("Failed to create security token", e);
        }
    }

    @Override
    public Optional<UserToken> findValidToken(String tokenHash, String tokenType) {
        String sql = "SELECT token_id, user_id, token_hash, token_type, expires_at, used_at, created_at "
                   + "FROM user_tokens "
                   + "WHERE token_hash = ? AND token_type = ? AND used_at IS NULL AND expires_at > CURRENT_TIMESTAMP";
        try (Connection conn = dataSource.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, tokenHash);
            ps.setString(2, tokenType);
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) {
                    return Optional.empty();
                }
                UserToken token = new UserToken();
                token.setTokenId(rs.getLong("token_id"));
                token.setUserId(rs.getInt("user_id"));
                token.setTokenHash(rs.getString("token_hash"));
                token.setTokenType(rs.getString("token_type"));
                token.setExpiresAt(rs.getTimestamp("expires_at"));
                token.setUsedAt(rs.getTimestamp("used_at"));
                token.setCreatedAt(rs.getTimestamp("created_at"));
                return Optional.of(token);
            }
        } catch (SQLException e) {
            log.error("Failed to query security token", e);
            throw new DataAccessException("Failed to validate security token", e);
        }
    }

    @Override
    public boolean markUsed(long tokenId) {
        String sql = "UPDATE user_tokens SET used_at = CURRENT_TIMESTAMP WHERE token_id = ? AND used_at IS NULL";
        try (Connection conn = dataSource.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, tokenId);
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            log.error("Failed to mark tokenId={} as used", tokenId, e);
            throw new DataAccessException("Failed to mark token used", e);
        }
    }

    @Override
    public void invalidateAllForUserAndType(int userId, String tokenType) {
        String sql = "UPDATE user_tokens SET used_at = CURRENT_TIMESTAMP "
                   + "WHERE user_id = ? AND token_type = ? AND used_at IS NULL";
        try (Connection conn = dataSource.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, userId);
            ps.setString(2, tokenType);
            ps.executeUpdate();
        } catch (SQLException e) {
            log.error("Failed to invalidate tokens for userId={} type={}", userId, tokenType, e);
            throw new DataAccessException("Failed to invalidate tokens", e);
        }
    }
}
