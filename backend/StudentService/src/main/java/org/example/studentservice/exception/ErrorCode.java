package org.example.studentservice.exception;

import lombok.Getter;
import org.springframework.http.HttpStatus;

@Getter
public enum ErrorCode {
    STUDENT_PROFILE_ALREADY_EXISTS(
            "STUDENT_PROFILE_ALREADY_EXISTS",
            "student already exists with user_id %s",
            HttpStatus.CONFLICT
    ),
    STUDENT_PROFILE_NOT_FOUND_BY_USER(
            "STUDENT_PROFILE_NOT_FOUND_BY_USER",
            "student profile not found by user_id %s",
            HttpStatus.NOT_FOUND
    ),
    STUDENT_PROFILE_NOT_FOUND(
            "STUDENT_PROFILE_NOT_FOUND",
            "student profile not found with id %s",
            HttpStatus.NOT_FOUND
    ),

    ACCESS_DENIED(
            "ACCESS_DENIED",
            "you can't change it",
            HttpStatus.FORBIDDEN
    ),

    PHOTO_TOO_LARGE(
            "PHOTO_TOO_LARGE",
            "the size of the photo is too big",
            HttpStatus.BAD_REQUEST),
    PHOTO_WRONG_CONTENT_TYPE(
            "PHOTO_WRONG_CONTENT_TYPE",
            "the photo contains an invalid format",
            HttpStatus.BAD_REQUEST),
    PHOTO_NOT_UPLOADED(
            "PHOTO_NOT_UPLOADED",
            "couldn't upload photo",
            HttpStatus.INTERNAL_SERVER_ERROR),
    PHOTO_NOT_DELETED(
            "PHOTO_NOT_DELETED",
            "the photo was not deleted",
            HttpStatus.INTERNAL_SERVER_ERROR
    ),

    FILE_KEY_IS_NULL(
            "FILE_KEY_IS_NULL",
            "file key is null",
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

