package com.fashionstore.dao.impl;

import com.fashionstore.dao.OrderItemDAO;
import com.fashionstore.exception.DataAccessException;
import com.fashionstore.model.OrderItem;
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

public class OrderItemDAOImpl implements OrderItemDAO {

    private static final Logger log = LoggerFactory.getLogger(OrderItemDAOImpl.class);
    private final DataSource dataSource;

    public OrderItemDAOImpl(DataSource dataSource) {
        this.dataSource = Objects.requireNonNull(dataSource, "dataSource must not be null");
    }

    @Override
    public boolean addOrderItem(OrderItem item) {
        String sql = "INSERT INTO order_items(order_id, product_id, quantity, price) VALUES (?, ?, ?, ?)";
        try (Connection conn = dataSource.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, item.getOrderId());
            ps.setInt(2, item.getProductId());
            ps.setInt(3, item.getQuantity());
            ps.setDouble(4, item.getPrice());
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            log.error("Failed to insert order item orderId={}", item.getOrderId(), e);
            throw new DataAccessException("Failed to insert order item", e);
        }
    }

    @Override
    public boolean addOrderItems(List<OrderItem> items) {
        if (items == null || items.isEmpty()) {
            return true;
        }
        String sql = "INSERT INTO order_items(order_id, product_id, quantity, price) VALUES (?, ?, ?, ?)";
        try (Connection conn = dataSource.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            for (OrderItem item : items) {
                ps.setInt(1, item.getOrderId());
                ps.setInt(2, item.getProductId());
                ps.setInt(3, item.getQuantity());
                ps.setDouble(4, item.getPrice());
                ps.addBatch();
            }
            ps.executeBatch();
            return true;
        } catch (SQLException e) {
            log.error("Failed to batch insert order items", e);
            throw new DataAccessException("Failed to insert order items", e);
        }
    }

    @Override
    public List<OrderItem> getItemsByOrderId(int orderId) {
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
            log.error("Failed to fetch items for orderId={}", orderId, e);
            throw new DataAccessException("Failed to fetch order items", e);
        }
    }

    @Override
    public OrderItem getOrderItemById(int orderItemId) {
        String sql = "SELECT oi.order_item_id, oi.order_id, oi.product_id, oi.quantity, oi.price, p.name AS product_name "
                   + "FROM order_items oi "
                   + "LEFT JOIN products p ON oi.product_id = p.product_id "
                   + "WHERE oi.order_item_id = ?";
        try (Connection conn = dataSource.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, orderItemId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? extractOrderItem(rs) : null;
            }
        } catch (SQLException e) {
            log.error("Failed to fetch orderItemId={}", orderItemId, e);
            throw new DataAccessException("Failed to fetch order item", e);
        }
    }

    @Override
    public boolean deleteOrderItem(int orderItemId) {
        String sql = "DELETE FROM order_items WHERE order_item_id = ?";
        try (Connection conn = dataSource.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, orderItemId);
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            log.error("Failed to delete orderItemId={}", orderItemId, e);
            throw new DataAccessException("Failed to delete order item", e);
        }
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
