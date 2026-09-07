package com.backend.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class User2FAVerifyRequestDto {
    @NotBlank(message = "Authenticator code is required.")
    @Pattern(regexp = "^[A-Za-z0-9-]{6,32}$", message = "Authenticator code is invalid.")
    private String code;
}
