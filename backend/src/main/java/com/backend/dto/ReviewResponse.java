package com.backend.dto;

import java.time.LocalDateTime;

import com.backend.entity.Review;

public record ReviewResponse(
        Long id,
        Long productId,
        Long userId,
        String reviewerName,
        Integer rating,
        String body,
        Integer helpfulVotes,
        boolean helpfulByCurrentUser,
        LocalDateTime createdAt,
        LocalDateTime updatedAt) {

    public static ReviewResponse from(Review review) {
        return from(review, false);
    }

    public static ReviewResponse from(Review review, boolean helpfulByCurrentUser) {
        return new ReviewResponse(
                review.getId(),
                review.getProduct().getId(),
                review.getUser().getId(),
                reviewerName(review),
                review.getRating(),
                review.getBody(),
                review.getHelpfulVotes(),
                helpfulByCurrentUser,
                review.getCreatedAt(),
                review.getUpdatedAt());
    }

    private static String reviewerName(Review review) {
        String customName = review.getReviewerName();
        if (customName != null && !customName.isBlank()) {
            return customName.trim();
        }
        return "Anonymous";
    }
}