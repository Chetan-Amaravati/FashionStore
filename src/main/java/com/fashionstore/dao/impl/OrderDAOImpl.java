package com.fashionstore.dao.impl;

import com.fashionstore.dao.OrderDAO;
import com.fashionstore.exception.DataAccessException;
import com.fashionstore.model.Order;
import com.fashionstore.model.OrderItem;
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

public class OrderDAOImpl implements OrderDAO {

    private static final Logger log = LoggerFactory.getLogger(OrderDAOImpl.class);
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
                    // Connection is returning to HikariCP pool
                }
            }
        } catch (SQLException e) {
            log.error("Failed to place order for userId={}", order.getUserId(), e);
            throw new DataAccessException("Failed to place order", e);
        }
    }

    @Override
    public int placeOrderInTransaction(Connection conn, Order order, List<OrderItem> items) {
        String orderSql = "INSERT INTO orders(user_id, total_amount, order_status) VALUES (?, ?, ?)";
        String itemSql = "INSERT INTO order_items(order_id, product_id, quantity, price) VALUES (?, ?, ?, ?)";
        int orderId = -1;

        try (PreparedStatement orderPs = conn.prepareStatement(orderSql, Statement.RETURN_GENERATED_KEYS)) {
            orderPs.setInt(1, order.getUserId());
            orderPs.setDouble(2, order.getTotalAmount());
            orderPs.setString(3, order.getOrderStatus());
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
                itemPs.setInt(3, item.getQuantity());
                itemPs.setDouble(4, item.getPrice());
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
    public List<Order> getOrdersByUser(int userId) {
        String sql = "SELECT order_id, user_id, total_amount, order_status, created_at "
                   + "FROM orders WHERE user_id = ? ORDER BY created_at DESC, order_id DESC";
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
        String sql = "SELECT order_id, user_id, total_amount, order_status, created_at FROM orders WHERE order_id = ?";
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
    public List<OrderItem> getOrderItems(int orderId) {
        String sql = "SELECT oi.order_item_id, oi.order_id, oi.product_id, oi.quantity, oi.price, p.name AS product_name "
                   + "FROM order_items oi "
                   + "LEFT JOIN products p ON oi.product_id = p.product_id "
                   + "WHERE oi.order_id = ?";
        List<OrderItem> list = new ArrayList<>();
        try (Connection conn = dataSource.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, orderId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    list.add(extractOrderItem(rs));
                }
            }
            return list;
        } catch (SQLException e) {
            log.error("Failed to load items for orderId={}", orderId, e);
            throw new DataAccessException("Failed to load order items", e);
        }
    }

    @Override
    public boolean updateOrderStatus(int orderId, String status) {
        String sql = "UPDATE orders SET order_status = ? WHERE order_id = ?";
        try (Connection conn = dataSource.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, status);
            ps.setInt(2, orderId);
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            log.error("Failed to update status for orderId={} status={}", orderId, status, e);
            throw new DataAccessException("Failed to update order status", e);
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
        o.setTotalAmount(rs.getDouble("total_amount"));
        o.setOrderStatus(rs.getString("order_status"));
        o.setCreatedAt(rs.getTimestamp("created_at"));
        return o;
    }

    private OrderItem extractOrderItem(ResultSet rs) throws SQLException {
        OrderItem oi = new OrderItem();
        oi.setOrderItemId(rs.getInt("order_item_id"));
        oi.setOrderId(rs.getInt("order_id"));
        oi.setProductId(rs.getInt("product_id"));
        oi.setQuantity(rs.getInt("quantity"));
        oi.setPrice(rs.getDouble("price"));
        oi.setProductName(rs.getString("product_name"));
        return oi;
    }
}
