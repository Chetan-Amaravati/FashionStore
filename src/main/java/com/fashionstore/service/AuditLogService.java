package com.fashionstore.service;

import com.fashionstore.dao.AdminAuditLogDAO;
import com.fashionstore.model.AdminAuditLog;
import com.fashionstore.model.User;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.List;
import java.util.Objects;

/**
 * Records and queries immutable audit trail entries for administrative actions.
 */
public class AuditLogService {

    private static final Logger log = LoggerFactory.getLogger(AuditLogService.class);
    private final AdminAuditLogDAO auditLogDAO;

    public AuditLogService(AdminAuditLogDAO auditLogDAO) {
        this.auditLogDAO = Objects.requireNonNull(auditLogDAO, "auditLogDAO must not be null");
    }

    public void record(User admin, String action, String entityType, String entityId, String details, String ipAddress) {
        if (admin == null) {
            return;
        }
        AdminAuditLog entry = new AdminAuditLog();
        entry.setAdminUserId(admin.getUserId());
        entry.setAdminEmail(admin.getEmail());
        entry.setAction(action);
        entry.setEntityType(entityType);
        entry.setEntityId(entityId);
        entry.setDetails(details);
        entry.setIpAddress(ipAddress);
        auditLogDAO.record(entry);
        log.info("AUDIT admin={} action={} entity={}:{} details={}",
                admin.getEmail(), action, entityType, entityId, details);
    }

    public List<AdminAuditLog> getRecent(String entityType, int limit) {
        return auditLogDAO.findRecent(entityType, limit);
    }
}
