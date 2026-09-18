package com.backend.controller;

import java.util.List;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.backend.dto.DeliveryOptionResponse;
import com.backend.service.DeliveryOptionService;

@RestController
@RequestMapping("/api/delivery-options")
public class DeliveryOptionController {
    private final DeliveryOptionService deliveryOptionService;

    public DeliveryOptionController(DeliveryOptionService deliveryOptionService) {
        this.deliveryOptionService = deliveryOptionService;
    }

    @GetMapping
    public List<DeliveryOptionResponse> findActive() {
        return deliveryOptionService.findActive();
    }
}