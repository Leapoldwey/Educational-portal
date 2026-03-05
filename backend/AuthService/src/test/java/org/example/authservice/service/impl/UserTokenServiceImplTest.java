package org.example.authservice.service.impl;

import org.example.authservice.dto.token.TokenCreationResult;
import org.example.authservice.entity.UserToken;
import org.example.authservice.exception.BusinessException;
import org.example.authservice.exception.ErrorCode;
import org.example.authservice.repository.UserTokenRepository;
import org.example.authservice.service.TokenHandler;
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
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class UserTokenServiceImplTest {
    @Mock
    private UserTokenRepository tokenRepository;

    @Mock
    private TokenHandlerRegistry handlerRegistry;

    @InjectMocks
    private UserTokenServiceImpl userTokenService;

    private final String tokensSecret = "test-secret-key";

    @BeforeEach
    void setUp() {
        ReflectionTestUtils.setField(userTokenService, "tokensSecret", tokensSecret);
    }

    @Test
    void createToken_withMeta_savesTokenAndReturnsResult() {
        // given
        UUID userId = UUID.randomUUID();
        Map<String, String> meta = Map.of("k", "v");
        ArgumentCaptor<UserToken> captor = ArgumentCaptor.forClass(UserToken.class);

        when(tokenRepository.save(any(UserToken.class))).thenAnswer(invocation -> invocation.getArgument(0));

        // when
        TokenCreationResult result = userTokenService.createToken(userId, "VERIFICATION", meta, Duration.ofHours(24));

        // then
        assertThat(result).isNotNull();
        assertThat(result.tokenId()).isNotNull();
        assertThat(result.plain()).isNotNull();
        assertThat(result.expiresAt()).isAfter(LocalDateTime.now());
        verify(tokenRepository).save(captor.capture());
        UserToken saved = captor.getValue();
        assertThat(saved.getId()).isEqualTo(result.tokenId());
        assertThat(saved.getUserId()).isEqualTo(userId);
        assertThat(saved.getType()).isEqualTo("VERIFICATION");
        String expectedHash = HashUtil.hmacSha256(tokensSecret, result.plain());
        assertThat(saved.getTokenHash()).isEqualTo(expectedHash);
        assertThat(saved.getMeta()).isNotNull();
        assertThat(saved.getMeta()).contains("\"k\"").contains("\"v\"");
        assertThat(saved.getExpiresAt()).isEqualTo(result.expiresAt());
        assertThat(saved.getCreatedAt()).isNotNull();
    }

    @Test
    void createToken_withNullMeta_setsNullMeta() {
        // given
        UUID userId = UUID.randomUUID();
        when(tokenRepository.save(any(UserToken.class))).thenAnswer(invocation -> invocation.getArgument(0));
        ArgumentCaptor<UserToken> captor = ArgumentCaptor.forClass(UserToken.class);

        // when
        TokenCreationResult result = userTokenService.createToken(userId, "SOME_TYPE", null, Duration.ofMinutes(10));

        // then
        verify(tokenRepository).save(captor.capture());
        UserToken saved = captor.getValue();
        assertThat(saved.getMeta()).isNull();
        assertThat(result.plain()).isNotEmpty();
    }

    @Test
    void confirm_validToken_handlerInvoked_andTokenMarkedUsed() {
        // given
        String plain = "plain-token";
        String hash = HashUtil.hmacSha256(tokensSecret, plain);
        String type = "PASSWORD_RESET";
        UUID tokenId = UUID.randomUUID();
        UserToken token = new UserToken();
        token.setId(tokenId);
        token.setTokenHash(hash);
        token.setType(type);
        token.setUsed(false);
        token.setExpiresAt(LocalDateTime.now().plusHours(1));
        when(tokenRepository.findByTokenHashAndTypeAndUsedFalse(hash, type)).thenReturn(Optional.of(token));
        TokenHandler handler = mock(TokenHandler.class);
        when(handlerRegistry.get(type)).thenReturn(handler);
        when(tokenRepository.save(any(UserToken.class))).thenAnswer(invocation -> invocation.getArgument(0));
        Map<String, String> params = Map.of("x", "y");

        // when
        userTokenService.confirm(plain, type, params);

        // then
        verify(handler).handleConfirm(token, params);
        assertThat(token.isUsed()).isTrue();
        verify(tokenRepository).save(token);
    }

    @Test
    void confirm_tokenNotFound_throwsInvalidToken() {
        // given
        String plain = "unknown";
        String hash = HashUtil.hmacSha256(tokensSecret, plain);
        String type = "TYPE";

        when(tokenRepository.findByTokenHashAndTypeAndUsedFalse(hash, type)).thenReturn(Optional.empty());

        // when / then
        BusinessException ex = assertThrows(BusinessException.class, () -> userTokenService.confirm(plain, type, null));
        assertThat(ex.getErrorCode()).isEqualTo(ErrorCode.INVALID_TOKEN);
    }

    @Test
    void confirm_tokenExpired_throwsTokenExpired() {
        // given
        String plain = "expired";
        String hash = HashUtil.hmacSha256(tokensSecret, plain);
        String type = "TYPE";
        UserToken token = new UserToken();
        token.setId(UUID.randomUUID());
        token.setTokenHash(hash);
        token.setType(type);
        token.setUsed(false);
        token.setExpiresAt(LocalDateTime.now().minusMinutes(1));
        when(tokenRepository.findByTokenHashAndTypeAndUsedFalse(hash, type)).thenReturn(Optional.of(token));

        // when / then
        BusinessException ex = assertThrows(BusinessException.class, () -> userTokenService.confirm(plain, type, null));
        assertThat(ex.getErrorCode()).isEqualTo(ErrorCode.TOKEN_EXPIRED);
    }
}







