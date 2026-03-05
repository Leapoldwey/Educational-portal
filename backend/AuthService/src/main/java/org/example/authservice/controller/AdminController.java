package org.example.authservice.controller;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.example.authservice.dto.role.ChangeRolesRequest;
import org.example.authservice.dto.role.GrantRoleRequest;
import org.example.authservice.dto.role.RevokeRoleRequest;
import org.example.authservice.dto.role.TransferSuperAdmin;
import org.example.authservice.service.AdminService;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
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

import java.util.UUID;

@RestController
@RequiredArgsConstructor
@RequestMapping("/api/v1/admin")
@Tag(name = "Администрирование", description = "Управление ролями, включение/отключение пользователей, удаление")
public class AdminController {
    private final AdminService adminService;

    @Operation(summary = "Изменить роли пользователя")
    @ApiResponses({@ApiResponse(responseCode = "200", description = "OK")})
    @SecurityRequirement(name = "bearerAuth")
    @PostMapping("/roles/change")
    @PreAuthorize("hasRole('SUPERADMIN')")
    public ResponseEntity<Void> changeRoles(@AuthenticationPrincipal Jwt jwt,
                                            @Valid @RequestBody ChangeRolesRequest changeRolesRequest,
                                            BindingResult bindingResult) throws BindException {
        if (bindingResult.hasErrors()) {
            throw new BindException(bindingResult);
        }

        adminService.changeRoles(
                UUID.fromString(jwt.getSubject()),
                changeRolesRequest.targetId(),
                changeRolesRequest.roles());

        return ResponseEntity.ok().build();
    }

    @PostMapping("/roles/grant")
    @PreAuthorize("hasRole('SUPERADMIN')")
    public ResponseEntity<Void> grantRole(@AuthenticationPrincipal Jwt jwt, @Valid @RequestBody GrantRoleRequest grantRoleRequest,
                                          BindingResult bindingResult) throws BindException {
        if (bindingResult.hasErrors()) {
            throw new BindException(bindingResult);
        }

        adminService.grantRole(
                UUID.fromString(jwt.getSubject()),
                grantRoleRequest.targetId(),
                grantRoleRequest.roleName());

        return ResponseEntity.ok().build();
    }

    @PostMapping("/transfer-super")
    @PreAuthorize("hasRole('SUPERADMIN')")
    public ResponseEntity<Void> transferSuper(@AuthenticationPrincipal Jwt jwt, @RequestBody TransferSuperAdmin req) {
        adminService.transferSuperAdmin(UUID.fromString(jwt.getSubject()), req.targetId());

        return ResponseEntity.accepted().build();
    }

    @PostMapping("/roles/revoke")
    @PreAuthorize("hasRole('SUPERADMIN')")
    public ResponseEntity<Void> revokeRole(@AuthenticationPrincipal Jwt jwt,
                                           @Valid @RequestBody RevokeRoleRequest revokeRoleRequest,
                                           BindingResult bindingResult) throws BindException {
        if (bindingResult.hasErrors()) {
            throw new BindException(bindingResult);
        }

        adminService.revokeRole(
                UUID.fromString(jwt.getSubject()),
                revokeRoleRequest.targetId(),
                revokeRoleRequest.roleName());

        return ResponseEntity.ok().build();
    }

    @PostMapping("/enable/{userId}")
    @PreAuthorize("hasAnyRole('ADMIN', 'SUPERADMIN')")
    public ResponseEntity<Void> enableUser(@AuthenticationPrincipal Jwt jwt, @PathVariable UUID userId) {
        adminService.enableUser(UUID.fromString(jwt.getSubject()), userId);

        return ResponseEntity.ok().build();
    }

    @PostMapping("/disable/{userId}")
    @PreAuthorize("hasAnyRole('ADMIN', 'SUPERADMIN')")
    public ResponseEntity<Void> disableUser(@AuthenticationPrincipal Jwt jwt, @PathVariable UUID userId) {
        adminService.disableUser(UUID.fromString(jwt.getSubject()), userId);

        return ResponseEntity.ok().build();
    }

    @PostMapping("/soft-delete/{userId}")
    @PreAuthorize("hasAnyRole('ADMIN', 'SUPERADMIN')")
    public ResponseEntity<Void> softDeleteUser(@AuthenticationPrincipal Jwt jwt, @PathVariable("userId") UUID userId) {
        adminService.softDeleteUser(UUID.fromString(jwt.getSubject()), userId);

        return ResponseEntity.ok().build();
    }

    @PostMapping("/hard-delete/{userId}")
    @PreAuthorize("hasAnyRole('ADMIN', 'SUPERADMIN')")
    public ResponseEntity<Void> hardDeleteUser(@AuthenticationPrincipal Jwt jwt, @PathVariable("userId") UUID userId) {
        adminService.hardDeleteUser(UUID.fromString(jwt.getSubject()), userId);

        return ResponseEntity.ok().build();
    }
}