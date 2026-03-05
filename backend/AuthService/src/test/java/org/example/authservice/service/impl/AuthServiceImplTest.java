package org.example.authservice.service.impl;

import jakarta.servlet.http.HttpServletResponse;
import org.example.authservice.dto.Signin;
import org.example.authservice.dto.token.TokenPair;
import org.example.authservice.entity.User;
import org.example.authservice.exception.BusinessException;
import org.example.authservice.exception.ErrorCode;
import org.example.authservice.jwt.JWTService;
import org.example.authservice.repository.UserRepository;
import org.example.authservice.security.CustomUserDetails;
import org.example.authservice.service.RefreshTokenService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpHeaders;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class AuthServiceImplTest {
    @Mock
    private JWTService jwtService;
    @Mock
    private UserRepository userRepository;
    @Mock
    private AuthenticationManager authenticationManager;
    @Mock
    private RefreshTokenService refreshTokenService;
    @Mock
    private HttpServletResponse response;

    @InjectMocks
    private AuthServiceImpl authService;

    @BeforeEach
    void setUp() {
        int refreshExpirationSeconds = 5;
        ReflectionTestUtils.setField(authService, "refreshExpirationSeconds", refreshExpirationSeconds);
    }

    @Test
    void login_success_returnsAccessToken() {
        // given
        Signin signin = new Signin("user@mail.com", "password123password123");
        Authentication authentication = mock(Authentication.class);
        CustomUserDetails customUserDetails = mock(CustomUserDetails.class);
        when(customUserDetails.getUsername()).thenReturn(signin.email());
        when(authentication.getPrincipal()).thenReturn(customUserDetails);
        when(authenticationManager.authenticate(any(UsernamePasswordAuthenticationToken.class)))
                .thenReturn(authentication);
        User user = new User();
        user.setId(UUID.randomUUID());
        user.setEmail(signin.email());
        when(userRepository.findUserByEmail(signin.email())).thenReturn(Optional.of(user));
        String accessToken = "access.jwt.token";
        String refreshToken = "refresh.jwt.token";
        when(jwtService.generateAccessToken(user)).thenReturn(accessToken);
        when(jwtService.generateRefreshToken(user)).thenReturn(refreshToken);
        ArgumentCaptor<String> headerValueCaptor = ArgumentCaptor.forClass(String.class);

        // when
        String returnedAccess = authService.login(signin, response);

        // then
        assertThat(returnedAccess).isEqualTo(accessToken);
        verify(authenticationManager).authenticate(argThat(token ->
                token.getPrincipal().equals(signin.email()) && token.getCredentials().equals(signin.password())
        ));
        verify(userRepository).findUserByEmail(signin.email());
        verify(jwtService).generateAccessToken(user);
        verify(jwtService).generateRefreshToken(user);
        verify(refreshTokenService).saveRefreshJwt(eq(refreshToken), eq(user.getId()), isNull());
        verify(response).setHeader(eq(HttpHeaders.SET_COOKIE), headerValueCaptor.capture());
        String cookieHeader = headerValueCaptor.getValue();
        assertThat(cookieHeader).contains("refresh_token=" + refreshToken);
        assertThat(cookieHeader).contains("Path=/api/v1/auth");
        assertThat(cookieHeader).contains("HttpOnly");
        assertThat(cookieHeader).contains("SameSite=Lax");
    }

    @Test
    void login_userNotFound_throwsBusinessException() {
        // given
        Signin signin = new Signin("missing@mail.ru", "pwd");
        Authentication authentication = mock(Authentication.class);
        CustomUserDetails customUserDetails = mock(CustomUserDetails.class);
        when(customUserDetails.getUsername()).thenReturn(signin.email());
        when(authentication.getPrincipal()).thenReturn(customUserDetails);
        when(authenticationManager.authenticate(any(UsernamePasswordAuthenticationToken.class)))
                .thenReturn(authentication);
        when(userRepository.findUserByEmail(signin.email())).thenReturn(Optional.empty());

        // when / then
        BusinessException ex = assertThrows(BusinessException.class, () -> authService.login(signin, response));
        assertThat(ex.getErrorCode()).isEqualTo(ErrorCode.ERROR_SIGNIN);
        verify(jwtService, never()).generateAccessToken(any());
        verify(refreshTokenService, never()).saveRefreshJwt(anyString(), any(), any());
    }

    @Test
    void logout_withValidRefreshCookie_revokes_andSetsClearingCookie() {
        // given
        String refreshCookie = "some-refresh-jwt";
        doNothing().when(refreshTokenService).revokeByHash(refreshCookie);

        ArgumentCaptor<String> headerValueCaptor = ArgumentCaptor.forClass(String.class);

        // when
        authService.logout(refreshCookie, response);

        // then
        verify(refreshTokenService).revokeByHash(refreshCookie);
        verify(response).setHeader(eq(HttpHeaders.SET_COOKIE), headerValueCaptor.capture());
        String cookieHeader = headerValueCaptor.getValue();
        assertThat(cookieHeader).contains("refresh_token=");
        assertThat(cookieHeader).contains("Max-Age=0");
    }

    @Test
    void logout_whenRevokeThrows_throwsBusinessException() {
        // given
        String refreshCookie = "bad-refresh";
        doThrow(new BusinessException(ErrorCode.INVALID_REFRESH_TOKEN))
                .when(refreshTokenService)
                .revokeByHash(refreshCookie);

        // when / then
        BusinessException ex = assertThrows(BusinessException.class, () -> authService.logout(refreshCookie, response));
        assertThat(ex.getErrorCode()).isEqualTo(ErrorCode.INVALID_REFRESH_TOKEN);
        verifyNoInteractions(response);
    }

    @Test
    void logout_whenBlankCookie_stillSetsClearingCookie_andDoesNotRevoke() {
        // given
        String blank = "";
        // when
        authService.logout(blank, response);

        // then
        verify(refreshTokenService, never()).revokeByHash(anyString());
        verify(response).setHeader(eq(HttpHeaders.SET_COOKIE), anyString());
    }

    @Test
    void refresh_success_rotatesAndSetsCookie_andReturnsPair() {
        // given
        String oldCookie = "old-refresh";
        String newRefresh = "new-refresh";
        String newAccess = "new-access";
        TokenPair pair = new TokenPair(newAccess, newRefresh);

        when(refreshTokenService.rotateRefresh(oldCookie, null)).thenReturn(pair);

        ArgumentCaptor<String> headerValueCaptor = ArgumentCaptor.forClass(String.class);

        // when
        TokenPair returned = authService.refresh(oldCookie, null, response);

        // then
        assertThat(returned).isSameAs(pair);
        verify(refreshTokenService).rotateRefresh(oldCookie, null);
        verify(response).setHeader(eq(HttpHeaders.SET_COOKIE), headerValueCaptor.capture());
        String cookieHeader = headerValueCaptor.getValue();
        assertThat(cookieHeader).contains("refresh_token=" + newRefresh);
        assertThat(cookieHeader).contains("Path=/api/v1/auth/refresh");
        assertThat(cookieHeader).contains("SameSite=None");
    }
}