package org.example.authservice.service.impl;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import org.example.authservice.entity.UserToken;
import org.example.authservice.exception.BusinessException;
import org.example.authservice.exception.ErrorCode;
import org.example.authservice.service.TokenHandler;
import org.example.authservice.service.UserService;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.util.Map;

@Component
@RequiredArgsConstructor
public class EmailChangeHandler implements TokenHandler {
    private final UserService userService;
    private final ObjectMapper objectMapper;

    @Override
    public String getType() {
        return "EMAIL_CHANGE";
    }

    @Override
    public void handleConfirm(UserToken token, Map<String, String> params) {
        String newEmail;
        try {
            if (token.getMeta() == null) {
                throw new BusinessException(ErrorCode.INVALID_TOKEN);
            }

            Map<String,String> meta = objectMapper.readValue(token.getMeta(), new TypeReference<>(){});

            newEmail = meta.get("new_email");
        } catch (IOException e) {
            throw new BusinessException(ErrorCode.INVALID_TOKEN);
        }

        userService.confirmEmailChange(token.getUserId(), newEmail);
    }
}
