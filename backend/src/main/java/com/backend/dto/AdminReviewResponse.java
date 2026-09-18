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
        String reviewerName = ((review.getUser().getFirstName() == null ? "" : review.getUser().getFirstName().trim())
                + " " +
                (review.getUser().getLastName() == null ? "" : review.getUser().getLastName().trim())).trim();
        return new AdminReviewResponse(
                review.getId(),
                review.getProduct().getId(),
                review.getProduct().getName(),
                review.getUser().getEmail(),
                reviewerName.isBlank() ? review.getUser().getEmail() : reviewerName,
                review.getRating(),
                review.getBody(),
                review.getHelpfulVotes(),
                review.getCreatedAt(),
                review.getUpdatedAt());
    }
}