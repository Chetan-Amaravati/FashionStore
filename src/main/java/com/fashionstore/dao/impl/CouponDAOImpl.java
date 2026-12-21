package com.fashionstore.dao.impl;

import com.fashionstore.dao.CouponDAO;
import com.fashionstore.exception.DataAccessException;
import com.fashionstore.model.Coupon;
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

public class CouponDAOImpl implements CouponDAO {

    private static final Logger log = LoggerFactory.getLogger(CouponDAOImpl.class);
    private static final String COLUMNS =
            "coupon_id, code, discount_type, discount_value, min_order_amount, max_discount, "
          + "usage_limit, used_count, valid_from, valid_until, active";

    private final DataSource dataSource;

    public CouponDAOImpl(DataSource dataSource) {
        this.dataSource = Objects.requireNonNull(dataSource, "dataSource must not be null");
    }

    @Override
    public Optional<Coupon> findActiveByCode(String code) {
        String sql = "SELECT " + COLUMNS + " FROM coupons WHERE UPPER(code) = UPPER(?) AND active = TRUE";
        try (Connection conn = dataSource.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, code);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? Optional.of(extract(rs)) : Optional.empty();
            }
        } catch (SQLException e) {
            log.error("Failed to lookup coupon code={}", code, e);
            throw new DataAccessException("Failed to lookup coupon", e);
        }
    }

    @Override
    public Optional<Coupon> lockCouponByCode(Connection conn, String code) {
        String sql = "SELECT " + COLUMNS + " FROM coupons WHERE UPPER(code) = UPPER(?) AND active = TRUE FOR UPDATE";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, code);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? Optional.of(extract(rs)) : Optional.empty();
            }
        } catch (SQLException e) {
            log.error("Failed to lock coupon code={}", code, e);
            throw new DataAccessException("Failed to validate coupon", e);
        }
    }

    @Override
    public void incrementUsageInTransaction(Connection conn, int couponId) {
        String sql = "UPDATE coupons SET used_count = used_count + 1 WHERE coupon_id = ?";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, couponId);
            ps.executeUpdate();
        } catch (SQLException e) {
            log.error("Failed to increment usage for couponId={}", couponId, e);
            throw new DataAccessException("Failed to update coupon usage", e);
        }
    }

    @Override
    public List<Coupon> getAllCoupons() {
        String sql = "SELECT " + COLUMNS + " FROM coupons ORDER BY coupon_id DESC";
        List<Coupon> list = new ArrayList<>();
        try (Connection conn = dataSource.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                list.add(extract(rs));
            }
            return list;
        } catch (SQLException e) {
            log.error("Failed to fetch coupons", e);
            throw new DataAccessException("Failed to load coupons", e);
        }
    }

    @Override
    public Coupon create(Coupon coupon) {
        String sql = "INSERT INTO coupons(code, discount_type, discount_value, min_order_amount, max_discount, usage_limit, active) "
                   + "VALUES (?, ?, ?, ?, ?, ?, ?)";
        try (Connection conn = dataSource.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, coupon.getCode());
            ps.setString(2, coupon.getDiscountType());
            ps.setDouble(3, coupon.getDiscountValue());
            ps.setDouble(4, coupon.getMinOrderAmount());
            if (coupon.getMaxDiscount() != null) {
                ps.setDouble(5, coupon.getMaxDiscount());
            } else {
                ps.setNull(5, Types.DECIMAL);
            }
            if (coupon.getUsageLimit() != null) {
                ps.setInt(6, coupon.getUsageLimit());
            } else {
                ps.setNull(6, Types.INTEGER);
            }
            ps.setBoolean(7, coupon.isActive());
            ps.executeUpdate();
            try (ResultSet keys = ps.getGeneratedKeys()) {
                if (keys.next()) {
                    coupon.setCouponId(keys.getInt(1));
                }
            }
            return coupon;
        } catch (SQLException e) {
            log.error("Failed to create coupon code={}", coupon.getCode(), e);
            throw new DataAccessException("Failed to create coupon (code may already exist)", e);
        }
    }

    @Override
    public boolean setActive(int couponId, boolean active) {
        String sql = "UPDATE coupons SET active = ? WHERE coupon_id = ?";
        try (Connection conn = dataSource.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setBoolean(1, active);
            ps.setInt(2, couponId);
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            log.error("Failed to toggle couponId={}", couponId, e);
            throw new DataAccessException("Failed to update coupon status", e);
        }
    }

    @Override
    public boolean delete(int couponId) {
        String sql = "DELETE FROM coupons WHERE coupon_id = ?";
        try (Connection conn = dataSource.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, couponId);
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            log.error("Failed to delete couponId={}", couponId, e);
            throw new DataAccessException("Failed to delete coupon", e);
        }
    }

    private Coupon extract(ResultSet rs) throws SQLException {
        Coupon c = new Coupon();
        c.setCouponId(rs.getInt("coupon_id"));
        c.setCode(rs.getString("code"));
        c.setDiscountType(rs.getString("discount_type"));
        c.setDiscountValue(rs.getDouble("discount_value"));
        c.setMinOrderAmount(rs.getDouble("min_order_amount"));
        double max = rs.getDouble("max_discount");
        c.setMaxDiscount(rs.wasNull() ? null : max);
        int limit = rs.getInt("usage_limit");
        c.setUsageLimit(rs.wasNull() ? null : limit);
        c.setUsedCount(rs.getInt("used_count"));
        c.setValidFrom(rs.getTimestamp("valid_from"));
        c.setValidUntil(rs.getTimestamp("valid_until"));
        c.setActive(rs.getBoolean("active"));
        return c;
    }
}
