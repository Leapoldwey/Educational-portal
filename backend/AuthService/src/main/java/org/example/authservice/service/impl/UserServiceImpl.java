package org.example.authservice.service.impl;

import io.micrometer.core.instrument.Tags;
import lombok.RequiredArgsConstructor;
import org.example.authservice.aop.Auditable;
import org.example.authservice.dto.token.TokenCreationResult;
import org.example.authservice.dto.user.*;
import org.example.authservice.entity.Role;
import org.example.authservice.entity.User;
import org.example.authservice.enums.Status;
import org.example.authservice.exception.BusinessException;
import org.example.authservice.exception.ErrorCode;
import org.example.authservice.mapper.UserMapper;
import org.example.authservice.metrics.DynamicCounters;
import org.example.authservice.repository.RoleRepository;
import org.example.authservice.repository.UserRepository;
import org.example.authservice.service.*;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;
import java.time.LocalDateTime;
import java.util.*;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class UserServiceImpl implements UserService {
    private final UserMapper userMapper;
    private final DynamicCounters counters;
    private final UserRepository userRepository;
    private final RoleRepository roleRepository;
    private final PasswordEncoder passwordEncoder;
    private final OutboxPublisher outboxPublisher;
    private final UserTokenService userTokenService;
    private final RefreshTokenService refreshTokenService;

    @Override
    @Transactional
    @Auditable(action = "CREATE_USER", entityType = "User")
    public CreatedUser create(CreatingUser userDto) {
        if (userRepository.existsUserByEmail(userDto.email())) {
            throw new BusinessException(ErrorCode.EMAIL_ALREADY_EXIST, userDto.email());
        }

        User user = new User();
        user.setId(UUID.randomUUID());
        user.setEmail(userDto.email());
        user.setPassword(passwordEncoder.encode(userDto.password()));
        user.setStatus(Status.UNVERIFIED);
        user.setCreatedAt(LocalDateTime.now());

        Role role = roleRepository.findByName("ROLE_STUDENT")
                .orElseThrow(() -> new BusinessException(ErrorCode.ROLE_NOT_FOUND, "ROLE_STUDENT"));
        user.setRoles(Set.of(role));

        userRepository.save(user);

        String tokenType = "VERIFICATION";

        TokenCreationResult token =
                userTokenService.createToken(user.getId(), tokenType, null, Duration.ofHours(24));

        outboxPublisher.publishTokenEvent(
                token,
                user.getId(),
                user.getEmail(),
                "CREATE_USER",
                tokenType,
                "auth.created"
        );

        counters.counter(
                "auth.service.user.processed_total",
                Tags.of("entity", "user",
                        "operation", "created")
        ).increment();

        return userMapper.toCreatedDto(user);
    }

    @Override
    @Transactional(readOnly = true)
    @Auditable(action = "FIND_USER_BY_ID", entityType = "User")
    public UserDto findById(UUID id) {
        return userMapper.toDto(
                userRepository.findById(id)
                        .orElseThrow(() -> new BusinessException(ErrorCode.USER_NOT_FOUND, id.toString()))
        );
    }

    @Override
    @Transactional(readOnly = true)
    public Page<UserDto> findUsersByEmail(String email, Pageable pageable) {
        if (email.isEmpty() || email.length() > 255) {
            throw new BusinessException(ErrorCode.VALIDATION_EXCEPTION, "title", 1, 255);
        }

        Page<UUID> idsPage = userRepository.findIdsByEmail(email, pageable);

        if (idsPage.isEmpty()) {
            return new PageImpl<>(Collections.emptyList(), pageable, idsPage.getTotalElements());
        }

        List<User> users = userRepository.findAllByIdInWithRoles(idsPage.getContent());

        Map<UUID, User> userMap = users.stream()
                .collect(Collectors.toMap(
                        User::getId,
                        Function.identity(),
                        (existing, replacement) -> existing)
                );

        List<UserDto> dtos = idsPage.getContent().stream()
                .map(userMap::get)
                .filter(Objects::nonNull)
                .map(userMapper::toDto)
                .toList();

        return new PageImpl<>(dtos, pageable, idsPage.getTotalElements());
    }

    @Override
    public UserEmailDto findEmailById(UUID id) {
        User user = userRepository.findById(id)
                .orElseThrow(() -> new BusinessException(ErrorCode.USER_NOT_FOUND, id.toString()));

        return new UserEmailDto(user.getId(), user.getEmail());
    }

    @Override
    @Transactional(readOnly = true)
    public Page<UserDto> findAll(Pageable pageable) {
        Page<UUID> idsPage = userRepository.findIds(pageable);
        if (idsPage.isEmpty()) {
            return new PageImpl<>(Collections.emptyList(), pageable, idsPage.getTotalElements());
        }

        List<User> users = userRepository.findAllByIdInWithRoles(idsPage.getContent());

        Map<UUID, User> byId = users.stream()
                .collect(Collectors.toMap(
                        User::getId,
                        Function.identity(),
                        (existing, replacement) -> existing)
                );

        List<UserDto> dtos = idsPage.getContent().stream()
                .map(byId::get)
                .filter(Objects::nonNull)
                .map(userMapper::toDto)
                .toList();

        return new PageImpl<>(dtos, pageable, idsPage.getTotalElements());
    }

    @Override
    @Transactional
    @Auditable(action = "CONFIRM_EMAIL_VERIFICATION", entityType = "User")
    public void confirmEmailVerification(UUID userId) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new BusinessException(ErrorCode.USER_NOT_FOUND, userId.toString()));

        user.setStatus(Status.ACTIVE);

        userRepository.save(user);

        outboxPublisher.confirmEmailVerifEvent(userId, user.getEmail(), LocalDateTime.now());

        counters.counter(
                "auth.service.user.processed_total",
                Tags.of("entity", "user",
                        "operation", "confirmed")
        ).increment();
    }

    @Override
    @Transactional
    @Auditable(action = "CHANGE_PASSWORD", entityType = "User")
    public void changePassword(UUID userId, ChangePassword changePassword) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new BusinessException(ErrorCode.USER_NOT_FOUND, userId.toString()));

        if (!passwordEncoder.matches(changePassword.oldPassword(), user.getPassword())) {
            throw new BusinessException(ErrorCode.ERROR_CHANGE_PASSWORD);
        }
        if (passwordEncoder.matches(changePassword.oldPassword(), changePassword.newPassword())) {
            throw new BusinessException(ErrorCode.ERROR_CHANGE_PASSWORD);
        }

        user.setPassword(passwordEncoder.encode(changePassword.newPassword()));

        userRepository.save(user);

        outboxPublisher.changePassEvent(userId, user.getEmail(), LocalDateTime.now());

        counters.counter(
                "auth.service.user.processed_total",
                Tags.of("entity", "user",
                        "operation", "changed-password")
        ).increment();
    }

    @Override
    @Transactional
    @Auditable(action = "INITIAL_FORGET_PASSWORD", entityType = "User")
    public void forgotPassword(ForgotEmail forgotEmail) {
        User user = userRepository.findUserByEmail(forgotEmail.email().trim().toLowerCase())
                .orElse(null);

        if (user == null) {
            return;
        }

        String tokenType = "PASSWORD_RESET";

        TokenCreationResult token =
                userTokenService.createToken(user.getId(), "PASSWORD_RESET", null, Duration.ofHours(24));

        outboxPublisher.publishTokenEvent(
                token,
                user.getId(),
                forgotEmail.email(),
                "FORGOT_PASSWORD",
                tokenType,
                "auth.forgot-pass"
        );
    }

    @Override
    @Transactional
    @Auditable(action = "CONFIRM_FORGET_PASSWORD", entityType = "User")
    public void confirmPasswordReset(UUID userId, String newPassword) {
        if (newPassword == null || newPassword.isBlank()) {
            throw new BusinessException(ErrorCode.PASSWORD_IS_NOT_VALID);
        }

        if (newPassword.length() < 12 || newPassword.length() > 254) {
            throw new BusinessException(ErrorCode.PASSWORD_IS_NOT_VALID);
        }

        User user = userRepository.findById(userId)
                .orElseThrow(() -> new BusinessException(ErrorCode.USER_NOT_FOUND));

        if (passwordEncoder.matches(newPassword, user.getPassword())) {
            throw new BusinessException(ErrorCode.ERROR_CHANGE_PASSWORD);
        }

        user.setPassword(passwordEncoder.encode(newPassword));

        userRepository.save(user);

        refreshTokenService.revokeAllForUser(user.getId());

        outboxPublisher.confirmPassResetEvent(userId, user.getEmail(), LocalDateTime.now());


        counters.counter(
                "auth.service.user.processed_total",
                Tags.of("entity", "user",
                        "operation", "reset-password")
        ).increment();
    }

    @Override
    @Transactional
    @Auditable(action = "INITIAL_CHANGE_EMAIL", entityType = "User")
    public void changeEmail(UUID userId, ChangeEmail changeEmail) {
        if (userRepository.existsUserByEmail(changeEmail.newEmail())) {
            throw new BusinessException(ErrorCode.EMAIL_ALREADY_EXIST, changeEmail.newEmail());
        }

        Map<String,String> meta = Map.of("new_email", changeEmail.newEmail());

        String tokenType = "EMAIL_CHANGE";

        TokenCreationResult token =
                userTokenService.createToken(userId, "EMAIL_CHANGE", meta, Duration.ofHours(24));

        outboxPublisher.publishTokenEvent(
                token,
                userId,
                changeEmail.newEmail(),
                "EMAIL_CHANGE",
                tokenType,
                "auth.changed-email"
        );
    }

    @Override
    @Transactional
    @Auditable(action = "CONFIRM_CHANGE_EMAIL", entityType = "User")
    public void confirmEmailChange(UUID userId, String newEmail) {
        if (newEmail == null || newEmail.isBlank()) {
            throw new BusinessException(ErrorCode.EMAIL_MISSING);
        }

        if (userRepository.existsUserByEmail(newEmail)) {
            throw new BusinessException(ErrorCode.EMAIL_ALREADY_EXIST, newEmail);
        }

        User user = userRepository.findById(userId)
                .orElseThrow(() -> new BusinessException(ErrorCode.USER_NOT_FOUND, userId.toString()));

        user.setEmail(newEmail);
        userRepository.save(user);

        outboxPublisher.confirmEmailChangeEvent(userId, newEmail, LocalDateTime.now());

        counters.counter(
                "auth.service.user.processed_total",
                Tags.of("entity", "user",
                        "operation", "changed-email")
        ).increment();
    }
}













