package org.example.authservice.controller;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.example.authservice.dto.role.CreatingRole;
import org.example.authservice.dto.role.RoleDto;
import org.example.authservice.dto.role.UpdatingRole;
import org.example.authservice.service.RoleService;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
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
@RequestMapping("/api/v1/roles")
@Tag(name = "Роли", description = "Управление ролями (требуется SUPERADMIN)")
public class RoleController {
    private final RoleService roleService;

    @Operation(summary = "Создать роль")
    @ApiResponses({@ApiResponse(responseCode = "200", description = "OK"),
            @ApiResponse(responseCode = "403", description = "Требуется SUPERADMIN")})
    @SecurityRequirement(name = "bearerAuth")
    @PostMapping
    @PreAuthorize("hasRole('SUPERADMIN')")
    public ResponseEntity<?> createRole(@Valid @RequestBody CreatingRole creatingRole,
                                        BindingResult bindingResult) throws BindException {
        if (bindingResult.hasErrors()) {
            throw new BindException(bindingResult);
        }

        roleService.create(creatingRole);

        return ResponseEntity.ok().body("role %s is created".formatted(creatingRole.roleName()));
    }

    @PutMapping("/{roleId}")
    @PreAuthorize("hasRole('SUPERADMIN')")
    public ResponseEntity<?> updateRole(@Valid @RequestBody UpdatingRole updatingRole,
                                        @PathVariable("roleId") String roleId,
                                        BindingResult bindingResult) throws BindException {
        if (bindingResult.hasErrors()) {
            throw new BindException(bindingResult);
        }

        System.out.println(roleId + " " + updatingRole.roleName());
        roleService.update(UUID.fromString(roleId), updatingRole);

        return ResponseEntity.ok().body("role %s is updated to %s".formatted(roleId, updatingRole.roleName()));
    }

    @GetMapping
    @PreAuthorize("hasRole('SUPERADMIN')")
    public ResponseEntity<Page<RoleDto>> findAllRoles(
            @PageableDefault(size = 20) Pageable pageable) {
        return new ResponseEntity<>(roleService.findAll(pageable), HttpStatus.OK);
    }

    @GetMapping("/{roleId}")
    @PreAuthorize("hasRole('SUPERADMIN')")
    public ResponseEntity<RoleDto> findRoleById(@PathVariable("roleId") String roleId) {
        return new ResponseEntity<>(roleService.findById(UUID.fromString(roleId)), HttpStatus.OK);
    }

    @DeleteMapping("/{roleId}")
    @PreAuthorize("hasRole('SUPERADMIN')")
    public ResponseEntity<?> deleteRole(@PathVariable("roleId") String roleId) {
        roleService.delete(UUID.fromString(roleId));

        return ResponseEntity.ok().body("role %s is deleted".formatted(roleId));
    }
}
