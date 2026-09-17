package com.backend.dto;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public record OrderSummaryResponse(
        Long id,
        String orderNumber,
        String status,
        String currency,
        BigDecimal total,
        int itemCount,
        String trackingStatus,
        String trackingNumber,
        String refundStatus,
        boolean canCancel,
        LocalDateTime createdAt) {
}
