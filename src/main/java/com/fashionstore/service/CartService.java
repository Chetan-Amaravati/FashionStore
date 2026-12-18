package com.fashionstore.service;

import com.fashionstore.dao.CartDAO;
import com.fashionstore.dao.ProductDAO;
import com.fashionstore.exception.ConflictException;
import com.fashionstore.exception.NotFoundException;
import com.fashionstore.exception.ValidationException;
import com.fashionstore.model.Cart;
import com.fashionstore.model.Product;

import java.util.List;
import java.util.Objects;

/**
 * Business logic for shopping cart management.
 */
public class CartService {

    private static final int MAX_LINE_QUANTITY = 20;

    private final CartDAO cartDAO;
    private final ProductDAO productDAO;
    private final InventoryService inventoryService;

    public CartService(CartDAO cartDAO, ProductDAO productDAO, InventoryService inventoryService) {
        this.cartDAO = Objects.requireNonNull(cartDAO, "cartDAO must not be null");
        this.productDAO = Objects.requireNonNull(productDAO, "productDAO must not be null");
        this.inventoryService = Objects.requireNonNull(inventoryService, "inventoryService must not be null");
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
        if (quantity <= 0 || quantity > MAX_LINE_QUANTITY) {
            throw new ValidationException("Quantity must be between 1 and " + MAX_LINE_QUANTITY);
        }
        Product product = productDAO.getProductById(productId);
        if (product == null) {
            throw new NotFoundException("Product not found");
        }

        Cart existing = cartDAO.getCartItem(userId, productId);
        int targetQuantity = existing != null ? existing.getQuantity() + quantity : quantity;
        if (targetQuantity > MAX_LINE_QUANTITY) {
            throw new ValidationException("Cannot hold more than " + MAX_LINE_QUANTITY + " units of one item");
        }
        if (!inventoryService.hasAvailableStock(productId, targetQuantity)) {
            throw new ConflictException("Requested quantity exceeds available stock for " + product.getName());
        }

        if (existing != null) {
            cartDAO.updateCartQuantity(existing.getCartId(), targetQuantity);
        } else {
            cartDAO.addToCart(userId, productId, quantity);
        }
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

        if (!inventoryService.hasAvailableStock(target.getProductId(), quantity)) {
            throw new ConflictException("Insufficient stock for " + target.getProductName());
        }
        cartDAO.updateCartQuantity(cartId, quantity);
    }

    public boolean removeFromCart(int userId, int cartId) {
        return cartDAO.removeFromCart(userId, cartId);
    }

    public boolean clearCart(int userId) {
        return cartDAO.clearCart(userId);
    }
}
