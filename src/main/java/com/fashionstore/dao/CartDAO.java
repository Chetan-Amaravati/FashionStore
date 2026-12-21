package com.fashionstore.dao;

import com.fashionstore.model.Cart;

import java.sql.Connection;
import java.util.List;

public interface CartDAO {

    List<Cart> getCartByUser(int userId);

    List<Cart> getCartByUserInTransaction(Connection conn, int userId);

    boolean addToCart(int userId, int productId, int quantity);

    boolean addVariantToCart(int userId, int productId, int variantId, int quantity);

    boolean removeFromCart(int cartId);

    boolean removeFromCart(int userId, int cartId);

    Cart getCartItem(int userId, int productId);

    Cart getCartItemByVariant(int userId, int variantId);

    boolean updateCartQuantity(int cartId, int quantity);

    boolean clearCart(int userId);

    boolean clearCartInTransaction(Connection conn, int userId);

    boolean itemExistsInCart(int userId, int productId);

    List<Integer> findUserIdsHoldingVariant(int variantId);

    List<Integer> findUserIdsHoldingProduct(int productId);
}
