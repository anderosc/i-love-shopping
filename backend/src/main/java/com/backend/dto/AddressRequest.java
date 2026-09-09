package com.backend.dto;

public record AddressRequest(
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
        Boolean defaultShipping,
        Boolean defaultBilling) {
}
