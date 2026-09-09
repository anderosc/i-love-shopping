package com.backend.entity;

import java.math.BigDecimal;
import java.time.LocalDateTime;

import jakarta.persistence.Column;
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
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(
        name = "orders",
        indexes = {
                @Index(name = "idx_orders_user_id", columnList = "user_id")
        })
@Getter
@Setter
@NoArgsConstructor
public class Order {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id", nullable = false)
    private User user;

    @Column(nullable = false, length = 30, columnDefinition = "varchar(30) default 'PLACED'")
    private String status = "PLACED";

    @Column(nullable = false, length = 3, columnDefinition = "char(3) default 'EUR'")
    private String currency = "EUR";

    @Column(nullable = false, precision = 12, scale = 2)
    private BigDecimal total;

    @Column(name = "contact_email", nullable = false, length = 255)
    private String contactEmail;

    @Column(name = "contact_phone", length = 50)
    private String contactPhone;

    @Column(name = "shipping_first_name", nullable = false, length = 100)
    private String shippingFirstName;

    @Column(name = "shipping_last_name", nullable = false, length = 100)
    private String shippingLastName;

    @Column(name = "shipping_company_name", length = 200)
    private String shippingCompanyName;

    @Column(name = "shipping_address_line_1", nullable = false, length = 255)
    private String shippingAddressLine1;

    @Column(name = "shipping_address_line_2", length = 255)
    private String shippingAddressLine2;

    @Column(name = "shipping_city", nullable = false, length = 100)
    private String shippingCity;

    @Column(name = "shipping_state", length = 100)
    private String shippingState;

    @Column(name = "shipping_postal_code", nullable = false, length = 30)
    private String shippingPostalCode;

    @Column(name = "shipping_country_code", nullable = false, length = 2)
    private String shippingCountryCode;

    @Column(name = "shipping_phone", length = 50)
    private String shippingPhone;

    @Column(name = "payment_method", nullable = false, length = 20)
    private String paymentMethod;

    @Column(name = "payment_reference", length = 50)
    private String paymentReference;

    @Column(name = "created_at", nullable = false, columnDefinition = "timestamp default now()")
    private LocalDateTime createdAt;

    @PrePersist
    protected void onCreate() {
        createdAt = LocalDateTime.now();
    }
}
