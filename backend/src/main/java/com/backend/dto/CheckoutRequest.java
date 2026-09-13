package com.backend.dto;

public record CheckoutRequest(
        String contactEmail,
        String contactPhone,
        Long addressId,
        CheckoutAddressRequest shippingAddress,
        String paymentMethod,
        String paymentIntentId) {
}
