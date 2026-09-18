package com.backend.entity;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.LocalDate;
import java.util.UUID;

import jakarta.persistence.Column;
import jakarta.persistence.Convert;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import com.backend.entity.converter.EncryptedStringConverter;

@Entity
@Table(
        name = "orders",
        indexes = {
                @Index(name = "idx_orders_user_id", columnList = "user_id"),
                @Index(name = "idx_orders_status", columnList = "status"),
                @Index(name = "idx_orders_created_at", columnList = "created_at"),
                @Index(name = "idx_orders_user_status", columnList = "user_id,status"),
                @Index(name = "idx_orders_user_created", columnList = "user_id,created_at")
        })
@Getter
@Setter
@NoArgsConstructor
public class Order {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "user_id")
    private User user;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30, columnDefinition = "varchar(30) default 'PENDING_PAYMENT'")
    private OrderStatus status = OrderStatus.PENDING_PAYMENT;

    @Column(name = "order_number", nullable = false, unique = true, length = 30)
    private String orderNumber;

    @Column(nullable = false, length = 3)
    private String currency = "EUR";

    @Column(name = "total_amount", nullable = false, precision = 12, scale = 2)
    private BigDecimal total;

    @Column(nullable = false, precision = 12, scale = 2)
    private BigDecimal subtotal;

    @Column(name = "shipping_cost", nullable = false, precision = 12, scale = 2, columnDefinition = "numeric(12,2) default 0")
    private BigDecimal shippingCost = BigDecimal.ZERO;

    @Column(name = "tax_amount", nullable = false, precision = 12, scale = 2, columnDefinition = "numeric(12,2) default 0")
    private BigDecimal taxAmount = BigDecimal.ZERO;

    @Column(name = "discount_amount", nullable = false, precision = 12, scale = 2, columnDefinition = "numeric(12,2) default 0")
    private BigDecimal discountAmount = BigDecimal.ZERO;

    @Convert(converter = EncryptedStringConverter.class)
    @Column(name = "contact_email", nullable = false, columnDefinition = "text")
    private String contactEmail;

    @Convert(converter = EncryptedStringConverter.class)
    @Column(name = "contact_phone", columnDefinition = "text")
    private String contactPhone;

    @Convert(converter = EncryptedStringConverter.class)
    @Column(name = "shipping_first_name", nullable = false, columnDefinition = "text")
    private String shippingFirstName;

    @Convert(converter = EncryptedStringConverter.class)
    @Column(name = "shipping_last_name", nullable = false, columnDefinition = "text")
    private String shippingLastName;

    @Convert(converter = EncryptedStringConverter.class)
    @Column(name = "shipping_company_name", columnDefinition = "text")
    private String shippingCompanyName;

    @Convert(converter = EncryptedStringConverter.class)
    @Column(name = "shipping_address_line_1", nullable = false, columnDefinition = "text")
    private String shippingAddressLine1;

    @Convert(converter = EncryptedStringConverter.class)
    @Column(name = "shipping_address_line_2", columnDefinition = "text")
    private String shippingAddressLine2;

    @Convert(converter = EncryptedStringConverter.class)
    @Column(name = "shipping_city", nullable = false, columnDefinition = "text")
    private String shippingCity;

    @Convert(converter = EncryptedStringConverter.class)
    @Column(name = "shipping_state", columnDefinition = "text")
    private String shippingState;

    @Convert(converter = EncryptedStringConverter.class)
    @Column(name = "shipping_postal_code", nullable = false, columnDefinition = "text")
    private String shippingPostalCode;

    @Convert(converter = EncryptedStringConverter.class)
    @Column(name = "shipping_country_code", nullable = false, columnDefinition = "text")
    private String shippingCountryCode;

    @Convert(converter = EncryptedStringConverter.class)
    @Column(name = "shipping_phone", columnDefinition = "text")
    private String shippingPhone;

    @Convert(converter = EncryptedStringConverter.class)
    @Column(name = "billing_first_name", columnDefinition = "text")
    private String billingFirstName;

    @Convert(converter = EncryptedStringConverter.class)
    @Column(name = "billing_last_name", columnDefinition = "text")
    private String billingLastName;

    @Convert(converter = EncryptedStringConverter.class)
    @Column(name = "billing_address_line_1", columnDefinition = "text")
    private String billingAddressLine1;

    @Convert(converter = EncryptedStringConverter.class)
    @Column(name = "billing_address_line_2", columnDefinition = "text")
    private String billingAddressLine2;

    @Convert(converter = EncryptedStringConverter.class)
    @Column(name = "billing_city", columnDefinition = "text")
    private String billingCity;

    @Convert(converter = EncryptedStringConverter.class)
    @Column(name = "billing_state", columnDefinition = "text")
    private String billingState;

    @Convert(converter = EncryptedStringConverter.class)
    @Column(name = "billing_postal_code", columnDefinition = "text")
    private String billingPostalCode;

    @Convert(converter = EncryptedStringConverter.class)
    @Column(name = "billing_country_code", columnDefinition = "text")
    private String billingCountryCode;

    @Column(name = "shipping_method_id")
    private UUID shippingMethodId;

    @Column(name = "estimated_delivery_from")
    private LocalDate estimatedDeliveryFrom;

    @Column(name = "estimated_delivery_to")
    private LocalDate estimatedDeliveryTo;

    @Column(name = "payment_method", nullable = false, length = 20)
    private String paymentMethod;

    @Convert(converter = EncryptedStringConverter.class)
    @Column(name = "payment_reference", columnDefinition = "text")
    private String paymentReference;

    @Column(name = "placed_at")
    private LocalDateTime placedAt;

    @Column(name = "cancelled_at")
    private LocalDateTime cancelledAt;

    @Column(name = "delivered_at")
    private LocalDateTime deliveredAt;

    @Column(name = "created_at", nullable = false, columnDefinition = "timestamp default now()")
    private LocalDateTime createdAt;

    @Column(name = "updated_at", nullable = false, columnDefinition = "timestamp default now()")
    private LocalDateTime updatedAt;

    @PrePersist
    protected void onCreate() {
        createdAt = LocalDateTime.now();
        updatedAt = createdAt;
        if (orderNumber == null) {
            orderNumber = "ORD-" + UUID.randomUUID().toString().replace("-", "").substring(0, 20).toUpperCase();
        }
    }

    @jakarta.persistence.PreUpdate
    protected void onUpdate() {
        updatedAt = LocalDateTime.now();
    }
}
