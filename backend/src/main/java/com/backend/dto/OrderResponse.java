package com.backend.dto;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

import com.backend.entity.Order;
import com.backend.entity.Payment;

public record OrderResponse(
        Long id,
        String orderNumber,
        String status,
        String currency,
        BigDecimal total,
        List<OrderItemResponse> items,
        String contactEmail,
        String contactPhone,
        String shippingFirstName,
        String shippingLastName,
        String shippingCompanyName,
        String shippingAddressLine1,
        String shippingAddressLine2,
        String shippingCity,
        String shippingState,
        String shippingPostalCode,
        String shippingCountryCode,
        String shippingPhone,
        String paymentMethod,
        String paymentReference,
        String paymentFailureCode,
        String paymentFailureMessage,
        LocalDate estimatedDeliveryFrom,
        LocalDate estimatedDeliveryTo,
        LocalDateTime createdAt,
        LocalDateTime placedAt,
        LocalDateTime cancelledAt) {

    public static OrderResponse from(Order order, List<OrderItemResponse> items, Payment payment) {
        return new OrderResponse(
                order.getId(),
                order.getOrderNumber(),
                order.getStatus().name(),
                order.getCurrency(),
                order.getTotal(),
                items,
                order.getContactEmail(),
                order.getContactPhone(),
                order.getShippingFirstName(),
                order.getShippingLastName(),
                order.getShippingCompanyName(),
                order.getShippingAddressLine1(),
                order.getShippingAddressLine2(),
                order.getShippingCity(),
                order.getShippingState(),
                order.getShippingPostalCode(),
                order.getShippingCountryCode(),
                order.getShippingPhone(),
                order.getPaymentMethod(),
                order.getPaymentReference(),
                payment == null ? null : payment.getFailureCode(),
                payment == null ? null : payment.getFailureMessage(),
                order.getEstimatedDeliveryFrom(),
                order.getEstimatedDeliveryTo(),
                order.getCreatedAt(),
                order.getPlacedAt(),
                order.getCancelledAt());
    }
}
