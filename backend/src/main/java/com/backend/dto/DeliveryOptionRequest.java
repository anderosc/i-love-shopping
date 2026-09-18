package com.backend.dto;

import java.math.BigDecimal;

public record DeliveryOptionRequest(
        String name,
        String description,
        BigDecimal price,
        Integer estimatedDaysMin,
        Integer estimatedDaysMax,
        Boolean active) {
}