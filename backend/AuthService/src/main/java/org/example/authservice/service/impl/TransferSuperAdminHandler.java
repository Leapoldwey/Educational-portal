package org.example.authservice.service.impl;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import org.example.authservice.entity.UserToken;
import org.example.authservice.exception.BusinessException;
import org.example.authservice.exception.ErrorCode;
import org.example.authservice.service.AdminService;
import org.example.authservice.service.TokenHandler;
import org.springframework.stereotype.Service;

import java.io.IOException;
import java.util.Map;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class TransferSuperAdminHandler implements TokenHandler {
    private final ObjectMapper objectMapper;
    private final AdminService adminService;

    @Override
    public String getType() {
        return "TRANSFER_SUPERADMIN";
    }

    @Override
    public void handleConfirm(UserToken token, Map<String,String> params) {
        if (token.getMeta() == null) {
            throw new BusinessException(ErrorCode.INVALID_TOKEN);
        }

        Map<String,String> meta;

        try {
            meta = objectMapper.readValue(token.getMeta(), new TypeReference<>() {});
        } catch (IOException e) {
            throw new BusinessException(ErrorCode.INVALID_TOKEN);
        }

        String target = meta.get("target");
        if (target == null) {
            throw new BusinessException(ErrorCode.INVALID_TOKEN);
        }

        UUID targetId = UUID.fromString(target);

        adminService.confirmTransferSuperAdmin(token.getUserId(), targetId);
    }
}
