package com.backend.dto;

import java.math.BigDecimal;

public record AdminRefundRequest(
        BigDecimal amount,
        String reason) {
}
