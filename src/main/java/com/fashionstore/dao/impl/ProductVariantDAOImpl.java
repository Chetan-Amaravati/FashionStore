package com.fashionstore.dao.impl;

import com.fashionstore.dao.ProductVariantDAO;
import com.fashionstore.exception.DataAccessException;
import com.fashionstore.model.ProductVariant;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import javax.sql.DataSource;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;

public class ProductVariantDAOImpl implements ProductVariantDAO {

    private static final Logger log = LoggerFactory.getLogger(ProductVariantDAOImpl.class);
    private static final String BASE_SELECT =
            "SELECT pv.variant_id, pv.product_id, pv.size_id, pv.color_id, pv.stock_quantity, "
          + "s.size_name, c.color_name, c.hex_code "
          + "FROM product_variants pv "
          + "JOIN sizes s ON pv.size_id = s.size_id "
          + "JOIN colors c ON pv.color_id = c.color_id ";

    private final DataSource dataSource;

    public ProductVariantDAOImpl(DataSource dataSource) {
        this.dataSource = Objects.requireNonNull(dataSource, "dataSource must not be null");
    }

    @Override
    public List<ProductVariant> getVariantsByProduct(int productId) {
        String sql = BASE_SELECT + "WHERE pv.product_id = ? ORDER BY pv.size_id ASC, pv.color_id ASC";
        List<ProductVariant> list = new ArrayList<>();
        try (Connection conn = dataSource.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, productId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    list.add(extractVariant(rs));
                }
            }
            return list;
        } catch (SQLException e) {
            log.error("Failed to fetch variants for productId={}", productId, e);
            throw new DataAccessException("Failed to fetch product variants", e);
        }
    }

    @Override
    public ProductVariant getVariant(int productId, int sizeId, int colorId) {
        String sql = BASE_SELECT + "WHERE pv.product_id = ? AND pv.size_id = ? AND pv.color_id = ?";
        try (Connection conn = dataSource.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, productId);
            ps.setInt(2, sizeId);
            ps.setInt(3, colorId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? extractVariant(rs) : null;
            }
        } catch (SQLException e) {
            log.error("Failed to fetch variant productId={} sizeId={} colorId={}", productId, sizeId, colorId, e);
            throw new DataAccessException("Failed to fetch product variant", e);
        }
    }

    @Override
    public ProductVariant getVariantById(int variantId) {
        String sql = BASE_SELECT + "WHERE pv.variant_id = ?";
        try (Connection conn = dataSource.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, variantId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? extractVariant(rs) : null;
            }
        } catch (SQLException e) {
            log.error("Failed to fetch variantId={}", variantId, e);
            throw new DataAccessException("Failed to fetch variant by ID", e);
        }
    }

    @Override
    public ProductVariant getDefaultAvailableVariant(int productId) {
        String sql = BASE_SELECT + "WHERE pv.product_id = ? AND pv.stock_quantity > 0 ORDER BY pv.variant_id ASC LIMIT 1";
        try (Connection conn = dataSource.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, productId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? extractVariant(rs) : null;
            }
        } catch (SQLException e) {
            log.error("Failed to fetch default variant for productId={}", productId, e);
            throw new DataAccessException("Failed to fetch default variant", e);
        }
    }

    @Override
    public boolean isInStock(int variantId) {
        String sql = "SELECT stock_quantity FROM product_variants WHERE variant_id = ?";
        try (Connection conn = dataSource.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, variantId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() && rs.getInt("stock_quantity") > 0;
            }
        } catch (SQLException e) {
            log.error("Failed to check stock for variantId={}", variantId, e);
            throw new DataAccessException("Failed to check stock", e);
        }
    }

    @Override
    public boolean updateStock(int variantId, int quantity) {
        try (Connection conn = dataSource.getConnection()) {
            return decrementStockInTransaction(conn, variantId, quantity);
        } catch (SQLException e) {
            log.error("Failed to update stock for variantId={}", variantId, e);
            throw new DataAccessException("Failed to update stock", e);
        }
    }

    @Override
    public boolean decrementStockInTransaction(Connection conn, int variantId, int quantity) {
        String sql = "UPDATE product_variants SET stock_quantity = stock_quantity - ? "
                   + "WHERE variant_id = ? AND stock_quantity >= ?";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, quantity);
            ps.setInt(2, variantId);
            ps.setInt(3, quantity);
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            log.error("Failed to decrement stock in transaction for variantId={}", variantId, e);
            throw new DataAccessException("Failed to decrement stock", e);
        }
    }

    @Override
    public boolean restoreStockInTransaction(Connection conn, int variantId, int quantity) {
        String sql = "UPDATE product_variants SET stock_quantity = stock_quantity + ? WHERE variant_id = ?";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, quantity);
            ps.setInt(2, variantId);
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            log.error("Failed to restore stock in transaction for variantId={}", variantId, e);
            throw new DataAccessException("Failed to restore stock", e);
        }
    }

    @Override
    public Map<Integer, ProductVariant> lockVariantsForUpdate(Connection conn, List<Integer> variantIds) {
        if (variantIds == null || variantIds.isEmpty()) {
            return Collections.emptyMap();
        }
        List<Integer> sortedUniqueIds = variantIds.stream().distinct().sorted().toList();
        String placeholders = sortedUniqueIds.stream().map(id -> "?").collect(Collectors.joining(","));
        String sql = BASE_SELECT + "WHERE pv.variant_id IN (" + placeholders + ") ORDER BY pv.variant_id ASC FOR UPDATE";

        Map<Integer, ProductVariant> locked = new LinkedHashMap<>();
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            for (int i = 0; i < sortedUniqueIds.size(); i++) {
                ps.setInt(i + 1, sortedUniqueIds.get(i));
            }
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    ProductVariant v = extractVariant(rs);
                    locked.put(v.getVariantId(), v);
                }
            }
            return locked;
        } catch (SQLException e) {
            log.error("Failed to lock product variants for update", e);
            throw new DataAccessException("Failed to lock inventory variants", e);
        }
    }

    @Override
    public int getTotalStockForProduct(int productId) {
        String sql = "SELECT COALESCE(SUM(stock_quantity), 0) AS total_stock FROM product_variants WHERE product_id = ?";
        try (Connection conn = dataSource.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, productId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? rs.getInt("total_stock") : 0;
            }
        } catch (SQLException e) {
            log.error("Failed to aggregate stock for productId={}", productId, e);
            throw new DataAccessException("Failed to aggregate product stock", e);
        }
    }

    @Override
    public int countLowStockVariants(int threshold) {
        String sql = "SELECT COUNT(*) FROM product_variants WHERE stock_quantity <= ?";
        try (Connection conn = dataSource.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, threshold);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? rs.getInt(1) : 0;
            }
        } catch (SQLException e) {
            log.error("Failed to count low stock variants", e);
            throw new DataAccessException("Failed to count low stock variants", e);
        }
    }

    @Override
    public List<ProductVariant> getLowStockVariants(int threshold, int limit) {
        String sql = BASE_SELECT + "WHERE pv.stock_quantity <= ? ORDER BY pv.stock_quantity ASC, pv.variant_id ASC LIMIT ?";
        List<ProductVariant> list = new ArrayList<>();
        try (Connection conn = dataSource.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, threshold);
            ps.setInt(2, Math.max(1, limit));
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    list.add(extractVariant(rs));
                }
            }
            return list;
        } catch (SQLException e) {
            log.error("Failed to fetch low stock variants", e);
            throw new DataAccessException("Failed to fetch low stock variants", e);
        }
    }

    @Override
    public boolean setStockQuantity(int variantId, int newQuantity) {
        String sql = "UPDATE product_variants SET stock_quantity = ? WHERE variant_id = ?";
        try (Connection conn = dataSource.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, Math.max(0, newQuantity));
            ps.setInt(2, variantId);
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            log.error("Failed to set stockQuantity={} for variantId={}", newQuantity, variantId, e);
            throw new DataAccessException("Failed to update variant stock", e);
        }
    }

    @Override
    public List<Integer> getAvailableSizes(int productId) {
        String sql = "SELECT DISTINCT size_id FROM product_variants WHERE product_id = ? AND stock_quantity > 0 ORDER BY size_id ASC";
        List<Integer> list = new ArrayList<>();
        try (Connection conn = dataSource.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, productId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    list.add(rs.getInt("size_id"));
                }
            }
            return list;
        } catch (SQLException e) {
            log.error("Failed to fetch available sizes for productId={}", productId, e);
            throw new DataAccessException("Failed to fetch available sizes", e);
        }
    }

    @Override
    public List<Integer> getAvailableColors(int productId) {
        String sql = "SELECT DISTINCT color_id FROM product_variants WHERE product_id = ? AND stock_quantity > 0 ORDER BY color_id ASC";
        List<Integer> list = new ArrayList<>();
        try (Connection conn = dataSource.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, productId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    list.add(rs.getInt("color_id"));
                }
            }
            return list;
        } catch (SQLException e) {
            log.error("Failed to fetch available colors for productId={}", productId, e);
            throw new DataAccessException("Failed to fetch available colors", e);
        }
    }

    @Override
    public ProductVariant upsertVariant(int productId, int sizeId, int colorId, int stockQuantity) {
        String sql = "INSERT INTO product_variants(product_id, size_id, color_id, stock_quantity) VALUES (?, ?, ?, ?) "
                   + "ON DUPLICATE KEY UPDATE stock_quantity = VALUES(stock_quantity)";
        try (Connection conn = dataSource.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, productId);
            ps.setInt(2, sizeId);
            ps.setInt(3, colorId);
            ps.setInt(4, Math.max(0, stockQuantity));
            ps.executeUpdate();
            return getVariant(productId, sizeId, colorId);
        } catch (SQLException e) {
            log.error("Failed to upsert variant productId={} sizeId={} colorId={}", productId, sizeId, colorId, e);
            throw new DataAccessException("Failed to save product variant", e);
        }
    }

    @Override
    public boolean deleteVariant(int variantId) {
        String sql = "DELETE FROM product_variants WHERE variant_id = ?";
        try (Connection conn = dataSource.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, variantId);
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            log.error("Failed to delete variantId={}", variantId, e);
            throw new DataAccessException("Cannot delete variant linked to existing orders or carts", e);
        }
    }

    private ProductVariant extractVariant(ResultSet rs) throws SQLException {
        ProductVariant v = new ProductVariant();
        v.setVariantId(rs.getInt("variant_id"));
        v.setProductId(rs.getInt("product_id"));
        v.setSizeId(rs.getInt("size_id"));
        v.setColorId(rs.getInt("color_id"));
        v.setStockQuantity(rs.getInt("stock_quantity"));
        v.setSizeName(rs.getString("size_name"));
        v.setColorName(rs.getString("color_name"));
        v.setColorHex(rs.getString("hex_code"));
        return v;
    }
}
