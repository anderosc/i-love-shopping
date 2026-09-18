package com.backend.dto;

public record CheckoutRequest(
        String contactEmail,
        String contactPhone,
        Long addressId,
        CheckoutAddressRequest shippingAddress,
        java.util.UUID shippingMethodId,
        String paymentMethod,
        String paymentIntentId) {
}
