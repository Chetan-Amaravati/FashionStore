package com.fashionstore.dao;

import com.fashionstore.model.BackInStockSubscription;

import java.util.List;

public interface BackInStockDAO {

    void subscribe(Integer userId, String email, int variantId);

    List<BackInStockSubscription> findPendingByVariant(int variantId);

    void markNotified(List<Long> subscriptionIds);
}
