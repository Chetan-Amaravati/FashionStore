package com.fashionstore.service;

import com.fashionstore.dao.FlashSaleDAO;
import com.fashionstore.dao.ProductDAO;
import com.fashionstore.dao.WishlistDAO;
import com.fashionstore.exception.ValidationException;
import com.fashionstore.model.FlashSale;
import com.fashionstore.model.Product;
import com.fashionstore.websocket.RealtimeEvent;
import com.fashionstore.websocket.RealtimeEventService;

import java.sql.Timestamp;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;

/**
 * Manages server-synchronized flash sales and broadcasts live price/timer updates.
 */
public class FlashSaleService {

    private final FlashSaleDAO flashSaleDAO;
    private final ProductDAO productDAO;
    private final WishlistDAO wishlistDAO;
    private final NotificationService notificationService;
    private final RealtimeEventService eventService;

    public FlashSaleService(FlashSaleDAO flashSaleDAO,
                            ProductDAO productDAO,
                            WishlistDAO wishlistDAO,
                            NotificationService notificationService,
                            RealtimeEventService eventService) {
        this.flashSaleDAO = Objects.requireNonNull(flashSaleDAO);
        this.productDAO = Objects.requireNonNull(productDAO);
        this.wishlistDAO = Objects.requireNonNull(wishlistDAO);
        this.notificationService = Objects.requireNonNull(notificationService);
        this.eventService = Objects.requireNonNull(eventService);
    }

    public List<FlashSale> getActiveSales() {
        return flashSaleDAO.getActiveFlashSales();
    }

    public Optional<FlashSale> getActiveSaleForProduct(int productId) {
        return flashSaleDAO.getActiveFlashSaleForProduct(productId);
    }

    public FlashSale startFlashSale(String title, Integer productId, double discountPercent, int durationMinutes) {
        if (title == null || title.isBlank()) {
            throw new ValidationException("Flash sale title is required");
        }
        if (discountPercent <= 0 || discountPercent > 80) {
            throw new ValidationException("Discount percent must be between 1 and 80");
        }
        if (durationMinutes < 1 || durationMinutes > 10_080) {
            throw new ValidationException("Duration must be between 1 minute and 7 days");
        }

        Product product = null;
        if (productId != null && productId > 0) {
            product = productDAO.getProductById(productId);
            if (product == null) {
                throw new ValidationException("Selected product does not exist");
            }
        }

        Instant now = Instant.now().truncatedTo(ChronoUnit.SECONDS);
        FlashSale sale = new FlashSale();
        sale.setTitle(title.trim());
        sale.setProductId(product != null ? product.getProductId() : null);
        sale.setDiscountPercent(discountPercent);
        sale.setStartsAt(Timestamp.from(now));
        sale.setEndsAt(Timestamp.from(now.plus(durationMinutes, ChronoUnit.MINUTES)));
        sale.setActive(true);

        FlashSale created = flashSaleDAO.create(sale);
        if (product != null) {
            created.setProductName(product.getName());
            created.setProductSlug(product.getSlug());
            created.setOriginalPrice(product.getPrice());
            created.setSalePrice(Math.round(product.getPrice() * (1.0 - discountPercent / 100.0) * 100.0) / 100.0);

            for (Integer userId : wishlistDAO.findUserIdsWishlistingProduct(product.getProductId())) {
                notificationService.notifyUser(
                        userId,
                        "FLASH_SALE",
                        "Flash Sale Started: " + product.getName(),
                        String.format("Save %.0f%% on %s — now ₹%.2f!", discountPercent, product.getName(), created.getSalePrice()),
                        product.getSeoPath()
                );
            }
        }

        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("action", "STARTED");
        payload.put("flashSale", created);
        payload.put("serverTimeMs", System.currentTimeMillis());
        eventService.publish(RealtimeEvent.of("FLASH_SALE", "global", payload));
        return created;
    }

    public void endFlashSale(int flashSaleId) {
        if (flashSaleDAO.deactivate(flashSaleId)) {
            eventService.publish(RealtimeEvent.of("FLASH_SALE", "global", Map.of(
                    "action", "ENDED",
                    "flashSaleId", flashSaleId,
                    "serverTimeMs", System.currentTimeMillis()
            )));
        }
    }
}
