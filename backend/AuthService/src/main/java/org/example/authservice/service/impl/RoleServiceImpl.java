package org.example.authservice.service.impl;

import io.micrometer.core.instrument.Tags;
import lombok.RequiredArgsConstructor;
import org.example.authservice.aop.Auditable;
import org.example.authservice.dto.role.CreatingRole;
import org.example.authservice.dto.role.RoleDto;
import org.example.authservice.dto.role.UpdatingRole;
import org.example.authservice.entity.Role;
import org.example.authservice.exception.BusinessException;
import org.example.authservice.exception.ErrorCode;
import org.example.authservice.mapper.RoleMapper;
import org.example.authservice.metrics.DynamicCounters;
import org.example.authservice.repository.RoleRepository;
import org.example.authservice.service.RoleService;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

@Service
@RequiredArgsConstructor
public class RoleServiceImpl implements RoleService {
    private final RoleMapper roleMapper;
    private final DynamicCounters counters;
    private final RoleRepository roleRepository;

    @Override
    @Transactional
    @Auditable(action = "CREATE_ROLE", entityType = "Role")
    public void create(CreatingRole roleName) {
        if (roleRepository.existsRoleByName(roleName.roleName())) {
            throw new BusinessException(ErrorCode.ROLE_ALREADY_EXIST, roleName.roleName());
        }

        Role role = new Role();
        role.setId(UUID.randomUUID());
        role.setName(roleName.roleName());

        roleRepository.save(role);

        counters.counter(
                "auth.service.role.processed_total",
                Tags.of("entity", "role",
                        "operation", "created")
        ).increment();
    }

    @Override
    @Transactional
    @Auditable(action = "UPDATE_ROLE", entityType = "Role")
    public void update(UUID id, UpdatingRole roleName) {
        if (!roleRepository.existsById(id)) {
            throw new BusinessException(ErrorCode.ROLE_NOT_FOUND, roleName.roleName());
        }

        Role role = roleRepository.findById(id)
                .orElseThrow(() -> new BusinessException(ErrorCode.ROLE_NOT_FOUND));
        role.setName(roleName.roleName());

        roleRepository.save(role);

        counters.counter(
                "auth.service.role.processed_total",
                Tags.of("entity", "role",
                        "operation", "updated")
        ).increment();
    }

    @Override
    @Transactional(readOnly = true)
    @Auditable(action = "FIND_ROLE_BY_ID", entityType = "Role")
    public RoleDto findById(UUID id) {
        Role role = roleRepository.findById(id)
                .orElseThrow(() -> new BusinessException(ErrorCode.ROLE_NOT_FOUND, id));

        return roleMapper.toDto(role);
    }

    @Override
    @Transactional(readOnly = true)
    public Page<RoleDto> findAll(Pageable pageable) {
        Page<Role> page = roleRepository.findAll(pageable);
        return page.map(roleMapper::toDto);
    }

    @Override
    @Transactional
    @Auditable(action = "DELETE_ROLE_BY_ID", entityType = "Role")
    public void delete(UUID roleId) {
        if (!roleRepository.existsById(roleId)) {
            throw new BusinessException(ErrorCode.ROLE_NOT_FOUND, roleId);
        }

        roleRepository.deleteById(roleId);

        counters.counter(
                "auth.service.role.processed_total",
                Tags.of("entity", "role",
                        "operation", "deleted")
        ).increment();
    }
}
