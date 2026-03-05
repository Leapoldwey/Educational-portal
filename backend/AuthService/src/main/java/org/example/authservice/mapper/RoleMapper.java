package org.example.authservice.mapper;

import org.example.authservice.dto.role.RoleDto;
import org.example.authservice.entity.Role;
import org.mapstruct.Mapper;

@Mapper(componentModel = "spring")
public interface RoleMapper {
    RoleDto toDto(Role role);

    default String toString(Role role) {
        return role == null ? null : role.getName();
    }
}
