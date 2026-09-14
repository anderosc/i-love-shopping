package com.backend.service.auth;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import java.time.LocalDateTime;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;

import com.backend.entity.PasswordResetToken;
import com.backend.entity.User;
import com.backend.repository.ForgotPasswordRepository;
import com.backend.repository.UserRepository;
import com.backend.service.EmailService;
import com.backend.utils.ChangePassword;

class ForgotPassWordServiceTest {

    private ForgotPasswordRepository forgotPasswordRepository;
    private UserRepository userRepository;
    private BCryptPasswordEncoder passwordEncoder;
    private ForgotPassWordService service;

    @BeforeEach
    void setUp() {
        forgotPasswordRepository = mock(ForgotPasswordRepository.class);
        userRepository = mock(UserRepository.class);
        passwordEncoder = new BCryptPasswordEncoder();
        service = new ForgotPassWordService(
                userRepository,
                mock(EmailService.class),
                forgotPasswordRepository,
                passwordEncoder);
    }

    @Test
    void rejectsPasswordChangeWithoutVerifiedResetToken() {
        ChangePassword request = new ChangePassword("SecurePass1", "SecurePass1", null);

        assertThrows(UserRegisterException.class, () -> service.changePassword("shopper@example.com", request));
        verifyNoInteractions(userRepository, forgotPasswordRepository);
    }

    @Test
    void verifiesOtpOnlyOnceAndReturnsResetToken() {
        User user = new User();
        user.setId(42L);
        user.setEmail("shopper@example.com");
        PasswordResetToken resetToken = PasswordResetToken.builder()
                .user(user)
                .otp(123456)
                .createdAt(LocalDateTime.now())
                .expiresAt(LocalDateTime.now().plusSeconds(60))
                .build();

        when(userRepository.findByEmailIgnoreCase(user.getEmail())).thenReturn(Optional.of(user));
        when(forgotPasswordRepository.findByOtpAndUser(123456, user)).thenReturn(Optional.of(resetToken));
        when(forgotPasswordRepository.save(any())).thenAnswer(invocation -> invocation.getArgument(0));

        ForgotPassWordService.OtpVerificationResult first = service.verifyOtp(123456, user.getEmail());
        ForgotPassWordService.OtpVerificationResult second = service.verifyOtp(123456, user.getEmail());

        assertEquals(ForgotPassWordService.OtpVerificationResult.Status.VERIFIED, first.status());
        assertNotNull(first.resetToken());
        assertEquals(ForgotPassWordService.OtpVerificationResult.Status.INVALID, second.status());
        assertNotNull(resetToken.getVerifiedAt());
    }

    @Test
    void changesPasswordWhenTheResetEmailUsesDifferentCasing() {
        User user = new User();
        user.setId(42L);
        user.setEmail("shopper@example.com");
        PasswordResetToken resetToken = PasswordResetToken.builder()
                .user(user)
                .otp(123456)
                .createdAt(LocalDateTime.now())
                .expiresAt(LocalDateTime.now().plusSeconds(60))
                .build();

        when(userRepository.findByEmailIgnoreCase("shopper@example.com")).thenReturn(Optional.of(user));
        when(forgotPasswordRepository.findByOtpAndUser(123456, user)).thenReturn(Optional.of(resetToken));
        when(forgotPasswordRepository.findByResetTokenHash(any())).thenReturn(Optional.of(resetToken));

        String rawResetToken = service.verifyOtp(123456, "shopper@example.com").resetToken();
        service.changePassword("Shopper@Example.com",
                new ChangePassword("SecurePass1", "SecurePass1", rawResetToken));

        assertTrue(passwordEncoder.matches("SecurePass1", user.getPassword()));
        assertNotNull(resetToken.getUsedAt());
    }
}
