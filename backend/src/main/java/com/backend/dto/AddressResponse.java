package com.backend.dto;

import java.time.LocalDateTime;

import com.backend.entity.Address;

public record AddressResponse(
        Long id,
        String firstName,
        String lastName,
        String companyName,
        String addressLine1,
        String addressLine2,
        String city,
        String state,
        String postalCode,
        String countryCode,
        String phone,
        boolean defaultShipping,
        boolean defaultBilling,
        LocalDateTime createdAt,
        LocalDateTime updatedAt) {

    public static AddressResponse from(Address address) {
        return new AddressResponse(
                address.getId(),
                address.getFirstName(),
                address.getLastName(),
                address.getCompanyName(),
                address.getAddressLine1(),
                address.getAddressLine2(),
                address.getCity(),
                address.getState(),
                address.getPostalCode(),
                address.getCountryCode(),
                address.getPhone(),
                address.isDefaultShipping(),
                address.isDefaultBilling(),
                address.getCreatedAt(),
                address.getUpdatedAt());
    }
}
