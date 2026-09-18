package com.backend.repository;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.backend.entity.Review;

public interface ReviewRepository extends JpaRepository<Review, Long> {
    List<Review> findByProductIdOrderByHelpfulVotesDescCreatedAtDesc(Long productId);
    List<Review> findAllByOrderByCreatedAtDesc();
    Optional<Review> findByProductIdAndUserId(Long productId, Long userId);
    Optional<Review> findByIdAndProductId(Long id, Long productId);
    long countByProductId(Long productId);

    @Query("select coalesce(avg(r.rating), 0) from Review r where r.product.id = :productId")
    BigDecimal averageRatingByProductId(@Param("productId") Long productId);
}