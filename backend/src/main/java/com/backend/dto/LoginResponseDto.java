package com.backend.dto;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class LoginResponseDto {
    private String accessToken;
    private boolean requiresTwoFactor;
    private String challengeToken;
    private boolean requiresAdminTwoFactor;

    public LoginResponseDto(String accessToken, boolean requiresTwoFactor, String challengeToken) {
        this(accessToken, requiresTwoFactor, challengeToken, false);
    }

    public LoginResponseDto(String accessToken, boolean requiresTwoFactor, String challengeToken,
            boolean requiresAdminTwoFactor) {
        this.accessToken = accessToken;
        this.requiresTwoFactor = requiresTwoFactor;
        this.challengeToken = challengeToken;
        this.requiresAdminTwoFactor = requiresAdminTwoFactor;
    }
}
