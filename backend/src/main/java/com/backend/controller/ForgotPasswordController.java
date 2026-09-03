package com.backend.controller;

import com.backend.repository.ForgotPasswordRepository;
import com.backend.service.EmailService;
import com.backend.utils.ChangePassword;

import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.backend.dto.MailBody;
import com.backend.entity.PasswordResetToken;
import com.backend.entity.User;
import com.backend.repository.UserRepository;

import java.time.LocalDateTime;
import java.util.Map;
import java.util.Objects;
import java.util.Random;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;


@RestController
@RequestMapping("/forgotpassword")
public class ForgotPasswordController {

    private final ForgotPasswordRepository forgotPasswordRepository;
    private final EmailService emailService;
    private final UserRepository userRepository;

    private PasswordEncoder passwordEncoder = new BCryptPasswordEncoder();



    public ForgotPasswordController(UserRepository userRepository, EmailService emailService, ForgotPasswordRepository forgotPasswordRepository){
        this.userRepository = userRepository;
        this.emailService = emailService;
        this.forgotPasswordRepository = forgotPasswordRepository;
    }
    
    //send mail for email verification
    @PostMapping("/verify")
    public ResponseEntity<?> veryfEmail(@RequestBody Map<String, String> request) {
        String email = request.get("email");
        
        User user = userRepository.findByEmail(email).
            orElseThrow(() -> new UsernameNotFoundException("Please provide an valid email!"));

        int otp = otpGenerator();
        MailBody mailBody = MailBody.forgotPassword(email, otp);

        PasswordResetToken fp = PasswordResetToken.builder()
            .otp(otp)
            .expiresAt(LocalDateTime.now().plusSeconds(70))
            .createdAt(LocalDateTime.now())
            .user(user)
            .build();

        emailService.sendSimpleMessage(mailBody);
        forgotPasswordRepository.save(fp);

        return ResponseEntity.ok(Map.of("message", "Email sent for verification!"));
    }


    @PostMapping("/veryfyotp/{otp}/{email}")
    public ResponseEntity<?> verifyOtp(@PathVariable Integer otp, @PathVariable String email){
        User user = userRepository.findByEmail(email)
            .orElseThrow(() -> new UsernameNotFoundException("Please provide an valid email!"));

        PasswordResetToken fp = forgotPasswordRepository
            .findByOtpAndUser(otp, user)
            .orElse(null);

        if (fp == null) {
            return ResponseEntity.badRequest()
                .body(Map.of("error", "Invalid One Time Password for email: " + email));
        }
        
        if (fp.getExpiresAt().isBefore(LocalDateTime.now())) {
            forgotPasswordRepository.deleteById(fp.getId());
            return ResponseEntity.status(HttpStatus.GONE)
                .body(Map.of("error", "One Time password has expired!"));
            
        }

        return ResponseEntity.ok(Map.of("message", "One time password verified"));
    
    }

    @PostMapping("/changepassword/{email}")
    public ResponseEntity<?> changePasswordHandeler(@RequestBody ChangePassword changePassword,
                @PathVariable String email){
        //TODO: process POST request

        if(!Objects.equals(changePassword.password(), changePassword.repeatPassword())){
            return ResponseEntity.status(HttpStatus.EXPECTATION_FAILED)
                .body(Map.of("error", "Please enter the password again!"));
        }
        
        String encodedPassword = passwordEncoder.encode(changePassword.password());
        
        userRepository.updatePassword(email, encodedPassword);
        return ResponseEntity.ok(Map.of("message", "Password has been changed!"));
    }
    

    private Integer otpGenerator(){
        Random random = new Random();
        return random.nextInt(100_000, 999_999);
    }
    
}
