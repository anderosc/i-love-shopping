package com.backend.repository;

import java.util.List;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;

import com.backend.entity.DeliveryOption;

public interface DeliveryOptionRepository extends JpaRepository<DeliveryOption, UUID> {
    List<DeliveryOption> findAllByOrderByActiveDescNameAsc();
    List<DeliveryOption> findByActiveTrueOrderByNameAsc();
}