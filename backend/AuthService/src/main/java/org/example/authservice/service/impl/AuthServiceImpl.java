package org.example.authservice.service.impl;

import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import org.example.authservice.dto.Signin;
import org.example.authservice.dto.token.TokenPair;
import org.example.authservice.entity.User;
import org.example.authservice.exception.BusinessException;
import org.example.authservice.exception.ErrorCode;
import org.example.authservice.jwt.JWTService;
import org.example.authservice.repository.UserRepository;
import org.example.authservice.security.CustomUserDetails;
import org.example.authservice.service.AuthService;
import org.example.authservice.service.RefreshTokenService;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseCookie;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.time.Duration;
import java.time.LocalDateTime;

@Service
@RequiredArgsConstructor
public class AuthServiceImpl implements AuthService {
    private final JWTService jwtService;
    private final UserRepository userRepository;
    private final AuthenticationManager authenticationManager;
    private final RefreshTokenService refreshTokenService;

    @Value("${jwt.refreshExpirationSeconds}")
    private int refreshExpirationSeconds;

    @Override
    @Transactional
    public String login(Signin signin, HttpServletResponse response) {
        Authentication authentication = authenticationManager.authenticate(
                new UsernamePasswordAuthenticationToken(
                        signin.email(), signin.password()
                )
        );

        CustomUserDetails customUserDetails = (CustomUserDetails) authentication.getPrincipal();
        User user = userRepository.findUserByEmail(customUserDetails.getUsername())
                .orElseThrow(() -> new BusinessException(ErrorCode.ERROR_SIGNIN));

        String accessToken = jwtService.generateAccessToken(user);
        String refreshToken = jwtService.generateRefreshToken(user);

        ResponseCookie cookie = ResponseCookie.from("refresh_token", refreshToken)
                .httpOnly(true)
                .secure(true)
                .path("/api/v1/auth")
                .maxAge(Duration.ofDays(refreshExpirationSeconds))
                .sameSite("Lax")
                .build();
        response.setHeader(HttpHeaders.SET_COOKIE, cookie.toString());

        refreshTokenService.saveRefreshJwt(refreshToken, user.getId(), null);

        user.setLastLogin(LocalDateTime.now());
        userRepository.save(user);

        return accessToken;
    }

    @Override
    @Transactional
    public void logout(String refreshCookie, HttpServletResponse response) {
        if (StringUtils.hasText(refreshCookie)) {
            try {
                refreshTokenService.revokeByHash(refreshCookie);
            } catch (Exception ex) {
                throw new BusinessException(ErrorCode.INVALID_REFRESH_TOKEN);
            }
        }

        ResponseCookie cookie = ResponseCookie.from("refresh_token", "")
                .path("/api/v1/auth/refresh")
                .httpOnly(true)
                .secure(true)
                .maxAge(0)
                .sameSite("Lax")
                .build();
        response.setHeader(HttpHeaders.SET_COOKIE, cookie.toString());
    }

    @Override
    @Transactional
    public TokenPair refresh(String refreshCookie, String deviceId, HttpServletResponse response) {
        TokenPair pair = refreshTokenService.rotateRefresh(refreshCookie, null);

        ResponseCookie cookie = ResponseCookie.from("refresh_token", pair.newRefreshJwt())
                .httpOnly(true)
                .secure(true)
                .path("/api/v1/auth/refresh")
                .maxAge(Duration.ofSeconds(refreshExpirationSeconds))
                .sameSite("None")
                .build();
        response.setHeader(HttpHeaders.SET_COOKIE, cookie.toString());

        return pair;
    }
}
