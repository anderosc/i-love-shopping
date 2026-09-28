package com.backend.entity;

public enum OrderStatus {
    PENDING_PAYMENT,
    PAYMENT_SUCCESSFUL,
    SHIPPED,
    DELIVERED,
    PAYMENT_FAILED,
    CANCELED,
    REFUND_PENDING,
    REFUNDED
}
