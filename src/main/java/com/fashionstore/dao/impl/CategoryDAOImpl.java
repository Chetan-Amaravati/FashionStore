package com.fashionstore.dao.impl;

import com.fashionstore.dao.CategoryDAO;
import com.fashionstore.exception.DataAccessException;
import com.fashionstore.model.Category;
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
import java.util.Optional;

public class CategoryDAOImpl implements CategoryDAO {

    private static final Logger log = LoggerFactory.getLogger(CategoryDAOImpl.class);
    private final DataSource dataSource;

    public CategoryDAOImpl(DataSource dataSource) {
        this.dataSource = Objects.requireNonNull(dataSource, "dataSource must not be null");
    }

    @Override
    public List<Category> getAllCategories() {
        String sql = "SELECT category_id, category_name FROM categories ORDER BY category_id ASC";
        List<Category> categories = new ArrayList<>();
        try (Connection conn = dataSource.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                categories.add(new Category(rs.getInt("category_id"), rs.getString("category_name")));
            }
            return categories;
        } catch (SQLException e) {
            log.error("Failed to fetch categories", e);
            throw new DataAccessException("Failed to load categories", e);
        }
    }

    @Override
    public Optional<Category> getCategoryById(int categoryId) {
        String sql = "SELECT category_id, category_name FROM categories WHERE category_id = ?";
        try (Connection conn = dataSource.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, categoryId);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return Optional.of(new Category(rs.getInt("category_id"), rs.getString("category_name")));
                }
                return Optional.empty();
            }
        } catch (SQLException e) {
            log.error("Failed to fetch categoryId={}", categoryId, e);
            throw new DataAccessException("Failed to load category", e);
        }
    }

    @Override
    public Optional<Category> getCategoryByName(String categoryName) {
        String sql = "SELECT category_id, category_name FROM categories WHERE LOWER(category_name) = LOWER(?)";
        try (Connection conn = dataSource.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, categoryName);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return Optional.of(new Category(rs.getInt("category_id"), rs.getString("category_name")));
                }
                return Optional.empty();
            }
        } catch (SQLException e) {
            log.error("Failed to fetch categoryName={}", categoryName, e);
            throw new DataAccessException("Failed to load category by name", e);
        }
    }
}
