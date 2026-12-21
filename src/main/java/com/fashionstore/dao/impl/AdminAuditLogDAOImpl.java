package com.fashionstore.dao.impl;

import com.fashionstore.dao.AdminAuditLogDAO;
import com.fashionstore.exception.DataAccessException;
import com.fashionstore.model.AdminAuditLog;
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

public class AdminAuditLogDAOImpl implements AdminAuditLogDAO {

    private static final Logger log = LoggerFactory.getLogger(AdminAuditLogDAOImpl.class);
    private final DataSource dataSource;

    public AdminAuditLogDAOImpl(DataSource dataSource) {
        this.dataSource = Objects.requireNonNull(dataSource, "dataSource must not be null");
    }

    @Override
    public void record(AdminAuditLog entry) {
        String sql = "INSERT INTO admin_audit_logs(admin_user_id, admin_email, action, entity_type, entity_id, details, ip_address) "
                   + "VALUES (?, ?, ?, ?, ?, ?, ?)";
        try (Connection conn = dataSource.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, entry.getAdminUserId());
            ps.setString(2, entry.getAdminEmail());
            ps.setString(3, entry.getAction());
            ps.setString(4, entry.getEntityType());
            ps.setString(5, entry.getEntityId());
            ps.setString(6, entry.getDetails());
            ps.setString(7, entry.getIpAddress());
            ps.executeUpdate();
        } catch (SQLException e) {
            log.error("Failed to insert admin audit log action={}", entry.getAction(), e);
            throw new DataAccessException("Failed to save audit log entry", e);
        }
    }

    @Override
    public List<AdminAuditLog> findRecent(String entityType, int limit) {
        boolean filterEntity = entityType != null && !entityType.isBlank();
        String sql = "SELECT audit_id, admin_user_id, admin_email, action, entity_type, entity_id, details, ip_address, created_at "
                   + "FROM admin_audit_logs "
                   + (filterEntity ? "WHERE entity_type = ? " : "")
                   + "ORDER BY created_at DESC, audit_id DESC LIMIT ?";
        List<AdminAuditLog> list = new ArrayList<>();
        try (Connection conn = dataSource.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            int idx = 1;
            if (filterEntity) {
                ps.setString(idx++, entityType.trim().toUpperCase());
            }
            ps.setInt(idx, Math.max(1, Math.min(500, limit)));
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    AdminAuditLog a = new AdminAuditLog();
                    a.setAuditId(rs.getLong("audit_id"));
                    a.setAdminUserId(rs.getInt("admin_user_id"));
                    a.setAdminEmail(rs.getString("admin_email"));
                    a.setAction(rs.getString("action"));
                    a.setEntityType(rs.getString("entity_type"));
                    a.setEntityId(rs.getString("entity_id"));
                    a.setDetails(rs.getString("details"));
                    a.setIpAddress(rs.getString("ip_address"));
                    a.setCreatedAt(rs.getTimestamp("created_at"));
                    list.add(a);
                }
            }
            return list;
        } catch (SQLException e) {
            log.error("Failed to fetch admin audit logs", e);
            throw new DataAccessException("Failed to fetch audit logs", e);
        }
    }
}
