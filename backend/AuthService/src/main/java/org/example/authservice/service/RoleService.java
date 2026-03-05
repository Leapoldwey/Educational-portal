package org.example.authservice.service;

import org.example.authservice.dto.role.CreatingRole;
import org.example.authservice.dto.role.RoleDto;
import org.example.authservice.dto.role.UpdatingRole;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import java.util.UUID;

public interface RoleService {
    void create(CreatingRole role);

    void update(UUID id, UpdatingRole role);

    RoleDto findById(UUID id);

    Page<RoleDto> findAll(Pageable pageable);

    void delete(UUID roleId);
}
