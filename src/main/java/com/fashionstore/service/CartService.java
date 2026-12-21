package com.fashionstore.service;

import com.fashionstore.dao.CartDAO;
import com.fashionstore.dao.ProductDAO;
import com.fashionstore.exception.ConflictException;
import com.fashionstore.exception.NotFoundException;
import com.fashionstore.exception.ValidationException;
import com.fashionstore.model.Cart;
import com.fashionstore.model.Product;
import com.fashionstore.model.ProductVariant;
import com.fashionstore.websocket.RealtimeEvent;
import com.fashionstore.websocket.RealtimeEventService;

import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * Business logic for variant-aware shopping cart management and cross-tab real-time sync.
 */
public class CartService {

    private static final int MAX_LINE_QUANTITY = 20;

    private final CartDAO cartDAO;
    private final ProductDAO productDAO;
    private final InventoryService inventoryService;
    private final RealtimeEventService eventService;

    public CartService(CartDAO cartDAO, ProductDAO productDAO, InventoryService inventoryService) {
        this(cartDAO, productDAO, inventoryService, null);
    }

    public CartService(CartDAO cartDAO,
                       ProductDAO productDAO,
                       InventoryService inventoryService,
                       RealtimeEventService eventService) {
        this.cartDAO = Objects.requireNonNull(cartDAO, "cartDAO must not be null");
        this.productDAO = Objects.requireNonNull(productDAO, "productDAO must not be null");
        this.inventoryService = Objects.requireNonNull(inventoryService, "inventoryService must not be null");
        this.eventService = eventService;
    }

    public List<Cart> getCartItems(int userId) {
        return cartDAO.getCartByUser(userId);
    }

    public int getTotalItemCount(int userId) {
        return cartDAO.getCartByUser(userId).stream()
                .mapToInt(Cart::getQuantity)
                .sum();
    }

    public void addToCart(int userId, int productId, int quantity) {
        addVariantToCart(userId, productId, null, quantity);
    }

    public void addVariantToCart(int userId, Integer productId, Integer variantId, int quantity) {
        if (quantity <= 0 || quantity > MAX_LINE_QUANTITY) {
            throw new ValidationException("Quantity must be between 1 and " + MAX_LINE_QUANTITY);
        }

        ProductVariant variant;
        if (variantId != null && variantId > 0) {
            variant = inventoryService.getVariantById(variantId);
            if (variant == null) {
                throw new NotFoundException("Selected product variant was not found");
            }
        } else if (productId != null && productId > 0) {
            Product product = productDAO.getProductById(productId);
            if (product == null) {
                throw new NotFoundException("Product not found");
            }
            variant = inventoryService.getDefaultAvailableVariant(productId);
            if (variant == null) {
                throw new ConflictException(product.getName() + " is currently out of stock");
            }
        } else {
            throw new ValidationException("Product or variant selection is required");
        }

        Product product = productDAO.getProductById(variant.getProductId());
        if (product == null || !product.isActive()) {
            throw new NotFoundException("Product is no longer available");
        }

        Cart existing = cartDAO.getCartItemByVariant(userId, variant.getVariantId());
        int targetQuantity = existing != null ? existing.getQuantity() + quantity : quantity;
        if (targetQuantity > MAX_LINE_QUANTITY) {
            throw new ValidationException("Cannot hold more than " + MAX_LINE_QUANTITY + " units of one variant");
        }
        if (variant.getStockQuantity() < targetQuantity) {
            throw new ConflictException("Only " + variant.getStockQuantity() + " unit(s) available for "
                    + product.getName() + " (" + variant.getSizeName() + " / " + variant.getColorName() + ")");
        }

        if (existing != null) {
            cartDAO.updateCartQuantity(existing.getCartId(), targetQuantity);
        } else {
            cartDAO.addVariantToCart(userId, variant.getProductId(), variant.getVariantId(), quantity);
        }
        publishCartSync(userId);
    }

    public void updateQuantity(int userId, int cartId, int quantity) {
        if (quantity <= 0) {
            removeFromCart(userId, cartId);
            return;
        }
        if (quantity > MAX_LINE_QUANTITY) {
            throw new ValidationException("Quantity must be at most " + MAX_LINE_QUANTITY);
        }
        List<Cart> items = cartDAO.getCartByUser(userId);
        Cart target = items.stream()
                .filter(c -> c.getCartId() == cartId)
                .findFirst()
                .orElseThrow(() -> new NotFoundException("Cart item not found"));

        ProductVariant variant = inventoryService.getVariantById(target.getVariantId());
        if (variant == null || variant.getStockQuantity() < quantity) {
            int available = variant != null ? variant.getStockQuantity() : 0;
            throw new ConflictException("Only " + available + " unit(s) left in stock for " + target.getProductName());
        }
        cartDAO.updateCartQuantity(cartId, quantity);
        publishCartSync(userId);
    }

    public boolean removeFromCart(int userId, int cartId) {
        boolean removed = cartDAO.removeFromCart(userId, cartId);
        if (removed) {
            publishCartSync(userId);
        }
        return removed;
    }

    public boolean clearCart(int userId) {
        boolean cleared = cartDAO.clearCart(userId);
        if (cleared) {
            publishCartSync(userId);
        }
        return cleared;
    }

    private void publishCartSync(int userId) {
        if (eventService == null) {
            return;
        }
        int itemCount = getTotalItemCount(userId);
        eventService.publish(RealtimeEvent.of("CART_SYNC", "user:" + userId, Map.of(
                "reason", "CART_UPDATED",
                "itemCount", itemCount
        )));
    }
}
