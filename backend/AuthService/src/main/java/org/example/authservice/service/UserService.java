package org.example.authservice.service;

import org.example.authservice.dto.user.*;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import java.util.UUID;

public interface UserService {
    CreatedUser create(CreatingUser userDto);

    UserDto findById(UUID id);

    Page<UserDto> findUsersByEmail(String email, Pageable pageable);

    UserEmailDto findEmailById(UUID id);

    Page<UserDto> findAll(Pageable pageable);

    void confirmEmailVerification(UUID userId);

    void changePassword(UUID userId, ChangePassword changePassword);

    void forgotPassword(ForgotEmail forgotEmail);

    void confirmPasswordReset(UUID userId, String newPassword);

    void changeEmail(UUID userId, ChangeEmail changeEmail);

    void confirmEmailChange(UUID userId, String newEmail);
}
