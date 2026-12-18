package com.fashionstore.dao;

import com.fashionstore.model.Order;
import com.fashionstore.model.OrderItem;

import java.sql.Connection;
import java.util.List;

public interface OrderDAO {

    int placeOrder(Order order, List<OrderItem> items);

    int placeOrderInTransaction(Connection conn, Order order, List<OrderItem> items);

    List<Order> getOrdersByUser(int userId);

    Order getOrderById(int orderId);

    List<OrderItem> getOrderItems(int orderId);

    boolean updateOrderStatus(int orderId, String status);

    boolean deleteOrder(int orderId);
}
