package com.fashionstore.dao;

import com.fashionstore.config.AppConfig;
import com.fashionstore.config.DataSourceProvider;
import com.fashionstore.dao.impl.CartDAOImpl;
import com.fashionstore.dao.impl.CategoryDAOImpl;
import com.fashionstore.dao.impl.ColorDAOImpl;
import com.fashionstore.dao.impl.OrderDAOImpl;
import com.fashionstore.dao.impl.ProductDAOImpl;
import com.fashionstore.dao.impl.ProductVariantDAOImpl;
import com.fashionstore.dao.impl.SizeDAOImpl;
import com.fashionstore.dao.impl.UserDAOImpl;
import com.fashionstore.model.Cart;
import com.fashionstore.model.Product;
import com.fashionstore.model.User;
import com.fashionstore.service.CartService;
import com.fashionstore.service.InventoryService;
import com.fashionstore.service.OrderService;
import com.fashionstore.service.UserService;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import javax.sql.DataSource;
import java.sql.Connection;
import java.sql.Statement;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Integration smoke test verifying Flyway migration against a clean MySQL database,
 * DAO operations, transactional checkout, and zero leaked HikariCP connections.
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
        assertEquals(0, provider.getPoolStats().activeConnections());
    }

    @Test
    void userRegistrationCartAndOrderFlowDoesNotLeakConnections() {
        UserDAO userDAO = new UserDAOImpl(dataSource);
        ProductDAO productDAO = new ProductDAOImpl(dataSource);
        ProductVariantDAO variantDAO = new ProductVariantDAOImpl(dataSource);
        CartDAO cartDAO = new CartDAOImpl(dataSource);
        OrderDAO orderDAO = new OrderDAOImpl(dataSource);

        UserService userService = new UserService(userDAO);
        InventoryService inventoryService = new InventoryService(variantDAO);
        CartService cartService = new CartService(cartDAO, productDAO, inventoryService);
        OrderService orderService = new OrderService(dataSource, orderDAO, cartDAO, productDAO, inventoryService);

        User user = new User();
        user.setName("Integration Buyer");
        user.setEmail("buyer.it@fashionstore.local");
        user.setPassword("PlaintextForPhase1");
        user.setPhone("9876543210");
        user.setAddress("Bengaluru, India");
        assertTrue(userService.register(user));

        User loggedIn = userService.login("buyer.it@fashionstore.local", "PlaintextForPhase1");
        assertNotNull(loggedIn);
        assertEquals(user.getUserId(), loggedIn.getUserId());

        int stockBefore = inventoryService.getTotalStockForProduct(1);
        cartService.addToCart(loggedIn.getUserId(), 1, 2);
        List<Cart> cart = cartService.getCartItems(loggedIn.getUserId());
        assertEquals(1, cart.size());
        assertEquals(2, cart.get(0).getQuantity());

        int orderId = orderService.checkoutFromCart(loggedIn.getUserId());
        assertTrue(orderId > 0);
        assertTrue(cartService.getCartItems(loggedIn.getUserId()).isEmpty());
        assertEquals(stockBefore - 2, inventoryService.getTotalStockForProduct(1));
        assertEquals(1, orderService.getOrdersByUser(loggedIn.getUserId()).size());
        assertEquals(0, provider.getPoolStats().activeConnections());
    }
}
