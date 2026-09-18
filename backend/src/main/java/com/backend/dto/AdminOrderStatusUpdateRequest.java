package com.backend.dto;

import com.backend.entity.OrderStatus;

public record AdminOrderStatusUpdateRequest(OrderStatus status, String note) {
}