package com.fashionstore.dao.impl;

import com.fashionstore.dao.ColorDAO;
import com.fashionstore.exception.DataAccessException;
import com.fashionstore.model.Color;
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

public class ColorDAOImpl implements ColorDAO {

    private static final Logger log = LoggerFactory.getLogger(ColorDAOImpl.class);
    private final DataSource dataSource;

    public ColorDAOImpl(DataSource dataSource) {
        this.dataSource = Objects.requireNonNull(dataSource, "dataSource must not be null");
    }

    @Override
    public List<Color> getAllColors() {
        String sql = "SELECT color_id, color_name, hex_code FROM colors ORDER BY color_id ASC";
        List<Color> colors = new ArrayList<>();
        try (Connection conn = dataSource.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                colors.add(new Color(rs.getInt("color_id"), rs.getString("color_name"), rs.getString("hex_code")));
            }
            return colors;
        } catch (SQLException e) {
            log.error("Failed to fetch colors", e);
            throw new DataAccessException("Failed to load colors", e);
        }
    }

    @Override
    public Optional<Color> getColorById(int colorId) {
        String sql = "SELECT color_id, color_name, hex_code FROM colors WHERE color_id = ?";
        try (Connection conn = dataSource.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, colorId);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return Optional.of(new Color(rs.getInt("color_id"), rs.getString("color_name"), rs.getString("hex_code")));
                }
                return Optional.empty();
            }
        } catch (SQLException e) {
            log.error("Failed to fetch colorId={}", colorId, e);
            throw new DataAccessException("Failed to load color", e);
        }
    }

    @Override
    public Optional<Color> getColorByName(String colorName) {
        String sql = "SELECT color_id, color_name, hex_code FROM colors WHERE LOWER(color_name) = LOWER(?)";
        try (Connection conn = dataSource.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, colorName);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return Optional.of(new Color(rs.getInt("color_id"), rs.getString("color_name"), rs.getString("hex_code")));
                }
                return Optional.empty();
            }
        } catch (SQLException e) {
            log.error("Failed to fetch colorName={}", colorName, e);
            throw new DataAccessException("Failed to load color by name", e);
        }
    }

    @Override
    public Color create(String colorName, String hexCode) {
        String sql = "INSERT INTO colors(color_name, hex_code) VALUES (?, ?)";
        try (Connection conn = dataSource.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, colorName);
            ps.setString(2, hexCode);
            ps.executeUpdate();
            int id = 0;
            try (ResultSet keys = ps.getGeneratedKeys()) {
                if (keys.next()) {
                    id = keys.getInt(1);
                }
            }
            return new Color(id, colorName, hexCode);
        } catch (SQLException e) {
            log.error("Failed to create color={}", colorName, e);
            throw new DataAccessException("Failed to create color (may already exist)", e);
        }
    }

    @Override
    public boolean delete(int colorId) {
        String sql = "DELETE FROM colors WHERE color_id = ?";
        try (Connection conn = dataSource.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, colorId);
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            log.error("Failed to delete colorId={}", colorId, e);
            throw new DataAccessException("Cannot delete color referenced by product variants", e);
        }
    }
}
