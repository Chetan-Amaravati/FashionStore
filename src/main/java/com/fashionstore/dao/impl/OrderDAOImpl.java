package com.fashionstore.dao.impl;

import com.fashionstore.dao.OrderDAO;
import com.fashionstore.model.Order;
import com.fashionstore.model.OrderItem;
import com.fashionstore.util.DBConnection;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;

public class OrderDAOImpl implements OrderDAO {

    private Connection conn;

    public OrderDAOImpl() {

        conn = DBConnection.getConnection();

    }

    // ================= PLACE ORDER =================

    @Override
    public int placeOrder(Order order,
                          List<OrderItem> items) {

        int orderId = -1;

        try {

            conn.setAutoCommit(false);

            // INSERT ORDER

            String orderSql =
            "INSERT INTO orders(user_id, total_amount, order_status) VALUES (?, ?, ?)";

            PreparedStatement orderPs =
            conn.prepareStatement(
            orderSql,
            Statement.RETURN_GENERATED_KEYS);

            orderPs.setInt(
            1,
            order.getUserId());

            orderPs.setDouble(
            2,
            order.getTotalAmount());

            orderPs.setString(
            3,
            order.getOrderStatus());

            orderPs.executeUpdate();

            // GET ORDER ID

            ResultSet rs =
            orderPs.getGeneratedKeys();

            if(rs.next()) {

                orderId =
                rs.getInt(1);
            }

            // INSERT ORDER ITEMS

            String itemSql =
            "INSERT INTO order_items(order_id, product_id, quantity, price) VALUES (?, ?, ?, ?)";

            PreparedStatement itemPs =
            conn.prepareStatement(itemSql);

            for(OrderItem item : items) {

                itemPs.setInt(
                1,
                orderId);

                itemPs.setInt(
                2,
                item.getProductId());

                itemPs.setInt(
                3,
                item.getQuantity());

                itemPs.setDouble(
                4,
                item.getPrice());

                itemPs.addBatch();
            }

            itemPs.executeBatch();

            conn.commit();

            rs.close();
            orderPs.close();
            itemPs.close();

        } catch(Exception e) {

            try {

                conn.rollback();

            } catch(Exception ex) {

                ex.printStackTrace();
            }

            e.printStackTrace();
        }

        return orderId;
    }

    // ================= GET ORDERS =================

    @Override
    public List<Order> getOrdersByUser(int userId) {

        List<Order> list =
        new ArrayList<>();

        try {

            String sql =
            "SELECT * FROM orders WHERE user_id=?";

            PreparedStatement ps =
            conn.prepareStatement(sql);

            ps.setInt(1, userId);

            ResultSet rs =
            ps.executeQuery();

            while(rs.next()) {

                list.add(
                extractOrder(rs));
            }

        } catch(Exception e) {

            e.printStackTrace();
        }

        return list;
    }

    // ================= GET ORDER =================

    @Override
    public Order getOrderById(int orderId) {

        Order order = null;

        try {

            String sql =
            "SELECT * FROM orders WHERE order_id=?";

            PreparedStatement ps =
            conn.prepareStatement(sql);

            ps.setInt(1, orderId);

            ResultSet rs =
            ps.executeQuery();

            if(rs.next()) {

                order =
                extractOrder(rs);
            }

        } catch(Exception e) {

            e.printStackTrace();
        }

        return order;
    }

    // ================= GET ITEMS =================

    @Override
    public List<OrderItem> getOrderItems(int orderId) {

        List<OrderItem> list =
        new ArrayList<>();

        try {

            String sql =
            "SELECT * FROM order_items WHERE order_id=?";

            PreparedStatement ps =
            conn.prepareStatement(sql);

            ps.setInt(1, orderId);

            ResultSet rs =
            ps.executeQuery();

            while(rs.next()) {

                list.add(
                extractOrderItem(rs));
            }

        } catch(Exception e) {

            e.printStackTrace();
        }

        return list;
    }

    // ================= UPDATE STATUS =================

    @Override
    public boolean updateOrderStatus(int orderId,
                                     String status) {

        boolean result = false;

        try {

            String sql =
            "UPDATE orders SET order_status=? WHERE order_id=?";

            PreparedStatement ps =
            conn.prepareStatement(sql);

            ps.setString(1, status);
            ps.setInt(2, orderId);

            int rows =
            ps.executeUpdate();

            if(rows > 0) {

                result = true;
            }

        } catch(Exception e) {

            e.printStackTrace();
        }

        return result;
    }

    // ================= DELETE ORDER =================

    @Override
    public boolean deleteOrder(int orderId) {

        boolean result = false;

        try {

            String sql =
            "DELETE FROM orders WHERE order_id=?";

            PreparedStatement ps =
            conn.prepareStatement(sql);

            ps.setInt(1, orderId);

            int rows =
            ps.executeUpdate();

            if(rows > 0) {

                result = true;
            }

        } catch(Exception e) {

            e.printStackTrace();
        }

        return result;
    }

    // ================= HELPERS =================

    private Order extractOrder(ResultSet rs)
            throws Exception {

        Order o =
        new Order();

        o.setOrderId(
        rs.getInt("order_id"));

        o.setUserId(
        rs.getInt("user_id"));

        o.setTotalAmount(
        rs.getDouble("total_amount"));

        o.setOrderStatus(
        rs.getString("order_status"));

        return o;
    }

    private OrderItem extractOrderItem(ResultSet rs)
            throws Exception {

        OrderItem oi =
        new OrderItem();

        oi.setOrderItemId(
        rs.getInt("order_item_id"));

        oi.setOrderId(
        rs.getInt("order_id"));

        oi.setProductId(
        rs.getInt("product_id"));

        oi.setQuantity(
        rs.getInt("quantity"));

        oi.setPrice(
        rs.getDouble("price"));

        return oi;
    }
}