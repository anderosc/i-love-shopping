package com.backend.service;

import com.backend.entity.PaymentStatus;

public record PaymentStatusRequested(Long orderId, PaymentStatus status) {
}
