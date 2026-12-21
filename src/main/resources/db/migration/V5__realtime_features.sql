-- ============================================================================
-- V5__realtime_features.sql
-- Notifications, flash sales, live support chat, back-in-stock alerts, FULLTEXT search
-- ============================================================================

CREATE TABLE notifications (
    notification_id BIGINT NOT NULL AUTO_INCREMENT,
    user_id INT NOT NULL,
    type VARCHAR(40) NOT NULL,
    title VARCHAR(150) NOT NULL,
    message TEXT NOT NULL,
    link_url VARCHAR(255) NULL,
    is_read BOOLEAN NOT NULL DEFAULT FALSE,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (notification_id),
    KEY idx_notifications_user_read (user_id, is_read, created_at),
    CONSTRAINT fk_notifications_user
        FOREIGN KEY (user_id) REFERENCES users (user_id)
        ON DELETE CASCADE ON UPDATE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE flash_sales (
    flash_sale_id INT NOT NULL AUTO_INCREMENT,
    title VARCHAR(150) NOT NULL,
    product_id INT NULL,
    discount_percent DECIMAL(5, 2) NOT NULL,
    starts_at TIMESTAMP NOT NULL,
    ends_at TIMESTAMP NOT NULL,
    active BOOLEAN NOT NULL DEFAULT TRUE,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (flash_sale_id),
    KEY idx_flash_sales_window (active, starts_at, ends_at),
    CONSTRAINT fk_flash_sales_product
        FOREIGN KEY (product_id) REFERENCES products (product_id)
        ON DELETE CASCADE ON UPDATE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

INSERT INTO flash_sales (title, product_id, discount_percent, starts_at, ends_at, active)
VALUES (
    'Atelier Midnight Flash Drop — 15% Off Featured Styles',
    11,
    15.00,
    DATE_SUB(CURRENT_TIMESTAMP, INTERVAL 10 MINUTE),
    DATE_ADD(CURRENT_TIMESTAMP, INTERVAL 6 HOUR),
    TRUE
);

CREATE TABLE chat_conversations (
    conversation_id INT NOT NULL AUTO_INCREMENT,
    customer_id INT NULL,
    guest_session_id VARCHAR(100) NULL,
    customer_name VARCHAR(100) NOT NULL,
    status VARCHAR(20) NOT NULL DEFAULT 'OPEN',
    last_message_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (conversation_id),
    KEY idx_chat_conv_customer (customer_id),
    KEY idx_chat_conv_guest (guest_session_id),
    KEY idx_chat_conv_status (status, last_message_at),
    CONSTRAINT fk_chat_conv_customer
        FOREIGN KEY (customer_id) REFERENCES users (user_id)
        ON DELETE SET NULL ON UPDATE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE chat_messages (
    message_id BIGINT NOT NULL AUTO_INCREMENT,
    conversation_id INT NOT NULL,
    sender_id INT NULL,
    sender_role VARCHAR(20) NOT NULL,
    sender_name VARCHAR(100) NOT NULL,
    body TEXT NOT NULL,
    delivered_at TIMESTAMP NULL DEFAULT CURRENT_TIMESTAMP,
    read_at TIMESTAMP NULL DEFAULT NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (message_id),
    KEY idx_chat_msg_conv (conversation_id, created_at),
    CONSTRAINT fk_chat_msg_conv
        FOREIGN KEY (conversation_id) REFERENCES chat_conversations (conversation_id)
        ON DELETE CASCADE ON UPDATE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE back_in_stock_subscriptions (
    subscription_id BIGINT NOT NULL AUTO_INCREMENT,
    user_id INT NULL,
    email VARCHAR(150) NOT NULL,
    variant_id INT NOT NULL,
    notified_at TIMESTAMP NULL DEFAULT NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (subscription_id),
    UNIQUE KEY uq_bis_email_variant (email, variant_id),
    KEY idx_bis_variant_pending (variant_id, notified_at),
    CONSTRAINT fk_bis_user
        FOREIGN KEY (user_id) REFERENCES users (user_id)
        ON DELETE CASCADE ON UPDATE CASCADE,
    CONSTRAINT fk_bis_variant
        FOREIGN KEY (variant_id) REFERENCES product_variants (variant_id)
        ON DELETE CASCADE ON UPDATE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

ALTER TABLE products
    ADD FULLTEXT INDEX ft_products_name_desc (name, description);
