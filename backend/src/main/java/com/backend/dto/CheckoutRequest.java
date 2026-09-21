package com.backend.dto;

import java.util.UUID;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;

public record CheckoutRequest(
        @NotBlank(message = "Contact email is required.")
        @Email(message = "Contact email must be valid.")
        String contactEmail,
        @NotBlank(message = "Contact phone is required.")
        @Pattern(regexp = "^\\+[1-9]\\d{7,14}$", message = "Contact phone must be a valid international phone number.")
        String contactPhone,
        Long addressId,
        @Valid
        CheckoutAddressRequest shippingAddress,
        @NotNull(message = "A delivery option must be selected.")
        UUID shippingMethodId,
        @NotBlank(message = "Payment method is required.")
        String paymentMethod,
        String paymentIntentId) {
}
