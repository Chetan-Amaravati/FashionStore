package com.fashionstore.dao.impl;

import com.fashionstore.dao.OrderDAO;
import com.fashionstore.exception.DataAccessException;
import com.fashionstore.model.Order;
import com.fashionstore.model.OrderItem;
import com.fashionstore.model.OrderStatusHistory;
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

public class OrderDAOImpl implements OrderDAO {

    private static final Logger log = LoggerFactory.getLogger(OrderDAOImpl.class);
    private static final String ORDER_COLUMNS =
            "order_id, user_id, idempotency_key, subtotal_amount, discount_amount, tax_amount, "
          + "shipping_amount, total_amount, coupon_code, shipping_method, shipping_name, shipping_phone, "
          + "shipping_address, payment_method, payment_status, razorpay_order_id, razorpay_payment_id, "
          + "razorpay_signature, order_status, created_at, updated_at";

    private final DataSource dataSource;

    public OrderDAOImpl(DataSource dataSource) {
        this.dataSource = Objects.requireNonNull(dataSource, "dataSource must not be null");
    }

    @Override
    public int placeOrder(Order order, List<OrderItem> items) {
        try (Connection conn = dataSource.getConnection()) {
            boolean previousAutoCommit = conn.getAutoCommit();
            conn.setAutoCommit(false);
            try {
                int orderId = placeOrderInTransaction(conn, order, items);
                conn.commit();
                return orderId;
            } catch (RuntimeException | SQLException e) {
                try {
                    conn.rollback();
                } catch (SQLException rollbackEx) {
                    log.error("Rollback failed while placing order", rollbackEx);
                }
                throw e;
            } finally {
                try {
                    conn.setAutoCommit(previousAutoCommit);
                } catch (SQLException ignored) {
                    // Returning to pool
                }
            }
        } catch (SQLException e) {
            log.error("Failed to place order for userId={}", order.getUserId(), e);
            throw new DataAccessException("Failed to place order", e);
        }
    }

    @Override
    public int placeOrderInTransaction(Connection conn, Order order, List<OrderItem> items) {
        String orderSql = "INSERT INTO orders(user_id, idempotency_key, subtotal_amount, discount_amount, "
                        + "tax_amount, shipping_amount, total_amount, coupon_code, shipping_method, "
                        + "shipping_name, shipping_phone, shipping_address, payment_method, payment_status, order_status) "
                        + "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)";
        String itemSql = "INSERT INTO order_items(order_id, product_id, variant_id, quantity, price, "
                       + "product_name, size_name, color_name) VALUES (?, ?, ?, ?, ?, ?, ?, ?)";

        int orderId = -1;
        try (PreparedStatement orderPs = conn.prepareStatement(orderSql, Statement.RETURN_GENERATED_KEYS)) {
            orderPs.setInt(1, order.getUserId());
            if (order.getIdempotencyKey() != null) {
                orderPs.setString(2, order.getIdempotencyKey());
            } else {
                orderPs.setNull(2, Types.VARCHAR);
            }
            orderPs.setDouble(3, order.getSubtotalAmount());
            orderPs.setDouble(4, order.getDiscountAmount());
            orderPs.setDouble(5, order.getTaxAmount());
            orderPs.setDouble(6, order.getShippingAmount());
            orderPs.setDouble(7, order.getTotalAmount());
            orderPs.setString(8, order.getCouponCode());
            orderPs.setString(9, order.getShippingMethod() != null ? order.getShippingMethod() : "STANDARD");
            orderPs.setString(10, order.getShippingName());
            orderPs.setString(11, order.getShippingPhone());
            orderPs.setString(12, order.getShippingAddress());
            orderPs.setString(13, order.getPaymentMethod() != null ? order.getPaymentMethod() : "COD");
            orderPs.setString(14, order.getPaymentStatus() != null ? order.getPaymentStatus() : "PENDING");
            orderPs.setString(15, order.getOrderStatus() != null ? order.getOrderStatus() : "PLACED");
            orderPs.executeUpdate();

            try (ResultSet keys = orderPs.getGeneratedKeys()) {
                if (keys.next()) {
                    orderId = keys.getInt(1);
                    order.setOrderId(orderId);
                }
            }
        } catch (SQLException e) {
            log.error("Failed to insert order header for userId={}", order.getUserId(), e);
            throw new DataAccessException("Failed to insert order", e);
        }

        if (orderId <= 0) {
            throw new DataAccessException("Failed to retrieve generated order ID");
        }

        try (PreparedStatement itemPs = conn.prepareStatement(itemSql)) {
            for (OrderItem item : items) {
                itemPs.setInt(1, orderId);
                itemPs.setInt(2, item.getProductId());
                if (item.getVariantId() != null) {
                    itemPs.setInt(3, item.getVariantId());
                } else {
                    itemPs.setNull(3, Types.INTEGER);
                }
                itemPs.setInt(4, item.getQuantity());
                itemPs.setDouble(5, item.getPrice());
                itemPs.setString(6, item.getProductName());
                itemPs.setString(7, item.getSizeName());
                itemPs.setString(8, item.getColorName());
                itemPs.addBatch();
            }
            itemPs.executeBatch();
            return orderId;
        } catch (SQLException e) {
            log.error("Failed to insert order items for orderId={}", orderId, e);
            throw new DataAccessException("Failed to insert order items", e);
        }
    }

    @Override
    public Optional<Order> findByIdempotencyKey(String idempotencyKey) {
        if (idempotencyKey == null || idempotencyKey.isBlank()) {
            return Optional.empty();
        }
        String sql = "SELECT " + ORDER_COLUMNS + " FROM orders WHERE idempotency_key = ?";
        try (Connection conn = dataSource.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, idempotencyKey);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? Optional.of(extractOrder(rs)) : Optional.empty();
            }
        } catch (SQLException e) {
            log.error("Failed to query order by idempotencyKey", e);
            throw new DataAccessException("Failed to check idempotent order", e);
        }
    }

    @Override
    public Optional<Order> findByRazorpayOrderId(String razorpayOrderId) {
        if (razorpayOrderId == null || razorpayOrderId.isBlank()) {
            return Optional.empty();
        }
        String sql = "SELECT " + ORDER_COLUMNS + " FROM orders WHERE razorpay_order_id = ?";
        try (Connection conn = dataSource.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, razorpayOrderId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? Optional.of(extractOrder(rs)) : Optional.empty();
            }
        } catch (SQLException e) {
            log.error("Failed to query order by razorpayOrderId={}", razorpayOrderId, e);
            throw new DataAccessException("Failed to find Razorpay order", e);
        }
    }

    @Override
    public List<Order> getOrdersByUser(int userId) {
        String sql = "SELECT " + ORDER_COLUMNS + " FROM orders WHERE user_id = ? ORDER BY created_at DESC, order_id DESC";
        List<Order> list = new ArrayList<>();
        try (Connection conn = dataSource.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, userId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    list.add(extractOrder(rs));
                }
            }
            return list;
        } catch (SQLException e) {
            log.error("Failed to load orders for userId={}", userId, e);
            throw new DataAccessException("Failed to load user orders", e);
        }
    }

    @Override
    public Order getOrderById(int orderId) {
        String sql = "SELECT " + ORDER_COLUMNS + " FROM orders WHERE order_id = ?";
        try (Connection conn = dataSource.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, orderId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? extractOrder(rs) : null;
            }
        } catch (SQLException e) {
            log.error("Failed to load orderId={}", orderId, e);
            throw new DataAccessException("Failed to load order", e);
        }
    }

    @Override
    public Order getOrderForUpdate(Connection conn, int orderId) {
        String sql = "SELECT " + ORDER_COLUMNS + " FROM orders WHERE order_id = ? FOR UPDATE";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, orderId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? extractOrder(rs) : null;
            }
        } catch (SQLException e) {
            log.error("Failed to lock orderId={}", orderId, e);
            throw new DataAccessException("Failed to lock order", e);
        }
    }

    @Override
    public List<OrderItem> getOrderItems(int orderId) {
        try (Connection conn = dataSource.getConnection()) {
            return getOrderItemsInTransaction(conn, orderId);
        } catch (SQLException e) {
            log.error("Failed to load items for orderId={}", orderId, e);
            throw new DataAccessException("Failed to load order items", e);
        }
    }

    @Override
    public List<OrderItem> getOrderItemsInTransaction(Connection conn, int orderId) {
        String sql = "SELECT oi.order_item_id, oi.order_id, oi.product_id, oi.variant_id, "
                   + "oi.quantity, oi.price, COALESCE(oi.product_name, p.name) AS product_name, "
                   + "oi.size_name, oi.color_name "
                   + "FROM order_items oi "
                   + "LEFT JOIN products p ON oi.product_id = p.product_id "
                   + "WHERE oi.order_id = ? ORDER BY oi.order_item_id ASC";
        List<OrderItem> list = new ArrayList<>();
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, orderId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    list.add(extractOrderItem(rs));
                }
            }
            return list;
        } catch (SQLException e) {
            log.error("Failed to load items in transaction for orderId={}", orderId, e);
            throw new DataAccessException("Failed to load order items", e);
        }
    }

    @Override
    public boolean updateOrderStatus(int orderId, String status) {
        try (Connection conn = dataSource.getConnection()) {
            return updateOrderStatusInTransaction(conn, orderId, status);
        } catch (SQLException e) {
            log.error("Failed to update status for orderId={} status={}", orderId, status, e);
            throw new DataAccessException("Failed to update order status", e);
        }
    }

    @Override
    public boolean updateOrderStatusInTransaction(Connection conn, int orderId, String status) {
        String sql = "UPDATE orders SET order_status = ? WHERE order_id = ?";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, status);
            ps.setInt(2, orderId);
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            log.error("Failed to update status in tx orderId={} status={}", orderId, status, e);
            throw new DataAccessException("Failed to update order status", e);
        }
    }

    @Override
    public void insertStatusHistoryInTransaction(Connection conn, int orderId, String status, String note, Integer changedBy) {
        String sql = "INSERT INTO order_status_history(order_id, status, note, changed_by) VALUES (?, ?, ?, ?)";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, orderId);
            ps.setString(2, status);
            ps.setString(3, note);
            if (changedBy != null) {
                ps.setInt(4, changedBy);
            } else {
                ps.setNull(4, Types.INTEGER);
            }
            ps.executeUpdate();
        } catch (SQLException e) {
            log.error("Failed to insert order status history orderId={} status={}", orderId, status, e);
            throw new DataAccessException("Failed to record order status history", e);
        }
    }

    @Override
    public List<OrderStatusHistory> getStatusHistory(int orderId) {
        String sql = "SELECT h.history_id, h.order_id, h.status, h.note, h.changed_by, u.name AS changed_by_name, h.created_at "
                   + "FROM order_status_history h "
                   + "LEFT JOIN users u ON h.changed_by = u.user_id "
                   + "WHERE h.order_id = ? ORDER BY h.created_at ASC, h.history_id ASC";
        List<OrderStatusHistory> list = new ArrayList<>();
        try (Connection conn = dataSource.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, orderId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    OrderStatusHistory h = new OrderStatusHistory();
                    h.setHistoryId(rs.getLong("history_id"));
                    h.setOrderId(rs.getInt("order_id"));
                    h.setStatus(rs.getString("status"));
                    h.setNote(rs.getString("note"));
                    int cb = rs.getInt("changed_by");
                    h.setChangedBy(rs.wasNull() ? null : cb);
                    h.setChangedByName(rs.getString("changed_by_name"));
                    h.setCreatedAt(rs.getTimestamp("created_at"));
                    list.add(h);
                }
            }
            return list;
        } catch (SQLException e) {
            log.error("Failed to load status history for orderId={}", orderId, e);
            throw new DataAccessException("Failed to load order timeline", e);
        }
    }

    @Override
    public void attachRazorpayOrderId(int orderId, String razorpayOrderId) {
        String sql = "UPDATE orders SET razorpay_order_id = ? WHERE order_id = ?";
        try (Connection conn = dataSource.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, razorpayOrderId);
            ps.setInt(2, orderId);
            ps.executeUpdate();
        } catch (SQLException e) {
            log.error("Failed to attach razorpayOrderId={} to orderId={}", razorpayOrderId, orderId, e);
            throw new DataAccessException("Failed to save payment order reference", e);
        }
    }

    @Override
    public void markPaymentPaidInTransaction(Connection conn, int orderId, String razorpayOrderId,
                                             String razorpayPaymentId, String razorpaySignature) {
        String sql = "UPDATE orders SET payment_status = 'PAID', order_status = 'PAID', "
                   + "razorpay_order_id = COALESCE(?, razorpay_order_id), "
                   + "razorpay_payment_id = ?, razorpay_signature = ? WHERE order_id = ?";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, razorpayOrderId);
            ps.setString(2, razorpayPaymentId);
            ps.setString(3, razorpaySignature);
            ps.setInt(4, orderId);
            ps.executeUpdate();
        } catch (SQLException e) {
            log.error("Failed to mark payment paid for orderId={}", orderId, e);
            throw new DataAccessException("Failed to record verified payment", e);
        }
    }

    @Override
    public void markPaymentFailed(int orderId) {
        String sql = "UPDATE orders SET payment_status = 'FAILED' WHERE order_id = ? AND payment_status <> 'PAID'";
        try (Connection conn = dataSource.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, orderId);
            ps.executeUpdate();
        } catch (SQLException e) {
            log.error("Failed to mark payment failed orderId={}", orderId, e);
            throw new DataAccessException("Failed to update failed payment", e);
        }
    }

    @Override
    public void incrementProductSoldInTransaction(Connection conn, int productId, int delta) {
        String sql = "UPDATE products SET total_sold = GREATEST(0, total_sold + ?) WHERE product_id = ?";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, delta);
            ps.setInt(2, productId);
            ps.executeUpdate();
        } catch (SQLException e) {
            log.error("Failed to update total_sold for productId={}", productId, e);
            throw new DataAccessException("Failed to update product sales metric", e);
        }
    }

    @Override
    public boolean hasUserPurchasedProduct(int userId, int productId) {
        String sql = "SELECT 1 FROM orders o "
                   + "JOIN order_items oi ON o.order_id = oi.order_id "
                   + "WHERE o.user_id = ? AND oi.product_id = ? AND o.order_status NOT IN ('CANCELLED') LIMIT 1";
        try (Connection conn = dataSource.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, userId);
            ps.setInt(2, productId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next();
            }
        } catch (SQLException e) {
            log.error("Failed to verify purchase userId={} productId={}", userId, productId, e);
            throw new DataAccessException("Failed to verify purchase history", e);
        }
    }

    @Override
    public int countBoughtLast24Hours(int productId) {
        String sql = "SELECT COALESCE(SUM(oi.quantity), 0) "
                   + "FROM order_items oi "
                   + "JOIN orders o ON oi.order_id = o.order_id "
                   + "WHERE oi.product_id = ? "
                   + "AND o.order_status <> 'CANCELLED' "
                   + "AND o.created_at >= DATE_SUB(CURRENT_TIMESTAMP, INTERVAL 24 HOUR)";
        try (Connection conn = dataSource.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, productId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? rs.getInt(1) : 0;
            }
        } catch (SQLException e) {
            log.error("Failed to count 24h purchases for productId={}", productId, e);
            throw new DataAccessException("Failed to count recent purchases", e);
        }
    }

    @Override
    public int countOrdersToday() {
        String sql = "SELECT COUNT(*) FROM orders WHERE DATE(created_at) = CURRENT_DATE() AND order_status <> 'CANCELLED'";
        try (Connection conn = dataSource.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            return rs.next() ? rs.getInt(1) : 0;
        } catch (SQLException e) {
            log.error("Failed to count today orders", e);
            throw new DataAccessException("Failed to count today orders", e);
        }
    }

    @Override
    public double sumRevenueToday() {
        String sql = "SELECT COALESCE(SUM(total_amount), 0) FROM orders "
                   + "WHERE DATE(created_at) = CURRENT_DATE() AND order_status <> 'CANCELLED'";
        try (Connection conn = dataSource.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            return rs.next() ? rs.getDouble(1) : 0.0;
        } catch (SQLException e) {
            log.error("Failed to sum today revenue", e);
            throw new DataAccessException("Failed to sum today revenue", e);
        }
    }

    @Override
    public List<Order> getRecentOrders(int limit) {
        String sql = "SELECT " + ORDER_COLUMNS + " FROM orders ORDER BY created_at DESC, order_id DESC LIMIT ?";
        List<Order> list = new ArrayList<>();
        try (Connection conn = dataSource.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, Math.max(1, limit));
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    list.add(extractOrder(rs));
                }
            }
            return list;
        } catch (SQLException e) {
            log.error("Failed to fetch recent orders", e);
            throw new DataAccessException("Failed to fetch recent orders", e);
        }
    }

    @Override
    public List<Order> searchOrdersForAdmin(String status, String keyword, int limit) {
        StringBuilder sql = new StringBuilder("SELECT ").append(ORDER_COLUMNS).append(" FROM orders WHERE 1=1");
        List<Object> params = new ArrayList<>();
        if (status != null && !status.isBlank()) {
            sql.append(" AND order_status = ?");
            params.add(status.trim().toUpperCase());
        }
        if (keyword != null && !keyword.isBlank()) {
            String k = keyword.trim();
            sql.append(" AND (CAST(order_id AS CHAR) = ? OR LOWER(shipping_name) LIKE ? OR shipping_phone LIKE ?)");
            params.add(k.replace("#", ""));
            params.add("%" + k.toLowerCase() + "%");
            params.add("%" + k + "%");
        }
        sql.append(" ORDER BY created_at DESC, order_id DESC LIMIT ?");
        params.add(Math.max(1, Math.min(500, limit)));

        List<Order> list = new ArrayList<>();
        try (Connection conn = dataSource.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql.toString())) {
            for (int i = 0; i < params.size(); i++) {
                ps.setObject(i + 1, params.get(i));
            }
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    list.add(extractOrder(rs));
                }
            }
            return list;
        } catch (SQLException e) {
            log.error("Failed to search orders for admin", e);
            throw new DataAccessException("Failed to search orders", e);
        }
    }

    @Override
    public boolean deleteOrder(int orderId) {
        String sql = "DELETE FROM orders WHERE order_id = ?";
        try (Connection conn = dataSource.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, orderId);
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            log.error("Failed to delete orderId={}", orderId, e);
            throw new DataAccessException("Failed to delete order", e);
        }
    }

    private Order extractOrder(ResultSet rs) throws SQLException {
        Order o = new Order();
        o.setOrderId(rs.getInt("order_id"));
        o.setUserId(rs.getInt("user_id"));
        o.setIdempotencyKey(rs.getString("idempotency_key"));
        o.setSubtotalAmount(rs.getDouble("subtotal_amount"));
        o.setDiscountAmount(rs.getDouble("discount_amount"));
        o.setTaxAmount(rs.getDouble("tax_amount"));
        o.setShippingAmount(rs.getDouble("shipping_amount"));
        o.setTotalAmount(rs.getDouble("total_amount"));
        o.setCouponCode(rs.getString("coupon_code"));
        o.setShippingMethod(rs.getString("shipping_method"));
        o.setShippingName(rs.getString("shipping_name"));
        o.setShippingPhone(rs.getString("shipping_phone"));
        o.setShippingAddress(rs.getString("shipping_address"));
        o.setPaymentMethod(rs.getString("payment_method"));
        o.setPaymentStatus(rs.getString("payment_status"));
        o.setRazorpayOrderId(rs.getString("razorpay_order_id"));
        o.setRazorpayPaymentId(rs.getString("razorpay_payment_id"));
        o.setRazorpaySignature(rs.getString("razorpay_signature"));
        o.setOrderStatus(rs.getString("order_status"));
        o.setCreatedAt(rs.getTimestamp("created_at"));
        o.setUpdatedAt(rs.getTimestamp("updated_at"));
        return o;
    }

    private OrderItem extractOrderItem(ResultSet rs) throws SQLException {
        OrderItem oi = new OrderItem();
        oi.setOrderItemId(rs.getInt("order_item_id"));
        oi.setOrderId(rs.getInt("order_id"));
        oi.setProductId(rs.getInt("product_id"));
        int vid = rs.getInt("variant_id");
        oi.setVariantId(rs.wasNull() ? null : vid);
        oi.setQuantity(rs.getInt("quantity"));
        oi.setPrice(rs.getDouble("price"));
        oi.setProductName(rs.getString("product_name"));
        oi.setSizeName(rs.getString("size_name"));
        oi.setColorName(rs.getString("color_name"));
        return oi;
    }
}
