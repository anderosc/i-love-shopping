package com.backend.service;

import java.io.IOException;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;

import org.springframework.core.io.ClassPathResource;
import org.springframework.stereotype.Service;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.backend.dto.CountryPhoneResponse;

import tools.jackson.databind.ObjectMapper;

@Service
public class CountryPhoneService {
    private final List<CountryPhoneResponse> countries;

    public CountryPhoneService(ObjectMapper objectMapper) {
        try {
            CountryPhoneData[] loadedCountries = objectMapper.readValue(
                    new ClassPathResource("data/countriesAndPhoneNumbers.json").getInputStream(),
                    CountryPhoneData[].class);
            countries = Arrays.stream(loadedCountries)
                    .map(country -> new CountryPhoneResponse(country.name(), country.dialCode(), country.code()))
                    .toList();
        } catch (IOException exception) {
            throw new IllegalStateException("Could not load country phone data.", exception);
        }
    }

    public List<CountryPhoneResponse> getCountries() {
        return countries;
    }

    public boolean isSupportedCountry(String countryCode) {
        return findCountry(countryCode) != null;
    }

    private CountryPhoneResponse findCountry(String countryCode) {
        if (countryCode == null) {
            return null;
        }
        String normalizedCode = countryCode.trim().toUpperCase(Locale.ROOT);
        return countries.stream()
                .filter(country -> country.code().equals(normalizedCode))
                .findFirst()
                .orElse(null);
    }

    private record CountryPhoneData(
            String name,
            @JsonProperty("dial_code") String dialCode,
            String code) {
    }
}
