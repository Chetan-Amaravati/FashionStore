package com.fashionstore.dao;

import com.fashionstore.model.WishlistItem;

import java.util.List;

public interface WishlistDAO {

    List<WishlistItem> getWishlistByUser(int userId);

    boolean isInWishlist(int userId, int productId);

    boolean toggleWishlist(int userId, int productId, double currentPrice);

    boolean removeFromWishlist(int userId, int productId);

    List<Integer> findUserIdsWishlistingProduct(int productId);
}
