package com.backend.dto;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.UUID;

import com.backend.entity.DeliveryOption;

public record DeliveryOptionResponse(
        UUID id,
        String name,
        String description,
        BigDecimal price,
        Integer estimatedDaysMin,
        Integer estimatedDaysMax,
        boolean active,
        LocalDateTime createdAt,
        LocalDateTime updatedAt) {

    public static DeliveryOptionResponse from(DeliveryOption option) {
        return new DeliveryOptionResponse(
                option.getId(),
                option.getName(),
                option.getDescription(),
                option.getPrice(),
                option.getEstimatedDaysMin(),
                option.getEstimatedDaysMax(),
                option.isActive(),
                option.getCreatedAt(),
                option.getUpdatedAt());
    }
}