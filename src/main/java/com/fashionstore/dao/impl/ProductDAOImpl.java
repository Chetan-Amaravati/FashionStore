package com.fashionstore.dao.impl;

import com.fashionstore.dao.ProductDAO;
import com.fashionstore.dto.PagedResult;
import com.fashionstore.exception.DataAccessException;
import com.fashionstore.model.Product;
import com.fashionstore.model.ProductImage;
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

public class ProductDAOImpl implements ProductDAO {

    private static final Logger log = LoggerFactory.getLogger(ProductDAOImpl.class);
    private static final String BASE_SELECT =
            "SELECT p.product_id, p.name, p.slug, p.description, p.price, p.category_id, "
          + "c.category_name, c.slug AS category_slug, p.image_url, p.featured, p.active, "
          + "p.avg_rating, p.review_count, p.total_sold, p.created_at, "
          + "COALESCE(st.total_stock, 0) AS total_stock "
          + "FROM products p "
          + "JOIN categories c ON p.category_id = c.category_id "
          + "LEFT JOIN (SELECT product_id, SUM(stock_quantity) AS total_stock "
          + "           FROM product_variants GROUP BY product_id) st ON p.product_id = st.product_id ";

    private final DataSource dataSource;

    public ProductDAOImpl(DataSource dataSource) {
        this.dataSource = Objects.requireNonNull(dataSource, "dataSource must not be null");
    }

    @Override
    public List<Product> getAllProducts() {
        String sql = BASE_SELECT + "WHERE p.active = TRUE ORDER BY p.product_id ASC";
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
        String sql = BASE_SELECT + "WHERE p.active = TRUE ORDER BY p.featured DESC, p.product_id ASC LIMIT ?";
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
        String sql = BASE_SELECT + "WHERE p.active = TRUE AND p.category_id = ? ORDER BY p.product_id ASC";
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
    public List<Product> getRelatedProducts(int productId, int categoryId, int limit) {
        String sql = BASE_SELECT + "WHERE p.active = TRUE AND p.category_id = ? AND p.product_id <> ? "
                   + "ORDER BY p.total_sold DESC, p.product_id ASC LIMIT ?";
        List<Product> list = new ArrayList<>();
        try (Connection conn = dataSource.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, categoryId);
            ps.setInt(2, productId);
            ps.setInt(3, Math.max(1, limit));
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    list.add(extractProduct(rs));
                }
            }
            return list;
        } catch (SQLException e) {
            log.error("Failed to load related products for productId={}", productId, e);
            throw new DataAccessException("Failed to load related products", e);
        }
    }

    @Override
    public List<ProductImage> getProductImages(int productId) {
        String sql = "SELECT image_id, product_id, image_url, alt_text, sort_order, is_primary "
                   + "FROM product_images WHERE product_id = ? ORDER BY is_primary DESC, sort_order ASC, image_id ASC";
        List<ProductImage> images = new ArrayList<>();
        try (Connection conn = dataSource.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, productId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    ProductImage img = new ProductImage();
                    img.setImageId(rs.getInt("image_id"));
                    img.setProductId(rs.getInt("product_id"));
                    img.setImageUrl(rs.getString("image_url"));
                    img.setAltText(rs.getString("alt_text"));
                    img.setSortOrder(rs.getInt("sort_order"));
                    img.setPrimary(rs.getBoolean("is_primary"));
                    images.add(img);
                }
            }
            return images;
        } catch (SQLException e) {
            log.error("Failed to load product images for productId={}", productId, e);
            throw new DataAccessException("Failed to load product images", e);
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
        return browseProducts(keyword, categoryId, size, color, minPrice, maxPrice, false, "default", 1, 200).items();
    }

    @Override
    public PagedResult<Product> browseProducts(String keyword, Integer categoryId, String size, String color,
                                               Double minPrice, Double maxPrice, boolean inStockOnly,
                                               String sortBy, int page, int pageSize) {
        int safePage = Math.max(1, page);
        int safePageSize = Math.min(48, Math.max(1, pageSize));
        int offset = (safePage - 1) * safePageSize;

        StringBuilder whereClause = new StringBuilder(" WHERE p.active = TRUE");
        List<Object> params = new ArrayList<>();

        if (keyword != null && !keyword.isBlank()) {
            whereClause.append(" AND (LOWER(p.name) LIKE ? OR LOWER(COALESCE(p.description, '')) LIKE ?)");
            String escaped = "%" + escapeLike(keyword.trim().toLowerCase()) + "%";
            params.add(escaped);
            params.add(escaped);
        }
        if (categoryId != null) {
            whereClause.append(" AND p.category_id = ?");
            params.add(categoryId);
        }
        if (minPrice != null) {
            whereClause.append(" AND p.price >= ?");
            params.add(minPrice);
        }
        if (maxPrice != null) {
            whereClause.append(" AND p.price <= ?");
            params.add(maxPrice);
        }
        if ((size != null && !size.isBlank()) || (color != null && !color.isBlank()) || inStockOnly) {
            whereClause.append(" AND EXISTS (SELECT 1 FROM product_variants pv "
                    + "JOIN sizes s ON pv.size_id = s.size_id "
                    + "JOIN colors clr ON pv.color_id = clr.color_id "
                    + "WHERE pv.product_id = p.product_id");
            if (size != null && !size.isBlank()) {
                whereClause.append(" AND LOWER(s.size_name) = LOWER(?)");
                params.add(size.trim());
            }
            if (color != null && !color.isBlank()) {
                whereClause.append(" AND LOWER(clr.color_name) = LOWER(?)");
                params.add(color.trim());
            }
            if (inStockOnly) {
                whereClause.append(" AND pv.stock_quantity > 0");
            }
            whereClause.append(")");
        }

        String orderClause = switch (sortBy != null ? sortBy : "default") {
            case "price_asc" -> " ORDER BY p.price ASC, p.product_id ASC";
            case "price_desc" -> " ORDER BY p.price DESC, p.product_id ASC";
            case "newest" -> " ORDER BY p.created_at DESC, p.product_id DESC";
            case "popular" -> " ORDER BY p.total_sold DESC, p.avg_rating DESC, p.product_id ASC";
            case "rating" -> " ORDER BY p.avg_rating DESC, p.review_count DESC, p.product_id ASC";
            default -> " ORDER BY p.featured DESC, p.product_id ASC";
        };

        String countSql = "SELECT COUNT(*) FROM products p" + whereClause;
        String dataSql = BASE_SELECT + whereClause + orderClause + " LIMIT ? OFFSET ?";

        long totalItems;
        List<Product> list = new ArrayList<>();
        try (Connection conn = dataSource.getConnection()) {
            try (PreparedStatement countPs = conn.prepareStatement(countSql)) {
                for (int i = 0; i < params.size(); i++) {
                    countPs.setObject(i + 1, params.get(i));
                }
                try (ResultSet rs = countPs.executeQuery()) {
                    totalItems = rs.next() ? rs.getLong(1) : 0L;
                }
            }

            try (PreparedStatement ps = conn.prepareStatement(dataSql)) {
                int idx = 1;
                for (Object param : params) {
                    ps.setObject(idx++, param);
                }
                ps.setInt(idx++, safePageSize);
                ps.setInt(idx, offset);
                try (ResultSet rs = ps.executeQuery()) {
                    while (rs.next()) {
                        list.add(extractProduct(rs));
                    }
                }
            }

            int totalPages = (int) Math.max(1, Math.ceil((double) totalItems / safePageSize));
            return new PagedResult<>(list, safePage, safePageSize, totalItems, totalPages);
        } catch (SQLException e) {
            log.error("Failed to browse products", e);
            throw new DataAccessException("Failed to browse products", e);
        }
    }

    @Override
    public List<Product> suggestProducts(String query, int limit) {
        if (query == null || query.isBlank()) {
            return List.of();
        }
        String clean = query.trim();
        String likeParam = "%" + escapeLike(clean.toLowerCase()) + "%";
        String tokens = clean.replaceAll("[^a-zA-Z0-9 ]", " ").trim();
        boolean useFulltext = tokens.length() >= 3;

        String sql;
        if (useFulltext) {
            sql = BASE_SELECT
                + "WHERE p.active = TRUE AND (MATCH(p.name, p.description) AGAINST (? IN BOOLEAN MODE) "
                + "OR LOWER(p.name) LIKE ?) "
                + "ORDER BY MATCH(p.name, p.description) AGAINST (? IN BOOLEAN MODE) DESC, p.total_sold DESC LIMIT ?";
        } else {
            sql = BASE_SELECT
                + "WHERE p.active = TRUE AND LOWER(p.name) LIKE ? "
                + "ORDER BY p.total_sold DESC, p.product_id ASC LIMIT ?";
        }

        List<Product> list = new ArrayList<>();
        try (Connection conn = dataSource.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            if (useFulltext) {
                String booleanExpr = buildBooleanQuery(tokens);
                ps.setString(1, booleanExpr);
                ps.setString(2, likeParam);
                ps.setString(3, booleanExpr);
                ps.setInt(4, Math.max(1, limit));
            } else {
                ps.setString(1, likeParam);
                ps.setInt(2, Math.max(1, limit));
            }
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    list.add(extractProduct(rs));
                }
            }
            return list;
        } catch (SQLException e) {
            log.error("Failed to suggest products for query={}", query, e);
            throw new DataAccessException("Failed to fetch search suggestions", e);
        }
    }

    private static String buildBooleanQuery(String tokens) {
        StringBuilder sb = new StringBuilder();
        for (String part : tokens.split("\\s+")) {
            if (!part.isBlank()) {
                sb.append('+').append(part).append("* ");
            }
        }
        return sb.toString().trim();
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

    @Override
    public List<Product> getAllProductsForAdmin() {
        String sql = BASE_SELECT + "ORDER BY p.product_id DESC";
        List<Product> list = new ArrayList<>();
        try (Connection conn = dataSource.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                list.add(extractProduct(rs));
            }
            return list;
        } catch (SQLException e) {
            log.error("Failed to fetch admin products", e);
            throw new DataAccessException("Failed to fetch admin products", e);
        }
    }

    @Override
    public Product createProduct(Product product) {
        String sql = "INSERT INTO products(name, slug, description, price, category_id, image_url, featured, active) "
                   + "VALUES (?, ?, ?, ?, ?, ?, ?, ?)";
        try (Connection conn = dataSource.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, product.getName());
            ps.setString(2, product.getSlug());
            ps.setString(3, product.getDescription());
            ps.setDouble(4, product.getPrice());
            ps.setInt(5, product.getCategoryId());
            ps.setString(6, product.getImageUrl());
            ps.setBoolean(7, product.isFeatured());
            ps.setBoolean(8, product.isActive());
            ps.executeUpdate();
            try (ResultSet keys = ps.getGeneratedKeys()) {
                if (keys.next()) {
                    product.setProductId(keys.getInt(1));
                }
            }
            if (product.getImageUrl() != null && !product.getImageUrl().isBlank()) {
                replacePrimaryImage(product.getProductId(), product.getImageUrl(), product.getName());
            }
            return getProductById(product.getProductId());
        } catch (SQLException e) {
            log.error("Failed to create product name={}", product.getName(), e);
            throw new DataAccessException("Failed to create product", e);
        }
    }

    @Override
    public boolean updateProduct(Product product) {
        String sql = "UPDATE products SET name = ?, slug = ?, description = ?, price = ?, "
                   + "category_id = ?, image_url = ?, featured = ?, active = ? WHERE product_id = ?";
        try (Connection conn = dataSource.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, product.getName());
            ps.setString(2, product.getSlug());
            ps.setString(3, product.getDescription());
            ps.setDouble(4, product.getPrice());
            ps.setInt(5, product.getCategoryId());
            ps.setString(6, product.getImageUrl());
            ps.setBoolean(7, product.isFeatured());
            ps.setBoolean(8, product.isActive());
            ps.setInt(9, product.getProductId());
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            log.error("Failed to update productId={}", product.getProductId(), e);
            throw new DataAccessException("Failed to update product", e);
        }
    }

    @Override
    public boolean setProductActive(int productId, boolean active) {
        String sql = "UPDATE products SET active = ? WHERE product_id = ?";
        try (Connection conn = dataSource.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setBoolean(1, active);
            ps.setInt(2, productId);
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            log.error("Failed to toggle product active state productId={}", productId, e);
            throw new DataAccessException("Failed to toggle product active state", e);
        }
    }

    @Override
    public void replacePrimaryImage(int productId, String imageUrl, String altText) {
        String clearPrimary = "UPDATE product_images SET is_primary = FALSE WHERE product_id = ?";
        String insertPrimary = "INSERT INTO product_images(product_id, image_url, alt_text, sort_order, is_primary) VALUES (?, ?, ?, 0, TRUE)";
        try (Connection conn = dataSource.getConnection()) {
            try (PreparedStatement ps1 = conn.prepareStatement(clearPrimary)) {
                ps1.setInt(1, productId);
                ps1.executeUpdate();
            }
            try (PreparedStatement ps2 = conn.prepareStatement(insertPrimary)) {
                ps2.setInt(1, productId);
                ps2.setString(2, imageUrl);
                ps2.setString(3, altText);
                ps2.executeUpdate();
            }
        } catch (SQLException e) {
            log.error("Failed to update primary image for productId={}", productId, e);
            throw new DataAccessException("Failed to update product image gallery", e);
        }
    }

    private static String escapeLike(String value) {
        return value.replace("\\", "\\\\").replace("%", "\\%").replace("_", "\\_");
    }

    private Product extractProduct(ResultSet rs) throws SQLException {
        Product p = new Product();
        p.setProductId(rs.getInt("product_id"));
        p.setName(rs.getString("name"));
        p.setSlug(rs.getString("slug"));
        p.setDescription(rs.getString("description"));
        p.setPrice(rs.getDouble("price"));
        p.setCategoryId(rs.getInt("category_id"));
        p.setCategoryName(rs.getString("category_name"));
        p.setCategorySlug(rs.getString("category_slug"));
        p.setImageUrl(rs.getString("image_url"));
        p.setFeatured(rs.getBoolean("featured"));
        p.setActive(rs.getBoolean("active"));
        p.setAvgRating(rs.getDouble("avg_rating"));
        p.setReviewCount(rs.getInt("review_count"));
        p.setTotalSold(rs.getInt("total_sold"));
        p.setTotalStock(rs.getInt("total_stock"));
        p.setCreatedAt(rs.getTimestamp("created_at"));
        return p;
    }
}
