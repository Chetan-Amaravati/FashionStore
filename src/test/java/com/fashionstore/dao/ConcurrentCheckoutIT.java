package com.fashionstore.dao;

import com.fashionstore.config.AppConfig;
import com.fashionstore.config.DataSourceProvider;
import com.fashionstore.config.ServiceRegistry;
import com.fashionstore.dto.CheckoutRequest;
import com.fashionstore.exception.ConflictException;
import com.fashionstore.model.Order;
import com.fashionstore.model.ProductVariant;
import com.fashionstore.model.User;
import com.fashionstore.service.CartService;
import com.fashionstore.service.InventoryService;
import com.fashionstore.service.OrderService;
import com.fashionstore.service.UserService;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.sql.Connection;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Concurrency integration test proving row-level locking (SELECT ... FOR UPDATE) prevents
 * overselling when 8 simultaneous buyers race to purchase the last 2 units of a product variant.
 */
class ConcurrentCheckoutIT {

    private static final String TEST_SCHEMA = "fashion_store_conc_test";
    private static DataSourceProvider provider;
    private static ServiceRegistry registry;

    @BeforeAll
    static void setUpDatabase() throws Exception {
        String baseJdbcUrl = AppConfig.get("TEST_DB_ADMIN_URL",
                "jdbc:mysql://localhost:3306/?useSSL=false&allowPublicKeyRetrieval=true&serverTimezone=UTC");
        String user = AppConfig.getDbUser();
        String password = AppConfig.getDbPassword();

        DataSourceProvider admin = new DataSourceProvider(baseJdbcUrl, user, password, 2);
        try (Connection c = admin.getDataSource().getConnection(); Statement st = c.createStatement()) {
            st.executeUpdate("DROP DATABASE IF EXISTS `" + TEST_SCHEMA + "`");
            st.executeUpdate("CREATE DATABASE `" + TEST_SCHEMA + "` CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci");
        } finally {
            admin.close();
        }

        String testJdbcUrl = AppConfig.get("TEST_CONC_DB_URL",
                "jdbc:mysql://localhost:3306/" + TEST_SCHEMA
                        + "?useSSL=false&allowPublicKeyRetrieval=true&serverTimezone=UTC");
        provider = new DataSourceProvider(testJdbcUrl, user, password, 12);
        provider.runMigrations();
        registry = new ServiceRegistry(provider);
    }

    @AfterAll
    static void tearDown() {
        if (provider != null) {
            assertEquals(0, provider.getPoolStats().activeConnections());
            provider.close();
        }
    }

    @Test
    void eightConcurrentBuyersCannotOversellLastTwoItems() throws Exception {
        InventoryService inv = registry.getInventoryService();
        CartService cartSvc = registry.getCartService();
        OrderService orderSvc = registry.getOrderService();
        UserService userSvc = registry.getUserService();

        ProductVariant target = inv.getDefaultAvailableVariant(1);
        assertNotNull(target);
        inv.updateVariantStockByAdmin(target.getVariantId(), 2);

        int threadCount = 8;
        List<User> buyers = new ArrayList<>();
        for (int i = 0; i < threadCount; i++) {
            User u = new User();
            u.setName("Concurrent Buyer " + i);
            u.setEmail("conc" + i + "@fashionstore.local");
            u.setPassword("StrongPass123!");
            u.setPhone("987654321" + i);
            u.setAddress("Bengaluru " + i);
            assertTrue(userSvc.register(u));
            User loaded = userSvc.getByEmail(u.getEmail());
            cartSvc.addVariantToCart(loaded.getUserId(), target.getProductId(), target.getVariantId(), 1);
            buyers.add(loaded);
        }

        CountDownLatch readyLatch = new CountDownLatch(threadCount);
        CountDownLatch fireLatch = new CountDownLatch(1);
        AtomicInteger succeeded = new AtomicInteger();
        AtomicInteger rejectedConflict = new AtomicInteger();
        List<Throwable> unexpectedErrors = Collections.synchronizedList(new ArrayList<>());

        ExecutorService pool = Executors.newFixedThreadPool(threadCount);
        for (User buyer : buyers) {
            pool.submit(() -> {
                readyLatch.countDown();
                try {
                    fireLatch.await();
                    CheckoutRequest req = new CheckoutRequest(
                            null, buyer.getName(), buyer.getPhone(), buyer.getAddress(),
                            "STANDARD", "COD", null, UUID.randomUUID().toString()
                    );
                    Order order = orderSvc.placeOrder(buyer.getUserId(), req);
                    if (order != null && order.getOrderId() > 0) {
                        succeeded.incrementAndGet();
                    }
                } catch (ConflictException expected) {
                    rejectedConflict.incrementAndGet();
                } catch (Throwable t) {
                    unexpectedErrors.add(t);
                }
            });
        }

        assertTrue(readyLatch.await(10, TimeUnit.SECONDS));
        fireLatch.countDown();
        pool.shutdown();
        assertTrue(pool.awaitTermination(20, TimeUnit.SECONDS));

        assertTrue(unexpectedErrors.isEmpty(), "Unexpected errors: " + unexpectedErrors);
        assertEquals(2, succeeded.get(), "Exactly 2 orders must succeed for stock=2");
        assertEquals(threadCount - 2, rejectedConflict.get(), "Remaining 6 buyers must hit ConflictException");
        assertEquals(0, inv.getVariantById(target.getVariantId()).getStockQuantity(),
                "Variant stock must drop to 0 and never go negative");
    }
}
