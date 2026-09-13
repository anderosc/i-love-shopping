package com.backend.dto;

public record CountryPhoneResponse(
        String name,
        String dialCode,
        String code) {
}
