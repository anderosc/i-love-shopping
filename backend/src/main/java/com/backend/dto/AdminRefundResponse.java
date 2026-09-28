package com.backend.dto;

import java.math.BigDecimal;
import java.time.LocalDateTime;

import com.backend.entity.Refund;

public record AdminRefundResponse(
        Long id,
        Long orderId,
        String orderNumber,
        String userEmail,
        String orderStatus,
        String currency,
        BigDecimal amount,
        String reason,
        String status,
        String providerRefundId,
        String createdBy,
        LocalDateTime createdAt,
        LocalDateTime processedAt) {

    public static AdminRefundResponse from(Refund refund) {
        return new AdminRefundResponse(
                refund.getId(),
                refund.getOrder().getId(),
                refund.getOrder().getOrderNumber(),
                refund.getOrder().getUser() == null ? null : refund.getOrder().getUser().getEmail(),
                refund.getOrder().getStatus().name(),
                refund.getOrder().getCurrency(),
                refund.getAmount(),
                refund.getReason(),
                refund.getStatus().name(),
                refund.getProviderRefundId(),
                refund.getCreatedBy() == null ? null : refund.getCreatedBy().getEmail(),
                refund.getCreatedAt(),
                refund.getProcessedAt());
    }
}
