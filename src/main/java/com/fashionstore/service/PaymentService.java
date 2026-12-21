package com.fashionstore.service;

import com.fashionstore.config.AppConfig;
import com.fashionstore.dao.OrderDAO;
import com.fashionstore.exception.DataAccessException;
import com.fashionstore.exception.NotFoundException;
import com.fashionstore.exception.UnauthorizedException;
import com.fashionstore.exception.ValidationException;
import com.fashionstore.model.Order;
import com.fashionstore.websocket.RealtimeEvent;
import com.fashionstore.websocket.RealtimeEventService;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.razorpay.RazorpayClient;
import com.razorpay.RazorpayException;
import com.razorpay.Utils;
import org.json.JSONObject;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import javax.sql.DataSource;
import java.sql.Connection;
import java.sql.SQLException;
import java.util.Objects;
import java.util.Optional;

/**
 * Razorpay gateway integration (test/live mode via env vars) with strict server-side HMAC-SHA256 verification.
 */
public class PaymentService {

    private static final Logger log = LoggerFactory.getLogger(PaymentService.class);
    private static final ObjectMapper MAPPER = new ObjectMapper();

    private final DataSource dataSource;
    private final OrderDAO orderDAO;
    private final NotificationService notificationService;
    private final RealtimeEventService eventService;

    public PaymentService(DataSource dataSource, OrderDAO orderDAO) {
        this(dataSource, orderDAO, null, null);
    }

    public PaymentService(DataSource dataSource, OrderDAO orderDAO,
                          NotificationService notificationService, RealtimeEventService eventService) {
        this.dataSource = Objects.requireNonNull(dataSource, "dataSource must not be null");
        this.orderDAO = Objects.requireNonNull(orderDAO, "orderDAO must not be null");
        this.notificationService = notificationService;
        this.eventService = eventService;
    }

    public String getKeyId() {
        return AppConfig.get("RAZORPAY_KEY_ID", "");
    }

    public boolean isRazorpayConfigured() {
        String keyId = AppConfig.get("RAZORPAY_KEY_ID", "");
        String keySecret = AppConfig.get("RAZORPAY_KEY_SECRET", "");
        return !keyId.isBlank() && !keySecret.isBlank();
    }

    public String createRazorpayOrder(Order order) {
        String keyId = AppConfig.get("RAZORPAY_KEY_ID", "");
        String keySecret = AppConfig.get("RAZORPAY_KEY_SECRET", "");
        if (keyId.isBlank() || keySecret.isBlank()) {
            throw new ValidationException(
                    "Razorpay test credentials (RAZORPAY_KEY_ID / RAZORPAY_KEY_SECRET) are not configured. "
                  + "Choose Cash on Delivery or configure Razorpay test keys in .env.");
        }

        long amountPaise = Math.round(order.getTotalAmount() * 100.0);
        try {
            RazorpayClient client = new RazorpayClient(keyId, keySecret);
            JSONObject options = new JSONObject();
            options.put("amount", amountPaise);
            options.put("currency", "INR");
            options.put("receipt", "fs_order_" + order.getOrderId());
            options.put("payment_capture", 1);

            com.razorpay.Order rpOrder = client.orders.create(options);
            String rpOrderId = rpOrder.get("id");
            orderDAO.attachRazorpayOrderId(order.getOrderId(), rpOrderId);
            order.setRazorpayOrderId(rpOrderId);
            log.info("Created Razorpay orderId={} for local orderId={}", rpOrderId, order.getOrderId());
            return rpOrderId;
        } catch (RazorpayException e) {
            log.error("Razorpay order creation failed for orderId={}", order.getOrderId(), e);
            throw new ValidationException("Payment gateway initialization failed. Please try again or use COD.");
        }
    }

    public Order verifyAndCapturePayment(int orderId, int userId, String razorpayOrderId,
                                         String razorpayPaymentId, String razorpaySignature) {
        Order order = orderDAO.getOrderById(orderId);
        if (order == null) {
            throw new NotFoundException("Order not found");
        }
        if (order.getUserId() != userId) {
            throw new UnauthorizedException("You cannot verify payment for another user's order");
        }
        if ("PAID".equalsIgnoreCase(order.getPaymentStatus())) {
            return order;
        }
        if (order.getRazorpayOrderId() == null || !order.getRazorpayOrderId().equals(razorpayOrderId)) {
            throw new ValidationException("Razorpay order reference mismatch");
        }

        String keySecret = AppConfig.get("RAZORPAY_KEY_SECRET", "");
        if (!verifyClientSignature(razorpayOrderId, razorpayPaymentId, razorpaySignature, keySecret)) {
            log.warn("Rejected invalid Razorpay payment signature for orderId={}", orderId);
            throw new UnauthorizedException("Payment signature verification failed");
        }

        markPaidAtomically(orderId, razorpayOrderId, razorpayPaymentId, razorpaySignature, userId,
                "Payment verified via Razorpay (" + razorpayPaymentId + ")");
        return orderDAO.getOrderById(orderId);
    }

    public boolean verifyClientSignature(String razorpayOrderId, String razorpayPaymentId,
                                         String razorpaySignature, String keySecret) {
        if (razorpayOrderId == null || razorpayPaymentId == null || razorpaySignature == null
                || keySecret == null || keySecret.isBlank()) {
            return false;
        }
        try {
            JSONObject payload = new JSONObject();
            payload.put("razorpay_order_id", razorpayOrderId);
            payload.put("razorpay_payment_id", razorpayPaymentId);
            payload.put("razorpay_signature", razorpaySignature);
            return Utils.verifyPaymentSignature(payload, keySecret);
        } catch (RazorpayException e) {
            log.warn("Razorpay signature check threw exception", e);
            return false;
        }
    }

    public boolean verifyWebhookSignature(String rawBody, String signatureHeader, String webhookSecret) {
        if (rawBody == null || signatureHeader == null || webhookSecret == null || webhookSecret.isBlank()) {
            return false;
        }
        try {
            return Utils.verifyWebhookSignature(rawBody, signatureHeader, webhookSecret);
        } catch (RazorpayException e) {
            log.warn("Razorpay webhook signature check failed", e);
            return false;
        }
    }

    public void processWebhook(String rawBody, String signatureHeader) {
        String webhookSecret = AppConfig.get("RAZORPAY_WEBHOOK_SECRET", "");
        if (!verifyWebhookSignature(rawBody, signatureHeader, webhookSecret)) {
            throw new UnauthorizedException("Invalid Razorpay webhook signature");
        }

        try {
            JsonNode root = MAPPER.readTree(rawBody);
            String event = root.path("event").asText("");
            JsonNode entity = root.path("payload").path("payment").path("entity");
            String rpOrderId = entity.path("order_id").asText("");
            String rpPaymentId = entity.path("id").asText("");

            if (rpOrderId.isBlank()) {
                return;
            }
            Optional<Order> opt = orderDAO.findByRazorpayOrderId(rpOrderId);
            if (opt.isEmpty()) {
                log.warn("Webhook received for unknown razorpayOrderId={}", rpOrderId);
                return;
            }
            Order order = opt.get();

            if ("payment.captured".equals(event) || "order.paid".equals(event)) {
                if (!"PAID".equalsIgnoreCase(order.getPaymentStatus())) {
                    markPaidAtomically(order.getOrderId(), rpOrderId, rpPaymentId, signatureHeader, null,
                            "Payment captured via Razorpay webhook (" + rpPaymentId + ")");
                }
            } else if ("payment.failed".equals(event)) {
                orderDAO.markPaymentFailed(order.getOrderId());
            }
        } catch (Exception e) {
            log.error("Failed to process Razorpay webhook payload", e);
            throw new ValidationException("Malformed webhook payload");
        }
    }

    private void markPaidAtomically(int orderId, String rpOrderId, String rpPaymentId, String rpSig,
                                    Integer actorUserId, String note) {
        try (Connection conn = dataSource.getConnection()) {
            boolean prev = conn.getAutoCommit();
            conn.setAutoCommit(false);
            try {
                Order locked = orderDAO.getOrderForUpdate(conn, orderId);
                if (locked != null && !"PAID".equalsIgnoreCase(locked.getPaymentStatus())) {
                    orderDAO.markPaymentPaidInTransaction(conn, orderId, rpOrderId, rpPaymentId, rpSig);
                    orderDAO.insertStatusHistoryInTransaction(conn, orderId, "PAID", note, actorUserId);
                }
                conn.commit();
                if (eventService != null && locked != null) {
                    var payload = java.util.Map.<String, Object>of(
                            "orderId", orderId,
                            "status", "PAID",
                            "note", note,
                            "cancellable", true,
                            "timestampMs", System.currentTimeMillis()
                    );
                    eventService.publish(RealtimeEvent.of("ORDER_STATUS", "order:" + orderId, payload));
                    eventService.publish(RealtimeEvent.of("ORDER_STATUS", "user:" + locked.getUserId(), payload));
                    eventService.publish(RealtimeEvent.of("ORDER_STATUS", "admin", payload));
                    if (notificationService != null) {
                        notificationService.notifyUser(locked.getUserId(), "ORDER_UPDATE",
                                "Payment Confirmed for Order #" + orderId, note, "/orders/" + orderId);
                    }
                }
            } catch (RuntimeException ex) {
                conn.rollback();
                throw ex;
            } finally {
                conn.setAutoCommit(prev);
            }
        } catch (SQLException e) {
            log.error("Database failure marking payment paid for orderId={}", orderId, e);
            throw new DataAccessException("Failed to record verified payment", e);
        }
    }
}
