package org.example.authservice.controller;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.example.authservice.dto.ConfirmRequest;
import org.example.authservice.dto.Signin;
import org.example.authservice.dto.token.TokenPair;
import org.example.authservice.dto.user.CreatedUser;
import org.example.authservice.dto.user.CreatingUser;
import org.example.authservice.dto.user.UserDto;
import org.example.authservice.service.AuthService;
import org.example.authservice.service.RateLimiterService;
import org.example.authservice.service.UserService;
import org.example.authservice.service.UserTokenService;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.validation.BindException;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.security.SecurityRequirements;

import java.util.Collections;
import java.util.Map;
import java.util.UUID;

@RestController
@RequiredArgsConstructor
@RequestMapping("/api/v1/auth")
@Tag(name = "Аутентификация", description = "Регистрация, вход, выход, обновление токена")
public class AuthController {
    private final UserService userService;
    private final AuthService authService;
    private final UserTokenService userTokenService;
    private final RateLimiterService rateLimiterService;

    @Value("${jwt.accessExpirationSeconds}")
    private String expires_access;

    @Operation(summary = "Текущий пользователь", description = "Возвращает профиль аутентифицированного пользователя")
    @ApiResponses({@ApiResponse(responseCode = "200", description = "OK"),
            @ApiResponse(responseCode = "401", description = "Не авторизован")})
    @SecurityRequirement(name = "bearerAuth")
    @GetMapping("/me")
    public ResponseEntity<UserDto> myProfile(@AuthenticationPrincipal Jwt jwt) {
        return new ResponseEntity<>(
                userService.findById(UUID.fromString(jwt.getSubject())),
                HttpStatus.OK
        );
    }

    @Operation(summary = "Регистрация", description = "Регистрация нового пользователя")
    @ApiResponses({@ApiResponse(responseCode = "201", description = "Пользователь создан"),
            @ApiResponse(responseCode = "400", description = "Ошибка валидации")})
    @SecurityRequirements(value = {})
    @PostMapping("/register")
    public ResponseEntity<CreatedUser> register(@Valid @RequestBody CreatingUser creatingUser,
                                                BindingResult bindingResult,
                                                HttpServletRequest request) throws BindException {
        if (bindingResult.hasErrors()) {
            throw new BindException(bindingResult);
        }
        String ip = extractClientIp(request);
        if (!rateLimiterService.consumeRegisterEmailQuota(ip)) {
            return ResponseEntity.status(HttpStatus.TOO_MANY_REQUESTS).build();
        }

        return new ResponseEntity<>(userService.create(creatingUser), HttpStatus.CREATED);
    }

    @Operation(summary = "Вход", description = "Аутентификация по email и паролю. Возвращает access_token, устанавливает refresh_token в cookie")
    @ApiResponses({@ApiResponse(responseCode = "200", description = "Успешный вход"),
            @ApiResponse(responseCode = "401", description = "Неверные учетные данные")})
    @SecurityRequirements(value = {})
    @PostMapping("/login")
    public ResponseEntity<?> login(@Valid @RequestBody Signin signin, HttpServletResponse response,
                                   BindingResult bindingResult) throws BindException {
        if (bindingResult.hasErrors()) {
            throw new BindException(bindingResult);
        }

        if (!rateLimiterService.consumeLoginEmailQuota(signin.email())) {
            return ResponseEntity.status(HttpStatus.TOO_MANY_REQUESTS).build();
        }

        try {
            String accessToken = authService.login(signin, response);
            return new ResponseEntity<>(
                    Map.of("access_token", accessToken, "expires_in", expires_access), HttpStatus.OK);
        } catch (BadCredentialsException e) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body("Invalid credentials");
        }
    }

    @Operation(summary = "Выход", description = "Инвалидация refresh токена")
    @ApiResponses({@ApiResponse(responseCode = "200", description = "OK")})
    @SecurityRequirement(name = "bearerAuth")
    @PostMapping("/logout")
    public ResponseEntity<Void> logout(
            @CookieValue(name = "refresh_token", required = false) String refreshCookie,
            HttpServletResponse response) {

        authService.logout(refreshCookie, response);

        return ResponseEntity.ok().build();
    }

    @Operation(summary = "Обновление токена", description = "Получение нового access_token по refresh_token из cookie")
    @ApiResponses({@ApiResponse(responseCode = "200", description = "OK"),
            @ApiResponse(responseCode = "401", description = "Refresh токен отсутствует или невалиден")})
    @SecurityRequirements(value = {})
    @PostMapping("/refresh")
    public ResponseEntity<?> refresh(@CookieValue(name="refresh_token", required=false) String refreshCookie,
                                     HttpServletResponse response) {
        if (refreshCookie == null) {
            return ResponseEntity.status(401).build();
        }

        TokenPair pair = authService.refresh(refreshCookie, null, response);

        return ResponseEntity.ok(Map.of("access_token", pair.newAccess()));
    }


    @Operation(summary = "Подтверждение (POST)", description = "Подтверждение email, сброса пароля и т.п. по токену")
    @ApiResponses({@ApiResponse(responseCode = "200", description = "OK")})
    @SecurityRequirements(value = {})
    @PostMapping("/confirm")
    public ResponseEntity<Void> confirm(@RequestBody ConfirmRequest req) {
        userTokenService.confirm(req.token(), req.type(), req.params());
        return ResponseEntity.ok().build();
    }

    @Operation(summary = "Подтверждение (GET)", description = "Подтверждение по query-параметрам token и type")
    @ApiResponses({@ApiResponse(responseCode = "200", description = "OK")})
    @SecurityRequirements(value = {})
    @GetMapping("/confirm")
    public ResponseEntity<Void> confirm(@RequestParam String token, @RequestParam String type) {
        userTokenService.confirm(token, type, Collections.emptyMap());
        return ResponseEntity.ok().build();
    }

    private String extractClientIp(HttpServletRequest req) {
        String f = req.getHeader("X-Forwarded-For");
        if (f != null && !f.isBlank()) return f.split(",")[0].trim();
        return req.getRemoteAddr();
    }
}
