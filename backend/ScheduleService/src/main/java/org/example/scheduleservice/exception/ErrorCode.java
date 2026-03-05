package org.example.scheduleservice.exception;

import lombok.Getter;
import org.springframework.http.HttpStatus;

@Getter
public enum ErrorCode {
    TUTOR_NOT_FOUND(
            "TUTOR_NOT_FOUND",
            "tutorId not found by user_id %s",
            HttpStatus.NOT_FOUND
    ),
    WEEKLY_AVAILABILITY_NOT_FOUND(
            "WEEKLY_AVAILABILITY_NOT_FOUND",
            "weeklyAvailability not found by id %s",
            HttpStatus.NOT_FOUND
    ),
    WEEKLY_AVAILABILITY_NOT_FOUND_BY_TUTOR_ID(
            "WEEKLY_AVAILABILITY_NOT_FOUND_BY_TUTOR_ID",
            "weeklyAvailability not found by tutor id %s",
            HttpStatus.NOT_FOUND
    ),
    ACCESS_DENIED(
            "ACCESS_DENIED",
            "you can't change it",
            HttpStatus.FORBIDDEN
    ),
    INVALID_SLOT(
            "INVALID_SLOT",
            "start must be before end",
            HttpStatus.BAD_REQUEST
    ),
    TIME_SLOTS_OVERLAP(
            "TIME_SLOTS_OVERLAP",
            "slots overlap in %s",
            HttpStatus.BAD_REQUEST
    ),
    TOO_MANY_SLOTS(
            "TOO_MANY_SLOTS",
            "too many slots",
            HttpStatus.BAD_REQUEST
    ),
    TIME_SLOT_NOT_FOUND(
            "TIME_SLOT_NOT_FOUND",
            "this slot was not found",
            HttpStatus.NOT_FOUND
    ),


    STUDENT_NOT_FOUND(
            "STUDENT_NOT_FOUND",
            "studentId not found by user_id %s",
            HttpStatus.NOT_FOUND
    ),
    STUDENT_REMINDER_NOT_FOUND(
            "STUDENT_REMINDER_NOT_FOUND",
            "StudentReminder not found by id %s",
            HttpStatus.NOT_FOUND
    ),

    BOOKING_NOT_FOUND(
            "BOOKING_NOT_FOUND",
            "booking not found by id %s",
            HttpStatus.NOT_FOUND
    ),
    BOOKING_IN_PAST(
            "BOOKING_IN_PAST",
            "the start date should not be in the past",
            HttpStatus.BAD_REQUEST
    ),
    TIME_ALREADY_BOOKED(
            "TIME_ALREADY_BOOKED",
            "еhe time has already been booked",
            HttpStatus.BAD_REQUEST
    ),
    INVALID_BOOKING_STATE(
            "INVALID_BOOKING_STATE",
            "the reservation is in the wrong status",
            HttpStatus.BAD_REQUEST
    ),

    AVAILABILITY_SLOT_NOT_FOUND(
            "AVAILABILITY_SLOT_NOT_FOUND",
            "availability slot not found by id %s",
            HttpStatus.CONFLICT
    ),

    SLOT_INACTIVE(
            "SLOT_INACTIVE",
            "slot is inactive",
            HttpStatus.BAD_REQUEST
    ),
    INVALID_SLOT_DATE(
            "INVALID_SLOT_DATE",
            "invalid date",
            HttpStatus.BAD_REQUEST
    ),
    SLOT_NOT_FOUND_BY_ID_AND_DATE(
            "SLOT_NOT_FOUND_BY_ID_AND_DATE",
            "the slot was not found by the specified date and ID",
            HttpStatus.NOT_FOUND
    ),
    SLOT_INSTANCE_NOT_FOUND(
            "SLOT_INSTANCE_NOT_FOUND",
            "slot instance not found by id %s",
            HttpStatus.NOT_FOUND
    ),
    CANNOT_DELETE_SLOT_WITH_BOOKINGS(
            "CANNOT_DELETE_SLOT_WITH_BOOKINGS",
            "you cant deleted slot when he has booking",
            HttpStatus.BAD_REQUEST
    ),
    CANNOT_CANCEL_PAST_BOOKING(
            "CANNOT_CANCEL_PAST_BOOKING",
            "cannot cancel past booking",
            HttpStatus.BAD_REQUEST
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
    INVALID_COUNTERPARTY(
            "INVALID_COUNTERPARTY",
            "you can't book yourself",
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

