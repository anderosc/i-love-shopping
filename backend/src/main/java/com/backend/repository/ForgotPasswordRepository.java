package com.backend.repository;

import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import com.backend.entity.PasswordResetToken;
import com.backend.entity.User;

import jakarta.transaction.Transactional;

public interface ForgotPasswordRepository extends JpaRepository<PasswordResetToken, Long> {
    
    @Query("select fp from PasswordResetToken fp where fp.otp = ?1 and fp.user = ?2")
    Optional<PasswordResetToken> findByOtpAndUser( Integer otp, User user);

    Optional<PasswordResetToken> findByResetTokenHash(String resetTokenHash);

    @Transactional
    void deleteByUser(User user);
}
