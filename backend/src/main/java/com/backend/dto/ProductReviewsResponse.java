package com.backend.dto;

import java.math.BigDecimal;
import java.util.List;

public record ProductReviewsResponse(
        Long productId,
        BigDecimal averageRating,
        long reviewCount,
        boolean canReview,
        List<ReviewResponse> reviews) {
}