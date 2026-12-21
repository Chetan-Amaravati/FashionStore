package com.fashionstore.service;

import com.fashionstore.dao.BackInStockDAO;
import com.fashionstore.dao.ChatDAO;
import com.fashionstore.dao.FlashSaleDAO;
import com.fashionstore.dao.NotificationDAO;
import com.fashionstore.dao.ProductDAO;
import com.fashionstore.dao.ProductVariantDAO;
import com.fashionstore.dao.WishlistDAO;
import com.fashionstore.exception.UnauthorizedException;
import com.fashionstore.exception.ValidationException;
import com.fashionstore.model.BackInStockSubscription;
import com.fashionstore.model.ChatConversation;
import com.fashionstore.model.ChatMessage;
import com.fashionstore.model.FlashSale;
import com.fashionstore.model.Notification;
import com.fashionstore.model.Product;
import com.fashionstore.model.ProductVariant;
import com.fashionstore.model.User;
import com.fashionstore.websocket.InMemoryRealtimeEventService;
import com.fashionstore.websocket.RealtimeEvent;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class RealtimeServicesTest {

    private InMemoryRealtimeEventService eventBus;
    private List<RealtimeEvent> captured;

    @Mock private NotificationDAO notificationDAO;
    @Mock private FlashSaleDAO flashSaleDAO;
    @Mock private ProductDAO productDAO;
    @Mock private WishlistDAO wishlistDAO;
    @Mock private ChatDAO chatDAO;
    @Mock private BackInStockDAO backInStockDAO;
    @Mock private ProductVariantDAO variantDAO;
    @Mock private EmailService emailService;

    @BeforeEach
    void setUp() {
        eventBus = new InMemoryRealtimeEventService();
        captured = new ArrayList<>();
        eventBus.subscribe(captured::add);
    }

    @Test
    void notificationServicePersistsAndPublishesToUserChannel() {
        when(notificationDAO.create(any(Notification.class))).thenAnswer(inv -> {
            Notification n = inv.getArgument(0);
            n.setNotificationId(99L);
            return n;
        });
        when(notificationDAO.countUnread(7)).thenReturn(3);

        NotificationService svc = new NotificationService(notificationDAO, eventBus);
        Notification saved = svc.notifyUser(7, "ORDER_UPDATE", "Shipped", "On the way", "/orders/5");

        assertEquals(99L, saved.getNotificationId());
        assertEquals(1, captured.size());
        assertEquals("NOTIFICATION", captured.get(0).type());
        assertEquals("user:7", captured.get(0).channel());
        assertEquals(3, captured.get(0).payload().get("unreadCount"));
    }

    @Test
    void flashSaleServiceCalculatesDiscountAndNotifiesWishlistedUsers() {
        Product product = new Product();
        product.setProductId(11);
        product.setName("Velvet Blazer");
        product.setSlug("velvet-blazer");
        product.setPrice(2000.0);

        when(productDAO.getProductById(11)).thenReturn(product);
        when(wishlistDAO.findUserIdsWishlistingProduct(11)).thenReturn(List.of(5));
        when(flashSaleDAO.create(any(FlashSale.class))).thenAnswer(inv -> {
            FlashSale f = inv.getArgument(0);
            f.setFlashSaleId(4);
            return f;
        });
        when(notificationDAO.create(any(Notification.class))).thenAnswer(inv -> inv.getArgument(0));
        when(notificationDAO.countUnread(5)).thenReturn(1);

        NotificationService notifSvc = new NotificationService(notificationDAO, eventBus);
        FlashSaleService flashSvc = new FlashSaleService(flashSaleDAO, productDAO, wishlistDAO, notifSvc, eventBus);

        FlashSale created = flashSvc.startFlashSale("Night Drop", 11, 25.0, 60);

        assertEquals(1500.0, created.getSalePrice(), 0.01);
        assertTrue(captured.stream().anyMatch(e -> "NOTIFICATION".equals(e.type()) && "user:5".equals(e.channel())));
        assertTrue(captured.stream().anyMatch(e -> "FLASH_SALE".equals(e.type()) && "global".equals(e.channel())));
    }

    @Test
    void chatServiceEnforcesConversationOwnershipAndBroadcasts() {
        ChatConversation conv = new ChatConversation();
        conv.setConversationId(10);
        conv.setCustomerId(21);
        conv.setCustomerName("Asha");

        when(chatDAO.findById(10)).thenReturn(Optional.of(conv));
        when(chatDAO.addMessage(any(ChatMessage.class))).thenAnswer(inv -> {
            ChatMessage m = inv.getArgument(0);
            m.setMessageId(55L);
            return m;
        });

        ChatService chatSvc = new ChatService(chatDAO, eventBus);
        User owner = new User();
        owner.setUserId(21);
        owner.setName("Asha");
        owner.setRole("CUSTOMER");

        User stranger = new User();
        stranger.setUserId(99);
        stranger.setName("Mallory");
        stranger.setRole("CUSTOMER");

        assertThrows(UnauthorizedException.class, () -> chatSvc.sendMessage(10, stranger, "sess-x", "hi"));

        ChatMessage saved = chatSvc.sendMessage(10, owner, "sess-a", "Do you have size M?");
        assertEquals(55L, saved.getMessageId());
        assertTrue(captured.stream().anyMatch(e -> "CHAT_MESSAGE".equals(e.type()) && "chat:10".equals(e.channel())));
        assertTrue(captured.stream().anyMatch(e -> "CHAT_MESSAGE".equals(e.type()) && "admin".equals(e.channel())));

        chatSvc.markRead(10, owner, "sess-a");
        chatSvc.broadcastTyping(10, owner, "sess-a", true);
        assertTrue(captured.stream().anyMatch(e -> "CHAT_READ".equals(e.type())));
        assertTrue(captured.stream().anyMatch(e -> "CHAT_TYPING".equals(e.type())));
    }

    @Test
    void backInStockTriggersOnlyOnZeroToPositiveTransition() {
        BackInStockSubscription sub = new BackInStockSubscription();
        sub.setSubscriptionId(12L);
        sub.setUserId(3);
        sub.setEmail("buyer@fashionstore.com");
        sub.setVariantId(44);

        ProductVariant variant = new ProductVariant(44, 11, 2, 1, 5);
        variant.setSizeName("M");
        variant.setColorName("Black");

        Product product = new Product();
        product.setProductId(11);
        product.setName("Linen Shirt");
        product.setSlug("linen-shirt");

        when(backInStockDAO.findPendingByVariant(44)).thenReturn(List.of(sub));
        when(variantDAO.getVariantById(44)).thenReturn(variant);
        when(productDAO.getProductById(11)).thenReturn(product);
        when(notificationDAO.create(any(Notification.class))).thenAnswer(inv -> inv.getArgument(0));

        NotificationService notifSvc = new NotificationService(notificationDAO, eventBus);
        BackInStockService bisSvc = new BackInStockService(backInStockDAO, variantDAO, productDAO, notifSvc, emailService);

        bisSvc.notifySubscribersIfRestocked(44, 3, 5);
        verify(backInStockDAO, never()).markNotified(anyList());

        bisSvc.notifySubscribersIfRestocked(44, 0, 5);
        verify(backInStockDAO).markNotified(List.of(12L));
        verify(emailService).sendBackInStockAlert(eq("buyer@fashionstore.com"), eq("Linen Shirt"), eq("M / Black"), anyString());
    }

    @Test
    void searchSuggestRequiresMinimumQueryLengthAndAppliesDiscount() {
        Product p = new Product();
        p.setProductId(11);
        p.setName("Silk Dress");
        p.setSlug("silk-dress");
        p.setCategoryName("Women");
        p.setPrice(1000.0);
        p.setTotalStock(4);

        FlashSale fs = new FlashSale();
        fs.setProductId(11);
        fs.setDiscountPercent(20.0);

        when(flashSaleDAO.getActiveFlashSales()).thenReturn(List.of(fs));
        when(productDAO.suggestProducts("silk", 8)).thenReturn(List.of(p));

        SearchSuggestService svc = new SearchSuggestService(productDAO, flashSaleDAO);
        assertTrue(svc.suggest("s").isEmpty());

        List<Map<String, Object>> out = svc.suggest("silk");
        assertEquals(1, out.size());
        assertEquals(800.0, (Double) out.get(0).get("price"), 0.01);
    }

    @Test
    void backInStockValidatesEmailInput() {
        NotificationService notifSvc = new NotificationService(notificationDAO, eventBus);
        BackInStockService bisSvc = new BackInStockService(backInStockDAO, variantDAO, productDAO, notifSvc, emailService);
        assertThrows(ValidationException.class, () -> bisSvc.subscribe(1, "not-an-email", 44));
    }
}
