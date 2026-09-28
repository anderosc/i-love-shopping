package com.backend.repository;

import java.util.Collection;
import java.util.Set;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.backend.entity.ReviewHelpfulVote;

public interface ReviewHelpfulVoteRepository extends JpaRepository<ReviewHelpfulVote, Long> {
    boolean existsByReviewIdAndUserId(Long reviewId, Long userId);

    @Query("select vote.review.id from ReviewHelpfulVote vote where vote.user.id = :userId and vote.review.id in :reviewIds")
    Set<Long> findReviewIdsByUserIdAndReviewIdIn(
            @Param("userId") Long userId,
            @Param("reviewIds") Collection<Long> reviewIds);
}