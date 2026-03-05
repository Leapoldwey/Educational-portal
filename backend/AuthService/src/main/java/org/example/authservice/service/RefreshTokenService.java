package org.example.authservice.service;

import org.example.authservice.dto.token.TokenPair;

import java.util.UUID;

public interface RefreshTokenService {
    UUID saveRefreshJwt(String refreshJwt, UUID userId, String deviceInfo);

    TokenPair rotateRefresh(String refreshJwt, String deviceInfo);

    void revokeByHash(String refreshJwt);

    void revokeAllForUser(UUID userId);

    int cleanup();
}
