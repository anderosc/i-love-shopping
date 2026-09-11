package com.backend.service.auth;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;

import com.backend.dto.UserRegisterRequestDto;
import com.backend.dto.UserRegisterResponseDto;
import com.backend.entity.UserRole;
import com.backend.repository.RoleRepository;
import com.backend.repository.UserRepository;

class AuthServiceTest {

    private UserRepository userRepository;
    private RoleRepository roleRepository;
    private CaptchaService captchaService;
    private AuthService authService;

    @BeforeEach
    void setUp() {
        userRepository = mock(UserRepository.class);
        roleRepository = mock(RoleRepository.class);
        captchaService = mock(CaptchaService.class);
        authService = new AuthService(userRepository, roleRepository, new BCryptPasswordEncoder(), captchaService);
    }

    @Test
    void rejectsRegistrationWhenCaptchaFails() {
        UserRegisterRequestDto request = request("shopper@example.com", "SecurePass1", "captcha-token");
        when(captchaService.verifyCaptcha("captcha-token")).thenReturn(false);

        UserRegisterException exception = assertThrows(UserRegisterException.class, () -> authService.register(request));

        assertEquals("CAPTCHA verification failed. Please try again.", exception.getMessage());
    }

    @Test
    void rejectsInvalidRegistrationInput() {
        UserRegisterRequestDto request = request("not-an-email", "weak", "captcha-token");
        when(captchaService.verifyCaptcha(anyString())).thenReturn(true);

        UserRegisterException exception = assertThrows(UserRegisterException.class, () -> authService.register(request));

        assertEquals("Invalid email format. Please use a valid email address, e.g. name@example.com.", exception.getMessage());
    }

    @Test
    void registersValidUserWithEncodedPassword() {
        UserRegisterRequestDto request = request("shopper@example.com", "SecurePass1", "captcha-token");
        when(captchaService.verifyCaptcha("captcha-token")).thenReturn(true);
        when(userRepository.findByEmailIgnoreCase("shopper@example.com")).thenReturn(Optional.empty());
        when(roleRepository.findByName("ROLE_USER")).thenReturn(Optional.of(new UserRole()));
        when(userRepository.save(any())).thenAnswer(invocation -> invocation.getArgument(0));

        UserRegisterResponseDto response = authService.register(request);

        assertEquals("shopper@example.com", response.getEmail());
        verify(userRepository).save(any());
    }

    @Test
    void initializesUser2faSecretWhenRegisteringUser() {
        UserRegisterRequestDto request = request("newuser@example.com", "SecurePass1", "captcha-token");
        when(captchaService.verifyCaptcha("captcha-token")).thenReturn(true);
        when(userRepository.findByEmailIgnoreCase("newuser@example.com")).thenReturn(Optional.empty());
        when(roleRepository.findByName("ROLE_USER")).thenReturn(Optional.of(new UserRole()));
        when(userRepository.save(any())).thenAnswer(invocation -> {
            var user = invocation.getArgument(0, com.backend.entity.User.class);
            assertEquals("", user.getUser2FA().getSecretEncrypted());
            return user;
        });

        authService.register(request);
    }

    private UserRegisterRequestDto request(String email, String password, String captchaToken) {
        UserRegisterRequestDto request = new UserRegisterRequestDto();
        request.setEmail(email);
        request.setPassword(password);
        request.setRepeatedPassword(password);
        request.setCaptchaToken(captchaToken);
        return request;
    }
}
