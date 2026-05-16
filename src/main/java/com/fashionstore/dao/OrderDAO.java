package com.fashionstore.dao;

import com.fashionstore.model.Order;
import com.fashionstore.model.OrderItem;
import java.util.List;

public interface OrderDAO {

    // Place a new order (with items)
    int placeOrder(Order order, List<OrderItem> items);

    // Get all orders for a user
    List<Order> getOrdersByUser(int userId);

    // Get order by ID
    Order getOrderById(int orderId);

    // Get items for a specific order
    List<OrderItem> getOrderItems(int orderId);

    // Update order status (Placed, Delivered, etc.)
    boolean updateOrderStatus(int orderId, String status);

    // Delete order (optional)
    boolean deleteOrder(int orderId);
}