package com.fashionstore.service;

import com.fashionstore.dao.CartDAO;
import com.fashionstore.dao.ProductVariantDAO;
import com.fashionstore.exception.ConflictException;
import com.fashionstore.exception.NotFoundException;
import com.fashionstore.model.ProductVariant;
import com.fashionstore.websocket.RealtimeEvent;
import com.fashionstore.websocket.RealtimeEventService;

import java.sql.Connection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * Manages product variants, stock validation, and real-time stock change broadcasting.
 */
public class InventoryService {

    private final ProductVariantDAO variantDAO;
    private final CartDAO cartDAO;
    private final BackInStockService backInStockService;
    private final RealtimeEventService eventService;

    public InventoryService(ProductVariantDAO variantDAO) {
        this(variantDAO, null, null, null);
    }

    public InventoryService(ProductVariantDAO variantDAO,
                            CartDAO cartDAO,
                            BackInStockService backInStockService,
                            RealtimeEventService eventService) {
        this.variantDAO = Objects.requireNonNull(variantDAO, "variantDAO must not be null");
        this.cartDAO = cartDAO;
        this.backInStockService = backInStockService;
        this.eventService = eventService;
    }

    public List<ProductVariant> getVariantsByProduct(int productId) {
        return variantDAO.getVariantsByProduct(productId);
    }

    public ProductVariant getVariantById(int variantId) {
        return variantDAO.getVariantById(variantId);
    }

    public ProductVariant getDefaultAvailableVariant(int productId) {
        return variantDAO.getDefaultAvailableVariant(productId);
    }

    public int getTotalStockForProduct(int productId) {
        return variantDAO.getTotalStockForProduct(productId);
    }

    public boolean hasAvailableStock(int productId, int requestedQuantity) {
        return variantDAO.getTotalStockForProduct(productId) >= requestedQuantity;
    }

    public void decrementStock(Connection conn, int variantId, int quantity) {
        boolean updated = variantDAO.decrementStockInTransaction(conn, variantId, quantity);
        if (!updated) {
            throw new ConflictException("Insufficient stock for variant " + variantId);
        }
    }

    public int countLowStockVariants(int threshold) {
        return variantDAO.countLowStockVariants(threshold);
    }

    public List<ProductVariant> getLowStockVariants(int threshold, int limit) {
        return variantDAO.getLowStockVariants(threshold, limit);
    }

    public ProductVariant updateVariantStockByAdmin(int variantId, int newQuantity) {
        ProductVariant existing = variantDAO.getVariantById(variantId);
        if (existing == null) {
            throw new NotFoundException("Variant not found");
        }
        int prevStock = existing.getStockQuantity();
        int clamped = Math.max(0, newQuantity);
        variantDAO.setStockQuantity(variantId, clamped);
        ProductVariant updated = variantDAO.getVariantById(variantId);

        publishStockChange(existing.getProductId(), variantId, clamped);

        if (prevStock == 0 && clamped > 0 && backInStockService != null) {
            backInStockService.notifySubscribersIfRestocked(variantId, prevStock, clamped);
        }
        if (cartDAO != null && eventService != null) {
            for (Integer userId : cartDAO.findUserIdsHoldingVariant(variantId)) {
                String warning = clamped == 0
                        ? "An item in your bag (" + existing.getSizeName() + "/" + existing.getColorName() + ") just went out of stock."
                        : null;
                Map<String, Object> syncPayload = new LinkedHashMap<>();
                syncPayload.put("reason", "STOCK_CHANGED");
                syncPayload.put("variantId", variantId);
                syncPayload.put("availableStock", clamped);
                if (warning != null) {
                    syncPayload.put("warning", warning);
                }
                eventService.publish(RealtimeEvent.of("CART_SYNC", "user:" + userId, syncPayload));
            }
        }
        if (eventService != null) {
            eventService.publish(RealtimeEvent.of("ADMIN_STOCK_UPDATE", "admin", Map.of(
                    "variantId", variantId,
                    "productId", existing.getProductId(),
                    "stockQuantity", clamped,
                    "lowStockCount", variantDAO.countLowStockVariants(5)
            )));
        }
        return updated;
    }

    public void publishStockChange(int productId, int variantId, int newStock) {
        if (eventService == null) {
            return;
        }
        int totalStock = variantDAO.getTotalStockForProduct(productId);
        Map<String, Object> payload = Map.of(
                "productId", productId,
                "variantId", variantId,
                "stockQuantity", newStock,
                "totalStock", totalStock
        );
        eventService.publish(RealtimeEvent.of("STOCK_UPDATE", "product:" + productId, payload));
        eventService.publish(RealtimeEvent.of("STOCK_UPDATE", "global", payload));
    }
}
