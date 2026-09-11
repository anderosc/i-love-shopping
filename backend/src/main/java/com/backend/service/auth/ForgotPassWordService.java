package com.backend.service.auth;

import java.security.SecureRandom;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.Base64;
import java.time.LocalDateTime;
import java.util.Objects;

import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.backend.dto.MailBody;
import com.backend.entity.PasswordResetToken;
import com.backend.entity.User;
import com.backend.repository.ForgotPasswordRepository;
import com.backend.repository.UserRepository;
import com.backend.service.EmailService;
import com.backend.utils.ChangePassword;

@Service
public class ForgotPassWordService {
    private final ForgotPasswordRepository forgotPasswordRepository;
    private final EmailService emailService;
    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final SecureRandom secureRandom = new SecureRandom();

    public ForgotPassWordService(
            UserRepository userRepository,
            EmailService emailService,
            ForgotPasswordRepository forgotPasswordRepository,
            PasswordEncoder passwordEncoder) {
        this.userRepository = userRepository;
        this.emailService = emailService;
        this.forgotPasswordRepository = forgotPasswordRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @Transactional
    public void sendVerificationEmail(String email) {
        String normalizedEmail = email == null ? null : email.trim().toLowerCase();
        User user = userRepository.findByEmailIgnoreCase(normalizedEmail).orElse(null);
        if (user == null) {
            return;
        }
        int otp = secureRandom.nextInt(100_000, 1_000_000);
        LocalDateTime now = LocalDateTime.now();

        PasswordResetToken resetToken = PasswordResetToken.builder()
                .otp(otp)
                .expiresAt(now.plusSeconds(70))
                .createdAt(now)
                .user(user)
                .build();

        forgotPasswordRepository.deleteByUser(user);
        forgotPasswordRepository.save(resetToken);
        emailService.sendSimpleMessage(MailBody.forgotPassword(email, otp));
    }

    @Transactional
    public OtpVerificationResult verifyOtp(Integer otp, String email) {
        User user = findUser(email);
        PasswordResetToken resetToken = forgotPasswordRepository
                .findByOtpAndUser(otp, user)
                .orElse(null);

        if (resetToken == null || resetToken.getUsedAt() != null || resetToken.getVerifiedAt() != null) {
            return OtpVerificationResult.invalid();
        }
        if (resetToken.getExpiresAt().isBefore(LocalDateTime.now())) {
            forgotPasswordRepository.deleteById(resetToken.getId());
            return OtpVerificationResult.expired();
        }

        String rawResetToken = generateResetToken();
        resetToken.setResetTokenHash(hash(rawResetToken));
        resetToken.setVerifiedAt(LocalDateTime.now());
        forgotPasswordRepository.save(resetToken);
        return OtpVerificationResult.verified(rawResetToken);
    }

    @Transactional
    public void changePassword(String email, ChangePassword changePassword) {
        if (changePassword.resetToken() == null || changePassword.resetToken().isBlank()) {
            throw new UserRegisterException("Password reset verification is required.");
        }

        User user = findUser(email);
        PasswordResetToken resetToken = forgotPasswordRepository
                .findByResetTokenHash(hash(changePassword.resetToken()))
                .filter(token -> token.getUser().getId().equals(user.getId()))
                .orElseThrow(() -> new UserRegisterException("Password reset verification is invalid."));

        if (resetToken.getUsedAt() != null || resetToken.getVerifiedAt() == null
                || resetToken.getExpiresAt().isBefore(LocalDateTime.now())) {
            throw new UserRegisterException("Password reset verification is invalid or expired.");
        }

        String password = changePassword.password();

        if (!Objects.equals(password, changePassword.repeatPassword())) {
            throw new UserRegisterException("Passwords do not match.");
        }
        if (password == null || password.length() < 8) {
            throw new UserRegisterException("Password must be at least 8 characters long!");
        }
        if (!password.matches("^(?=.*[a-z])(?=.*[A-Z])(?=.*\\d).+$")) {
            throw new UserRegisterException(
                    "Password must contain at least one uppercase letter, one lowercase letter and one number.");
        }

        userRepository.updatePassword(email, passwordEncoder.encode(password));
        resetToken.setUsedAt(LocalDateTime.now());
        forgotPasswordRepository.save(resetToken);
    }

    private User findUser(String email) {
        String normalizedEmail = email == null ? null : email.trim().toLowerCase();
        return userRepository.findByEmailIgnoreCase(normalizedEmail)
                .orElseThrow(() -> new UsernameNotFoundException("Please provide an valid email!"));
    }

    private String generateResetToken() {
        byte[] bytes = new byte[32];
        secureRandom.nextBytes(bytes);
        return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
    }

    private String hash(String rawToken) {
        try {
            byte[] digest = MessageDigest.getInstance("SHA-256")
                    .digest(rawToken.getBytes(StandardCharsets.UTF_8));
            return Base64.getUrlEncoder().withoutPadding().encodeToString(digest);
        } catch (NoSuchAlgorithmException exception) {
            throw new IllegalStateException("SHA-256 is not available.", exception);
        }
    }

    public record OtpVerificationResult(Status status, String resetToken) {
        public static OtpVerificationResult invalid() {
            return new OtpVerificationResult(Status.INVALID, null);
        }

        public static OtpVerificationResult expired() {
            return new OtpVerificationResult(Status.EXPIRED, null);
        }

        public static OtpVerificationResult verified(String resetToken) {
            return new OtpVerificationResult(Status.VERIFIED, resetToken);
        }

        public enum Status {
            INVALID,
            EXPIRED,
            VERIFIED
        }
    }
}
