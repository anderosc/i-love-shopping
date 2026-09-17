package com.backend.repository;

import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import com.backend.entity.Payment;
import com.backend.entity.PaymentProvider;

public interface PaymentRepository extends JpaRepository<Payment, Long> {
    Optional<Payment> findByProviderAndProviderPaymentId(PaymentProvider provider, String providerPaymentId);
    Optional<Payment> findTopByOrderIdOrderByCreatedAtDesc(Long orderId);
}
