package org.example.authservice.mapper;

import org.example.authservice.dto.user.CreatedUser;
import org.example.authservice.dto.user.UserDto;
import org.example.authservice.entity.User;
import org.example.authservice.enums.Status;
import org.mapstruct.Mapper;

@Mapper(componentModel = "spring", uses = RoleMapper.class)
public interface UserMapper {
    CreatedUser toCreatedDto(User user);

    UserDto toDto(User user);

    default String mapStatusToString(Status status) {
        return status == null ? null : status.name();
    }
}
