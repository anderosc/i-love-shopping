package com.backend.dto;

import java.time.LocalDateTime;

import com.backend.entity.User;
import com.backend.entity.User2FA;

import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class User2FADto {
    private boolean enabled;
    private LocalDateTime enabledAt;

    public static User2FADto fromUser(User user) {
        User2FADto status = new User2FADto();
        User2FA user2FA = user.getUser2FA();

        if (user2FA != null) {
            status.setEnabled(user2FA.isEnabled());
            status.setEnabledAt(user2FA.getEnabledAt());
        }

        return status;
    }
}
