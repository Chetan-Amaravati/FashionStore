package com.fashionstore.dao;

import com.fashionstore.model.Order;
import com.fashionstore.model.OrderItem;
import com.fashionstore.model.OrderStatusHistory;

import java.sql.Connection;
import java.util.List;
import java.util.Optional;

public interface OrderDAO {

    int placeOrder(Order order, List<OrderItem> items);

    int placeOrderInTransaction(Connection conn, Order order, List<OrderItem> items);

    Optional<Order> findByIdempotencyKey(String idempotencyKey);

    Optional<Order> findByRazorpayOrderId(String razorpayOrderId);

    List<Order> getOrdersByUser(int userId);

    Order getOrderById(int orderId);

    Order getOrderForUpdate(Connection conn, int orderId);

    List<OrderItem> getOrderItems(int orderId);

    List<OrderItem> getOrderItemsInTransaction(Connection conn, int orderId);

    boolean updateOrderStatus(int orderId, String status);

    boolean updateOrderStatusInTransaction(Connection conn, int orderId, String status);

    void insertStatusHistoryInTransaction(Connection conn, int orderId, String status, String note, Integer changedBy);

    List<OrderStatusHistory> getStatusHistory(int orderId);

    void attachRazorpayOrderId(int orderId, String razorpayOrderId);

    void markPaymentPaidInTransaction(Connection conn, int orderId, String razorpayOrderId,
                                      String razorpayPaymentId, String razorpaySignature);

    void markPaymentFailed(int orderId);

    void incrementProductSoldInTransaction(Connection conn, int productId, int delta);

    boolean hasUserPurchasedProduct(int userId, int productId);

    int countBoughtLast24Hours(int productId);

    int countOrdersToday();

    double sumRevenueToday();

    List<Order> getRecentOrders(int limit);

    List<Order> searchOrdersForAdmin(String status, String keyword, int limit);

    boolean deleteOrder(int orderId);
}
