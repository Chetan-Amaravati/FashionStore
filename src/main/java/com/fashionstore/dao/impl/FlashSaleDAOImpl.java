package com.fashionstore.dao.impl;

import com.fashionstore.dao.FlashSaleDAO;
import com.fashionstore.exception.DataAccessException;
import com.fashionstore.model.FlashSale;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import javax.sql.DataSource;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Types;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

public class FlashSaleDAOImpl implements FlashSaleDAO {

    private static final Logger log = LoggerFactory.getLogger(FlashSaleDAOImpl.class);
    private static final String BASE_SQL =
            "SELECT fs.flash_sale_id, fs.title, fs.product_id, fs.discount_percent, "
          + "fs.starts_at, fs.ends_at, fs.active, p.name AS product_name, p.slug AS product_slug, p.price AS original_price "
          + "FROM flash_sales fs "
          + "LEFT JOIN products p ON fs.product_id = p.product_id ";

    private final DataSource dataSource;

    public FlashSaleDAOImpl(DataSource dataSource) {
        this.dataSource = Objects.requireNonNull(dataSource, "dataSource must not be null");
    }

    @Override
    public List<FlashSale> getActiveFlashSales() {
        String sql = BASE_SQL
                   + "WHERE fs.active = TRUE AND fs.starts_at <= CURRENT_TIMESTAMP AND fs.ends_at > CURRENT_TIMESTAMP "
                   + "ORDER BY fs.ends_at ASC";
        List<FlashSale> list = new ArrayList<>();
        try (Connection conn = dataSource.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                list.add(extract(rs));
            }
            return list;
        } catch (SQLException e) {
            log.error("Failed to fetch active flash sales", e);
            throw new DataAccessException("Failed to fetch active flash sales", e);
        }
    }

    @Override
    public Optional<FlashSale> getActiveFlashSaleForProduct(int productId) {
        String sql = BASE_SQL
                   + "WHERE fs.active = TRUE AND fs.starts_at <= CURRENT_TIMESTAMP AND fs.ends_at > CURRENT_TIMESTAMP "
                   + "AND (fs.product_id = ? OR fs.product_id IS NULL) "
                   + "ORDER BY fs.product_id DESC, fs.discount_percent DESC LIMIT 1";
        try (Connection conn = dataSource.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, productId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? Optional.of(extract(rs)) : Optional.empty();
            }
        } catch (SQLException e) {
            log.error("Failed to fetch flash sale for productId={}", productId, e);
            throw new DataAccessException("Failed to fetch product flash sale", e);
        }
    }

    @Override
    public FlashSale create(FlashSale sale) {
        String sql = "INSERT INTO flash_sales(title, product_id, discount_percent, starts_at, ends_at, active) "
                   + "VALUES (?, ?, ?, ?, ?, ?)";
        try (Connection conn = dataSource.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, sale.getTitle());
            if (sale.getProductId() != null) {
                ps.setInt(2, sale.getProductId());
            } else {
                ps.setNull(2, Types.INTEGER);
            }
            ps.setDouble(3, sale.getDiscountPercent());
            ps.setTimestamp(4, sale.getStartsAt());
            ps.setTimestamp(5, sale.getEndsAt());
            ps.setBoolean(6, sale.isActive());
            ps.executeUpdate();
            try (ResultSet keys = ps.getGeneratedKeys()) {
                if (keys.next()) {
                    sale.setFlashSaleId(keys.getInt(1));
                }
            }
            return sale;
        } catch (SQLException e) {
            log.error("Failed to create flash sale title={}", sale.getTitle(), e);
            throw new DataAccessException("Failed to create flash sale", e);
        }
    }

    @Override
    public boolean deactivate(int flashSaleId) {
        String sql = "UPDATE flash_sales SET active = FALSE WHERE flash_sale_id = ?";
        try (Connection conn = dataSource.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, flashSaleId);
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            log.error("Failed to deactivate flashSaleId={}", flashSaleId, e);
            throw new DataAccessException("Failed to deactivate flash sale", e);
        }
    }

    private FlashSale extract(ResultSet rs) throws SQLException {
        FlashSale fs = new FlashSale();
        fs.setFlashSaleId(rs.getInt("flash_sale_id"));
        fs.setTitle(rs.getString("title"));
        int pid = rs.getInt("product_id");
        fs.setProductId(rs.wasNull() ? null : pid);
        fs.setDiscountPercent(rs.getDouble("discount_percent"));
        fs.setStartsAt(rs.getTimestamp("starts_at"));
        fs.setEndsAt(rs.getTimestamp("ends_at"));
        fs.setActive(rs.getBoolean("active"));
        fs.setProductName(rs.getString("product_name"));
        fs.setProductSlug(rs.getString("product_slug"));
        double orig = rs.getDouble("original_price");
        if (!rs.wasNull() && orig > 0) {
            fs.setOriginalPrice(orig);
            fs.setSalePrice(Math.round(orig * (1.0 - fs.getDiscountPercent() / 100.0) * 100.0) / 100.0);
        }
        return fs;
    }
}
