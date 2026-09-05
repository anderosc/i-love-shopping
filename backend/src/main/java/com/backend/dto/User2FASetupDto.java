package com.backend.dto;

import lombok.AllArgsConstructor;
import lombok.Getter;

@Getter
@AllArgsConstructor
public class User2FASetupDto {
    private String secret;
    private String otpauthUri;
}
