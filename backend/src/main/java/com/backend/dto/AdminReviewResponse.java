package com.backend.dto;

import java.time.LocalDateTime;

import com.backend.entity.Review;

public record AdminReviewResponse(
        Long id,
        Long productId,
        String productName,
        String reviewerEmail,
        String reviewerName,
        Integer rating,
        String body,
        Integer helpfulVotes,
        LocalDateTime createdAt,
        LocalDateTime updatedAt) {

    public static AdminReviewResponse from(Review review) {
        String reviewerName = review.getReviewerName();
        if (reviewerName == null || reviewerName.isBlank()) {
            reviewerName = "Anonymous";
        }

        return new AdminReviewResponse(
                review.getId(),
                review.getProduct().getId(),
                review.getProduct().getName(),
                review.getUser().getEmail(),
                reviewerName,
                review.getRating(),
                review.getBody(),
                review.getHelpfulVotes(),
                review.getCreatedAt(),
                review.getUpdatedAt());
    }
}