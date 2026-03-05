package org.example.authservice.service;

import lombok.RequiredArgsConstructor;
import org.example.authservice.aop.Auditable;
import org.example.authservice.dto.token.CleanupResult;
import org.example.authservice.repository.UserTokenRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;

@Service
@RequiredArgsConstructor
public class TokenCleanupService {
    private final UserTokenRepository tokenRepository;

    @Value("${app.tokens.cleanup.grace-minutes:10}")
    private long graceMinutes;

    @Transactional
    @Auditable(action = "CLEANUP_TOKENS", entityType = "UserToken")
    public CleanupResult cleanup() {
        LocalDateTime now = LocalDateTime.now();
        LocalDateTime threshold = now.minusMinutes(graceMinutes);

        int deletedExpired = tokenRepository.deleteExpiredToken(threshold);
        int deletedUsed = tokenRepository.deleteUsedToken();

        return new CleanupResult(deletedExpired, deletedUsed);
    }
}
