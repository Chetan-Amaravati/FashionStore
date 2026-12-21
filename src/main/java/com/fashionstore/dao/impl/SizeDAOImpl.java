package com.fashionstore.dao.impl;

import com.fashionstore.dao.SizeDAO;
import com.fashionstore.exception.DataAccessException;
import com.fashionstore.model.Size;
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
import java.util.Optional;

public class SizeDAOImpl implements SizeDAO {

    private static final Logger log = LoggerFactory.getLogger(SizeDAOImpl.class);
    private final DataSource dataSource;

    public SizeDAOImpl(DataSource dataSource) {
        this.dataSource = Objects.requireNonNull(dataSource, "dataSource must not be null");
    }

    @Override
    public List<Size> getAllSizes() {
        String sql = "SELECT size_id, size_name FROM sizes ORDER BY size_id ASC";
        List<Size> sizes = new ArrayList<>();
        try (Connection conn = dataSource.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                sizes.add(new Size(rs.getInt("size_id"), rs.getString("size_name")));
            }
            return sizes;
        } catch (SQLException e) {
            log.error("Failed to fetch sizes", e);
            throw new DataAccessException("Failed to load sizes", e);
        }
    }

    @Override
    public Optional<Size> getSizeById(int sizeId) {
        String sql = "SELECT size_id, size_name FROM sizes WHERE size_id = ?";
        try (Connection conn = dataSource.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, sizeId);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return Optional.of(new Size(rs.getInt("size_id"), rs.getString("size_name")));
                }
                return Optional.empty();
            }
        } catch (SQLException e) {
            log.error("Failed to fetch sizeId={}", sizeId, e);
            throw new DataAccessException("Failed to load size", e);
        }
    }

    @Override
    public Optional<Size> getSizeByName(String sizeName) {
        String sql = "SELECT size_id, size_name FROM sizes WHERE LOWER(size_name) = LOWER(?)";
        try (Connection conn = dataSource.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, sizeName);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return Optional.of(new Size(rs.getInt("size_id"), rs.getString("size_name")));
                }
                return Optional.empty();
            }
        } catch (SQLException e) {
            log.error("Failed to fetch sizeName={}", sizeName, e);
            throw new DataAccessException("Failed to load size by name", e);
        }
    }

    @Override
    public Size create(String sizeName) {
        String sql = "INSERT INTO sizes(size_name) VALUES (?)";
        try (Connection conn = dataSource.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, sizeName);
            ps.executeUpdate();
            int id = 0;
            try (ResultSet keys = ps.getGeneratedKeys()) {
                if (keys.next()) {
                    id = keys.getInt(1);
                }
            }
            return new Size(id, sizeName);
        } catch (SQLException e) {
            log.error("Failed to create size={}", sizeName, e);
            throw new DataAccessException("Failed to create size (may already exist)", e);
        }
    }

    @Override
    public boolean delete(int sizeId) {
        String sql = "DELETE FROM sizes WHERE size_id = ?";
        try (Connection conn = dataSource.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, sizeId);
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            log.error("Failed to delete sizeId={}", sizeId, e);
            throw new DataAccessException("Cannot delete size referenced by product variants", e);
        }
    }
}
