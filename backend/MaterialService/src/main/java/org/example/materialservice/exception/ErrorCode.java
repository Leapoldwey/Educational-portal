package org.example.materialservice.exception;

import lombok.Getter;
import org.springframework.http.HttpStatus;

@Getter
public enum ErrorCode {
    STUDENT_NOT_FOUND(
            "STUDENT_NOT_FOUND",
            "student not found",
            HttpStatus.NOT_FOUND
    ),

    TUTOR_NOT_FOUND(
            "TUTOR_NOT_FOUND",
            "tutor not found",
            HttpStatus.NOT_FOUND
    ),

    INVALID_ACTOR_TYPE(
            "INVALID_ACTOR_TYPE",
            "invalid actor type",
            HttpStatus.BAD_REQUEST
    ),


    MATERIAL_ALREADY_EXISTS(
            "MATERIAL_ALREADY_EXISTS",
            "material already exists by s3key",
            HttpStatus.CONFLICT
    ),
    MATERIAL_NOT_FOUND(
            "MATERIAL_NOT_FOUND",
            "material not found by id %s",
            HttpStatus.NOT_FOUND
    ),
    MATERIAL_DELETED(
            "MATERIAL_DELETED",
            "this material was deleted",
            HttpStatus.CONFLICT
    ),

    MATERIAL_RECIPIENT_ALREADY_EXISTS(
            "MATERIAL_RECIPIENT_ALREADY_EXISTS",
            "material recipient already exists",
            HttpStatus.CONFLICT
    ),
    MATERIAL_RECIPIENT_NOT_FOUND(
            "MATERIAL_RECIPIENT_NOT_FOUND",
            "material recipient not found by id %s",
            HttpStatus.CONFLICT
    ),
    NO_ONE_RECIPIENT_TO_ADD(
            "NO_ONE_RECIPIENT_TO_ADD",
            "there is not one recipient to add",
            HttpStatus.CONFLICT
    ),

    ACCESS_DENIED_FOR_THIS_MATERIAL(
            "ACCESS_DENIED_FOR_THIS_MATERIAL",
    "the material belongs to another user",
            HttpStatus.FORBIDDEN),



    FILE_TOO_LARGE(
            "FILE_TOO_LARGE",
            "file have too large size",
            HttpStatus.BAD_REQUEST
    ),
    FILE_NOT_UPLOADED(
            "FILE_NOT_UPLOADED",
            "file not was uploaded",
            HttpStatus.BAD_REQUEST
            ),
    FILE_NOT_DELETED(
            "FILE_NOT_DELETED",
            "file not deleted",
            HttpStatus.BAD_REQUEST
    ),
    FILE_KEY_IS_NULL(
            "FILE_KEY_IS_NULL",
            "file key is null",
            HttpStatus.BAD_REQUEST
    ),
    INCORRECT_CONTENT_TYPE(
            "INCORRECT_CONTENT_TYPE",
            "incorrect content type",
            HttpStatus.BAD_REQUEST
    ),
    ATTACHMENT_ID_IS_NULL(
            "ATTACHMENT_ID_IS_NULL",
            "attachment id cannot be null",
            HttpStatus.BAD_REQUEST
    ),
    ATTACHMENT_NOT_FOUND(
            "ATTACHMENT_NOT_FOUND",
            "attachment not found with id %s",
            HttpStatus.NOT_FOUND
    ),
    ATTACHMENT_NOT_VERIFIED(
            "ATTACHMENT_NOT_VERIFIED",
            "attachment was not verified",
            HttpStatus.BAD_REQUEST
    ),
    ATTACHMENT_SIZE_NOT_MATCH(
            "ATTACHMENT_SIZE_NOT_MATCH",
            "attachment size not matching",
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

