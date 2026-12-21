package com.fashionstore.config;

import com.fashionstore.dao.AddressDAO;
import com.fashionstore.dao.AdminAuditLogDAO;
import com.fashionstore.dao.BackInStockDAO;
import com.fashionstore.dao.CartDAO;
import com.fashionstore.dao.CategoryDAO;
import com.fashionstore.dao.ChatDAO;
import com.fashionstore.dao.ColorDAO;
import com.fashionstore.dao.CouponDAO;
import com.fashionstore.dao.FlashSaleDAO;
import com.fashionstore.dao.NotificationDAO;
import com.fashionstore.dao.OrderDAO;
import com.fashionstore.dao.OrderItemDAO;
import com.fashionstore.dao.ProductDAO;
import com.fashionstore.dao.ProductVariantDAO;
import com.fashionstore.dao.RecentlyViewedDAO;
import com.fashionstore.dao.ReviewDAO;
import com.fashionstore.dao.SizeDAO;
import com.fashionstore.dao.UserDAO;
import com.fashionstore.dao.UserTokenDAO;
import com.fashionstore.dao.WishlistDAO;
import com.fashionstore.dao.impl.AddressDAOImpl;
import com.fashionstore.dao.impl.AdminAuditLogDAOImpl;
import com.fashionstore.dao.impl.BackInStockDAOImpl;
import com.fashionstore.dao.impl.CartDAOImpl;
import com.fashionstore.dao.impl.CategoryDAOImpl;
import com.fashionstore.dao.impl.ChatDAOImpl;
import com.fashionstore.dao.impl.ColorDAOImpl;
import com.fashionstore.dao.impl.CouponDAOImpl;
import com.fashionstore.dao.impl.FlashSaleDAOImpl;
import com.fashionstore.dao.impl.NotificationDAOImpl;
import com.fashionstore.dao.impl.OrderDAOImpl;
import com.fashionstore.dao.impl.OrderItemDAOImpl;
import com.fashionstore.dao.impl.ProductDAOImpl;
import com.fashionstore.dao.impl.ProductVariantDAOImpl;
import com.fashionstore.dao.impl.RecentlyViewedDAOImpl;
import com.fashionstore.dao.impl.ReviewDAOImpl;
import com.fashionstore.dao.impl.SizeDAOImpl;
import com.fashionstore.dao.impl.UserDAOImpl;
import com.fashionstore.dao.impl.UserTokenDAOImpl;
import com.fashionstore.dao.impl.WishlistDAOImpl;
import com.fashionstore.service.AddressService;
import com.fashionstore.service.AdminService;
import com.fashionstore.service.AuditLogService;
import com.fashionstore.service.BackInStockService;
import com.fashionstore.service.CacheService;
import com.fashionstore.service.CartService;
import com.fashionstore.service.CatalogService;
import com.fashionstore.service.ChatService;
import com.fashionstore.service.EmailService;
import com.fashionstore.service.FlashSaleService;
import com.fashionstore.service.InventoryService;
import com.fashionstore.service.InvoicePdfService;
import com.fashionstore.service.MetricsService;
import com.fashionstore.service.NotificationService;
import com.fashionstore.service.OrderService;
import com.fashionstore.service.PaymentService;
import com.fashionstore.service.RecentlyViewedService;
import com.fashionstore.service.ReviewService;
import com.fashionstore.service.SearchSuggestService;
import com.fashionstore.service.UserService;
import com.fashionstore.service.WishlistService;
import com.fashionstore.websocket.InMemoryRealtimeEventService;
import com.fashionstore.websocket.RealtimeEventService;
import com.fashionstore.websocket.RealtimeHub;
import jakarta.servlet.ServletContext;

import javax.sql.DataSource;

/**
 * Dependency wiring container stored on ServletContext at application startup.
 */
public final class ServiceRegistry {

    public static final String CONTEXT_KEY = "com.fashionstore.ServiceRegistry";

    private final DataSourceProvider dataSourceProvider;
    private final RealtimeEventService realtimeEventService;
    private final RealtimeHub realtimeHub;
    private final EmailService emailService;
    private final UserService userService;
    private final CatalogService catalogService;
    private final InventoryService inventoryService;
    private final CartService cartService;
    private final OrderService orderService;
    private final AddressService addressService;
    private final WishlistService wishlistService;
    private final ReviewService reviewService;
    private final RecentlyViewedService recentlyViewedService;
    private final InvoicePdfService invoicePdfService;
    private final PaymentService paymentService;
    private final NotificationService notificationService;
    private final FlashSaleService flashSaleService;
    private final BackInStockService backInStockService;
    private final ChatService chatService;
    private final SearchSuggestService searchSuggestService;
    private final AuditLogService auditLogService;
    private final AdminService adminService;
    private final CacheService cacheService;
    private final MetricsService metricsService;

    public ServiceRegistry(DataSourceProvider dataSourceProvider) {
        this.dataSourceProvider = dataSourceProvider;
        DataSource dataSource = dataSourceProvider.getDataSource();

        this.realtimeEventService = new InMemoryRealtimeEventService();
        this.realtimeHub = new RealtimeHub(realtimeEventService);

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
        AddressDAO addressDAO = new AddressDAOImpl(dataSource);
        CouponDAO couponDAO = new CouponDAOImpl(dataSource);
        WishlistDAO wishlistDAO = new WishlistDAOImpl(dataSource);
        ReviewDAO reviewDAO = new ReviewDAOImpl(dataSource);
        RecentlyViewedDAO recentlyViewedDAO = new RecentlyViewedDAOImpl(dataSource);
        NotificationDAO notificationDAO = new NotificationDAOImpl(dataSource);
        FlashSaleDAO flashSaleDAO = new FlashSaleDAOImpl(dataSource);
        ChatDAO chatDAO = new ChatDAOImpl(dataSource);
        BackInStockDAO backInStockDAO = new BackInStockDAOImpl(dataSource);
        AdminAuditLogDAO adminAuditLogDAO = new AdminAuditLogDAOImpl(dataSource);
        assert orderItemDAO != null;

        this.cacheService = new CacheService();
        this.emailService = new EmailService();
        this.notificationService = new NotificationService(notificationDAO, realtimeEventService);
        this.backInStockService = new BackInStockService(
                backInStockDAO, productVariantDAO, productDAO, notificationService, emailService);
        this.userService = new UserService(userDAO, userTokenDAO, emailService);
        this.catalogService = new CatalogService(productDAO, categoryDAO, sizeDAO, colorDAO, cacheService);
        this.inventoryService = new InventoryService(
                productVariantDAO, cartDAO, backInStockService, realtimeEventService);
        this.cartService = new CartService(cartDAO, productDAO, inventoryService, realtimeEventService);
        this.orderService = new OrderService(
                dataSource, orderDAO, cartDAO, productDAO, productVariantDAO,
                addressDAO, couponDAO, userDAO, flashSaleDAO,
                notificationService, backInStockService, realtimeEventService);
        this.addressService = new AddressService(addressDAO);
        this.wishlistService = new WishlistService(wishlistDAO, productDAO);
        this.reviewService = new ReviewService(reviewDAO, orderDAO, cacheService);
        this.recentlyViewedService = new RecentlyViewedService(recentlyViewedDAO);
        this.invoicePdfService = new InvoicePdfService();
        this.paymentService = new PaymentService(dataSource, orderDAO, notificationService, realtimeEventService);
        this.flashSaleService = new FlashSaleService(
                flashSaleDAO, productDAO, wishlistDAO, notificationService, realtimeEventService);
        this.chatService = new ChatService(chatDAO, realtimeEventService);
        this.searchSuggestService = new SearchSuggestService(productDAO, flashSaleDAO);
        this.auditLogService = new AuditLogService(adminAuditLogDAO);
        this.adminService = new AdminService(
                productDAO, productVariantDAO, categoryDAO, sizeDAO, colorDAO, couponDAO,
                userDAO, orderDAO, inventoryService, auditLogService, cacheService);
        this.metricsService = new MetricsService(dataSourceProvider, realtimeHub);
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

    public RealtimeEventService getRealtimeEventService() {
        return realtimeEventService;
    }

    public RealtimeHub getRealtimeHub() {
        return realtimeHub;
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

    public AddressService getAddressService() {
        return addressService;
    }

    public WishlistService getWishlistService() {
        return wishlistService;
    }

    public ReviewService getReviewService() {
        return reviewService;
    }

    public RecentlyViewedService getRecentlyViewedService() {
        return recentlyViewedService;
    }

    public InvoicePdfService getInvoicePdfService() {
        return invoicePdfService;
    }

    public PaymentService getPaymentService() {
        return paymentService;
    }

    public NotificationService getNotificationService() {
        return notificationService;
    }

    public FlashSaleService getFlashSaleService() {
        return flashSaleService;
    }

    public BackInStockService getBackInStockService() {
        return backInStockService;
    }

    public ChatService getChatService() {
        return chatService;
    }

    public SearchSuggestService getSearchSuggestService() {
        return searchSuggestService;
    }

    public AuditLogService getAuditLogService() {
        return auditLogService;
    }

    public AdminService getAdminService() {
        return adminService;
    }

    public CacheService getCacheService() {
        return cacheService;
    }

    public MetricsService getMetricsService() {
        return metricsService;
    }
}
