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
        LocalDateTime createdAt,
        LocalDateTime updatedAt) {

    public static ReviewResponse from(Review review) {
        return new ReviewResponse(
                review.getId(),
                review.getProduct().getId(),
                review.getUser().getId(),
                reviewerName(review),
                review.getRating(),
                review.getBody(),
                review.getHelpfulVotes(),
                review.getCreatedAt(),
                review.getUpdatedAt());
    }

    private static String reviewerName(Review review) {
        String firstName = review.getUser().getFirstName();
        String lastName = review.getUser().getLastName();
        if ((firstName != null && !firstName.isBlank()) || (lastName != null && !lastName.isBlank())) {
            return (firstName == null ? "" : firstName.trim()) +
                    ((firstName != null && !firstName.isBlank() && lastName != null && !lastName.isBlank()) ? " " : "") +
                    (lastName == null ? "" : lastName.trim());
        }

        String email = review.getUser().getEmail();
        if (email != null && email.contains("@")) {
            return email.substring(0, email.indexOf('@'));
        }

        return "Verified buyer";
    }
}