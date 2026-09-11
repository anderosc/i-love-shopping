package com.backend.service.auth;

import java.util.Map;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.MultiValueMap;
import org.springframework.web.client.RestTemplate;

@Service
public class CaptchaService {

    private static final Logger log = LoggerFactory.getLogger(CaptchaService.class);

    @Value("${recaptcha.secret-key:}")
    private String secretKey;

    @Value("${recaptcha.verify-url:https://www.google.com/recaptcha/api/siteverify}")
    private String verifyUrl;

    private final RestTemplate restTemplate = new RestTemplate();

    public boolean verifyCaptcha(String captchaToken) {
        if (secretKey == null || secretKey.isBlank() || secretKey.equals("your_recaptcha_secret_key_here")) {
            throw new IllegalStateException("reCAPTCHA secret key is not configured. Refusing to process registration.");
        }

        if (captchaToken == null || captchaToken.isBlank()) {
            log.warn("reCAPTCHA verification failed: captchaToken is null or blank.");
            return false;
        }

        try {
            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.APPLICATION_FORM_URLENCODED);

            MultiValueMap<String, String> map = new LinkedMultiValueMap<>();
            map.add("secret", secretKey);
            map.add("response", captchaToken);

            HttpEntity<MultiValueMap<String, String>> request = new HttpEntity<>(map, headers);

            @SuppressWarnings("unchecked")
            Map<String, Object> response = restTemplate.postForObject(verifyUrl, request, Map.class);

            log.info("Google reCAPTCHA verify response: {}", response);

            if (response != null && Boolean.TRUE.equals(response.get("success"))) {
                Object scoreObj = response.get("score");
                if (scoreObj instanceof Number scoreNumber) {
                    double score = scoreNumber.doubleValue();
                    log.info("reCAPTCHA v3 score: {}", score);
                    return score >= 0.3;
                }
                return true;
            } else {
                log.warn("reCAPTCHA verification failed at Google. Response: {}", response);
            }
        } catch (Exception e) {
            log.error("Error communicating with Google reCAPTCHA service: {}", e.getMessage(), e);
            return false;
        }

        return false;
    }
}


