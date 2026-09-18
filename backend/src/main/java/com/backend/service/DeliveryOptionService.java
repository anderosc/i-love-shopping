package com.backend.service;

import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.backend.dto.DeliveryOptionResponse;
import com.backend.repository.DeliveryOptionRepository;

@Service
public class DeliveryOptionService {
    private final DeliveryOptionRepository deliveryOptionRepository;

    public DeliveryOptionService(DeliveryOptionRepository deliveryOptionRepository) {
        this.deliveryOptionRepository = deliveryOptionRepository;
    }

    @Transactional(readOnly = true)
    public List<DeliveryOptionResponse> findActive() {
        return deliveryOptionRepository.findByActiveTrueOrderByNameAsc().stream()
                .map(DeliveryOptionResponse::from)
                .toList();
    }
}