package org.example.notificationservice.exception;

import lombok.Getter;
import org.springframework.http.HttpStatus;

@Getter
public enum
ErrorCode {
    DUPLICATE_HANDLER_FOR_EVENT(
            "DUPLICATE_HANDLER_FOR_EVENT",
            "duplicate handler for event '%s'. existing: %s, new: %s",
            HttpStatus.CONFLICT
    ),
    DUPLICATE_DELIVERY_CHANNEL(
            "DUPLICATE_DELIVERY_CHANNEL",
            "duplicate channel '%s'. existing: %s, new: %s",
            HttpStatus.CONFLICT
    ),

    NOTIFICATION_NOT_FOUND(
            "NOTIFICATION_NOT_FOUND",
            "notification not found with id %s",
            HttpStatus.NOT_FOUND
    ),
    NOTIFICATION_TEMPLATE_ALREADY_EXISTS(
            "NOTIFICATION_TEMPLATE_ALREADY_EXISTS",
            "notification template already exists with this code %s",
            HttpStatus.CONFLICT

    ),
    NOTIFICATION_TEMPLATE_NOT_FOUND(
            "NOTIFICATION_TEMPLATE_NOT_FOUND",
            "notification template not found %s",
            HttpStatus.CONFLICT

    ),
    NOTIFICATION_NOT_FOR_YOU(
            "NOTIFICATION_NOT_FOR_YOU",
            "this notification have another owner",
            HttpStatus.CONFLICT
    ),

    EVENT_HANDLER_NOT_FOUND(
            "EVENT_HANDLER_NOT_FOUND",
            "event handler not found",
            HttpStatus.NOT_FOUND
    ),

    USER_NOT_FOUND(
            "USER_NOT_FOUND",
            "user not found by id %s",
            HttpStatus.NOT_FOUND
    ),
    STUDENT_NOT_FOUND(
            "STUDENT_NOT_FOUND",
            "student not found by id %s",
            HttpStatus.NOT_FOUND
    ),

    KEY_FILE_NOT_FOUND("KEY_FILE_NOT_FOUND", "key file not found %s", HttpStatus.NOT_FOUND),
    ERROR_DECRYPT(
            "ERROR_DECRYPT",
            "error decrypt: %s",
            HttpStatus.INTERNAL_SERVER_ERROR
    )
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
