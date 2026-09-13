package com.backend.controller;

import java.util.List;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.backend.dto.CountryPhoneResponse;
import com.backend.service.CountryPhoneService;

@RestController
@RequestMapping("/api/countries")
public class CountryController {
    private final CountryPhoneService countryPhoneService;

    public CountryController(CountryPhoneService countryPhoneService) {
        this.countryPhoneService = countryPhoneService;
    }

    @GetMapping
    public List<CountryPhoneResponse> getCountries() {
        return countryPhoneService.getCountries();
    }
}
