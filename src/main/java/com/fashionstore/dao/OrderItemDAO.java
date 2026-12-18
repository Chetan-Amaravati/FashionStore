package com.fashionstore.dao;

import com.fashionstore.model.OrderItem;
import java.util.List;

public interface OrderItemDAO {

    // Add items to an order
    boolean addOrderItem(OrderItem item);

    // Add multiple items (bulk insert)
    boolean addOrderItems(List<OrderItem> items);

    // Get all items for a specific order
    List<OrderItem> getItemsByOrderId(int orderId);

    // Get single order item
    OrderItem getOrderItemById(int orderItemId);

    // Delete item (optional)
    boolean deleteOrderItem(int orderItemId);
}