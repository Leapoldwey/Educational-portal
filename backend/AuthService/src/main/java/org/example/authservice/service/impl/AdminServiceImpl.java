package org.example.authservice.service.impl;

import io.micrometer.core.instrument.Tags;
import lombok.RequiredArgsConstructor;
import org.example.authservice.aop.Auditable;
import org.example.authservice.dto.role.TransferDto;
import org.example.authservice.dto.token.TokenCreationResult;
import org.example.authservice.dto.user.OperatorTarget;
import org.example.authservice.entity.Role;
import org.example.authservice.entity.User;
import org.example.authservice.enums.Status;
import org.example.authservice.exception.BusinessException;
import org.example.authservice.exception.ErrorCode;
import org.example.authservice.metrics.DynamicCounters;
import org.example.authservice.repository.RoleRepository;
import org.example.authservice.repository.UserRepository;
import org.example.authservice.service.AdminService;
import org.example.authservice.service.OutboxPublisher;
import org.example.authservice.service.RefreshTokenService;
import org.example.authservice.service.UserTokenService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;
import java.time.LocalDateTime;
import java.util.*;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class AdminServiceImpl implements AdminService {
    private final DynamicCounters counters;
    private final UserRepository userRepository;
    private final RoleRepository roleRepository;
    private final OutboxPublisher outboxPublisher;
    private final UserTokenService userTokenService;
    private final RefreshTokenService refreshTokenService;

    private static final String ROLE_ADMIN = "ROLE_ADMIN";
    private static final String ROLE_SUPERADMIN = "ROLE_SUPERADMIN";
    private static final String TYPE = "TRANSFER_SUPERADMIN";

    @Override
    @Transactional
    @Auditable(action = "CHANGE_ROLES", entityType = "User")
    public void changeRoles(UUID operatorId, UUID targetId, Set<String> roles) {
        if (roles.contains(ROLE_SUPERADMIN)) {
            throw new BusinessException(ErrorCode.CANNOT_CHANGE_ROLE_SUPERADMIN);
        }

        ensureNotSelf(operatorId, targetId);

        OperatorTarget ot = loadOperatorAndTarget(operatorId, targetId);

        Set<String> desired = roles.stream()
                .filter(Objects::nonNull)
                .map(String::trim)
                .collect(Collectors.toSet());

        Set<Role> roleEntities = roleRepository.findByNameIn(desired);
        if (roleEntities.size() != desired.size()) {
            Set<String> found = roleEntities.stream().map(Role::getName).collect(Collectors.toSet());
            Set<String> missing = new HashSet<>(desired);
            missing.removeAll(found);
            throw new BusinessException(ErrorCode.ROLE_NOT_FOUND, missing.toString());
        }

        Set<String> current = ot.target().getRoles()
                .stream()
                .map(Role::getName)
                .collect(Collectors.toSet());

        Set<String> toAdd = new HashSet<>(desired);
        toAdd.removeAll(current);

        Set<String> toRemove = new HashSet<>(current);
        toRemove.removeAll(desired);

        if ((toAdd.contains(ROLE_ADMIN) || toRemove.contains(ROLE_ADMIN)) &&
                ot.operator().getRoles().stream().noneMatch(r -> ROLE_SUPERADMIN.equals(r.getName()))) {
            throw new BusinessException(ErrorCode.CANNOT_CHANGE_ROLE_ADMIN_WITHOUT_SUPER);
        }

        for (String rn : toRemove) {
            ot.target().getRoles().removeIf(r -> rn.equals(r.getName()));
        }

        Map<String, Role> roleMap = roleEntities.stream()
                .collect(Collectors.toMap(Role::getName, Function.identity()));
        for (String rn : toAdd) {
            Role role = roleMap.get(rn);
            if (role != null) {
                ot.target().getRoles().add(role);
            }
        }

        userRepository.save(ot.target());

        counters.counter(
                "auth.service.admin.processed_total",
                Tags.of("entity", "role",
                        "operation", "changed")
        ).increment();

        refreshTokenService.revokeAllForUser(targetId);
    }

    @Override
    @Transactional
    @Auditable(action = "GRANT_ROLE", entityType = "User")
    public void grantRole(UUID operatorId, UUID targetId, String roleName) {
        if (roleName.equals(ROLE_SUPERADMIN)) {
            throw new BusinessException(ErrorCode.CANNOT_CHANGE_ROLE_SUPERADMIN);
        }

        ensureNotSelf(operatorId, targetId);

        OperatorTarget ot = loadOperatorAndTarget(operatorId, targetId);

        Role role = roleRepository.findByName(roleName)
                .orElseThrow(() -> new BusinessException(ErrorCode.ROLE_NOT_FOUND, roleName));

        ensureAdminChangeAllowed(roleName, ot.operator());

        if (ot.target().getRoles().stream().anyMatch(r -> r.getName().equals(roleName))) {
            throw new BusinessException(ErrorCode.ROLE_ALREADY_EXIST, roleName);
        }

        ot.target().getRoles().add(role);
        userRepository.save(ot.target());

        counters.counter(
                "auth.service.admin.processed_total",
                Tags.of("entity", "role",
                        "operation", "granted")
        ).increment();


        refreshTokenService.revokeAllForUser(targetId);
    }

    @Override
    @Transactional
    @Auditable(action = "REVOKE_ROLE", entityType = "User")
    public void revokeRole(UUID operatorId, UUID targetId, String roleName) {
        if (roleName.equals(ROLE_SUPERADMIN)) {
            throw new BusinessException(ErrorCode.CANNOT_CHANGE_ROLE_SUPERADMIN);
        }

        ensureNotSelf(operatorId, targetId);

        OperatorTarget ot = loadOperatorAndTarget(operatorId, targetId);

        ensureAdminChangeAllowed(roleName, ot.operator());

        boolean removed = ot.target().getRoles().removeIf(r -> roleName.equals(r.getName()));

        if (!removed) {
            throw new BusinessException(ErrorCode.COULDNT_DELETE_ROLE, roleName);
        }

        userRepository.save(ot.target());

        counters.counter(
                "auth.service.admin.processed_total",
                Tags.of("entity", "role",
                        "operation", "revoked")
        ).increment();

        refreshTokenService.revokeAllForUser(targetId);
    }

    @Override
    @Transactional
    @Auditable(action = "INITIAL_TRANSFER_SUPERADMIN_ROLE", entityType = "User")
    public void transferSuperAdmin(UUID operatorId, UUID targetId) {
        TransferDto transfer = validateForTransfer(operatorId, targetId);

        Map<String, String> meta = Map.of("target", targetId.toString());

        userTokenService.createToken(operatorId, TYPE, meta, Duration.ofHours(48));

        String tokenType = "TRANSFER_SUPERADMIN";

        TokenCreationResult token =
                userTokenService.createToken(targetId, "TRANSFER_SUPERADMIN", meta, Duration.ofHours(24));

        outboxPublisher.publishTokenEvent(
                token,
                targetId,
                null,
                "TRANSFER_SUPERADMIN",
                tokenType,
                "auth.transfer"
        );
    }

    @Override
    @Transactional
    @Auditable(action = "CONFIRM_TRANSFER_SUPERADMIN_ROLE", entityType = "User")
    public void confirmTransferSuperAdmin(UUID operatorId, UUID targetId) {
        TransferDto transfer = validateForTransfer(operatorId, targetId);

        transfer.operator().getRoles().removeIf(r -> ROLE_SUPERADMIN.equals(r.getName()));
        transfer.target().getRoles().add(transfer.superRole());

        userRepository.save(transfer.operator());
        userRepository.save(transfer.target());

        refreshTokenService.revokeAllForUser(operatorId);
        refreshTokenService.revokeAllForUser(targetId);

        counters.counter(
                "auth.service.admin.processed_total",
                Tags.of("entity", "role",
                        "operation", "transmitted-super-admin")
        ).increment();
    }

    @Override
    @Auditable(action = "ENABLE_USER", entityType = "User")
    public void enableUser(UUID operatorId, UUID userId) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new BusinessException(ErrorCode.USER_NOT_FOUND, userId.toString()));

        if (user.getStatus() == Status.ACTIVE) {
            return;
        }

        user.setStatus(Status.ACTIVE);
        userRepository.save(user);

        outboxPublisher.publishEnableUserEvent(userId, user.getEmail(), LocalDateTime.now());

        counters.counter(
                "auth.service.admin.processed_total",
                Tags.of("entity", "user",
                        "operation", "enabled")
        ).increment();
    }

    @Override
    @Transactional
    @Auditable(action = "DISABLE_USER", entityType = "User")
    public void disableUser(UUID operatorId, UUID userId) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new BusinessException(ErrorCode.USER_NOT_FOUND, userId.toString()));

        if (operatorId.equals(userId)) {
            throw new BusinessException(ErrorCode.CANNOT_DISABLE_YOURSELF);
        }

        if (user.getStatus() == Status.DISABLED) {
            return;
        }

        if (user.getRoles().stream().anyMatch(r -> r.getName().equals(ROLE_SUPERADMIN))) {
            throw new BusinessException(ErrorCode.CANNOT_DISABLE_USER_WITH_ROLE_SUPERADMIN);
        }

        user.setStatus(Status.DISABLED);
        userRepository.save(user);

        refreshTokenService.revokeAllForUser(userId);

        counters.counter(
                "auth.service.admin.processed_total",
                Tags.of("entity", "user",
                        "operation", "disabled")
        ).increment();
    }

    @Override
    @Transactional
    @Auditable(action = "SOFT_DELETE_USER", entityType = "User")
    public void softDeleteUser(UUID operatorId, UUID userId) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new BusinessException(ErrorCode.USER_NOT_FOUND, userId.toString()));

        if (operatorId.equals(userId)) {
            throw new BusinessException(ErrorCode.CANNOT_DELETE_YOURSELF);
        }

        if (user.getStatus() == Status.DELETED) {
            return;
        }

        if (user.getRoles().stream().anyMatch(r -> r.getName().equals(ROLE_SUPERADMIN))) {
            throw new BusinessException(ErrorCode.CANNOT_DELETE_USER_WITH_ROLE_SUPERADMIN);
        }

        user.setStatus(Status.DELETED);
        user.setEmail("deleted+" + user.getId());
        user.setPassword(UUID.randomUUID().toString());
        user.setRoles(new HashSet<>());

        userRepository.save(user);

        counters.counter(
                "auth.service.admin.processed_total",
                Tags.of("entity", "user",
                        "operation", "soft-deleted")
        ).increment();

        refreshTokenService.revokeAllForUser(userId);
    }

    @Override
    @Transactional
    @Auditable(action = "HARD_DELETE_USER", entityType = "User")
    public void hardDeleteUser(UUID operatorId, UUID userId) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new BusinessException(ErrorCode.USER_NOT_FOUND, userId.toString()));

        if (operatorId.equals(userId)) {
            throw new BusinessException(ErrorCode.CANNOT_DELETE_YOURSELF);
        }

        if (user.getStatus() == Status.DELETED) {
            return;
        }

        if (user.getRoles().stream().anyMatch(r -> r.getName().equals(ROLE_SUPERADMIN))) {
            throw new BusinessException(ErrorCode.CANNOT_DELETE_USER_WITH_ROLE_SUPERADMIN);
        }

        userRepository.delete(user);
        refreshTokenService.revokeAllForUser(userId);

        counters.counter(
                "auth.service.admin.processed_total",
                Tags.of("entity", "user",
                        "operation", "hard-deleted")
        ).increment();
    }

    private void ensureNotSelf(UUID operatorId, UUID targetId) {
        if (operatorId.equals(targetId)) {
            throw new BusinessException(ErrorCode.CANNOT_CHANGE_OWN_ROLES);
        }
    }

    private void ensureAdminChangeAllowed(String roleName, User operator) {
        if (ROLE_ADMIN.equals(roleName) && operator.getRoles()
                .stream()
                .noneMatch(r -> ROLE_SUPERADMIN.equals(r.getName()))) {
            throw new BusinessException(ErrorCode.CANNOT_CHANGE_ROLE_ADMIN_WITHOUT_SUPER);
        }
    }

    private OperatorTarget loadOperatorAndTarget(UUID operatorId, UUID targetId) {
        User operator = userRepository.findById(operatorId)
                .orElseThrow(() -> new BusinessException(ErrorCode.USER_NOT_FOUND, operatorId.toString()));

        User target = userRepository.findById(targetId)
                .orElseThrow(() -> new BusinessException(ErrorCode.USER_NOT_FOUND, targetId.toString()));

        return new OperatorTarget(operator, target);
    }

    private TransferDto validateForTransfer(UUID operatorId, UUID targetUserId) {
        OperatorTarget operatorTarget = loadOperatorAndTarget(operatorId, targetUserId);

        if (operatorTarget.operator().getRoles().stream().noneMatch(r -> ROLE_SUPERADMIN.equals(r.getName()))) {
            throw new BusinessException(ErrorCode.ERROR_FOR_TRANSFER_ROLE_SUPERADMIN);
        }

        if (operatorTarget.target().getRoles().stream().anyMatch(r -> ROLE_SUPERADMIN.equals(r.getName()))) {
            throw new BusinessException(ErrorCode.CANNOT_TRANSFER_OWN_ROLE_SUPERADMIN);
        }

        if (!operatorTarget.target().getStatus().equals(Status.ACTIVE)) {
            throw new BusinessException(ErrorCode.USER_NOT_ACTIVE, targetUserId.toString());
        }

        Role superRole = roleRepository.findByName(ROLE_SUPERADMIN)
                .orElseThrow(() -> new BusinessException(ErrorCode.ROLE_NOT_FOUND, ROLE_SUPERADMIN));

        return new TransferDto(operatorTarget.operator(), operatorTarget.target(), superRole);
    }
}



















