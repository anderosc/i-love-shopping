package com.backend.dto;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

import com.backend.entity.Order;

public record AdminOrderSummaryResponse(
        Long id,
        String orderNumber,
        String userEmail,
        String status,
        String currency,
        BigDecimal total,
        LocalDate estimatedDeliveryFrom,
        LocalDate estimatedDeliveryTo,
        LocalDateTime createdAt,
        LocalDateTime placedAt,
        LocalDateTime cancelledAt) {

    public static AdminOrderSummaryResponse from(Order order) {
        return new AdminOrderSummaryResponse(
                order.getId(),
                order.getOrderNumber(),
                order.getUser().getEmail(),
                order.getStatus().name(),
                order.getCurrency(),
                order.getTotal(),
                order.getEstimatedDeliveryFrom(),
                order.getEstimatedDeliveryTo(),
                order.getCreatedAt(),
                order.getPlacedAt(),
                order.getCancelledAt());
    }
}