package com.backend.dto;

import java.time.LocalDateTime;

import com.backend.entity.Shipment;

public record ShipmentResponse(
        String carrier,
        String trackingNumber,
        String status,
        LocalDateTime shippedAt,
        LocalDateTime estimatedDeliveryAt,
        LocalDateTime deliveredAt) {

    public static ShipmentResponse from(Shipment shipment) {
        return new ShipmentResponse(
                shipment.getCarrier(),
                shipment.getTrackingNumber(),
                shipment.getStatus().name(),
                shipment.getShippedAt(),
                shipment.getEstimatedDeliveryAt(),
                shipment.getDeliveredAt());
    }
}
