-- ============================================================================
-- V6__admin_audit.sql
-- Admin action audit log table and soft-archive metadata
-- ============================================================================

CREATE TABLE admin_audit_logs (
    audit_id BIGINT NOT NULL AUTO_INCREMENT,
    admin_user_id INT NOT NULL,
    admin_email VARCHAR(150) NOT NULL,
    action VARCHAR(80) NOT NULL,
    entity_type VARCHAR(60) NOT NULL,
    entity_id VARCHAR(64) NULL,
    details TEXT NULL,
    ip_address VARCHAR(64) NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (audit_id),
    KEY idx_audit_admin_created (admin_user_id, created_at),
    KEY idx_audit_entity_created (entity_type, created_at),
    CONSTRAINT fk_audit_admin_user
        FOREIGN KEY (admin_user_id) REFERENCES users (user_id)
        ON DELETE CASCADE ON UPDATE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
