package com.backend.repository;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

import jakarta.persistence.LockModeType;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.backend.entity.Review;

public interface ReviewRepository extends JpaRepository<Review, Long> {
    List<Review> findByProductIdAndApprovedTrueOrderByHelpfulVotesDescCreatedAtDesc(Long productId);
    List<Review> findByApprovedFalseOrderByCreatedAtDesc();
    List<Review> findAllByOrderByCreatedAtDesc();
    Optional<Review> findByProductIdAndUserId(Long productId, Long userId);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    Optional<Review> findByIdAndProductId(Long id, Long productId);
    long countByProductIdAndApprovedTrue(Long productId);

    @Query("select coalesce(avg(r.rating), 0) from Review r where r.product.id = :productId and r.approved = true")
    BigDecimal averageRatingByProductIdAndApprovedTrue(@Param("productId") Long productId);
}