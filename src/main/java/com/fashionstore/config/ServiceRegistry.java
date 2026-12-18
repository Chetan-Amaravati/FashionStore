package com.fashionstore.config;

import com.fashionstore.dao.CartDAO;
import com.fashionstore.dao.CategoryDAO;
import com.fashionstore.dao.ColorDAO;
import com.fashionstore.dao.OrderDAO;
import com.fashionstore.dao.OrderItemDAO;
import com.fashionstore.dao.ProductDAO;
import com.fashionstore.dao.ProductVariantDAO;
import com.fashionstore.dao.SizeDAO;
import com.fashionstore.dao.UserDAO;
import com.fashionstore.dao.UserTokenDAO;
import com.fashionstore.dao.impl.CartDAOImpl;
import com.fashionstore.dao.impl.CategoryDAOImpl;
import com.fashionstore.dao.impl.ColorDAOImpl;
import com.fashionstore.dao.impl.OrderDAOImpl;
import com.fashionstore.dao.impl.OrderItemDAOImpl;
import com.fashionstore.dao.impl.ProductDAOImpl;
import com.fashionstore.dao.impl.ProductVariantDAOImpl;
import com.fashionstore.dao.impl.SizeDAOImpl;
import com.fashionstore.dao.impl.UserDAOImpl;
import com.fashionstore.dao.impl.UserTokenDAOImpl;
import com.fashionstore.service.CartService;
import com.fashionstore.service.CatalogService;
import com.fashionstore.service.EmailService;
import com.fashionstore.service.InventoryService;
import com.fashionstore.service.OrderService;
import com.fashionstore.service.UserService;
import jakarta.servlet.ServletContext;

import javax.sql.DataSource;

/**
 * Dependency wiring container stored on ServletContext at application startup.
 */
public final class ServiceRegistry {

    public static final String CONTEXT_KEY = "com.fashionstore.ServiceRegistry";

    private final DataSourceProvider dataSourceProvider;
    private final EmailService emailService;
    private final UserService userService;
    private final CatalogService catalogService;
    private final InventoryService inventoryService;
    private final CartService cartService;
    private final OrderService orderService;

    public ServiceRegistry(DataSourceProvider dataSourceProvider) {
        this.dataSourceProvider = dataSourceProvider;
        DataSource dataSource = dataSourceProvider.getDataSource();

        UserDAO userDAO = new UserDAOImpl(dataSource);
        UserTokenDAO userTokenDAO = new UserTokenDAOImpl(dataSource);
        CategoryDAO categoryDAO = new CategoryDAOImpl(dataSource);
        SizeDAO sizeDAO = new SizeDAOImpl(dataSource);
        ColorDAO colorDAO = new ColorDAOImpl(dataSource);
        ProductDAO productDAO = new ProductDAOImpl(dataSource);
        ProductVariantDAO productVariantDAO = new ProductVariantDAOImpl(dataSource);
        CartDAO cartDAO = new CartDAOImpl(dataSource);
        OrderDAO orderDAO = new OrderDAOImpl(dataSource);
        OrderItemDAO orderItemDAO = new OrderItemDAOImpl(dataSource);
        assert orderItemDAO != null;

        this.emailService = new EmailService();
        this.userService = new UserService(userDAO, userTokenDAO, emailService);
        this.catalogService = new CatalogService(productDAO, categoryDAO, sizeDAO, colorDAO);
        this.inventoryService = new InventoryService(productVariantDAO);
        this.cartService = new CartService(cartDAO, productDAO, inventoryService);
        this.orderService = new OrderService(dataSource, orderDAO, cartDAO, productDAO, inventoryService);
    }

    public static ServiceRegistry from(ServletContext context) {
        ServiceRegistry registry = (ServiceRegistry) context.getAttribute(CONTEXT_KEY);
        if (registry == null) {
            throw new IllegalStateException("ServiceRegistry has not been initialized in ServletContext");
        }
        return registry;
    }

    public DataSourceProvider getDataSourceProvider() {
        return dataSourceProvider;
    }

    public EmailService getEmailService() {
        return emailService;
    }

    public UserService getUserService() {
        return userService;
    }

    public CatalogService getCatalogService() {
        return catalogService;
    }

    public InventoryService getInventoryService() {
        return inventoryService;
    }

    public CartService getCartService() {
        return cartService;
    }

    public OrderService getOrderService() {
        return orderService;
    }
}
