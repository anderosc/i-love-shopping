package com.backend.repository;

import org.springframework.data.jpa.repository.JpaRepository;

import com.backend.entity.FoodItems;

public interface FoodItemRepository extends JpaRepository<FoodItems, Long> {
    
}
