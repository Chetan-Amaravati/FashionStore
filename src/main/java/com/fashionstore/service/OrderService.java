package com.fashionstore.service;

import com.fashionstore.dao.CartDAO;
import com.fashionstore.dao.OrderDAO;
import com.fashionstore.dao.ProductDAO;
import com.fashionstore.exception.ConflictException;
import com.fashionstore.exception.DataAccessException;
import com.fashionstore.exception.ValidationException;
import com.fashionstore.model.Cart;
import com.fashionstore.model.Order;
import com.fashionstore.model.OrderItem;
import com.fashionstore.model.Product;
import com.fashionstore.model.ProductVariant;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import javax.sql.DataSource;
import java.sql.Connection;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/**
 * Transactional order placement and order query orchestration.
 */
public class OrderService {

    private static final Logger log = LoggerFactory.getLogger(OrderService.class);

    private final DataSource dataSource;
    private final OrderDAO orderDAO;
    private final CartDAO cartDAO;
    private final ProductDAO productDAO;
    private final InventoryService inventoryService;

    public OrderService(DataSource dataSource,
                        OrderDAO orderDAO,
                        CartDAO cartDAO,
                        ProductDAO productDAO,
                        InventoryService inventoryService) {
        this.dataSource = Objects.requireNonNull(dataSource, "dataSource must not be null");
        this.orderDAO = Objects.requireNonNull(orderDAO, "orderDAO must not be null");
        this.cartDAO = Objects.requireNonNull(cartDAO, "cartDAO must not be null");
        this.productDAO = Objects.requireNonNull(productDAO, "productDAO must not be null");
        this.inventoryService = Objects.requireNonNull(inventoryService, "inventoryService must not be null");
    }

    public int checkoutFromCart(int userId) {
        List<Cart> cartItems = cartDAO.getCartByUser(userId);
        if (cartItems == null || cartItems.isEmpty()) {
            throw new ValidationException("Your cart is empty");
        }

        List<OrderItem> orderItems = new ArrayList<>();
        double totalAmount = 0.0;

        for (Cart c : cartItems) {
            Product product = productDAO.getProductById(c.getProductId());
            if (product == null) {
                throw new ValidationException("A product in your cart is no longer available");
            }
            OrderItem item = new OrderItem();
            item.setProductId(product.getProductId());
            item.setQuantity(c.getQuantity());
            item.setPrice(product.getPrice());
            totalAmount += product.getPrice() * c.getQuantity();
            orderItems.add(item);
        }

        Order order = new Order();
        order.setUserId(userId);
        order.setOrderStatus("PLACED");
        order.setTotalAmount(totalAmount);

        try (Connection conn = dataSource.getConnection()) {
            boolean prevAutoCommit = conn.getAutoCommit();
            conn.setAutoCommit(false);
            try {
                for (OrderItem item : orderItems) {
                    ProductVariant defaultVariant = inventoryService.getDefaultAvailableVariant(item.getProductId());
                    if (defaultVariant == null || defaultVariant.getStockQuantity() < item.getQuantity()) {
                        throw new ConflictException("Insufficient stock for product ID " + item.getProductId());
                    }
                    inventoryService.decrementStock(conn, defaultVariant.getVariantId(), item.getQuantity());
                }

                int orderId = orderDAO.placeOrderInTransaction(conn, order, orderItems);
                cartDAO.clearCartInTransaction(conn, userId);
                conn.commit();
                log.info("Order placed successfully orderId={} userId={} total={}", orderId, userId, totalAmount);
                return orderId;
            } catch (RuntimeException ex) {
                try {
                    conn.rollback();
                } catch (SQLException rollbackEx) {
                    log.error("Rollback failed during checkout for userId={}", userId, rollbackEx);
                }
                throw ex;
            } finally {
                try {
                    conn.setAutoCommit(prevAutoCommit);
                } catch (SQLException ignored) {
                    // Connection is returning to HikariCP pool
                }
            }
        } catch (SQLException e) {
            log.error("Database failure during checkout for userId={}", userId, e);
            throw new DataAccessException("Checkout failed due to a database error", e);
        }
    }

    public List<Order> getOrdersByUser(int userId) {
        return orderDAO.getOrdersByUser(userId);
    }

    public Order getOrderById(int orderId) {
        return orderDAO.getOrderById(orderId);
    }

    public List<OrderItem> getOrderItems(int orderId) {
        return orderDAO.getOrderItems(orderId);
    }
}
