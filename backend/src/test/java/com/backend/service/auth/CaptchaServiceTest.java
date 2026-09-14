package com.backend.service.auth;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

class CaptchaServiceTest {

    private CaptchaService captchaService;

    @BeforeEach
    void setUp() {
        captchaService = new CaptchaService();
        ReflectionTestUtils.setField(captchaService, "secretKey", "configured-test-secret");
    }

    @Test
    void rejectsMissingCaptchaTokenWithoutCallingTheVerificationProvider() {
        assertFalse(captchaService.verifyCaptcha(null));
        assertFalse(captchaService.verifyCaptcha("   "));
    }

    @Test
    void rejectsRegistrationWhenCaptchaSecretIsNotConfigured() {
        ReflectionTestUtils.setField(captchaService, "secretKey", "");

        assertThrows(IllegalStateException.class, () -> captchaService.verifyCaptcha("token"));
    }
}
