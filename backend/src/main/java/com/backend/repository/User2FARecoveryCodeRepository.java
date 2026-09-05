package com.backend.repository;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

import com.backend.entity.User2FARecoveryCode;

public interface User2FARecoveryCodeRepository extends JpaRepository<User2FARecoveryCode, Long> {
    List<User2FARecoveryCode> findByUserIdAndUsedAtIsNull(Long userId);

    void deleteByUserId(Long userId);
}
