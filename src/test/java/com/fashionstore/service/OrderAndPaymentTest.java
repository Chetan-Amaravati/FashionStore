package com.fashionstore.service;

import com.fashionstore.dao.OrderDAO;
import com.fashionstore.model.Order;
import com.fashionstore.model.OrderItem;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import javax.sql.DataSource;
import java.nio.charset.StandardCharsets;
import java.sql.Timestamp;
import java.time.Instant;
import java.util.HexFormat;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

@ExtendWith(MockitoExtension.class)
class OrderAndPaymentTest {

    @Mock
    private DataSource dataSource;
    @Mock
    private OrderDAO orderDAO;

    @Test
    void razorpayClientSignatureVerificationValidatesHmacSha256() throws Exception {
        PaymentService paymentService = new PaymentService(dataSource, orderDAO);
        String secret = "rzp_test_secret_key_123";
        String rpOrderId = "order_Test123";
        String rpPaymentId = "pay_Test456";
        String validSig = hmacSha256(rpOrderId + "|" + rpPaymentId, secret);

        assertTrue(paymentService.verifyClientSignature(rpOrderId, rpPaymentId, validSig, secret));
        assertFalse(paymentService.verifyClientSignature(rpOrderId, rpPaymentId, "tampered_sig", secret));
        assertFalse(paymentService.verifyClientSignature(rpOrderId, rpPaymentId, validSig, ""));
    }

    @Test
    void razorpayWebhookSignatureVerificationValidatesRawBody() throws Exception {
        PaymentService paymentService = new PaymentService(dataSource, orderDAO);
        String secret = "webhook_secret_xyz";
        String payload = "{\"event\":\"payment.captured\"}";
        String validSig = hmacSha256(payload, secret);

        assertTrue(paymentService.verifyWebhookSignature(payload, validSig, secret));
        assertFalse(paymentService.verifyWebhookSignature(payload, "bad", secret));
    }

    @Test
    void invoicePdfServiceGeneratesValidPdfHeader() {
        InvoicePdfService pdfService = new InvoicePdfService();
        Order order = new Order();
        order.setOrderId(101);
        order.setSubtotalAmount(1899.0);
        order.setDiscountAmount(189.9);
        order.setTaxAmount(205.09);
        order.setShippingAmount(99.0);
        order.setTotalAmount(2013.19);
        order.setCouponCode("WELCOME10");
        order.setShippingMethod("STANDARD");
        order.setShippingName("Ananya Rao");
        order.setShippingPhone("9876543210");
        order.setShippingAddress("Indiranagar, Bengaluru");
        order.setPaymentMethod("RAZORPAY");
        order.setPaymentStatus("PAID");
        order.setOrderStatus("PAID");
        order.setCreatedAt(Timestamp.from(Instant.now()));

        OrderItem item = new OrderItem();
        item.setProductName("Tailored Oxford Cotton Shirt");
        item.setSizeName("M");
        item.setColorName("Ivory");
        item.setQuantity(1);
        item.setPrice(1899.0);

        byte[] pdf = pdfService.generateInvoicePdf(order, List.of(item));
        assertNotNull(pdf);
        assertTrue(pdf.length > 500);
        String header = new String(pdf, 0, 5, StandardCharsets.US_ASCII);
        assertEquals("%PDF-", header);
    }

    private static String hmacSha256(String data, String secret) throws Exception {
        Mac mac = Mac.getInstance("HmacSHA256");
        mac.init(new SecretKeySpec(secret.getBytes(StandardCharsets.UTF_8), "HmacSHA256"));
        return HexFormat.of().formatHex(mac.doFinal(data.getBytes(StandardCharsets.UTF_8)));
    }
}
