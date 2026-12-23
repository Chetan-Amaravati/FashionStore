package com.fashionstore.service;

import com.fashionstore.dao.ProductDAO;
import com.fashionstore.dao.WishlistDAO;
import com.fashionstore.exception.NotFoundException;
import com.fashionstore.model.Product;
import com.fashionstore.model.WishlistItem;

import java.util.List;
import java.util.Objects;

/**
 * Manages customer wishlists.
 */
public class WishlistService {

    private final WishlistDAO wishlistDAO;
    private final ProductDAO productDAO;

    public WishlistService(WishlistDAO wishlistDAO, ProductDAO productDAO) {
        this.wishlistDAO = Objects.requireNonNull(wishlistDAO, "wishlistDAO must not be null");
        this.productDAO = Objects.requireNonNull(productDAO, "productDAO must not be null");
    }

    public List<WishlistItem> getWishlist(int userId) {
        return wishlistDAO.getWishlistByUser(userId);
    }

    public java.util.Set<Integer> getWishlistProductIds(int userId) {
        return wishlistDAO.getWishlistProductIdsByUser(userId);
    }

    public boolean isInWishlist(int userId, int productId) {
        return wishlistDAO.isInWishlist(userId, productId);
    }

    public boolean toggle(int userId, int productId) {
        Product product = productDAO.getProductById(productId);
        if (product == null) {
            throw new NotFoundException("Product not found");
        }
        return wishlistDAO.toggleWishlist(userId, productId, product.getPrice());
    }

    public boolean remove(int userId, int productId) {
        return wishlistDAO.removeFromWishlist(userId, productId);
    }
}
