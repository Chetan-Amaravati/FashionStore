package com.fashionstore.controller;

import com.fashionstore.config.ServiceRegistry;
import com.fashionstore.exception.UnauthorizedException;
import com.fashionstore.exception.ValidationException;
import com.fashionstore.service.PaymentService;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.nio.charset.StandardCharsets;

@WebServlet("/webhooks/razorpay")
public class RazorpayWebhookServlet extends HttpServlet {

    private static final Logger log = LoggerFactory.getLogger(RazorpayWebhookServlet.class);
    private PaymentService paymentService;

    @Override
    public void init() {
        paymentService = ServiceRegistry.from(getServletContext()).getPaymentService();
    }

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response) throws IOException {
        String signature = request.getHeader("X-Razorpay-Signature");
        String body = new String(request.getInputStream().readAllBytes(), StandardCharsets.UTF_8);

        try {
            paymentService.processWebhook(body, signature);
            response.setStatus(HttpServletResponse.SC_OK);
            response.setContentType("application/json");
            response.getWriter().write("{\"received\":true}");
        } catch (UnauthorizedException ex) {
            log.warn("Rejected Razorpay webhook: {}", ex.getMessage());
            response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
            response.setContentType("application/json");
            response.getWriter().write("{\"error\":\"Invalid webhook signature\"}");
        } catch (ValidationException ex) {
            response.setStatus(HttpServletResponse.SC_BAD_REQUEST);
            response.setContentType("application/json");
            response.getWriter().write("{\"error\":\"Invalid payload\"}");
        }
    }
}
