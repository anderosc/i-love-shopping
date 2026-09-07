package com.backend.repository;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

import com.backend.entity.User2FARecoveryCode;

public interface User2FARecoveryCodeRepository extends JpaRepository<User2FARecoveryCode, Long> {
    List<User2FARecoveryCode> findByUser_IdAndUsedAtIsNull(Long userId);

    void deleteByUser_Id(Long userId);
}
