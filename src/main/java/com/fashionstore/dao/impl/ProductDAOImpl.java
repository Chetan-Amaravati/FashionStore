package com.fashionstore.dao.impl;

import com.fashionstore.dao.ProductDAO;
import com.fashionstore.exception.DataAccessException;
import com.fashionstore.model.Product;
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

public class ProductDAOImpl implements ProductDAO {

    private static final Logger log = LoggerFactory.getLogger(ProductDAOImpl.class);
    private static final String BASE_SELECT =
            "SELECT p.product_id, p.name, p.description, p.price, p.category_id, "
          + "c.category_name, p.image_url, p.created_at "
          + "FROM products p "
          + "JOIN categories c ON p.category_id = c.category_id ";

    private final DataSource dataSource;

    public ProductDAOImpl(DataSource dataSource) {
        this.dataSource = Objects.requireNonNull(dataSource, "dataSource must not be null");
    }

    @Override
    public List<Product> getAllProducts() {
        String sql = BASE_SELECT + "ORDER BY p.product_id ASC";
        List<Product> list = new ArrayList<>();
        try (Connection conn = dataSource.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                list.add(extractProduct(rs));
            }
            return list;
        } catch (SQLException e) {
            log.error("Failed to fetch all products", e);
            throw new DataAccessException("Failed to fetch products", e);
        }
    }

    @Override
    public List<Product> getFeaturedProducts(int limit) {
        String sql = BASE_SELECT + "ORDER BY p.product_id ASC LIMIT ?";
        List<Product> list = new ArrayList<>();
        try (Connection conn = dataSource.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, Math.max(1, limit));
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    list.add(extractProduct(rs));
                }
            }
            return list;
        } catch (SQLException e) {
            log.error("Failed to fetch featured products limit={}", limit, e);
            throw new DataAccessException("Failed to fetch featured products", e);
        }
    }

    @Override
    public Product getProductById(int productId) {
        String sql = BASE_SELECT + "WHERE p.product_id = ?";
        try (Connection conn = dataSource.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, productId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? extractProduct(rs) : null;
            }
        } catch (SQLException e) {
            log.error("Failed to fetch productId={}", productId, e);
            throw new DataAccessException("Failed to load product", e);
        }
    }

    @Override
    public List<Product> getProductsByCategory(int categoryId) {
        String sql = BASE_SELECT + "WHERE p.category_id = ? ORDER BY p.product_id ASC";
        List<Product> list = new ArrayList<>();
        try (Connection conn = dataSource.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, categoryId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    list.add(extractProduct(rs));
                }
            }
            return list;
        } catch (SQLException e) {
            log.error("Failed to fetch products for categoryId={}", categoryId, e);
            throw new DataAccessException("Failed to load category products", e);
        }
    }

    @Override
    public List<Product> searchProducts(String keyword) {
        return filterProducts(keyword, null, null, null, null, null);
    }

    @Override
    public List<Product> filterProducts(Integer categoryId, String size, String color,
                                        Double minPrice, Double maxPrice) {
        return filterProducts(null, categoryId, size, color, minPrice, maxPrice);
    }

    @Override
    public List<Product> filterProducts(String keyword, Integer categoryId, String size, String color,
                                        Double minPrice, Double maxPrice) {
        StringBuilder sql = new StringBuilder(
                "SELECT DISTINCT p.product_id, p.name, p.description, p.price, p.category_id, "
              + "c.category_name, p.image_url, p.created_at "
              + "FROM products p "
              + "JOIN categories c ON p.category_id = c.category_id "
              + "LEFT JOIN product_variants pv ON p.product_id = pv.product_id "
              + "LEFT JOIN sizes s ON pv.size_id = s.size_id "
              + "LEFT JOIN colors clr ON pv.color_id = clr.color_id "
              + "WHERE 1=1"
        );
        List<Object> params = new ArrayList<>();

        if (keyword != null && !keyword.isBlank()) {
            sql.append(" AND (LOWER(p.name) LIKE ? OR LOWER(COALESCE(p.description, '')) LIKE ?)");
            String escaped = "%" + escapeLike(keyword.trim().toLowerCase()) + "%";
            params.add(escaped);
            params.add(escaped);
        }
        if (categoryId != null) {
            sql.append(" AND p.category_id = ?");
            params.add(categoryId);
        }
        if (size != null && !size.isBlank()) {
            sql.append(" AND LOWER(s.size_name) = LOWER(?)");
            params.add(size.trim());
        }
        if (color != null && !color.isBlank()) {
            sql.append(" AND LOWER(clr.color_name) = LOWER(?)");
            params.add(color.trim());
        }
        if (minPrice != null) {
            sql.append(" AND p.price >= ?");
            params.add(minPrice);
        }
        if (maxPrice != null) {
            sql.append(" AND p.price <= ?");
            params.add(maxPrice);
        }
        sql.append(" ORDER BY p.product_id ASC");

        List<Product> list = new ArrayList<>();
        try (Connection conn = dataSource.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql.toString())) {
            for (int i = 0; i < params.size(); i++) {
                ps.setObject(i + 1, params.get(i));
            }
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    list.add(extractProduct(rs));
                }
            }
            return list;
        } catch (SQLException e) {
            log.error("Failed to filter products", e);
            throw new DataAccessException("Failed to filter products", e);
        }
    }

    @Override
    public boolean productExists(int productId) {
        String sql = "SELECT 1 FROM products WHERE product_id = ? LIMIT 1";
        try (Connection conn = dataSource.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, productId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next();
            }
        } catch (SQLException e) {
            log.error("Failed to check productExists productId={}", productId, e);
            throw new DataAccessException("Failed to check product existence", e);
        }
    }

    private static String escapeLike(String value) {
        return value.replace("\\", "\\\\").replace("%", "\\%").replace("_", "\\_");
    }

    private Product extractProduct(ResultSet rs) throws SQLException {
        Product p = new Product();
        p.setProductId(rs.getInt("product_id"));
        p.setName(rs.getString("name"));
        p.setDescription(rs.getString("description"));
        p.setPrice(rs.getDouble("price"));
        p.setCategoryId(rs.getInt("category_id"));
        p.setCategoryName(rs.getString("category_name"));
        p.setImageUrl(rs.getString("image_url"));
        p.setCreatedAt(rs.getTimestamp("created_at"));
        return p;
    }
}
