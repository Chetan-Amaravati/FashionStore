package com.fashionstore.dao.impl;

import com.fashionstore.dao.AddressDAO;
import com.fashionstore.exception.DataAccessException;
import com.fashionstore.model.Address;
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

public class AddressDAOImpl implements AddressDAO {

    private static final Logger log = LoggerFactory.getLogger(AddressDAOImpl.class);
    private final DataSource dataSource;

    public AddressDAOImpl(DataSource dataSource) {
        this.dataSource = Objects.requireNonNull(dataSource, "dataSource must not be null");
    }

    @Override
    public List<Address> getAddressesByUser(int userId) {
        String sql = "SELECT address_id, user_id, label, recipient_name, phone, line1, line2, "
                   + "city, state, postal_code, country, is_default, created_at "
                   + "FROM addresses WHERE user_id = ? ORDER BY is_default DESC, address_id DESC";
        List<Address> list = new ArrayList<>();
        try (Connection conn = dataSource.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, userId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    list.add(extract(rs));
                }
            }
            return list;
        } catch (SQLException e) {
            log.error("Failed to load addresses for userId={}", userId, e);
            throw new DataAccessException("Failed to load addresses", e);
        }
    }

    @Override
    public Optional<Address> getAddressByIdForUser(int addressId, int userId) {
        String sql = "SELECT address_id, user_id, label, recipient_name, phone, line1, line2, "
                   + "city, state, postal_code, country, is_default, created_at "
                   + "FROM addresses WHERE address_id = ? AND user_id = ?";
        try (Connection conn = dataSource.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, addressId);
            ps.setInt(2, userId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? Optional.of(extract(rs)) : Optional.empty();
            }
        } catch (SQLException e) {
            log.error("Failed to load addressId={} for userId={}", addressId, userId, e);
            throw new DataAccessException("Failed to load address", e);
        }
    }

    @Override
    public int createAddress(Address address) {
        String clearDefaults = "UPDATE addresses SET is_default = FALSE WHERE user_id = ?";
        String insertSql = "INSERT INTO addresses(user_id, label, recipient_name, phone, line1, line2, "
                         + "city, state, postal_code, country, is_default) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)";
        try (Connection conn = dataSource.getConnection()) {
            boolean prev = conn.getAutoCommit();
            conn.setAutoCommit(false);
            try {
                if (address.isDefaultAddress()) {
                    try (PreparedStatement clearPs = conn.prepareStatement(clearDefaults)) {
                        clearPs.setInt(1, address.getUserId());
                        clearPs.executeUpdate();
                    }
                }
                int id = -1;
                try (PreparedStatement ps = conn.prepareStatement(insertSql, Statement.RETURN_GENERATED_KEYS)) {
                    ps.setInt(1, address.getUserId());
                    ps.setString(2, address.getLabel() != null ? address.getLabel() : "Home");
                    ps.setString(3, address.getRecipientName());
                    ps.setString(4, address.getPhone());
                    ps.setString(5, address.getLine1());
                    ps.setString(6, address.getLine2());
                    ps.setString(7, address.getCity());
                    ps.setString(8, address.getState());
                    ps.setString(9, address.getPostalCode());
                    ps.setString(10, address.getCountry() != null ? address.getCountry() : "India");
                    ps.setBoolean(11, address.isDefaultAddress());
                    ps.executeUpdate();
                    try (ResultSet keys = ps.getGeneratedKeys()) {
                        if (keys.next()) {
                            id = keys.getInt(1);
                            address.setAddressId(id);
                        }
                    }
                }
                conn.commit();
                return id;
            } catch (SQLException e) {
                conn.rollback();
                throw e;
            } finally {
                conn.setAutoCommit(prev);
            }
        } catch (SQLException e) {
            log.error("Failed to create address for userId={}", address.getUserId(), e);
            throw new DataAccessException("Failed to save address", e);
        }
    }

    @Override
    public boolean deleteAddress(int addressId, int userId) {
        String sql = "DELETE FROM addresses WHERE address_id = ? AND user_id = ?";
        try (Connection conn = dataSource.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, addressId);
            ps.setInt(2, userId);
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            log.error("Failed to delete addressId={} userId={}", addressId, userId, e);
            throw new DataAccessException("Failed to delete address", e);
        }
    }

    @Override
    public void setDefaultAddress(int addressId, int userId) {
        String clearSql = "UPDATE addresses SET is_default = FALSE WHERE user_id = ?";
        String setSql = "UPDATE addresses SET is_default = TRUE WHERE address_id = ? AND user_id = ?";
        try (Connection conn = dataSource.getConnection()) {
            boolean prev = conn.getAutoCommit();
            conn.setAutoCommit(false);
            try {
                try (PreparedStatement clearPs = conn.prepareStatement(clearSql)) {
                    clearPs.setInt(1, userId);
                    clearPs.executeUpdate();
                }
                try (PreparedStatement setPs = conn.prepareStatement(setSql)) {
                    setPs.setInt(1, addressId);
                    setPs.setInt(2, userId);
                    setPs.executeUpdate();
                }
                conn.commit();
            } catch (SQLException e) {
                conn.rollback();
                throw e;
            } finally {
                conn.setAutoCommit(prev);
            }
        } catch (SQLException e) {
            log.error("Failed to set default addressId={} userId={}", addressId, userId, e);
            throw new DataAccessException("Failed to set default address", e);
        }
    }

    private Address extract(ResultSet rs) throws SQLException {
        Address a = new Address();
        a.setAddressId(rs.getInt("address_id"));
        a.setUserId(rs.getInt("user_id"));
        a.setLabel(rs.getString("label"));
        a.setRecipientName(rs.getString("recipient_name"));
        a.setPhone(rs.getString("phone"));
        a.setLine1(rs.getString("line1"));
        a.setLine2(rs.getString("line2"));
        a.setCity(rs.getString("city"));
        a.setState(rs.getString("state"));
        a.setPostalCode(rs.getString("postal_code"));
        a.setCountry(rs.getString("country"));
        a.setDefaultAddress(rs.getBoolean("is_default"));
        a.setCreatedAt(rs.getTimestamp("created_at"));
        return a;
    }
}
