package com.backend.repository;

import org.springframework.data.jpa.repository.JpaRepository;

import com.backend.entity.RevokedAccessToken;

public interface RevokedAccessTokenRepository extends JpaRepository<RevokedAccessToken, Long> {
    boolean existsByTokenIdAndExpiresAtAfter(String tokenId, java.time.Instant now);
}
