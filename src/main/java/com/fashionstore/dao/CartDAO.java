package com.fashionstore.dao;

import java.sql.Connection;
import java.util.List;

import com.fashionstore.model.Cart;

public interface CartDAO {

    List<Cart> getCartByUser(int userId);

    boolean addToCart(int userId, int productId, int quantity);

    boolean removeFromCart(int cartId);

    boolean removeFromCart(int userId, int cartId);

    Cart getCartItem(int userId, int productId);

    boolean updateCartQuantity(int cartId, int quantity);

    boolean clearCart(int userId);

    boolean clearCartInTransaction(Connection conn, int userId);

    boolean itemExistsInCart(int userId, int productId);
}
