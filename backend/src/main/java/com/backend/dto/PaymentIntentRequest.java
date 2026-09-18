package com.backend.dto;

import java.util.UUID;

public record PaymentIntentRequest(UUID shippingMethodId) {
}
