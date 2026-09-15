package com.backend.repository;

import org.springframework.data.jpa.repository.JpaRepository;

import com.backend.entity.OrderStatusHistory;

public interface OrderStatusHistoryRepository extends JpaRepository<OrderStatusHistory, Long> {
}
