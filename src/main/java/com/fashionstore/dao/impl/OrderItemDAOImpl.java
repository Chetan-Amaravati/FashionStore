package com.fashionstore.dao.impl;

import com.fashionstore.dao.OrderItemDAO;
import com.fashionstore.model.OrderItem;
import com.fashionstore.util.DBConnection;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.util.ArrayList;
import java.util.List;

public class OrderItemDAOImpl implements OrderItemDAO {

    private Connection conn;

    public OrderItemDAOImpl() {

        conn = DBConnection.getConnection();

    }

    // ================= ADD SINGLE ITEM =================

    @Override
    public boolean addOrderItem(OrderItem item) {

        boolean status = false;

        try {

            String sql =
            "INSERT INTO order_items(order_id, product_id, quantity, price) VALUES (?, ?, ?, ?)";

            PreparedStatement ps =
            conn.prepareStatement(sql);

            ps.setInt(
            1,
            item.getOrderId());

            ps.setInt(
            2,
            item.getProductId());

            ps.setInt(
            3,
            item.getQuantity());

            ps.setDouble(
            4,
            item.getPrice());

            int rows =
            ps.executeUpdate();

            if(rows > 0) {

                status = true;
            }

            ps.close();

        } catch(Exception e) {

            e.printStackTrace();
        }

        return status;
    }

    // ================= ADD MULTIPLE ITEMS =================

    @Override
    public boolean addOrderItems(List<OrderItem> items) {

        boolean status = false;

        try {

            String sql =
            "INSERT INTO order_items(order_id, product_id, quantity, price) VALUES (?, ?, ?, ?)";

            PreparedStatement ps =
            conn.prepareStatement(sql);

            for(OrderItem item : items) {

                ps.setInt(
                1,
                item.getOrderId());

                ps.setInt(
                2,
                item.getProductId());

                ps.setInt(
                3,
                item.getQuantity());

                ps.setDouble(
                4,
                item.getPrice());

                ps.addBatch();
            }

            ps.executeBatch();

            ps.close();

            status = true;

        } catch(Exception e) {

            e.printStackTrace();
        }

        return status;
    }

    // ================= GET ITEMS BY ORDER =================

    @Override
    public List<OrderItem> getItemsByOrderId(int orderId) {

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

            rs.close();
            ps.close();

        } catch(Exception e) {

            e.printStackTrace();
        }

        return list;
    }

    // ================= GET SINGLE ITEM =================

    @Override
    public OrderItem getOrderItemById(int orderItemId) {

        OrderItem item = null;

        try {

            String sql =
            "SELECT * FROM order_items WHERE order_item_id=?";

            PreparedStatement ps =
            conn.prepareStatement(sql);

            ps.setInt(1, orderItemId);

            ResultSet rs =
            ps.executeQuery();

            if(rs.next()) {

                item =
                extractOrderItem(rs);
            }

            rs.close();
            ps.close();

        } catch(Exception e) {

            e.printStackTrace();
        }

        return item;
    }

    // ================= DELETE ITEM =================

    @Override
    public boolean deleteOrderItem(int orderItemId) {

        boolean status = false;

        try {

            String sql =
            "DELETE FROM order_items WHERE order_item_id=?";

            PreparedStatement ps =
            conn.prepareStatement(sql);

            ps.setInt(1, orderItemId);

            int rows =
            ps.executeUpdate();

            if(rows > 0) {

                status = true;
            }

            ps.close();

        } catch(Exception e) {

            e.printStackTrace();
        }

        return status;
    }

    // ================= HELPER =================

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