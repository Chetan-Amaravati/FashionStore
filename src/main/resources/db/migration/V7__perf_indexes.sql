-- ============================================================================
-- V7__perf_indexes.sql
-- Composite & covering indexes informed by EXPLAIN plans for catalog, orders, and reviews
-- ============================================================================

CREATE INDEX idx_pv_product_stock ON product_variants (product_id, stock_quantity);
CREATE INDEX idx_products_browse_featured ON products (active, featured, product_id);
CREATE INDEX idx_products_browse_popular ON products (active, total_sold, avg_rating, product_id);
CREATE INDEX idx_orders_created_status ON orders (created_at, order_status);
CREATE INDEX idx_order_items_product_order ON order_items (product_id, order_id, quantity);
CREATE INDEX idx_reviews_product_created ON product_reviews (product_id, created_at);
