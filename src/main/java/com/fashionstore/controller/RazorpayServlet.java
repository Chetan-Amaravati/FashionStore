package com.fashionstore.controller;

import com.fashionstore.config.ServiceRegistry;
import com.fashionstore.dto.CheckoutRequest;
import com.fashionstore.exception.ConflictException;
import com.fashionstore.exception.NotFoundException;
import com.fashionstore.exception.UnauthorizedException;
import com.fashionstore.exception.ValidationException;
import com.fashionstore.model.Order;
import com.fashionstore.model.User;
import com.fashionstore.service.OrderService;
import com.fashionstore.service.PaymentService;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;

import java.io.IOException;
import java.util.LinkedHashMap;
import java.util.Map;

@WebServlet("/api/payments/razorpay/*")
public class RazorpayServlet extends HttpServlet {

    private static final ObjectMapper MAPPER = new ObjectMapper();
    private OrderService orderService;
    private PaymentService paymentService;

    @Override
    public void init() {
        ServiceRegistry reg = ServiceRegistry.from(getServletContext());
        orderService = reg.getOrderService();
        paymentService = reg.getPaymentService();
    }

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response) throws IOException {
        HttpSession session = request.getSession(false);
        User user = (User) session.getAttribute("user");
        String path = request.getPathInfo() != null ? request.getPathInfo() : "";

        response.setContentType("application/json");
        response.setCharacterEncoding("UTF-8");

        try {
            JsonNode body = MAPPER.readTree(request.getInputStream());
            if ("/create-order".equals(path)) {
                Integer addressId = body.hasNonNull("addressId") ? body.get("addressId").asInt() : null;
                CheckoutRequest req = new CheckoutRequest(
                        addressId,
                        body.path("recipientName").asText(null),
                        body.path("phone").asText(null),
                        body.path("shippingAddress").asText(null),
                        body.path("shippingMethod").asText("STANDARD"),
                        "RAZORPAY",
                        body.path("couponCode").asText(null),
                        body.path("idempotencyKey").asText(null)
                );

                Order order = orderService.placeOrder(user.getUserId(), req);
                String rpOrderId = paymentService.createRazorpayOrder(order);

                session.removeAttribute("checkoutIdempotencyKey");
                session.setAttribute("cartCount", 0);
                session.setAttribute("lastOrderId", order.getOrderId());

                Map<String, Object> out = new LinkedHashMap<>();
                out.put("orderId", order.getOrderId());
                out.put("razorpayOrderId", rpOrderId);
                out.put("razorpayKeyId", paymentService.getKeyId());
                out.put("amountPaise", Math.round(order.getTotalAmount() * 100.0));
                out.put("currency", "INR");
                out.put("customerName", user.getName());
                out.put("customerEmail", user.getEmail());
                out.put("customerPhone", user.getPhone());
                MAPPER.writeValue(response.getWriter(), out);
            } else if ("/verify".equals(path)) {
                int orderId = body.path("orderId").asInt(-1);
                String rpOrderId = body.path("razorpay_order_id").asText("");
                String rpPaymentId = body.path("razorpay_payment_id").asText("");
                String rpSignature = body.path("razorpay_signature").asText("");

                Order updated = paymentService.verifyAndCapturePayment(
                        orderId, user.getUserId(), rpOrderId, rpPaymentId, rpSignature);
                session.setAttribute("lastOrderId", updated.getOrderId());
                MAPPER.writeValue(response.getWriter(), Map.of(
                        "verified", true,
                        "orderId", updated.getOrderId(),
                        "status", updated.getOrderStatus(),
                        "redirectUrl", request.getContextPath() + "/order-success"
                ));
            } else {
                response.setStatus(HttpServletResponse.SC_NOT_FOUND);
                MAPPER.writeValue(response.getWriter(), Map.of("error", "Unknown payment route"));
            }
        } catch (ValidationException ex) {
            writeError(response, HttpServletResponse.SC_BAD_REQUEST, ex.getMessage());
        } catch (NotFoundException ex) {
            writeError(response, HttpServletResponse.SC_NOT_FOUND, ex.getMessage());
        } catch (ConflictException ex) {
            writeError(response, HttpServletResponse.SC_CONFLICT, ex.getMessage());
        } catch (UnauthorizedException ex) {
            writeError(response, HttpServletResponse.SC_FORBIDDEN, ex.getMessage());
        }
    }

    private static void writeError(HttpServletResponse response, int status, String message) throws IOException {
        response.setStatus(status);
        MAPPER.writeValue(response.getWriter(), Map.of("error", message));
    }
}
