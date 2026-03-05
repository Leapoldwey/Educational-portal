package org.example.authservice.exception;

import lombok.Getter;
import org.springframework.http.HttpStatus;

@Getter
public enum ErrorCode {
    EMAIL_ALREADY_EXIST("EMAIL_ALREADY_EXIST", "email '%s' already exist", HttpStatus.CONFLICT),
    EMAIL_MISSING("EMAIL_MISSING", "email is missing", HttpStatus.BAD_REQUEST),
    ERROR_SIGNIN("ERROR_SIGNIN", "error when logging in", HttpStatus.BAD_REQUEST),


    PASSWORD_IS_NOT_VALID("PASSWORD_IS_NOT_VALID", "password is not valid", HttpStatus.BAD_REQUEST),
    ERROR_CHANGE_PASSWORD("ERROR_CHANGE_PASSWORD", "wrong old password", HttpStatus.BAD_REQUEST),
    USER_NOT_FOUND("USER_NOT_FOUND", "user not found %s", HttpStatus.NOT_FOUND),
    USER_NOT_ACTIVE("USER_NOT_ACTIVE", "user is not active with id %s", HttpStatus.CONFLICT),
    CANNOT_DELETE_YOURSELF("CANNOT_DELETE_YOURSELF", "You can't delete yourself", HttpStatus.BAD_REQUEST),
    CANNOT_DISABLE_YOURSELF("CANNOT_DISABLE_YOURSELF", "You can't disable yourself", HttpStatus.BAD_REQUEST),


    ROLE_ALREADY_EXIST("ROLE_ALREADY_EXIST", "role '%s' already exist", HttpStatus.CONFLICT),
    ROLE_NOT_FOUND("ROLE_NOT_FOUND", "role %s not found", HttpStatus.NOT_FOUND),
    COULDNT_DELETE_ROLE("COULDNT_DELETE_ROLE", "couldn't delete role %s", HttpStatus.CONFLICT),
    CANNOT_CHANGE_OWN_ROLES("CANNOT_CHANGE_OWN_ROLES",
            "it is impossible to change the role of yourself",
            HttpStatus.CONFLICT),
    CANNOT_CHANGE_ROLE_SUPERADMIN("CANNOT_CHANGE_ROLE_SUPERADMIN",
            "ROLE_SUPERADMIN can only be transferred in transferSuperAdmin",
            HttpStatus.CONFLICT),
    CANNOT_CHANGE_ROLE_ADMIN_WITHOUT_SUPER("CANNOT_CHANGE_ROLE_ADMIN_WITHOUT_SUPER",
            "only superadmin can add/remove ROLE_ADMIN",
            HttpStatus.CONFLICT),
    ERROR_FOR_TRANSFER_ROLE_SUPERADMIN("ERROR_FOR_TRANSFER_ROLE_SUPERADMIN",
            "to transfer the ROLE_SUPERADMIN role, you must be an ROLE_SUPERADMIN",
            HttpStatus.CONFLICT),
    CANNOT_TRANSFER_OWN_ROLE_SUPERADMIN("CANNOT_TRANSFER_OWN_ROLE_SUPERADMIN",
            "already superadmin",
            HttpStatus.CONFLICT),
    CANNOT_DISABLE_USER_WITH_ROLE_SUPERADMIN("CANNOT_DISABLE_ROLE_WITH_ROLE_SUPERADMIN",
            "you cannot disable the main administrator",
            HttpStatus.CONFLICT),
    CANNOT_DELETE_USER_WITH_ROLE_SUPERADMIN("CANNOT_DELETE_USER_WITH_ROLE_SUPERADMIN",
            "you cannot delete the main administrator",
            HttpStatus.CONFLICT),

    HANDLE_NOT_FOUND("HANDLE_NOT_FOUND", "handle %s not found", HttpStatus.NOT_FOUND),
    ERROR_SERIALIZATION("ERROR_SERIALIZATION", "serialization error", HttpStatus.INTERNAL_SERVER_ERROR),
    ERROR_ENCRYPT("ERROR_ENCRYPT", "encryption error for %s", HttpStatus.INTERNAL_SERVER_ERROR),
    KEY_FILE_NOT_FOUND("KEY_FILE_NOT_FOUND", "key file not found %s", HttpStatus.NOT_FOUND),

    INVALID_TOKEN("INVALID_TOKEN", "invalid token", HttpStatus.UNAUTHORIZED),
    INVALID_REFRESH_TOKEN("INVALID_REFRESH_TOKEN", "invalid refresh token", HttpStatus.BAD_REQUEST),
    TOKEN_EXPIRED("TOKEN_EXPIRED", "token expired", HttpStatus.UNAUTHORIZED),

    VALIDATION_EXCEPTION(
            "VALIDATION_EXCEPTION",
                    "%s must be %d-%d characters",
            HttpStatus.BAD_REQUEST
            ),
        ;
    private final String code;
    private final String message;
    private final HttpStatus status;

    ErrorCode(String code, String message, HttpStatus status) {
        this.code = code;
        this.message = message;
        this.status = status;
    }
}
