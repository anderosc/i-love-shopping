package com.backend.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record AddressRequest(
        @NotBlank(message = "First name is required.")
        @Size(max = 100, message = "First name must be at most 100 characters.")
        String firstName,
        @NotBlank(message = "Last name is required.")
        @Size(max = 100, message = "Last name must be at most 100 characters.")
        String lastName,
        @Size(max = 120, message = "Company name must be at most 120 characters.")
        String companyName,
        @NotBlank(message = "Address line 1 is required.")
        @Size(max = 160, message = "Address line 1 must be at most 160 characters.")
        String addressLine1,
        @Size(max = 160, message = "Address line 2 must be at most 160 characters.")
        String addressLine2,
        @NotBlank(message = "City is required.")
        @Size(max = 100, message = "City must be at most 100 characters.")
        String city,
        @Size(max = 100, message = "State must be at most 100 characters.")
        String state,
        @NotBlank(message = "Postal code is required.")
        @Pattern(regexp = "^[A-Za-z0-9][A-Za-z0-9 -]{1,11}$", message = "Enter a valid postal code.")
        String postalCode,
        @NotBlank(message = "Country code is required.")
        @Pattern(regexp = "^[A-Za-z]{2}$", message = "Country code must be a 2-letter ISO code.")
        String countryCode,
        @Pattern(regexp = "^(\\+[1-9]\\d{7,14})?$", message = "Phone must be a valid international phone number.")
        String phone,
        Boolean defaultShipping,
        Boolean defaultBilling) {
}
