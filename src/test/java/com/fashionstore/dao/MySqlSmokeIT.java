package com.fashionstore.dao;

import com.fashionstore.config.AppConfig;
import com.fashionstore.config.DataSourceProvider;
import com.fashionstore.dao.impl.AddressDAOImpl;
import com.fashionstore.dao.impl.BackInStockDAOImpl;
import com.fashionstore.dao.impl.CartDAOImpl;
import com.fashionstore.dao.impl.CategoryDAOImpl;
import com.fashionstore.dao.impl.ChatDAOImpl;
import com.fashionstore.dao.impl.ColorDAOImpl;
import com.fashionstore.dao.impl.CouponDAOImpl;
import com.fashionstore.dao.impl.FlashSaleDAOImpl;
import com.fashionstore.dao.impl.NotificationDAOImpl;
import com.fashionstore.dao.impl.OrderDAOImpl;
import com.fashionstore.dao.impl.ProductDAOImpl;
import com.fashionstore.dao.impl.ProductVariantDAOImpl;
import com.fashionstore.dao.impl.SizeDAOImpl;
import com.fashionstore.dao.impl.UserDAOImpl;
import com.fashionstore.dao.impl.UserTokenDAOImpl;
import com.fashionstore.dao.impl.WishlistDAOImpl;
import com.fashionstore.dto.CheckoutRequest;
import com.fashionstore.model.Cart;
import com.fashionstore.model.ChatConversation;
import com.fashionstore.model.FlashSale;
import com.fashionstore.model.Order;
import com.fashionstore.model.Product;
import com.fashionstore.model.ProductVariant;
import com.fashionstore.model.User;
import com.fashionstore.service.BackInStockService;
import com.fashionstore.service.CartService;
import com.fashionstore.service.ChatService;
import com.fashionstore.service.EmailService;
import com.fashionstore.service.InventoryService;
import com.fashionstore.service.NotificationService;
import com.fashionstore.service.OrderService;
import com.fashionstore.service.SearchSuggestService;
import com.fashionstore.service.UserService;
import com.fashionstore.util.PasswordUtil;
import com.fashionstore.websocket.InMemoryRealtimeEventService;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import javax.sql.DataSource;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.Statement;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Integration smoke test verifying Flyway migrations (V1-V4) against a clean MySQL database,
 * security hardening, variant-aware cart, idempotent row-locked checkout, cancellation stock restoration,
 * and zero leaked HikariCP connections.
 */
class MySqlSmokeIT {

    private static final String TEST_SCHEMA = "fashion_store_test";
    private static DataSourceProvider provider;
    private static DataSource dataSource;

    @BeforeAll
    static void setUpCleanDatabase() throws Exception {
        String baseJdbcUrl = AppConfig.get("TEST_DB_ADMIN_URL",
                "jdbc:mysql://localhost:3306/?useSSL=false&allowPublicKeyRetrieval=true&serverTimezone=UTC");
        String user = AppConfig.getDbUser();
        String password = AppConfig.getDbPassword();

        DataSourceProvider adminProvider = new DataSourceProvider(baseJdbcUrl, user, password, 2);
        try (Connection conn = adminProvider.getDataSource().getConnection();
             Statement st = conn.createStatement()) {
            st.executeUpdate("DROP DATABASE IF EXISTS `" + TEST_SCHEMA + "`");
            st.executeUpdate("CREATE DATABASE `" + TEST_SCHEMA + "` CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci");
        } finally {
            adminProvider.close();
        }

        String testJdbcUrl = AppConfig.get("TEST_DB_URL",
                "jdbc:mysql://localhost:3306/" + TEST_SCHEMA
                        + "?useSSL=false&allowPublicKeyRetrieval=true&serverTimezone=UTC");
        provider = new DataSourceProvider(testJdbcUrl, user, password, 5);
        provider.runMigrations();
        dataSource = provider.getDataSource();
    }

    @AfterAll
    static void tearDown() {
        if (provider != null) {
            DataSourceProvider.PoolStats stats = provider.getPoolStats();
            assertEquals(0, stats.activeConnections(), "HikariCP pool should have 0 active connections on shutdown");
            provider.close();
        }
    }

    @Test
    void flywayPopulatesCatalogAndVariants() {
        CategoryDAO categoryDAO = new CategoryDAOImpl(dataSource);
        SizeDAO sizeDAO = new SizeDAOImpl(dataSource);
        ColorDAO colorDAO = new ColorDAOImpl(dataSource);
        ProductDAO productDAO = new ProductDAOImpl(dataSource);

        assertEquals(4, categoryDAO.getAllCategories().size());
        assertEquals(7, sizeDAO.getAllSizes().size());
        assertEquals(8, colorDAO.getAllColors().size());

        List<Product> products = productDAO.getAllProducts();
        assertTrue(products.size() >= 32, "Expected at least 32 seeded products");
        assertNotNull(products.get(0).getSlug());
        assertEquals(0, provider.getPoolStats().activeConnections());
    }

    @Test
    void userRegistrationBcryptSqliRejectionLegacyUpgradeIdempotentCheckoutAndCancellation() throws Exception {
        UserDAO userDAO = new UserDAOImpl(dataSource);
        UserTokenDAO tokenDAO = new UserTokenDAOImpl(dataSource);
        EmailService emailService = new EmailService();
        ProductDAO productDAO = new ProductDAOImpl(dataSource);
        ProductVariantDAO variantDAO = new ProductVariantDAOImpl(dataSource);
        CartDAO cartDAO = new CartDAOImpl(dataSource);
        OrderDAO orderDAO = new OrderDAOImpl(dataSource);
        AddressDAO addressDAO = new AddressDAOImpl(dataSource);
        CouponDAO couponDAO = new CouponDAOImpl(dataSource);

        UserService userService = new UserService(userDAO, tokenDAO, emailService);
        InventoryService inventoryService = new InventoryService(variantDAO);
        CartService cartService = new CartService(cartDAO, productDAO, inventoryService);
        OrderService orderService = new OrderService(
                dataSource, orderDAO, cartDAO, productDAO, variantDAO, addressDAO, couponDAO, userDAO);

        User user = new User();
        user.setName("Integration Buyer");
        user.setEmail("buyer.it@fashionstore.local");
        user.setPassword("StrongPass123!");
        user.setPhone("9876543210");
        user.setAddress("Bengaluru, India");
        assertTrue(userService.register(user));

        User persisted = userDAO.getUserByEmail("buyer.it@fashionstore.local");
        assertNotNull(persisted);
        assertTrue(PasswordUtil.isBcryptHash(persisted.getPassword()));

        assertNull(userService.login("' OR '1'='1", "' OR '1'='1", "127.0.0.1"));
        User loggedIn = userService.login("buyer.it@fashionstore.local", "StrongPass123!", "127.0.0.1");
        assertNotNull(loggedIn);

        // Legacy plaintext upgrade
        try (Connection conn = dataSource.getConnection();
             PreparedStatement ps = conn.prepareStatement(
                     "INSERT INTO users(name, email, password, phone, address, role, password_needs_rehash) "
                   + "VALUES ('Legacy User', 'legacy.it@fashionstore.local', 'oldplain123', '9000000001', 'Delhi', 'CUSTOMER', TRUE)")) {
            ps.executeUpdate();
        }
        assertNotNull(userService.login("legacy.it@fashionstore.local", "oldplain123", "127.0.0.1"));
        User afterRehash = userDAO.getUserByEmail("legacy.it@fashionstore.local");
        assertTrue(PasswordUtil.isBcryptHash(afterRehash.getPassword()));
        assertFalse(afterRehash.isPasswordNeedsRehash());

        // Variant-aware cart & idempotent checkout with coupon
        ProductVariant variant = variantDAO.getDefaultAvailableVariant(1);
        assertNotNull(variant);
        int stockBefore = variant.getStockQuantity();

        cartService.addVariantToCart(loggedIn.getUserId(), 1, variant.getVariantId(), 2);
        List<Cart> cart = cartService.getCartItems(loggedIn.getUserId());
        assertEquals(1, cart.size());
        assertEquals(variant.getVariantId(), cart.get(0).getVariantId());

        String idemKey = "idem-test-001";
        CheckoutRequest req = new CheckoutRequest(
                null, "Integration Buyer", "9876543210", "Bengaluru, Karnataka",
                "STANDARD", "COD", "WELCOME10", idemKey
        );
        Order order1 = orderService.placeOrder(loggedIn.getUserId(), req);
        Order order2 = orderService.placeOrder(loggedIn.getUserId(), req);
        assertEquals(order1.getOrderId(), order2.getOrderId(), "Idempotency key must prevent duplicate orders");
        assertEquals("WELCOME10", order1.getCouponCode());
        assertTrue(order1.getDiscountAmount() > 0);
        assertEquals(stockBefore - 2, variantDAO.getVariantById(variant.getVariantId()).getStockQuantity());

        // Cancel order -> restores stock & writes status history
        Order cancelled = orderService.cancelOrderByCustomer(order1.getOrderId(), loggedIn.getUserId(), "Changed mind");
        assertEquals("CANCELLED", cancelled.getOrderStatus());
        assertEquals(stockBefore, variantDAO.getVariantById(variant.getVariantId()).getStockQuantity());
        assertEquals(2, orderService.getStatusHistory(order1.getOrderId()).size());
        assertEquals(0, provider.getPoolStats().activeConnections());
    }

    @Test
    void phase4RealtimePersistenceAndSearchSmoke() {
        ProductDAO productDAO = new ProductDAOImpl(dataSource);
        ProductVariantDAO variantDAO = new ProductVariantDAOImpl(dataSource);
        FlashSaleDAO flashSaleDAO = new FlashSaleDAOImpl(dataSource);
        NotificationDAO notificationDAO = new NotificationDAOImpl(dataSource);
        ChatDAO chatDAO = new ChatDAOImpl(dataSource);
        BackInStockDAO bisDAO = new BackInStockDAOImpl(dataSource);
        CartDAO cartDAO = new CartDAOImpl(dataSource);
        UserDAO userDAO = new UserDAOImpl(dataSource);
        WishlistDAO wishlistDAO = new WishlistDAOImpl(dataSource);
        assertNotNull(wishlistDAO);

        InMemoryRealtimeEventService bus = new InMemoryRealtimeEventService();
        NotificationService notificationService = new NotificationService(notificationDAO, bus);
        BackInStockService bisService = new BackInStockService(
                bisDAO, variantDAO, productDAO, notificationService, new EmailService());
        InventoryService inventoryService = new InventoryService(variantDAO, cartDAO, bisService, bus);
        ChatService chatService = new ChatService(chatDAO, bus);
        SearchSuggestService suggestService = new SearchSuggestService(productDAO, flashSaleDAO);

        List<FlashSale> seededSales = flashSaleDAO.getActiveFlashSales();
        assertFalse(seededSales.isEmpty(), "V5 should seed at least one active flash sale");

        // Verify short-lived 5-minute flash sale is immediately active without TZ skew
        NotificationService notifForFlash = notificationService;
        com.fashionstore.service.FlashSaleService flashSvc = new com.fashionstore.service.FlashSaleService(
                flashSaleDAO, productDAO, wishlistDAO, notifForFlash, bus);
        FlashSale shortSale = flashSvc.startFlashSale("UTC Timezone Check Sale", 1, 10.0, 5);
        assertTrue(flashSaleDAO.getActiveFlashSaleForProduct(1).isPresent(),
                "Newly started 5-minute flash sale must be immediately active in SQL");
        flashSvc.endFlashSale(shortSale.getFlashSaleId());

        assertFalse(suggestService.suggest("Shirt").isEmpty(), "FULLTEXT search suggestion should match seeded items");

        User customer = userDAO.getUserByEmail("buyer.it@fashionstore.local");
        if (customer == null) {
            User tmp = new User();
            tmp.setName("RT Smoke");
            tmp.setEmail("rt.smoke@fashionstore.local");
            tmp.setPassword("hashed_ignored");
            tmp.setPhone("9876543211");
            tmp.setAddress("Mumbai");
            userDAO.registerUser(tmp);
            customer = userDAO.getUserByEmail("rt.smoke@fashionstore.local");
        }

        ChatConversation conv = chatService.getOrCreateCustomerConversation(customer, "sess-rt-1");
        chatService.sendMessage(conv.getConversationId(), customer, "sess-rt-1", "Is Cash on Delivery available?");
        assertEquals(1, chatService.getMessages(conv.getConversationId(), customer, "sess-rt-1").size());

        ProductVariant variant = variantDAO.getDefaultAvailableVariant(2);
        assertNotNull(variant);
        int orig = variant.getStockQuantity();
        inventoryService.updateVariantStockByAdmin(variant.getVariantId(), 0);
        bisService.subscribe(customer.getUserId(), customer.getEmail(), variant.getVariantId());
        inventoryService.updateVariantStockByAdmin(variant.getVariantId(), 4);
        assertFalse(notificationService.getRecent(customer.getUserId(), 10).isEmpty(),
                "Restocking from 0->4 must create a persistent back-in-stock notification");
        inventoryService.updateVariantStockByAdmin(variant.getVariantId(), orig);

        assertEquals(0, provider.getPoolStats().activeConnections());
    }

    @Test
    void phase5AdminCrudAuditAndCsvSmoke() throws Exception {
        com.fashionstore.config.ServiceRegistry reg = new com.fashionstore.config.ServiceRegistry(provider);
        reg.getUserService().ensureBootstrapAdmin("admin.it@fashionstore.local", "AdminItPass123!");
        User admin = reg.getUserService().getByEmail("admin.it@fashionstore.local");
        assertNotNull(admin);
        assertTrue(admin.isAdmin());

        com.fashionstore.service.AdminService adminSvc = reg.getAdminService();
        Product created = adminSvc.createProduct(admin, "Heritage Tweed Overcoat", "Wool overcoat", 6999.0, 1,
                "/uploads/tweed_test.jpg", true, true, "127.0.0.1");
        assertNotNull(created);
        assertEquals("/uploads/tweed_test.jpg", created.getImagePath());

        ProductVariant v = adminSvc.saveVariant(admin, created.getProductId(), 2, 1, 12, "127.0.0.1");
        assertEquals(12, v.getStockQuantity());

        String csv = "name,description,price,category,image_url,size,color,stock,featured\n"
                   + "CSV Cashmere Scarf,Warm brushed knit,1499.00,Accessories,accessories.jpg,M,Ivory,20,false\n";
        var csvRes = adminSvc.importProductsCsv(admin,
                new java.io.ByteArrayInputStream(csv.getBytes(java.nio.charset.StandardCharsets.UTF_8)),
                "127.0.0.1");
        assertEquals(1, csvRes.productsCreated());
        assertEquals(1, csvRes.variantsUpserted());

        var coupon = adminSvc.createCoupon(admin, "ADMIN20", "PERCENT", 20.0, 1000.0, 500.0, 10, "127.0.0.1");
        assertEquals("ADMIN20", coupon.getCode());
        adminSvc.toggleCoupon(admin, coupon.getCouponId(), false, "127.0.0.1");

        String ordersCsv = adminSvc.exportOrdersCsv(null, null);
        assertTrue(ordersCsv.startsWith("Order ID,"));

        assertFalse(reg.getAuditLogService().getRecent("PRODUCT", 20).isEmpty());

        // Phase 6: verify EXPLAIN uses indexes & Caffeine cache populates/invalidates cleanly
        try (Connection c = dataSource.getConnection();
             PreparedStatement ps = c.prepareStatement(
                     "EXPLAIN SELECT p.product_id FROM products p WHERE p.active = TRUE ORDER BY p.featured DESC, p.product_id ASC LIMIT 8");
             var rs = ps.executeQuery()) {
            assertTrue(rs.next());
            String usedKey = rs.getString("key");
            assertNotNull(usedKey, "EXPLAIN on featured catalog query must select an index");
        }
        assertFalse(reg.getCatalogService().getFeaturedProducts(8).isEmpty());
        assertFalse(reg.getCatalogService().getFeaturedProducts(8).isEmpty());
        assertFalse(reg.getCacheService().getCacheStatsSummary().isEmpty());

        assertEquals(0, provider.getPoolStats().activeConnections());
    }
}
