package com.backend.service.auth;

import com.backend.entity.UserRole;
import com.backend.entity.User;
import com.backend.entity.User2FA;

import java.time.LocalDateTime;
import java.util.Locale;
import java.util.Objects;
import java.util.Optional;

import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.oauth2.core.oidc.user.OidcUser;
import org.springframework.stereotype.Service;
import org.springframework.dao.DataIntegrityViolationException;

import com.backend.dto.UserRegisterRequestDto;
import com.backend.dto.UserRegisterResponseDto;
import com.backend.repository.UserRepository;
import com.backend.repository.RoleRepository;


@Service
public class AuthService {
    
    private UserRepository userRepository;
    private PasswordEncoder passwordEncoder = new BCryptPasswordEncoder();
    private RoleRepository roleRepository;
    private CaptchaService captchaService;

    public AuthService(
            UserRepository userRepository,
            RoleRepository roleRepository,
            PasswordEncoder passwordEncoder,
            CaptchaService captchaService) {
        this.userRepository = userRepository;
        this.roleRepository = roleRepository;
        this.passwordEncoder = passwordEncoder;
        this.captchaService = captchaService;
    }
 


    public UserRegisterResponseDto register(UserRegisterRequestDto registerRequestDto){
        if (!captchaService.verifyCaptcha(registerRequestDto.getCaptchaToken())) {
            throw new UserRegisterException("CAPTCHA verification failed. Please try again.");
        }

        String normalizedEmail = normalizeEmail(registerRequestDto.getEmail());

        if (normalizedEmail == null || !normalizedEmail.matches("^[\\w-\\.]+@([\\w-]+\\.)+[\\w-]{2,4}$")) {
            throw new UserRegisterException("Invalid email format. Please use a valid email address, e.g. name@example.com.");
        }
        if (!Objects.equals(registerRequestDto.getPassword(), registerRequestDto.getRepeatedPassword())) {
            throw new UserRegisterException("Passwords do not match.");
        }
        if(registerRequestDto.getPassword().length() < 8){
            throw new UserRegisterException("Password must be at least 8 characthers long!");
        }
        if(!registerRequestDto.getPassword().matches("^(?=.*[a-z])(?=.*[A-Z])(?=.*\\d).+$")){
            throw new UserRegisterException("Password must contain at least one uppercase letter, one lowercase letter and one number.");
        }

        if (userRepository.findByEmailIgnoreCase(normalizedEmail).isPresent()) {
            throw new UserRegisterException(
                    "An account with this email already exists. Please use a different email or log in.");
        }


        User user = new User();
        user.setEmail(normalizedEmail);
        

        String encodedPassword = passwordEncoder.encode(registerRequestDto.getPassword());

        user.setPassword(encodedPassword);
        user.setEnabled(true);

        UserRole role = roleRepository.findByName("ROLE_USER")
                .orElseThrow(() -> new IllegalStateException("Required ROLE_USER is not configured."));
        user.getRoles().add(role);

        user.setCreatedAt(LocalDateTime.now());

        User2FA user2FA = new User2FA();
        user2FA.setUser(user);
        user2FA.setSecretEncrypted("");
        user2FA.setEnabled(false);
        user2FA.setCreatedAt(LocalDateTime.now());

        user.setUser2FA(user2FA);
        try {
            userRepository.save(user);
        } catch (DataIntegrityViolationException exception) {
            throw new UserRegisterException(
                    "An account with this email already exists. Please use a different email or log in.");
        }

        UserRegisterResponseDto responseDto = new UserRegisterResponseDto();

        responseDto.setEmail(user.getEmail());
        responseDto.setMessage("User saved successfully!");

        return responseDto;
    }

    public User registerOrUpdate(String provider, OidcUser oidcUser){

        String providerSubject = oidcUser.getSubject();
        String firstName = oidcUser.getClaimAsString("given_name");
        String lastName = oidcUser.getClaimAsString("family_name");
        String resolvedEmail = normalizeEmail(oidcUser.getEmail());

        if (resolvedEmail == null || resolvedEmail.isBlank()) {
            resolvedEmail = normalizeEmail(oidcUser.getClaimAsString("email"));
        }

        Optional<User> existingUser = userRepository.findByProviderAndProviderSubject(provider, providerSubject);
        if (existingUser.isEmpty()) {
            existingUser = userRepository.findByEmailIgnoreCase(resolvedEmail);
        }
        
        if(existingUser.isPresent()) {
            User user = existingUser.get();
            user.setFirstName(firstName);
            user.setLastName(lastName);
            user.setEmail(resolvedEmail);
            user.setProvider(provider);
            user.setProviderSubject(providerSubject);
            user.setEnabled(true);
            user.setUpdatedAt(LocalDateTime.now());
            return user;
        }

        User newUser = new User(firstName, lastName, resolvedEmail, providerSubject);
        newUser.setProvider(provider);
        newUser.setEnabled(true);
        newUser.setCreatedAt(LocalDateTime.now());

        User2FA user2FA = new User2FA();
        user2FA.setUser(newUser);
        user2FA.setSecretEncrypted("");
        user2FA.setEnabled(false);
        user2FA.setCreatedAt(LocalDateTime.now());

        newUser.setUser2FA(user2FA);

        return userRepository.save(newUser);
    }


    public Optional<User> findByProviderAndSubject(String provider, String subject){
        return userRepository.findByProviderAndProviderSubject(provider, subject);

    }

    private String normalizeEmail(String email) {
        if (email == null) {
            return null;
        }
        return email.trim().toLowerCase(Locale.ROOT);
    }

}
