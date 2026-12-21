package com.fashionstore.dao;

import com.fashionstore.model.AdminAuditLog;

import java.util.List;

public interface AdminAuditLogDAO {

    void record(AdminAuditLog entry);

    List<AdminAuditLog> findRecent(String entityType, int limit);
}
