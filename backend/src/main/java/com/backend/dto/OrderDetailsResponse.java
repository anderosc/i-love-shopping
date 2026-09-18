package com.backend.dto;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

import com.backend.entity.Order;

public record OrderDetailsResponse(
        Long id,
        String orderNumber,
        String status,
        String currency,
        BigDecimal total,
        BigDecimal subtotal,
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
        LocalDateTime cancelledAt,
        boolean canCancel,
        List<OrderItemResponse> items,
        List<OrderStatusHistoryResponse> statusHistory,
        List<ShipmentResponse> shipments,
        List<RefundResponse> refunds) {

    public static OrderDetailsResponse from(
            Order order,
            boolean canCancel,
            List<OrderItemResponse> items,
            List<OrderStatusHistoryResponse> statusHistory,
            List<ShipmentResponse> shipments,
            List<RefundResponse> refunds,
            String paymentFailureCode,
            String paymentFailureMessage) {
        return new OrderDetailsResponse(
                order.getId(),
                order.getOrderNumber(),
                order.getStatus().name(),
                order.getCurrency(),
                order.getTotal(),
                order.getSubtotal(),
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
                paymentFailureCode,
                paymentFailureMessage,
                order.getEstimatedDeliveryFrom(),
                order.getEstimatedDeliveryTo(),
                order.getCreatedAt(),
                order.getPlacedAt(),
                order.getCancelledAt(),
                canCancel,
                items,
                statusHistory,
                shipments,
                refunds);
    }
}
