package com.backend.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import com.backend.entity.Refund;

public interface RefundRepository extends JpaRepository<Refund, Long> {
    List<Refund> findByOrderIdOrderByCreatedAtDesc(Long orderId);
    Optional<Refund> findByIdAndOrderId(Long id, Long orderId);
    boolean existsByOrderId(Long orderId);
}
