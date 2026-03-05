package org.example.reviewservice.exception;

import lombok.Getter;
import org.springframework.http.HttpStatus;

@Getter
public enum ErrorCode {
    BOOKING_NOT_FOUND(
            "BOOKING_NOT_FOUND",
            "booking not found by id %s",
            HttpStatus.NOT_FOUND
    ),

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

    ACCESS_DENIED_FOR_THIS_BOOKING(
            "ACCESS_DENIED_FOR_THIS_BOOKING",
            "booking does not belong to student",
            HttpStatus.FORBIDDEN
    ),
    YOU_CANT_CHANGE_IT(
            "YOU_CANT_CHANGE_IT",
            "review does not belong to you",
            HttpStatus.FORBIDDEN
    ),
    BOOKING_IS_NOT_COMPLETED(
            "BOOKING_IS_NOT_COMPLETED",
            "booking is not completed; status = %s",
            HttpStatus.BAD_REQUEST
    ),
    REVIEW_ALREADY_EXISTS(
            "REVIEW_ALREADY_EXISTS",
            "review for booking already exists",
            HttpStatus.CONFLICT
    ),
    REVIEW_FOR_THIS_TUTOR_ALREADY_EXISTS(
            "REVIEW_FOR_THIS_TUTOR_ALREADY_EXISTS",
            "your review for this tutor already exists",
            HttpStatus.CONFLICT
    ),
    REVIEW_NOT_FOUND(
            "REVIEW_NOT_FOUND",
            "review not found with id %s",
            HttpStatus.CONFLICT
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

