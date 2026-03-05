package org.example.authservice.service.impl;

import lombok.RequiredArgsConstructor;
import org.example.authservice.entity.UserToken;
import org.example.authservice.service.TokenHandler;
import org.example.authservice.service.UserService;
import org.springframework.stereotype.Component;

import java.util.Map;

@Component
@RequiredArgsConstructor
public class PasswordResetHandler implements TokenHandler {
    private final UserService userService;

    @Override
    public String getType() {
        return "PASSWORD_RESET";
    }

    @Override
    public void handleConfirm(UserToken token, Map<String,String> params) {
        String newPassword = params == null ? null : params.get("new_password");

        userService.confirmPasswordReset(token.getUserId(), newPassword);
    }
}
