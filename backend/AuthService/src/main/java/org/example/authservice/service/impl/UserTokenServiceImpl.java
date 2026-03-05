package org.example.authservice.service.impl;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import org.example.authservice.dto.token.TokenCreationResult;
import org.example.authservice.entity.UserToken;
import org.example.authservice.exception.BusinessException;
import org.example.authservice.exception.ErrorCode;
import org.example.authservice.repository.UserTokenRepository;
import org.example.authservice.service.TokenHandler;
import org.example.authservice.service.UserTokenService;
import org.example.authservice.utils.HashUtil;
import org.example.authservice.utils.Token;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;
import java.time.LocalDateTime;
import java.util.Collections;
import java.util.Map;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class UserTokenServiceImpl implements UserTokenService {
    @Value("${app.tokens.secret}")
    private String tokensSecret;
    private final UserTokenRepository tokenRepository;
    private final TokenHandlerRegistry handlerRegistry;

    @Override
    @Transactional
    public TokenCreationResult createToken(UUID userId, String type, Map<String, String> meta, Duration ttl) {
        String plain = Token.generatePlainToken();
        String hash = HashUtil.hmacSha256(tokensSecret, plain);

        UserToken token = new UserToken();
        token.setId(UUID.randomUUID());
        token.setUserId(userId);
        token.setType(type);
        token.setTokenHash(hash);

        try {
            token.setMeta(meta == null ? null : new ObjectMapper().writeValueAsString(meta));
        } catch (JsonProcessingException e) {
            throw new RuntimeException(e);
        }

        token.setExpiresAt(LocalDateTime.now().plus(ttl));
        token.setCreatedAt(LocalDateTime.now());
        tokenRepository.save(token);

        System.err.println("plain" + ": " + plain);
        System.err.println("hash" + ": " + hash);

        return new TokenCreationResult(token.getId(), plain, token.getExpiresAt());
    }

    @Override
    @Transactional
    public void confirm(String plain, String type, Map<String,String> params) {
        String hash = HashUtil.hmacSha256(tokensSecret, plain);

        UserToken token = tokenRepository.findByTokenHashAndTypeAndUsedFalse(hash, type)
                .orElseThrow(() -> new BusinessException(ErrorCode.INVALID_TOKEN));

        if (token.getExpiresAt().isBefore(LocalDateTime.now())) {
            throw new BusinessException(ErrorCode.TOKEN_EXPIRED);
        }

        TokenHandler handler = handlerRegistry.get(type);
        handler.handleConfirm(token, params == null ? Collections.emptyMap() : params);

        token.setUsed(true);

        tokenRepository.save(token);
    }
}
