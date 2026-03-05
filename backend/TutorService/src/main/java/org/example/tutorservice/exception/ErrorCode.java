package org.example.tutorservice.exception;

import lombok.Getter;
import org.springframework.http.HttpStatus;

@Getter
public enum ErrorCode {
    TUTOR_PROFILE_ALREADY_EXISTS(
            "TUTOR_PROFILE_ALREADY_EXISTS",
            "tutor already exists with user_id %s",
            HttpStatus.CONFLICT
            ),
    TUTOR_PROFILE_NOT_FOUND(
            "TUTOR_PROFILE_NOT_FOUND",
            "tutor profile not found with id %s",
            HttpStatus.NOT_FOUND
    ),

    TUTOR_EXPERIENCE_NOT_FOUND(
            "TUTOR_EXPERIENCE_NOT_FOUND",
            "tutor experience not found with id %s",
            HttpStatus.NOT_FOUND
    ),
    INVALID_DATE_RANGE(
            "INVALID_DATE_RANGE",
            "the start date cannot be after the end date",
            HttpStatus.BAD_REQUEST),
    ACCESS_DENIED(
            "ACCESS_DENIED",
            "you can't change it",
            HttpStatus.FORBIDDEN
    ),

    TUTOR_CREDENTIAL_NOT_FOUND(
            "TUTOR_CREDENTIAL_NOT_FOUND",
            "tutor credential not found with id %s",
            HttpStatus.NOT_FOUND
    ),

    SUBJECT_NOT_FOUND(
            "SUBJECT_NOT_FOUND",
            "subject not found with id %s",
            HttpStatus.NOT_FOUND
    ),
    SUBJECT_ALREADY_EXISTS(
            "SUBJECT_ALREADY_EXISTS",
            "subject already exists %s",
            HttpStatus.CONFLICT
    ),


    TUTOR_SUBJECT_NOT_FOUND(
            "TUTOR_SUBJECT_NOT_FOUND",
            "tutorSubject not found with id %s",
            HttpStatus.NOT_FOUND
    ),
    TUTOR_SUBJECT_ALREADY_EXISTS(
            "TUTOR_SUBJECT_ALREADY_EXISTS",
            "tutorSubject already exists with %s %s",
            HttpStatus.CONFLICT
    ),

    REVIEW_NOT_FOUND(
            "REVIEW_NOT_FOUND",
            "review not found",
            HttpStatus.NOT_FOUND
    ),
    PHOTO_TOO_LARGE(
            "PHOTO_TOO_LARGE",
            "the size of the photo is too big",
            HttpStatus.BAD_REQUEST
    ),
    PHOTO_NOT_UPLOADED(
            "PHOTO_NOT_UPLOADED",
            "couldn't upload photo",
            HttpStatus.INTERNAL_SERVER_ERROR
    ),
    PHOTO_NOT_DELETED(
            "PHOTO_NOT_DELETED",
            "the photo was not deleted",
            HttpStatus.INTERNAL_SERVER_ERROR
    ),

    ATTACHMENT_NOT_FOUND(
            "ATTACHMENT_NOT_FOUND",
            "attachment not found with id %s",
            HttpStatus.NOT_FOUND
    ),
    ATTACHMENT_ID_IS_NULL(
            "ATTACHMENT_ID_IS_NULL",
            "attachment id cannot be null",
            HttpStatus.BAD_REQUEST
    ),
    ATTACHMENT_SIZE_NOT_MATCH(
            "ATTACHMENT_SIZE_NOT_MATCH",
            "attachment size not matching",
            HttpStatus.BAD_REQUEST
    ),
    CREDENTIAL_ALREADY_EXISTS(
            "CREDENTIAL_ALREADY_EXISTS",
            "credential already exists by s3key",
            HttpStatus.CONFLICT
    ),
    ATTACHMENT_NOT_VERIFIED(
            "ATTACHMENT_NOT_VERIFIED",
            "attachment was not verified",
            HttpStatus.BAD_REQUEST
    ),

    FILE_KEY_IS_NULL(
            "FILE_KEY_IS_NULL",
            "file key is null",
            HttpStatus.BAD_REQUEST
    ),
    FILE_TOO_LARGE(
            "FILE_TOO_LARGE",
            "file have too large size",
            HttpStatus.BAD_REQUEST
    ),
    INCORRECT_CONTENT_TYPE(
            "INCORRECT_CONTENT_TYPE",
            "incorrect content type",
            HttpStatus.BAD_REQUEST
    ),

    ACCESS_DENIED_FOR_THIS_MATERIAL(
            "ACCESS_DENIED_FOR_THIS_MATERIAL",
            "the material belongs to another user",
            HttpStatus.FORBIDDEN),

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
