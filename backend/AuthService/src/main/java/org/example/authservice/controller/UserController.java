package org.example.authservice.controller;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.example.authservice.dto.user.*;
import org.example.authservice.service.RateLimiterService;
import org.example.authservice.service.UserService;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.validation.BindException;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;

import java.util.UUID;

@RestController
@RequiredArgsConstructor
@RequestMapping("/api/v1/users")
@Tag(name = "Пользователи", description = "CRUD пользователей, смена пароля, восстановление доступа")
public class UserController {
    private final UserService userService;
    private final RateLimiterService limiterService;

    @Operation(summary = "Создать пользователя", description = "Требуется роль ADMIN или SUPERADMIN")
    @ApiResponses({@ApiResponse(responseCode = "201", description = "Создан"),
            @ApiResponse(responseCode = "403", description = "Доступ запрещен")})
    @SecurityRequirement(name = "bearerAuth")
    @PostMapping
    @PreAuthorize("hasAnyRole('ADMIN', 'SUPERADMIN')")
    public ResponseEntity<CreatedUser> create(@Valid @RequestBody CreatingUser creatingUser,
                                              BindingResult bindingResult) throws BindException {
        if (bindingResult.hasErrors()) {
            throw new BindException(bindingResult);
        }

        return new ResponseEntity<>(
                userService.create(creatingUser),
                HttpStatus.CREATED
        );
    }

    @Operation(summary = "Список пользователей", description = "Пагинированный список. Требуется ADMIN/SUPERADMIN")
    @ApiResponses({@ApiResponse(responseCode = "200", description = "OK")})
    @SecurityRequirement(name = "bearerAuth")
    @GetMapping
    @PreAuthorize("hasAnyRole('ADMIN', 'SUPERADMIN')")
    public ResponseEntity<Page<UserDto>> findAll(
            @PageableDefault(size = 20, sort = "createdAt", direction = Sort.Direction.DESC) Pageable pageable) {
        return new ResponseEntity<>(
                userService.findAll(pageable),
                HttpStatus.OK
        );
    }

    @Operation(summary = "Пользователь по ID")
    @ApiResponses({@ApiResponse(responseCode = "200", description = "OK"),
            @ApiResponse(responseCode = "404", description = "Не найден")})
    @SecurityRequirement(name = "bearerAuth")
    @GetMapping("/{id}")
    @PreAuthorize("hasAnyRole('ADMIN', 'SUPERADMIN')")
    public ResponseEntity<UserDto> findById(@PathVariable("id") UUID id) {
        return new ResponseEntity<>(
                userService.findById(id),
                HttpStatus.OK
        );
    }

    @Operation(summary = "Поиск по email")
    @ApiResponses({@ApiResponse(responseCode = "200", description = "OK")})
    @SecurityRequirement(name = "bearerAuth")
    @GetMapping("/search")
    @PreAuthorize("hasAnyRole('ADMIN', 'SUPERADMIN')")
    public ResponseEntity<Page<UserDto>> findUsersByEmail(
            @RequestParam("email") String email,
            @PageableDefault(size = 20) Pageable pageable) {
        return new ResponseEntity<>(
                userService.findUsersByEmail(
                        email,
                        pageable
                ),
                HttpStatus.OK
        );
    }

    @Operation(summary = "Email по ID (внутренний)", description = "Только для внутренних вызовов (SCOPE_internal)")
    @ApiResponses({@ApiResponse(responseCode = "200", description = "OK")})
    @SecurityRequirement(name = "bearerAuth")
    @GetMapping("/email/{id}")
    @PreAuthorize("hasAuthority('SCOPE_internal')")
    public ResponseEntity<UserEmailDto> findEmailById(@PathVariable("id") UUID id) {
        return new ResponseEntity<>(
                userService.findEmailById(id),
                HttpStatus.OK
        );
    }

    @Operation(summary = "Смена пароля")
    @ApiResponses({@ApiResponse(responseCode = "200", description = "OK"),
            @ApiResponse(responseCode = "400", description = "Ошибка валидации")})
    @SecurityRequirement(name = "bearerAuth")
    @PostMapping("/{id}/change-password")
    public ResponseEntity<Void> changePassword(@PathVariable UUID id,
                                               @Valid @RequestBody ChangePassword changePassword,
                                               BindingResult bindingResult) throws BindException {
        if (bindingResult.hasErrors()) {
            throw new BindException(bindingResult);
        }

        userService.changePassword(id, changePassword);

        return ResponseEntity.ok().build();
    }

    @Operation(summary = "Восстановление пароля", description = "Отправка письма со ссылкой для сброса пароля")
    @ApiResponses({@ApiResponse(responseCode = "202", description = "Принято"),
            @ApiResponse(responseCode = "429", description = "Превышен лимит запросов")})
    @io.swagger.v3.oas.annotations.security.SecurityRequirements(value = {})
    @PostMapping("/forgot-password")
    public ResponseEntity<Void> forgotPassword(@RequestBody ForgotEmail dto, HttpServletRequest request) {
        String ip = extractClientIp(request);
        if (!limiterService.consumeIpForgotQuota(ip) || !limiterService.consumeForgotEmailQuota(dto.email())) {
            return ResponseEntity.status(HttpStatus.TOO_MANY_REQUESTS).build();
        }

        userService.forgotPassword(dto);

        return ResponseEntity.accepted().build();
    }

    @Operation(summary = "Смена email")
    @ApiResponses({@ApiResponse(responseCode = "200", description = "OK"),
            @ApiResponse(responseCode = "400", description = "Ошибка валидации")})
    @SecurityRequirement(name = "bearerAuth")
    @PostMapping("/{id}/change-email")
    public ResponseEntity<Void> changeEmail(@PathVariable UUID id,
                                            @Valid
                                            @RequestBody ChangeEmail dto,
                                            BindingResult bindingResult) throws BindException {
        if (bindingResult.hasErrors()) {
            throw new BindException(bindingResult);
        }

        userService.changeEmail(id, dto);
        return ResponseEntity.ok().build();
    }

    private String extractClientIp(HttpServletRequest req) {
        String f = req.getHeader("X-Forwarded-For");
        if (f != null && !f.isBlank()) return f.split(",")[0].trim();
        return req.getRemoteAddr();
    }
}
