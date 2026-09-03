package com.backend.dto;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;

import lombok.Builder;

@Builder
public record MailBody(
        String to,
        String subject,
        String text,
        boolean html) {

    public static MailBody forgotPassword(String email, Integer otp) {
        String content = loadTemplate()
                .replace("{{otp}}", otp.toString());

        return new MailBody(
                email,
                "OTP for Forgot Password request",
                content,
                true
        );
    }

    private static String loadTemplate() {
        try (InputStream inputStream = MailBody.class
                .getClassLoader()
                .getResourceAsStream("mails/ForgotPassword.html")) {

            if (inputStream == null) {
                throw new IllegalStateException("Email template not found");
            }

            return new String(
                    inputStream.readAllBytes(),
                    StandardCharsets.UTF_8
            );
            
        } catch (IOException exception) {
            throw new IllegalStateException(
                    "Could not load email template", exception);
        }
    }
}