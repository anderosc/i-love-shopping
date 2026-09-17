package com.backend.dto;

import java.math.BigDecimal;
import java.time.LocalDateTime;

import com.backend.entity.Refund;

public record RefundResponse(
        BigDecimal amount,
        String status,
        String reason,
        String providerRefundId,
        LocalDateTime createdAt,
        LocalDateTime processedAt) {

    public static RefundResponse from(Refund refund) {
        return new RefundResponse(
                refund.getAmount(),
                refund.getStatus().name(),
                refund.getReason(),
                refund.getProviderRefundId(),
                refund.getCreatedAt(),
                refund.getProcessedAt());
    }
}
