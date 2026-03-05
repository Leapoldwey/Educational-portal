package org.example.authservice.service.impl;

import lombok.RequiredArgsConstructor;
import org.example.authservice.aop.Auditable;
import org.example.authservice.dto.token.TokenPair;
import org.example.authservice.entity.RefreshToken;
import org.example.authservice.entity.User;
import org.example.authservice.exception.BusinessException;
import org.example.authservice.exception.ErrorCode;
import org.example.authservice.jwt.JWTService;
import org.example.authservice.repository.RefreshTokenRepository;
import org.example.authservice.repository.UserRepository;
import org.example.authservice.service.RefreshTokenService;
import org.example.authservice.utils.HashUtil;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class RefreshTokenServiceImpl implements RefreshTokenService {
    private final JWTService jwtService;
    private final UserRepository userRepository;
    private final RefreshTokenRepository refreshTokenRepository;

    @Value("${app.tokens.secret}")
    private String tokensSecret;
    @Value("${jwt.refreshExpirationSeconds}")
    private long refreshTtlSeconds;

    @Override
    @Transactional
    public UUID saveRefreshJwt(String refreshJwt, UUID userId, String deviceInfo) {
        String hash = HashUtil.hmacSha256(tokensSecret, refreshJwt);

        RefreshToken token = new RefreshToken();
        token.setId(UUID.randomUUID());
        token.setUserId(userId);
        token.setTokenHash(hash);
        token.setIssuedAt(LocalDateTime.now());
        token.setExpiresAt(LocalDateTime.now().plusSeconds(refreshTtlSeconds));
        token.setRevoked(false);
        token.setDeviceInfo(deviceInfo);
        refreshTokenRepository.save(token);

        return token.getId();
    }

    @Override
    @Transactional
    @Auditable(action = "ROTATE_REFRESH_JWT", entityType = "RefreshToken")
    public TokenPair rotateRefresh(String refreshJwt, String deviceInfo) {
        String hash = HashUtil.hmacSha256(tokensSecret, refreshJwt);

        RefreshToken existing = refreshTokenRepository.findByTokenHash(hash)
                .orElseThrow(() -> new BusinessException(ErrorCode.INVALID_REFRESH_TOKEN));

        if (existing.isRevoked() || existing.getExpiresAt().isBefore(LocalDateTime.now())) {
            refreshTokenRepository.revokeAllByUserId(existing.getUserId());

            throw new BusinessException(ErrorCode.INVALID_REFRESH_TOKEN);
        }

        User user = userRepository.findById(existing.getUserId())
                .orElseThrow(() -> new BusinessException(ErrorCode.USER_NOT_FOUND));

        jwtService.validateToken(refreshJwt, user);

        String newRefreshJwt = jwtService.generateRefreshToken(user);

        UUID newTokenId = saveRefreshJwt(newRefreshJwt, existing.getUserId(), deviceInfo);

        existing.setRevoked(true);
        existing.setReplacedBy(newTokenId);
        refreshTokenRepository.save(existing);

        String newAccess = jwtService.generateAccessToken(user);

        return new TokenPair(newAccess, newRefreshJwt);
    }

    @Override
    @Transactional
    @Auditable(action = "REVOKE_REFRESH_JWT_BY_HASH", entityType = "RefreshToken")
    public void revokeByHash(String refreshJwt) {
        String hash = HashUtil.hmacSha256(tokensSecret, refreshJwt);

        RefreshToken token = refreshTokenRepository.findByTokenHash(hash)
                .orElseThrow(() -> new BusinessException(ErrorCode.INVALID_REFRESH_TOKEN));

        if (token != null) {
            refreshTokenRepository.revokeById(token.getId());
        }
    }

    @Override
    @Transactional
    @Auditable(action = "REVOKE_ALL_REFRESH_JWT", entityType = "RefreshToken")
    public void revokeAllForUser(UUID userId) {
        refreshTokenRepository.revokeAllByUserId(userId);
    }

    @Override
    @Transactional
    @Auditable(action = "CLEANUP_REFRESH_JWT", entityType = "RefreshToken")
    public int cleanup() {
        LocalDateTime threshold = LocalDateTime.now().minusDays(90);
        LocalDateTime olderRevokedThan = LocalDateTime.now().minusDays(7);
        return refreshTokenRepository.cleanupExpiredOrOldRevoked(threshold, olderRevokedThan);
    }
}
