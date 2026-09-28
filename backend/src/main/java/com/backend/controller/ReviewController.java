package com.backend.controller;

import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.backend.dto.ProductReviewsResponse;
import com.backend.dto.ReviewCreateRequest;
import com.backend.dto.ReviewResponse;
import com.backend.service.ReviewService;

@RestController
@RequestMapping("/api/products/{productId}/reviews")
public class ReviewController {
    private final ReviewService reviewService;

    public ReviewController(ReviewService reviewService) {
        this.reviewService = reviewService;
    }

    @GetMapping
    public ProductReviewsResponse list(@PathVariable Long productId, Authentication authentication) {
        return reviewService.getReviews(productId, authentication);
    }

    @PostMapping
    public ReviewResponse create(
            @PathVariable Long productId,
            Authentication authentication,
            @RequestBody ReviewCreateRequest request) {
        return reviewService.submitReview(productId, authentication, request);
    }

    @PostMapping("/{reviewId}/helpful")
    public ReviewResponse markHelpful(
            @PathVariable Long productId,
            @PathVariable Long reviewId,
            Authentication authentication) {
        return reviewService.markHelpful(productId, reviewId, authentication);
    }
}