package com.backend.controller;

import java.util.Map;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.backend.service.auth.ForgotPassWordService;
import com.backend.service.auth.ForgotPassWordService.OtpVerificationResult;
import com.backend.service.auth.UserRegisterException;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import com.backend.utils.ChangePassword;

@RestController
@RequestMapping("/forgotpassword")
public class ForgotPasswordController {
    private final ForgotPassWordService forgotPassWordService;

    public ForgotPasswordController(ForgotPassWordService forgotPassWordService) {
        this.forgotPassWordService = forgotPassWordService;
    }

    @PostMapping("/verify")
    public ResponseEntity<?> verifyEmail(@RequestBody Map<String, String> request) {
        forgotPassWordService.sendVerificationEmail(request.get("email"));
        return ResponseEntity.ok(Map.of("message", "Email sent for verification!"));
    }

    @PostMapping("/veryfyotp/{otp}/{email}")
    public ResponseEntity<?> verifyOtp(@PathVariable Integer otp, @PathVariable String email) {
        OtpVerificationResult result = forgotPassWordService.verifyOtp(otp, email);

        if (result.status() == OtpVerificationResult.Status.INVALID) {
            return ResponseEntity.badRequest()
                    .body(Map.of("error", "Invalid One Time Password for email: " + email));
        }
        if (result.status() == OtpVerificationResult.Status.EXPIRED) {
            return ResponseEntity.status(HttpStatus.GONE)
                    .body(Map.of("error", "One Time password has expired!"));
        }

        return ResponseEntity.ok(Map.of(
            "message", "One time password verified",
            "resetToken", result.resetToken()));
    }

    @PostMapping("/changepassword/{email}")
    public ResponseEntity<?> changePassword(
            @RequestBody ChangePassword changePassword,
            @PathVariable String email) {
        try {
            forgotPassWordService.changePassword(email, changePassword);
            return ResponseEntity.ok(Map.of("message", "Password has been changed!"));
        } catch (UserRegisterException exception) {
            return ResponseEntity.badRequest()
                    .body(Map.of("error", exception.getMessage()));
        }
    }

    @org.springframework.web.bind.annotation.ExceptionHandler(UsernameNotFoundException.class)
    public ResponseEntity<Map<String, String>> handleUnknownResetEmail() {
        return ResponseEntity.ok(Map.of("message", "If an account exists, a verification email has been sent."));
    }
}
