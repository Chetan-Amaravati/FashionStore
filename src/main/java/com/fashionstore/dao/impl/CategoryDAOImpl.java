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
import java.sql.Statement;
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
        String sql = "SELECT category_id, category_name, slug FROM categories ORDER BY category_id ASC";
        List<Category> categories = new ArrayList<>();
        try (Connection conn = dataSource.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                categories.add(extract(rs));
            }
            return categories;
        } catch (SQLException e) {
            log.error("Failed to fetch categories", e);
            throw new DataAccessException("Failed to load categories", e);
        }
    }

    @Override
    public Optional<Category> getCategoryById(int categoryId) {
        String sql = "SELECT category_id, category_name, slug FROM categories WHERE category_id = ?";
        try (Connection conn = dataSource.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, categoryId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? Optional.of(extract(rs)) : Optional.empty();
            }
        } catch (SQLException e) {
            log.error("Failed to fetch categoryId={}", categoryId, e);
            throw new DataAccessException("Failed to load category", e);
        }
    }

    @Override
    public Optional<Category> getCategoryByName(String categoryName) {
        String sql = "SELECT category_id, category_name, slug FROM categories "
                   + "WHERE LOWER(category_name) = LOWER(?) OR LOWER(slug) = LOWER(?)";
        try (Connection conn = dataSource.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, categoryName);
            ps.setString(2, categoryName);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? Optional.of(extract(rs)) : Optional.empty();
            }
        } catch (SQLException e) {
            log.error("Failed to fetch categoryName={}", categoryName, e);
            throw new DataAccessException("Failed to load category by name", e);
        }
    }

    @Override
    public Category create(String categoryName, String slug) {
        String sql = "INSERT INTO categories(category_name, slug) VALUES (?, ?)";
        try (Connection conn = dataSource.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, categoryName);
            ps.setString(2, slug);
            ps.executeUpdate();
            Category c = new Category();
            c.setCategoryName(categoryName);
            c.setSlug(slug);
            try (ResultSet keys = ps.getGeneratedKeys()) {
                if (keys.next()) {
                    c.setCategoryId(keys.getInt(1));
                }
            }
            return c;
        } catch (SQLException e) {
            log.error("Failed to create category={}", categoryName, e);
            throw new DataAccessException("Failed to create category (may already exist)", e);
        }
    }

    @Override
    public boolean update(int categoryId, String categoryName, String slug) {
        String sql = "UPDATE categories SET category_name = ?, slug = ? WHERE category_id = ?";
        try (Connection conn = dataSource.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, categoryName);
            ps.setString(2, slug);
            ps.setInt(3, categoryId);
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            log.error("Failed to update categoryId={}", categoryId, e);
            throw new DataAccessException("Failed to update category", e);
        }
    }

    @Override
    public boolean delete(int categoryId) {
        String sql = "DELETE FROM categories WHERE category_id = ?";
        try (Connection conn = dataSource.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, categoryId);
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            log.error("Failed to delete categoryId={}", categoryId, e);
            throw new DataAccessException("Cannot delete category while products belong to it", e);
        }
    }

    private Category extract(ResultSet rs) throws SQLException {
        Category c = new Category();
        c.setCategoryId(rs.getInt("category_id"));
        c.setCategoryName(rs.getString("category_name"));
        c.setSlug(rs.getString("slug"));
        return c;
    }
}
