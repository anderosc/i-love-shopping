package com.backend.controller;

import java.util.List;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.backend.entity.FoodItems;
import com.backend.repository.FoodItemRepository;

@RestController
@RequestMapping("/api/foods")
public class FoodItemController {
    private FoodItemRepository foodItemRepository;

    public FoodItemController(FoodItemRepository foodItemRepository) {
        this.foodItemRepository = foodItemRepository;
    }

    @GetMapping
    public List<FoodItems> getAllfoodItems() {
        return foodItemRepository.findAll();
    }

    @PostMapping
    public FoodItems createFoodItem(FoodItems foodItem) {
        return foodItemRepository.save(foodItem);
    }

    @GetMapping("/{id}")
    public FoodItems getFoodItem(@PathVariable Long id) {
        return foodItemRepository.findById(id).orElse(null);
    }
}
