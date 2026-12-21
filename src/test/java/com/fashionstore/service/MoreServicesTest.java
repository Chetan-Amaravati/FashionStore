package com.fashionstore.service;

import com.fashionstore.dao.AddressDAO;
import com.fashionstore.dao.OrderDAO;
import com.fashionstore.dao.ProductDAO;
import com.fashionstore.dao.ProductVariantDAO;
import com.fashionstore.dao.RecentlyViewedDAO;
import com.fashionstore.dao.ReviewDAO;
import com.fashionstore.dao.WishlistDAO;
import com.fashionstore.exception.ConflictException;
import com.fashionstore.exception.UnauthorizedException;
import com.fashionstore.exception.ValidationException;
import com.fashionstore.model.Address;
import com.fashionstore.model.Order;
import com.fashionstore.model.OrderItem;
import com.fashionstore.model.Product;
import com.fashionstore.model.ProductVariant;
import com.fashionstore.model.WishlistItem;
import com.fashionstore.util.ValidationUtil;
import com.fashionstore.websocket.InMemoryRealtimeEventService;
import com.fashionstore.websocket.RealtimeHub;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import javax.sql.DataSource;
import java.nio.charset.StandardCharsets;
import java.sql.Connection;
import java.sql.Timestamp;
import java.time.Instant;
import java.util.HexFormat;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class MoreServicesTest {

    @Mock private AddressDAO addressDAO;
    @Mock private WishlistDAO wishlistDAO;
    @Mock private ProductDAO productDAO;
    @Mock private ReviewDAO reviewDAO;
    @Mock private OrderDAO orderDAO;
    @Mock private RecentlyViewedDAO recentlyViewedDAO;
    @Mock private ProductVariantDAO variantDAO;

    @Test
    void addressServiceValidatesAndCreatesAddress() {
        AddressService svc = new AddressService(addressDAO);
        Address a = new Address();
        a.setUserId(4);
        a.setLabel("Home");
        a.setRecipientName("Diya Sharma");
        a.setPhone("+91 9876543210");
        a.setLine1("101 Marine Drive");
        a.setCity("Mumbai");
        a.setState("Maharashtra");
        a.setPostalCode("400020");

        when(addressDAO.createAddress(any(Address.class))).thenReturn(11);
        assertEquals(11, svc.addAddress(a));
        assertEquals("India", a.getCountry());

        Address badPin = new Address();
        badPin.setUserId(4);
        badPin.setRecipientName("Diya");
        badPin.setPhone("9876543210");
        badPin.setLine1("101 Marine Drive");
        badPin.setCity("Mumbai");
        badPin.setState("Maharashtra");
        badPin.setPostalCode("1");
        assertThrows(ValidationException.class, () -> svc.addAddress(badPin));
    }

    @Test
    void wishlistAndRecentlyViewedDelegateAndValidate() {
        WishlistService wSvc = new WishlistService(wishlistDAO, productDAO);
        Product prod = new Product(3, "Classic Polo", "Cotton polo", 1299.0, 1, "men.jpg");
        when(productDAO.getProductById(3)).thenReturn(prod);
        when(wishlistDAO.toggleWishlist(2, 3, 1299.0)).thenReturn(true);

        assertTrue(wSvc.toggle(2, 3));
        when(wishlistDAO.getWishlistByUser(2)).thenReturn(List.of(new WishlistItem()));
        assertEquals(1, wSvc.getWishlist(2).size());

        RecentlyViewedService rvSvc = new RecentlyViewedService(recentlyViewedDAO);
        rvSvc.recordView(2, 3);
        verify(recentlyViewedDAO).recordView(2, 3);
        when(recentlyViewedDAO.getRecentlyViewedProducts(2, 3, 4)).thenReturn(List.of(prod));
        assertEquals(1, rvSvc.getRecentlyViewed(2, 3, 4).size());
    }

    @Test
    void reviewServiceEnforcesVerifiedBuyerAndSingleReviewRule() {
        ReviewService rSvc = new ReviewService(reviewDAO, orderDAO, new CacheService());
        when(orderDAO.hasUserPurchasedProduct(5, 10)).thenReturn(false);
        assertThrows(UnauthorizedException.class,
                () -> rSvc.submitReview(5, 10, 5, "Great", "Fits remarkably well!"));

        when(orderDAO.hasUserPurchasedProduct(5, 10)).thenReturn(true);
        when(reviewDAO.hasUserReviewed(5, 10)).thenReturn(true);
        assertThrows(ConflictException.class,
                () -> rSvc.submitReview(5, 10, 5, "Great", "Fits remarkably well!"));

        when(reviewDAO.hasUserReviewed(5, 10)).thenReturn(false);
        rSvc.submitReview(5, 10, 5, "Tailored Fit", "Crisp cotton weave.");
        verify(reviewDAO).addReviewAndRefreshProductStats(any());
    }

    @Test
    void invoicePdfServiceGeneratesValidPdfDocument() {
        InvoicePdfService pdfSvc = new InvoicePdfService();
        Order order = new Order(7, 4, 2240.0, "PAID", Timestamp.from(Instant.now()));
        order.setShippingName("Diya Sharma");
        order.setShippingPhone("9876543210");
        order.setShippingAddress("Mumbai, MH 400020");
        order.setSubtotalAmount(2000.0);
        order.setTaxAmount(240.0);
        order.setPaymentMethod("RAZORPAY");
        order.setPaymentStatus("PAID");

        OrderItem item = new OrderItem();
        item.setProductName("Oxford Shirt");
        item.setSizeName("M");
        item.setColorName("Ivory");
        item.setQuantity(1);
        item.setPrice(2000.0);

        byte[] pdf = pdfSvc.generateInvoicePdf(order, List.of(item));
        assertTrue(pdf.length > 500);
        String header = new String(pdf, 0, 4);
        assertEquals("%PDF", header);
    }

    @Test
    void metricsServiceScrapesPrometheusOutputAndInventoryPublishes() {
        RealtimeHub hub = new RealtimeHub(new InMemoryRealtimeEventService());
        MetricsService metrics = new MetricsService(null, hub);
        metrics.recordHttpRequest("GET", "/products", 200, 12_500_000L);
        String scraped = metrics.scrapePrometheus();
        assertTrue(scraped.contains("fashionstore_http_server_requests_seconds"));
        assertTrue(scraped.contains("fashionstore_realtime_active_visitors"));

        InventoryService inv = new InventoryService(variantDAO);
        ProductVariant pv = new ProductVariant(1, 2, 1, 1, 5);
        when(variantDAO.getVariantById(1)).thenReturn(pv);
        when(variantDAO.setStockQuantity(1, 8)).thenReturn(true);
        assertNotNull(inv.updateVariantStockByAdmin(1, 8));
        assertTrue(ValidationUtil.requireEmail("USER@Example.COM").equals("user@example.com"));
    }

    @Test
    void emailServiceDevFallbackAndCacheHelpersWorkCleanly() {
        EmailService emailSvc = new EmailService();
        assertFalse(emailSvc.isSmtpConfigured());
        assertDoesNotThrow(() -> {
            emailSvc.sendEmailVerification("user@example.com", "Asha", "http://localhost:8080/verify?t=1");
            emailSvc.sendPasswordReset("user@example.com", "Asha", "http://localhost:8080/reset?t=1");
            emailSvc.sendBackInStockAlert("user@example.com", "Silk Scarf", "M / Ivory", "http://localhost:8080/product/5");
        });

        CacheService cache = new CacheService();
        assertTrue(cache.getOrLoadFeatured(4, () -> List.of(new Product(1, "Shirt", "Cotton", 999.0, 1, "men.jpg"))).size() == 1);
        assertEquals(1, cache.getOrLoadFeatured(4, List::of).size());
        cache.invalidateProduct(1);
        assertFalse(cache.getCacheStatsSummary().isEmpty());
    }

    @Test
    void paymentServiceVerifiesClientAndWebhookSignatures() throws Exception {
        DataSource ds = mock(DataSource.class);
        Connection conn = mock(Connection.class);
        when(ds.getConnection()).thenReturn(conn);
        when(conn.getAutoCommit()).thenReturn(true);

        Order order = new Order(88, 7, 1500.0, "PLACED", Timestamp.from(Instant.now()));
        order.setPaymentStatus("PENDING");
        order.setRazorpayOrderId("order_rp_123");
        when(orderDAO.getOrderById(88)).thenReturn(order);
        when(orderDAO.getOrderForUpdate(conn, 88)).thenReturn(order);
        when(orderDAO.findByRazorpayOrderId("order_rp_123")).thenReturn(Optional.of(order));

        PaymentService paySvc = new PaymentService(ds, orderDAO);

        System.setProperty("RAZORPAY_KEY_ID", "rzp_test_demo");
        System.setProperty("RAZORPAY_KEY_SECRET", "top_secret_key");
        System.setProperty("RAZORPAY_WEBHOOK_SECRET", "webhook_secret_key");
        try {
            assertTrue(paySvc.isRazorpayConfigured());
            assertEquals("rzp_test_demo", paySvc.getKeyId());

            String sig = hmacSha256Hex("order_rp_123|pay_rp_456", "top_secret_key");
            paySvc.verifyAndCapturePayment(88, 7, "order_rp_123", "pay_rp_456", sig);
            verify(orderDAO).markPaymentPaidInTransaction(conn, 88, "order_rp_123", "pay_rp_456", sig);

            assertThrows(UnauthorizedException.class,
                    () -> paySvc.verifyAndCapturePayment(88, 99, "order_rp_123", "pay_rp_456", sig));

            String hookBody = "{\"event\":\"payment.captured\",\"payload\":{\"payment\":{\"entity\":{\"order_id\":\"order_rp_123\",\"id\":\"pay_hook_1\"}}}}";
            String hookSig = hmacSha256Hex(hookBody, "webhook_secret_key");
            paySvc.processWebhook(hookBody, hookSig);
            assertThrows(UnauthorizedException.class, () -> paySvc.processWebhook(hookBody, "bad_sig"));
        } finally {
            System.clearProperty("RAZORPAY_KEY_ID");
            System.clearProperty("RAZORPAY_KEY_SECRET");
            System.clearProperty("RAZORPAY_WEBHOOK_SECRET");
        }
    }

    private static String hmacSha256Hex(String data, String secret) throws Exception {
        Mac mac = Mac.getInstance("HmacSHA256");
        mac.init(new SecretKeySpec(secret.getBytes(StandardCharsets.UTF_8), "HmacSHA256"));
        return HexFormat.of().formatHex(mac.doFinal(data.getBytes(StandardCharsets.UTF_8)));
    }
}
