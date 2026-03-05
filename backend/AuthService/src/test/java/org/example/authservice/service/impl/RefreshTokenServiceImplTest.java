package org.example.authservice.service.impl;

import org.example.authservice.dto.token.TokenPair;
import org.example.authservice.entity.RefreshToken;
import org.example.authservice.entity.User;
import org.example.authservice.exception.BusinessException;
import org.example.authservice.exception.ErrorCode;
import org.example.authservice.jwt.JWTService;
import org.example.authservice.repository.RefreshTokenRepository;
import org.example.authservice.repository.UserRepository;
import org.example.authservice.utils.HashUtil;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

import java.time.Duration;
import java.time.LocalDateTime;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class RefreshTokenServiceImplTest {
    @Mock
    private JWTService jwtService;

    @Mock
    private UserRepository userRepository;

    @Mock
    private RefreshTokenRepository refreshTokenRepository;

    @InjectMocks
    private RefreshTokenServiceImpl refreshTokenService;

    private final String tokensSecret = "test-secret";
    private final long refreshTtlSeconds = 3600L;

    @BeforeEach
    void setUp() {
        ReflectionTestUtils.setField(refreshTokenService, "tokensSecret", tokensSecret);
        ReflectionTestUtils.setField(refreshTokenService, "refreshTtlSeconds", refreshTtlSeconds);
    }

    @Test
    void saveRefreshJwt_savesTokenAndReturnsId() {
        // given
        String refreshJwt = "refresh-token-plain";
        UUID userId = UUID.randomUUID();
        String deviceInfo = "device";

        ArgumentCaptor<RefreshToken> captor = ArgumentCaptor.forClass(RefreshToken.class);
        when(refreshTokenRepository
                .save(any(RefreshToken.class))).thenAnswer(invocation -> invocation.getArgument(0));

        // when
        UUID returnedId = refreshTokenService.saveRefreshJwt(refreshJwt, userId, deviceInfo);

        // then
        verify(refreshTokenRepository).save(captor.capture());
        RefreshToken saved = captor.getValue();
        assertThat(returnedId).isEqualTo(saved.getId());
        assertThat(saved.getUserId()).isEqualTo(userId);
        String expectedHash = HashUtil.hmacSha256(tokensSecret, refreshJwt);
        assertThat(saved.getTokenHash()).isEqualTo(expectedHash);
        assertThat(saved.getIssuedAt()).isNotNull();
        assertThat(saved.getExpiresAt()).isNotNull();
        long seconds = Duration.between(saved.getIssuedAt(), saved.getExpiresAt()).getSeconds();
        assertThat(seconds).isEqualTo(refreshTtlSeconds);
        assertThat(saved.isRevoked()).isFalse();
        assertThat(saved.getDeviceInfo()).isEqualTo(deviceInfo);
    }

    @Test
    void rotateRefresh_success_rotatesTokensAndReturnsTokenPair() {
        // given
        String oldRefreshJwt = "old-refresh-plain";
        String hash = HashUtil.hmacSha256(tokensSecret, oldRefreshJwt);
        UUID existingId = UUID.randomUUID();
        UUID userId = UUID.randomUUID();
        RefreshToken existing = new RefreshToken();
        existing.setId(existingId);
        existing.setUserId(userId);
        existing.setTokenHash(hash);
        existing.setRevoked(false);
        existing.setExpiresAt(LocalDateTime.now().plusMinutes(10));
        when(refreshTokenRepository.findByTokenHash(hash)).thenReturn(Optional.of(existing));
        User user = new User();
        user.setId(userId);
        when(userRepository.findById(userId)).thenReturn(Optional.of(user));
        when(jwtService.validateToken(oldRefreshJwt, user)).thenReturn(true);
        String newRefreshJwt = "new-refresh-plain";
        String newAccessJwt = "new-access-plain";
        when(jwtService.generateRefreshToken(user)).thenReturn(newRefreshJwt);
        when(jwtService.generateAccessToken(user)).thenReturn(newAccessJwt);
        when(refreshTokenRepository
                .save(any(RefreshToken.class))).thenAnswer(invocation -> invocation.getArgument(0));

        // when
        TokenPair pair = refreshTokenService.rotateRefresh(oldRefreshJwt, "device-1");

        // then
        assertThat(pair).isNotNull();
        assertThat(pair.newAccess()).isEqualTo(newAccessJwt);
        assertThat(pair.newRefreshJwt()).isEqualTo(newRefreshJwt);
        verify(refreshTokenRepository)
                .save(argThat(t ->
                        t.getId().equals(existingId) && t.isRevoked() && t.getReplacedBy() != null));
        verify(refreshTokenRepository, atLeast(1)).save(any(RefreshToken.class));
        verify(jwtService).validateToken(oldRefreshJwt, user);
        verify(jwtService).generateRefreshToken(user);
        verify(jwtService).generateAccessToken(user);
    }

    @Test
    void rotateRefresh_tokenNotFound_throwsInvalidRefreshToken() {
        // given
        String oldRefreshJwt = "not-found";
        String hash = HashUtil.hmacSha256(tokensSecret, oldRefreshJwt);
        when(refreshTokenRepository.findByTokenHash(hash)).thenReturn(Optional.empty());

        // when / then
        BusinessException ex = assertThrows(BusinessException.class, () ->
                refreshTokenService.rotateRefresh(oldRefreshJwt, null));
        assertThat(ex.getErrorCode()).isEqualTo(ErrorCode.INVALID_REFRESH_TOKEN);
    }

    @Test
    void rotateRefresh_revokedOrExpired_revokesAllAndThrows() {
        // given
        String oldRefreshJwt = "old-revoked";
        String hash = HashUtil.hmacSha256(tokensSecret, oldRefreshJwt);
        RefreshToken existing = new RefreshToken();
        existing.setId(UUID.randomUUID());
        existing.setUserId(UUID.randomUUID());
        existing.setRevoked(true);
        existing.setExpiresAt(LocalDateTime.now().plusMinutes(10));
        when(refreshTokenRepository.findByTokenHash(hash)).thenReturn(Optional.of(existing));

        // when / then
        BusinessException ex = assertThrows(BusinessException.class, () ->
                refreshTokenService.rotateRefresh(oldRefreshJwt, null));
        assertThat(ex.getErrorCode()).isEqualTo(ErrorCode.INVALID_REFRESH_TOKEN);
        verify(refreshTokenRepository).revokeAllByUserId(existing.getUserId());
    }

    @Test
    void rotateRefresh_expired_revokesAllAndThrows() {
        // given
        String oldRefreshJwt = "old-expired";
        String hash = HashUtil.hmacSha256(tokensSecret, oldRefreshJwt);
        RefreshToken existing = new RefreshToken();
        existing.setId(UUID.randomUUID());
        existing.setUserId(UUID.randomUUID());
        existing.setRevoked(false);
        existing.setExpiresAt(LocalDateTime.now().minusMinutes(1));
        when(refreshTokenRepository.findByTokenHash(hash)).thenReturn(Optional.of(existing));

        // when / then
        BusinessException ex = assertThrows(BusinessException.class, () ->
                refreshTokenService.rotateRefresh(oldRefreshJwt, null));
        assertThat(ex.getErrorCode()).isEqualTo(ErrorCode.INVALID_REFRESH_TOKEN);
        verify(refreshTokenRepository).revokeAllByUserId(existing.getUserId());
    }

    @Test
    void rotateRefresh_userNotFound_throwsUserNotFound() {
        // given
        String oldRefreshJwt = "old-refresh";
        String hash = HashUtil.hmacSha256(tokensSecret, oldRefreshJwt);
        RefreshToken existing = new RefreshToken();
        existing.setId(UUID.randomUUID());
        existing.setUserId(UUID.randomUUID());
        existing.setRevoked(false);
        existing.setExpiresAt(LocalDateTime.now().plusMinutes(5));
        when(refreshTokenRepository.findByTokenHash(hash)).thenReturn(Optional.of(existing));
        when(userRepository.findById(existing.getUserId())).thenReturn(Optional.empty());

        // when / then
        BusinessException ex = assertThrows(BusinessException.class, () ->
                refreshTokenService.rotateRefresh(oldRefreshJwt, null));
        assertThat(ex.getErrorCode()).isEqualTo(ErrorCode.USER_NOT_FOUND);
    }

    @Test
    void revokeByHash_existing_revokesById() {
        // given
        String refreshJwt = "to-revoke";
        String hash = HashUtil.hmacSha256(tokensSecret, refreshJwt);
        RefreshToken token = new RefreshToken();
        token.setId(UUID.randomUUID());
        token.setTokenHash(hash);
        when(refreshTokenRepository.findByTokenHash(hash)).thenReturn(Optional.of(token));

        // when
        refreshTokenService.revokeByHash(refreshJwt);

        // then
        verify(refreshTokenRepository).revokeById(token.getId());
    }

    @Test
    void revokeByHash_notFound_throwsInvalidRefreshToken() {
        // given
        String refreshJwt = "unknown";
        String hash = HashUtil.hmacSha256(tokensSecret, refreshJwt);
        when(refreshTokenRepository.findByTokenHash(hash)).thenReturn(Optional.empty());

        // when / then
        BusinessException ex = assertThrows(BusinessException.class, () ->
                refreshTokenService.revokeByHash(refreshJwt));
        assertThat(ex.getErrorCode()).isEqualTo(ErrorCode.INVALID_REFRESH_TOKEN);
        verify(refreshTokenRepository, never()).revokeById(any());
    }

    @Test
    void revokeAllForUser_callsRepository() {
        // given
        UUID userId = UUID.randomUUID();

        // when
        refreshTokenService.revokeAllForUser(userId);

        // then
        verify(refreshTokenRepository).revokeAllByUserId(userId);
    }

    @Test
    void cleanup_delegatesToRepository_andReturnsCount() {
        // given
        int expected = 42;
        when(refreshTokenRepository.cleanupExpiredOrOldRevoked(any(LocalDateTime.class), any(LocalDateTime.class)))
                .thenReturn(expected);

        // when
        int result = refreshTokenService.cleanup();

        // then
        assertThat(result).isEqualTo(expected);
        verify(refreshTokenRepository).cleanupExpiredOrOldRevoked(any(LocalDateTime.class), any(LocalDateTime.class));
    }
}