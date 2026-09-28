package com.backend.dto;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

import com.backend.entity.Order;
import com.backend.entity.OrderStatusHistory;

public record AdminOrderSummaryResponse(
        Long id,
        String orderNumber,
        String userEmail,
        String status,
        String currency,
        BigDecimal total,
        LocalDate estimatedDeliveryFrom,
        LocalDate estimatedDeliveryTo,
        List<OrderStatusHistoryResponse> statusHistory,
        LocalDateTime createdAt,
        LocalDateTime placedAt,
        LocalDateTime cancelledAt) {

    public static AdminOrderSummaryResponse from(Order order, List<OrderStatusHistory> statusHistory) {
        return new AdminOrderSummaryResponse(
                order.getId(),
                order.getOrderNumber(),
                order.getUser().getEmail(),
                order.getStatus().name(),
                order.getCurrency(),
                order.getTotal(),
                order.getEstimatedDeliveryFrom(),
                order.getEstimatedDeliveryTo(),
                statusHistory.stream().map(OrderStatusHistoryResponse::from).toList(),
                order.getCreatedAt(),
                order.getPlacedAt(),
                order.getCancelledAt());
    }
}