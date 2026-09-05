package com.backend.service.auth;

import java.security.SecureRandom;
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
        User user = findUser(email);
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

        if (resetToken == null) {
            return OtpVerificationResult.INVALID;
        }
        if (resetToken.getExpiresAt().isBefore(LocalDateTime.now())) {
            forgotPasswordRepository.deleteById(resetToken.getId());
            return OtpVerificationResult.EXPIRED;
        }

        resetToken.setUsedAt(LocalDateTime.now());
        forgotPasswordRepository.save(resetToken);
        return OtpVerificationResult.VERIFIED;
    }

    public void changePassword(String email, ChangePassword changePassword) {
        String password = changePassword.password();

        if (!Objects.equals(password, changePassword.repeatPassword())) {
            throw new UserRegisterException("Passwords do not match.");
        }
        if (password == null || password.length() != 8) {
            throw new UserRegisterException("Password must be 8 characthers long!");
        }
        if (!password.matches("^(?=.*[a-z])(?=.*[A-Z])(?=.*\\d).+$")) {
            throw new UserRegisterException(
                    "Password must contain at least one uppercase letter, one lowercase letter and one number.");
        }

        findUser(email);
        userRepository.updatePassword(email, passwordEncoder.encode(password));
    }

    private User findUser(String email) {
        return userRepository.findByEmail(email)
                .orElseThrow(() -> new UsernameNotFoundException("Please provide an valid email!"));
    }

    public enum OtpVerificationResult {
        INVALID,
        EXPIRED,
        VERIFIED
    }
}
