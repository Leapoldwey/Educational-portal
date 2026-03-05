package org.example.authservice.service;

import org.example.authservice.dto.token.TokenCreationResult;

import java.time.Duration;
import java.util.Map;
import java.util.UUID;

public interface UserTokenService {
    TokenCreationResult createToken(UUID userId, String type, Map<String, String> meta, Duration ttl);
    void confirm(String plain, String type, Map<String,String> params);
}
