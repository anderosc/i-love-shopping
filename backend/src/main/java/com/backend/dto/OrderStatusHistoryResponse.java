package com.backend.dto;

import java.time.LocalDateTime;

import com.backend.entity.OrderStatusHistory;

public record OrderStatusHistoryResponse(
        String status,
        String note,
        LocalDateTime createdAt) {

    public static OrderStatusHistoryResponse from(OrderStatusHistory history) {
        return new OrderStatusHistoryResponse(
                history.getNewStatus().name(),
                history.getNote(),
                history.getCreatedAt());
    }
}
