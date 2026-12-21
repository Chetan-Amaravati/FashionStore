package com.fashionstore.service;

import com.fashionstore.dao.AddressDAO;
import com.fashionstore.dao.CartDAO;
import com.fashionstore.dao.CouponDAO;
import com.fashionstore.dao.OrderDAO;
import com.fashionstore.dao.ProductDAO;
import com.fashionstore.dao.ProductVariantDAO;
import com.fashionstore.dao.UserDAO;
import com.fashionstore.dto.CheckoutRequest;
import com.fashionstore.dto.CheckoutSummary;
import com.fashionstore.exception.ConflictException;
import com.fashionstore.exception.DataAccessException;
import com.fashionstore.exception.NotFoundException;
import com.fashionstore.exception.UnauthorizedException;
import com.fashionstore.exception.ValidationException;
import com.fashionstore.model.Address;
import com.fashionstore.model.Cart;
import com.fashionstore.model.Coupon;
import com.fashionstore.model.Order;
import com.fashionstore.model.OrderItem;
import com.fashionstore.model.OrderStatusHistory;
import com.fashionstore.model.Product;
import com.fashionstore.model.ProductVariant;
import com.fashionstore.model.User;
import com.fashionstore.util.ValidationUtil;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import javax.sql.DataSource;
import java.sql.Connection;
import java.sql.SQLException;
import java.sql.SQLIntegrityConstraintViolationException;
import java.sql.Timestamp;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

/**
 * Transactional, idempotent checkout with row-level inventory locking (SELECT ... FOR UPDATE),
 * pricing/tax/shipping/coupon calculation, order lifecycle transitions, and cancellation stock restoration.
 */
public class OrderService {

    private static final Logger log = LoggerFactory.getLogger(OrderService.class);
    private static final double GST_RATE = 0.12;
    private static final double STANDARD_SHIPPING_FEE = 99.0;
    private static final double FREE_SHIPPING_THRESHOLD = 1999.0;
    private static final double EXPRESS_SHIPPING_FEE = 249.0;
    private static final Set<String> VALID_STATUSES = Set.of(
            "PLACED", "PAID", "PACKED", "SHIPPED", "OUT_FOR_DELIVERY", "DELIVERED", "CANCELLED", "RETURNED"
    );

    private final DataSource dataSource;
    private final OrderDAO orderDAO;
    private final CartDAO cartDAO;
    private final ProductDAO productDAO;
    private final ProductVariantDAO variantDAO;
    private final AddressDAO addressDAO;
    private final CouponDAO couponDAO;
    private final UserDAO userDAO;

    public OrderService(DataSource dataSource,
                        OrderDAO orderDAO,
                        CartDAO cartDAO,
                        ProductDAO productDAO,
                        ProductVariantDAO variantDAO,
                        AddressDAO addressDAO,
                        CouponDAO couponDAO,
                        UserDAO userDAO) {
        this.dataSource = Objects.requireNonNull(dataSource, "dataSource must not be null");
        this.orderDAO = Objects.requireNonNull(orderDAO, "orderDAO must not be null");
        this.cartDAO = Objects.requireNonNull(cartDAO, "cartDAO must not be null");
        this.productDAO = Objects.requireNonNull(productDAO, "productDAO must not be null");
        this.variantDAO = Objects.requireNonNull(variantDAO, "variantDAO must not be null");
        this.addressDAO = Objects.requireNonNull(addressDAO, "addressDAO must not be null");
        this.couponDAO = Objects.requireNonNull(couponDAO, "couponDAO must not be null");
        this.userDAO = Objects.requireNonNull(userDAO, "userDAO must not be null");
    }

    public int checkoutFromCart(int userId) {
        User user = userDAO.getUserById(userId);
        if (user == null) {
            throw new NotFoundException("User account not found");
        }
        CheckoutRequest req = new CheckoutRequest(
                null,
                user.getName(),
                user.getPhone(),
                user.getAddress(),
                "STANDARD",
                "COD",
                null,
                UUID.randomUUID().toString()
        );
        return placeOrder(userId, req).getOrderId();
    }

    public CheckoutSummary calculateSummary(List<Cart> cartItems, String shippingMethod, String couponCode) {
        double subtotal = 0.0;
        for (Cart c : cartItems) {
            subtotal += c.getPrice() * c.getQuantity();
        }
        subtotal = round2(subtotal);

        double discount = 0.0;
        String appliedCoupon = null;
        String couponMsg = null;

        if (couponCode != null && !couponCode.isBlank()) {
            String cleanCode = couponCode.trim().toUpperCase();
            Optional<Coupon> opt = couponDAO.findActiveByCode(cleanCode);
            if (opt.isPresent() && isCouponApplicable(opt.get(), subtotal)) {
                discount = computeDiscount(opt.get(), subtotal);
                appliedCoupon = opt.get().getCode();
                couponMsg = "Coupon " + appliedCoupon + " applied (-₹" + String.format("%.2f", discount) + ")";
            } else {
                couponMsg = opt.isEmpty()
                        ? "Coupon code '" + cleanCode + "' is invalid or inactive."
                        : "Minimum order ₹" + String.format("%.0f", opt.get().getMinOrderAmount())
                          + " required for " + cleanCode + ".";
            }
        }

        double taxable = Math.max(0.0, subtotal - discount);
        double tax = round2(taxable * GST_RATE);
        double shipping = computeShippingFee(shippingMethod, subtotal);
        double total = round2(taxable + tax + shipping);

        return new CheckoutSummary(subtotal, discount, tax, shipping, total, appliedCoupon, couponMsg);
    }

    public Order placeOrder(int userId, CheckoutRequest request) {
        String idempotencyKey = ValidationUtil.trimToNull(request.idempotencyKey());
        if (idempotencyKey == null) {
            idempotencyKey = UUID.randomUUID().toString();
        } else {
            Optional<Order> existing = orderDAO.findByIdempotencyKey(idempotencyKey);
            if (existing.isPresent()) {
                if (existing.get().getUserId() != userId) {
                    throw new ConflictException("Idempotency key belongs to another request");
                }
                log.info("Returning existing idempotent orderId={} for key={}", existing.get().getOrderId(), idempotencyKey);
                return existing.get();
            }
        }

        ShippingInfo shippingInfo = resolveShippingInfo(userId, request);
        String shippingMethod = "EXPRESS".equalsIgnoreCase(request.shippingMethod()) ? "EXPRESS" : "STANDARD";
        String paymentMethod = "RAZORPAY".equalsIgnoreCase(request.paymentMethod()) ? "RAZORPAY" : "COD";
        String cleanCoupon = ValidationUtil.trimToNull(request.couponCode());

        try (Connection conn = dataSource.getConnection()) {
            boolean prevAutoCommit = conn.getAutoCommit();
            conn.setAutoCommit(false);
            try {
                List<Cart> cartItems = cartDAO.getCartByUserInTransaction(conn, userId);
                if (cartItems.isEmpty()) {
                    throw new ValidationException("Your cart is empty");
                }

                List<Integer> variantIds = cartItems.stream().map(Cart::getVariantId).toList();
                Map<Integer, ProductVariant> lockedVariants = variantDAO.lockVariantsForUpdate(conn, variantIds);

                double subtotal = 0.0;
                List<OrderItem> orderItems = new ArrayList<>();

                for (Cart cart : cartItems) {
                    ProductVariant pv = lockedVariants.get(cart.getVariantId());
                    Product product = productDAO.getProductById(cart.getProductId());
                    if (pv == null || product == null || !product.isActive()) {
                        throw new ConflictException("An item in your cart is no longer available");
                    }
                    if (pv.getStockQuantity() < cart.getQuantity()) {
                        throw new ConflictException("Insufficient stock for " + product.getName()
                                + " (" + pv.getSizeName() + " / " + pv.getColorName()
                                + "). Available: " + pv.getStockQuantity());
                    }

                    boolean decremented = variantDAO.decrementStockInTransaction(conn, pv.getVariantId(), cart.getQuantity());
                    if (!decremented) {
                        throw new ConflictException("Insufficient stock for " + product.getName());
                    }
                    orderDAO.incrementProductSoldInTransaction(conn, product.getProductId(), cart.getQuantity());

                    OrderItem oi = new OrderItem();
                    oi.setProductId(product.getProductId());
                    oi.setVariantId(pv.getVariantId());
                    oi.setQuantity(cart.getQuantity());
                    oi.setPrice(product.getPrice());
                    oi.setProductName(product.getName());
                    oi.setSizeName(pv.getSizeName());
                    oi.setColorName(pv.getColorName());
                    orderItems.add(oi);

                    subtotal += product.getPrice() * cart.getQuantity();
                }
                subtotal = round2(subtotal);

                double discount = 0.0;
                String appliedCouponCode = null;
                if (cleanCoupon != null) {
                    Coupon coupon = couponDAO.lockCouponByCode(conn, cleanCoupon.toUpperCase())
                            .orElseThrow(() -> new ValidationException("Coupon code is invalid or expired"));
                    if (!isCouponApplicable(coupon, subtotal)) {
                        throw new ValidationException("Coupon '" + coupon.getCode()
                                + "' cannot be applied to this order (minimum ₹"
                                + String.format("%.0f", coupon.getMinOrderAmount()) + ")");
                    }
                    discount = computeDiscount(coupon, subtotal);
                    appliedCouponCode = coupon.getCode();
                    couponDAO.incrementUsageInTransaction(conn, coupon.getCouponId());
                }

                double taxable = Math.max(0.0, subtotal - discount);
                double tax = round2(taxable * GST_RATE);
                double shipping = computeShippingFee(shippingMethod, subtotal);
                double total = round2(taxable + tax + shipping);

                Order order = new Order();
                order.setUserId(userId);
                order.setIdempotencyKey(idempotencyKey);
                order.setSubtotalAmount(subtotal);
                order.setDiscountAmount(discount);
                order.setTaxAmount(tax);
                order.setShippingAmount(shipping);
                order.setTotalAmount(total);
                order.setCouponCode(appliedCouponCode);
                order.setShippingMethod(shippingMethod);
                order.setShippingName(shippingInfo.name());
                order.setShippingPhone(shippingInfo.phone());
                order.setShippingAddress(shippingInfo.address());
                order.setPaymentMethod(paymentMethod);
                order.setPaymentStatus("PENDING");
                order.setOrderStatus("PLACED");

                int orderId = orderDAO.placeOrderInTransaction(conn, order, orderItems);
                orderDAO.insertStatusHistoryInTransaction(
                        conn, orderId, "PLACED",
                        "RAZORPAY".equals(paymentMethod)
                                ? "Order created; awaiting online payment confirmation"
                                : "Order placed with Cash on Delivery",
                        userId
                );
                cartDAO.clearCartInTransaction(conn, userId);

                conn.commit();
                log.info("Order placed orderId={} userId={} total={} payment={}", orderId, userId, total, paymentMethod);
                return orderDAO.getOrderById(orderId);
            } catch (RuntimeException ex) {
                rollbackQuietly(conn);
                if (ex.getCause() instanceof SQLIntegrityConstraintViolationException && request.idempotencyKey() != null) {
                    Optional<Order> raced = orderDAO.findByIdempotencyKey(idempotencyKey);
                    if (raced.isPresent() && raced.get().getUserId() == userId) {
                        return raced.get();
                    }
                }
                throw ex;
            } finally {
                restoreAutoCommit(conn, prevAutoCommit);
            }
        } catch (SQLException e) {
            log.error("Database failure during checkout for userId={}", userId, e);
            throw new DataAccessException("Checkout failed due to a database error", e);
        }
    }

    public Order cancelOrderByCustomer(int orderId, int userId, String reason) {
        String note = ValidationUtil.trimToNull(reason);
        if (note == null) {
            note = "Cancelled by customer";
        }
        try (Connection conn = dataSource.getConnection()) {
            boolean prev = conn.getAutoCommit();
            conn.setAutoCommit(false);
            try {
                Order order = orderDAO.getOrderForUpdate(conn, orderId);
                if (order == null) {
                    throw new NotFoundException("Order not found");
                }
                if (order.getUserId() != userId) {
                    throw new UnauthorizedException("You cannot modify this order");
                }
                if (!order.isCancellable()) {
                    throw new ConflictException("Order #" + orderId + " can no longer be cancelled (status: "
                            + order.getOrderStatus() + ")");
                }

                List<OrderItem> items = orderDAO.getOrderItemsInTransaction(conn, orderId);
                List<Integer> variantIds = items.stream()
                        .map(OrderItem::getVariantId)
                        .filter(Objects::nonNull)
                        .toList();
                variantDAO.lockVariantsForUpdate(conn, variantIds);

                for (OrderItem item : items) {
                    if (item.getVariantId() != null) {
                        variantDAO.restoreStockInTransaction(conn, item.getVariantId(), item.getQuantity());
                    }
                    orderDAO.incrementProductSoldInTransaction(conn, item.getProductId(), -item.getQuantity());
                }

                orderDAO.updateOrderStatusInTransaction(conn, orderId, "CANCELLED");
                orderDAO.insertStatusHistoryInTransaction(conn, orderId, "CANCELLED", note, userId);
                conn.commit();
                log.info("Order cancelled orderId={} by userId={}", orderId, userId);
                return orderDAO.getOrderById(orderId);
            } catch (RuntimeException ex) {
                rollbackQuietly(conn);
                throw ex;
            } finally {
                restoreAutoCommit(conn, prev);
            }
        } catch (SQLException e) {
            log.error("Failed to cancel orderId={}", orderId, e);
            throw new DataAccessException("Failed to cancel order", e);
        }
    }

    public Order updateOrderStatusByAdmin(int orderId, String newStatus, String note, int adminUserId) {
        String normalized = newStatus != null ? newStatus.trim().toUpperCase() : "";
        if (!VALID_STATUSES.contains(normalized)) {
            throw new ValidationException("Invalid order status: " + newStatus);
        }
        try (Connection conn = dataSource.getConnection()) {
            boolean prev = conn.getAutoCommit();
            conn.setAutoCommit(false);
            try {
                Order order = orderDAO.getOrderForUpdate(conn, orderId);
                if (order == null) {
                    throw new NotFoundException("Order not found");
                }
                if (normalized.equals(order.getOrderStatus())) {
                    conn.commit();
                    return order;
                }
                if ("CANCELLED".equals(normalized) && !"CANCELLED".equals(order.getOrderStatus())) {
                    List<OrderItem> items = orderDAO.getOrderItemsInTransaction(conn, orderId);
                    List<Integer> variantIds = items.stream()
                            .map(OrderItem::getVariantId)
                            .filter(Objects::nonNull)
                            .toList();
                    variantDAO.lockVariantsForUpdate(conn, variantIds);
                    for (OrderItem item : items) {
                        if (item.getVariantId() != null) {
                            variantDAO.restoreStockInTransaction(conn, item.getVariantId(), item.getQuantity());
                        }
                        orderDAO.incrementProductSoldInTransaction(conn, item.getProductId(), -item.getQuantity());
                    }
                }
                orderDAO.updateOrderStatusInTransaction(conn, orderId, normalized);
                orderDAO.insertStatusHistoryInTransaction(
                        conn, orderId, normalized,
                        note != null && !note.isBlank() ? note.trim() : "Status updated to " + normalized,
                        adminUserId
                );
                conn.commit();
                return orderDAO.getOrderById(orderId);
            } catch (RuntimeException ex) {
                rollbackQuietly(conn);
                throw ex;
            } finally {
                restoreAutoCommit(conn, prev);
            }
        } catch (SQLException e) {
            log.error("Failed to update status orderId={} status={}", orderId, normalized, e);
            throw new DataAccessException("Failed to update order status", e);
        }
    }

    public List<Order> getOrdersByUser(int userId) {
        return orderDAO.getOrdersByUser(userId);
    }

    public Order getOrderForUser(int orderId, int userId) {
        Order order = orderDAO.getOrderById(orderId);
        if (order == null) {
            throw new NotFoundException("Order not found");
        }
        if (order.getUserId() != userId) {
            throw new UnauthorizedException("Access denied for order #" + orderId);
        }
        return order;
    }

    public Order getOrderById(int orderId) {
        return orderDAO.getOrderById(orderId);
    }

    public List<OrderItem> getOrderItems(int orderId) {
        return orderDAO.getOrderItems(orderId);
    }

    public List<OrderStatusHistory> getStatusHistory(int orderId) {
        return orderDAO.getStatusHistory(orderId);
    }

    public boolean hasUserPurchasedProduct(int userId, int productId) {
        return orderDAO.hasUserPurchasedProduct(userId, productId);
    }

    private ShippingInfo resolveShippingInfo(int userId, CheckoutRequest req) {
        if (req.addressId() != null && req.addressId() > 0) {
            Address addr = addressDAO.getAddressByIdForUser(req.addressId(), userId)
                    .orElseThrow(() -> new NotFoundException("Selected delivery address was not found"));
            return new ShippingInfo(addr.getRecipientName(), addr.getPhone(), addr.formatFull());
        }
        String name = ValidationUtil.requireName(req.recipientName(), "Recipient name");
        String phone = ValidationUtil.requirePhone(req.phone());
        String address = ValidationUtil.requireAddress(req.shippingAddress());
        return new ShippingInfo(name, phone, address);
    }

    private static boolean isCouponApplicable(Coupon c, double subtotal) {
        if (!c.isActive()) {
            return false;
        }
        Timestamp now = Timestamp.from(Instant.now());
        if (c.getValidFrom() != null && now.before(c.getValidFrom())) {
            return false;
        }
        if (c.getValidUntil() != null && now.after(c.getValidUntil())) {
            return false;
        }
        if (c.getUsageLimit() != null && c.getUsedCount() >= c.getUsageLimit()) {
            return false;
        }
        return subtotal >= c.getMinOrderAmount();
    }

    private static double computeDiscount(Coupon c, double subtotal) {
        double raw = "PERCENT".equalsIgnoreCase(c.getDiscountType())
                ? subtotal * (c.getDiscountValue() / 100.0)
                : c.getDiscountValue();
        if (c.getMaxDiscount() != null) {
            raw = Math.min(raw, c.getMaxDiscount());
        }
        return round2(Math.min(subtotal, Math.max(0.0, raw)));
    }

    private static double computeShippingFee(String shippingMethod, double subtotal) {
        if ("EXPRESS".equalsIgnoreCase(shippingMethod)) {
            return EXPRESS_SHIPPING_FEE;
        }
        return subtotal >= FREE_SHIPPING_THRESHOLD || subtotal <= 0 ? 0.0 : STANDARD_SHIPPING_FEE;
    }

    private static double round2(double val) {
        return Math.round(val * 100.0) / 100.0;
    }

    private static void rollbackQuietly(Connection conn) {
        try {
            conn.rollback();
        } catch (SQLException ex) {
            log.error("Transaction rollback failed", ex);
        }
    }

    private static void restoreAutoCommit(Connection conn, boolean prev) {
        try {
            conn.setAutoCommit(prev);
        } catch (SQLException ignored) {
            // Returning to pool
        }
    }

    private record ShippingInfo(String name, String phone, String address) {
    }
}
