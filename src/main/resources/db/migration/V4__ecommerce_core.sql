-- ============================================================================
-- V4__ecommerce_core.sql
-- Variant-aware cart, addresses, coupons, idempotent orders, lifecycle history,
-- product slugs/galleries, wishlist, verified reviews, and recently viewed
-- ============================================================================

ALTER TABLE categories
    ADD COLUMN slug VARCHAR(120) NULL;

UPDATE categories SET slug = LOWER(REPLACE(TRIM(category_name), ' ', '-'));

ALTER TABLE categories
    MODIFY COLUMN slug VARCHAR(120) NOT NULL,
    ADD UNIQUE KEY uq_categories_slug (slug);

ALTER TABLE colors
    ADD COLUMN hex_code VARCHAR(16) NOT NULL DEFAULT '#1C1C1C';

UPDATE colors SET hex_code = CASE color_name
    WHEN 'Black' THEN '#111111'
    WHEN 'Navy' THEN '#1E3A5F'
    WHEN 'Ivory' THEN '#F4EFE6'
    WHEN 'Burgundy' THEN '#6E1D2F'
    WHEN 'Olive' THEN '#556B2F'
    WHEN 'Charcoal' THEN '#36454F'
    WHEN 'Camel' THEN '#C19A6B'
    WHEN 'Crimson' THEN '#A41E34'
    ELSE '#1C1C1C'
END;

ALTER TABLE products
    ADD COLUMN slug VARCHAR(200) NULL,
    ADD COLUMN featured BOOLEAN NOT NULL DEFAULT FALSE,
    ADD COLUMN active BOOLEAN NOT NULL DEFAULT TRUE,
    ADD COLUMN avg_rating DECIMAL(3, 2) NOT NULL DEFAULT 0.00,
    ADD COLUMN review_count INT NOT NULL DEFAULT 0,
    ADD COLUMN total_sold INT NOT NULL DEFAULT 0,
    ADD COLUMN updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP;

UPDATE products
SET slug = LOWER(REPLACE(REPLACE(REPLACE(REPLACE(TRIM(name), ' ', '-'), '&', 'and'), '''', ''), '--', '-')),
    featured = CASE WHEN product_id <= 8 THEN TRUE ELSE FALSE END;

ALTER TABLE products
    MODIFY COLUMN slug VARCHAR(200) NOT NULL,
    ADD KEY idx_products_slug (slug),
    ADD KEY idx_products_price (price),
    ADD KEY idx_products_active_created (active, created_at);

CREATE TABLE product_images (
    image_id INT NOT NULL AUTO_INCREMENT,
    product_id INT NOT NULL,
    image_url VARCHAR(255) NOT NULL,
    alt_text VARCHAR(200) NULL,
    sort_order INT NOT NULL DEFAULT 0,
    is_primary BOOLEAN NOT NULL DEFAULT FALSE,
    PRIMARY KEY (image_id),
    KEY idx_product_images_product (product_id),
    CONSTRAINT fk_product_images_product
        FOREIGN KEY (product_id) REFERENCES products (product_id)
        ON DELETE CASCADE ON UPDATE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

INSERT INTO product_images (product_id, image_url, alt_text, sort_order, is_primary)
SELECT product_id, image_url, name, 0, TRUE
FROM products
WHERE image_url IS NOT NULL;

INSERT INTO product_images (product_id, image_url, alt_text, sort_order, is_primary)
SELECT product_id,
       CASE category_id
           WHEN 1 THEN IF(image_url = 'men-shirt.jpg', 'men.jpg', 'men-shirt.jpg')
           WHEN 2 THEN IF(image_url = 'women-dress.jpg', 'women.jpg', 'women-dress.jpg')
           WHEN 3 THEN 'kids-fashion.jpg'
           ELSE 'accessories.jpg'
       END,
       CONCAT(name, ' — alternate angle'),
       1,
       FALSE
FROM products
WHERE image_url IS NOT NULL;

-- Make cart variant-aware
ALTER TABLE cart
    ADD COLUMN variant_id INT NULL AFTER product_id;

UPDATE cart c
JOIN (
    SELECT product_id, MIN(variant_id) AS default_variant_id
    FROM product_variants
    GROUP BY product_id
) pv ON c.product_id = pv.product_id
SET c.variant_id = pv.default_variant_id
WHERE c.variant_id IS NULL;

DELETE FROM cart WHERE variant_id IS NULL;

-- Deduplicate any legacy rows that map to the same (user_id, variant_id)
DELETE c1 FROM cart c1
JOIN cart c2
  ON c1.user_id = c2.user_id
 AND c1.variant_id = c2.variant_id
 AND c1.cart_id > c2.cart_id;

ALTER TABLE cart
    MODIFY COLUMN variant_id INT NOT NULL,
    ADD UNIQUE KEY uq_cart_user_variant (user_id, variant_id),
    ADD KEY idx_cart_variant_id (variant_id),
    ADD CONSTRAINT fk_cart_variant
        FOREIGN KEY (variant_id) REFERENCES product_variants (variant_id)
        ON DELETE CASCADE ON UPDATE CASCADE;

CREATE TABLE addresses (
    address_id INT NOT NULL AUTO_INCREMENT,
    user_id INT NOT NULL,
    label VARCHAR(50) NOT NULL DEFAULT 'Home',
    recipient_name VARCHAR(120) NOT NULL,
    phone VARCHAR(25) NOT NULL,
    line1 VARCHAR(200) NOT NULL,
    line2 VARCHAR(200) NULL,
    city VARCHAR(100) NOT NULL,
    state VARCHAR(100) NOT NULL,
    postal_code VARCHAR(20) NOT NULL,
    country VARCHAR(80) NOT NULL DEFAULT 'India',
    is_default BOOLEAN NOT NULL DEFAULT FALSE,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (address_id),
    KEY idx_addresses_user_id (user_id),
    CONSTRAINT fk_addresses_user
        FOREIGN KEY (user_id) REFERENCES users (user_id)
        ON DELETE CASCADE ON UPDATE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE coupons (
    coupon_id INT NOT NULL AUTO_INCREMENT,
    code VARCHAR(50) NOT NULL,
    discount_type VARCHAR(20) NOT NULL,
    discount_value DECIMAL(10, 2) NOT NULL,
    min_order_amount DECIMAL(10, 2) NOT NULL DEFAULT 0.00,
    max_discount DECIMAL(10, 2) NULL,
    usage_limit INT NULL,
    used_count INT NOT NULL DEFAULT 0,
    valid_from TIMESTAMP NULL DEFAULT NULL,
    valid_until TIMESTAMP NULL DEFAULT NULL,
    active BOOLEAN NOT NULL DEFAULT TRUE,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (coupon_id),
    UNIQUE KEY uq_coupons_code (code)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

INSERT INTO coupons (code, discount_type, discount_value, min_order_amount, max_discount, usage_limit, active) VALUES
    ('WELCOME10', 'PERCENT', 10.00, 999.00, 500.00, 1000, TRUE),
    ('FLAT250', 'FLAT', 250.00, 1999.00, 250.00, 500, TRUE);

ALTER TABLE orders
    ADD COLUMN idempotency_key VARCHAR(100) NULL,
    ADD COLUMN subtotal_amount DECIMAL(10, 2) NOT NULL DEFAULT 0.00,
    ADD COLUMN discount_amount DECIMAL(10, 2) NOT NULL DEFAULT 0.00,
    ADD COLUMN tax_amount DECIMAL(10, 2) NOT NULL DEFAULT 0.00,
    ADD COLUMN shipping_amount DECIMAL(10, 2) NOT NULL DEFAULT 0.00,
    ADD COLUMN coupon_code VARCHAR(50) NULL,
    ADD COLUMN shipping_method VARCHAR(30) NOT NULL DEFAULT 'STANDARD',
    ADD COLUMN shipping_name VARCHAR(120) NULL,
    ADD COLUMN shipping_phone VARCHAR(25) NULL,
    ADD COLUMN shipping_address TEXT NULL,
    ADD COLUMN payment_method VARCHAR(30) NOT NULL DEFAULT 'COD',
    ADD COLUMN payment_status VARCHAR(30) NOT NULL DEFAULT 'PENDING',
    ADD COLUMN razorpay_order_id VARCHAR(100) NULL,
    ADD COLUMN razorpay_payment_id VARCHAR(100) NULL,
    ADD COLUMN razorpay_signature VARCHAR(255) NULL,
    ADD COLUMN updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    ADD UNIQUE KEY uq_orders_idempotency (idempotency_key),
    ADD KEY idx_orders_rp_order (razorpay_order_id);

UPDATE orders SET subtotal_amount = total_amount WHERE subtotal_amount = 0.00;

ALTER TABLE order_items
    ADD COLUMN variant_id INT NULL AFTER product_id,
    ADD COLUMN product_name VARCHAR(200) NULL,
    ADD COLUMN size_name VARCHAR(30) NULL,
    ADD COLUMN color_name VARCHAR(50) NULL,
    ADD KEY idx_order_items_variant (variant_id),
    ADD CONSTRAINT fk_order_items_variant
        FOREIGN KEY (variant_id) REFERENCES product_variants (variant_id)
        ON DELETE SET NULL ON UPDATE CASCADE;

UPDATE order_items oi
JOIN products p ON oi.product_id = p.product_id
SET oi.product_name = p.name
WHERE oi.product_name IS NULL;

CREATE TABLE order_status_history (
    history_id BIGINT NOT NULL AUTO_INCREMENT,
    order_id INT NOT NULL,
    status VARCHAR(50) NOT NULL,
    note VARCHAR(255) NULL,
    changed_by INT NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (history_id),
    KEY idx_osh_order_id (order_id),
    CONSTRAINT fk_osh_order
        FOREIGN KEY (order_id) REFERENCES orders (order_id)
        ON DELETE CASCADE ON UPDATE CASCADE,
    CONSTRAINT fk_osh_user
        FOREIGN KEY (changed_by) REFERENCES users (user_id)
        ON DELETE SET NULL ON UPDATE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

INSERT INTO order_status_history (order_id, status, note)
SELECT order_id, UPPER(order_status), 'Migrated baseline order status'
FROM orders;

CREATE TABLE wishlists (
    wishlist_id INT NOT NULL AUTO_INCREMENT,
    user_id INT NOT NULL,
    product_id INT NOT NULL,
    saved_price DECIMAL(10, 2) NOT NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (wishlist_id),
    UNIQUE KEY uq_wishlists_user_product (user_id, product_id),
    KEY idx_wishlists_user (user_id),
    CONSTRAINT fk_wishlists_user
        FOREIGN KEY (user_id) REFERENCES users (user_id)
        ON DELETE CASCADE ON UPDATE CASCADE,
    CONSTRAINT fk_wishlists_product
        FOREIGN KEY (product_id) REFERENCES products (product_id)
        ON DELETE CASCADE ON UPDATE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE product_reviews (
    review_id INT NOT NULL AUTO_INCREMENT,
    product_id INT NOT NULL,
    user_id INT NOT NULL,
    rating TINYINT NOT NULL,
    title VARCHAR(150) NULL,
    comment TEXT NOT NULL,
    verified_purchase BOOLEAN NOT NULL DEFAULT TRUE,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (review_id),
    UNIQUE KEY uq_reviews_product_user (product_id, user_id),
    KEY idx_reviews_product (product_id),
    CONSTRAINT fk_reviews_product
        FOREIGN KEY (product_id) REFERENCES products (product_id)
        ON DELETE CASCADE ON UPDATE CASCADE,
    CONSTRAINT fk_reviews_user
        FOREIGN KEY (user_id) REFERENCES users (user_id)
        ON DELETE CASCADE ON UPDATE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE recently_viewed (
    view_id BIGINT NOT NULL AUTO_INCREMENT,
    user_id INT NOT NULL,
    product_id INT NOT NULL,
    viewed_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    PRIMARY KEY (view_id),
    UNIQUE KEY uq_recently_viewed_user_product (user_id, product_id),
    KEY idx_recently_viewed_user_time (user_id, viewed_at),
    CONSTRAINT fk_rv_user
        FOREIGN KEY (user_id) REFERENCES users (user_id)
        ON DELETE CASCADE ON UPDATE CASCADE,
    CONSTRAINT fk_rv_product
        FOREIGN KEY (product_id) REFERENCES products (product_id)
        ON DELETE CASCADE ON UPDATE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
