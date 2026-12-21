package com.fashionstore.dto;

/**
 * Validated checkout payload submitted by the customer.
 */
public record CheckoutRequest(
        Integer addressId,
        String recipientName,
        String phone,
        String shippingAddress,
        String shippingMethod,
        String paymentMethod,
        String couponCode,
        String idempotencyKey
) {
}
