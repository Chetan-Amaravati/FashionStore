package com.fashionstore.dto;

/**
 * Server-computed pricing breakdown for checkout and cart summaries.
 */
public record CheckoutSummary(
        double subtotal,
        double discount,
        double tax,
        double shipping,
        double total,
        String appliedCoupon,
        String couponMessage
) {
}
