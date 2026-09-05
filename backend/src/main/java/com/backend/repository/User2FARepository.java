package com.backend.repository;

import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import com.backend.entity.User2FA;

public interface User2FARepository extends JpaRepository<User2FA, Long> {
    Optional<User2FA> findByUserId(Long userId);
}
