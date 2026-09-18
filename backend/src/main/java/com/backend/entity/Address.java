package com.backend.entity;

import java.time.LocalDateTime;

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
import jakarta.persistence.PreUpdate;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import com.backend.entity.converter.EncryptedStringConverter;

@Entity
@Table(
        name = "addresses",
        indexes = {
                @Index(name = "idx_addresses_user_id", columnList = "user_id")
        })
@Getter
@Setter
@NoArgsConstructor
public class Address {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id", nullable = false)
    private User user;

    @Convert(converter = EncryptedStringConverter.class)
    @Column(name = "first_name", nullable = false, columnDefinition = "text")
    private String firstName;

    @Convert(converter = EncryptedStringConverter.class)
    @Column(name = "last_name", nullable = false, columnDefinition = "text")
    private String lastName;

    @Convert(converter = EncryptedStringConverter.class)
    @Column(name = "company_name", columnDefinition = "text")
    private String companyName;

    @Convert(converter = EncryptedStringConverter.class)
    @Column(name = "address_line_1", nullable = false, columnDefinition = "text")
    private String addressLine1;

    @Convert(converter = EncryptedStringConverter.class)
    @Column(name = "address_line_2", columnDefinition = "text")
    private String addressLine2;

    @Convert(converter = EncryptedStringConverter.class)
    @Column(nullable = false, columnDefinition = "text")
    private String city;

    @Convert(converter = EncryptedStringConverter.class)
    @Column(columnDefinition = "text")
    private String state;

    @Convert(converter = EncryptedStringConverter.class)
    @Column(name = "postal_code", nullable = false, columnDefinition = "text")
    private String postalCode;

    @Convert(converter = EncryptedStringConverter.class)
    @Column(name = "country_code", nullable = false, columnDefinition = "text")
    private String countryCode;

    @Convert(converter = EncryptedStringConverter.class)
    @Column(columnDefinition = "text")
    private String phone;

    @Column(name = "is_default_shipping", nullable = false, columnDefinition = "boolean default false")
    private boolean defaultShipping;

    @Column(name = "is_default_billing", nullable = false, columnDefinition = "boolean default false")
    private boolean defaultBilling;

    @Column(name = "created_at", nullable = false, columnDefinition = "timestamp default now()")
    private LocalDateTime createdAt;

    @Column(name = "updated_at", nullable = false, columnDefinition = "timestamp default now()")
    private LocalDateTime updatedAt;

    @PrePersist
    protected void onCreate() {
        LocalDateTime now = LocalDateTime.now();
        createdAt = now;
        updatedAt = now;
    }

    @PreUpdate
    protected void onUpdate() {
        updatedAt = LocalDateTime.now();
    }
}
