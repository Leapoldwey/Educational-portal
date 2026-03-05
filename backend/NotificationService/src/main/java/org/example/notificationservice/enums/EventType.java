package org.example.notificationservice.enums;

import lombok.AllArgsConstructor;
import lombok.Getter;

@Getter
@AllArgsConstructor
public enum EventType {
    USER_ENABLED("auth.enabled"),
    USER_REGISTERED("auth.created"),
    USER_CONFIRMED_EMAIL("auth.confirmed-email"),
    USER_FORGOT_PASSWORD("auth.forgot-pass"),
    USER_PASSWORD_CHANGED("auth.changed-pass"),
    USER_PASSWORD_RESET("auth.confirmed-pass-reset"),
    USER_EMAIL_CHANGE("auth.changed-email"),
    USER_EMAIL_CHANGED("auth.confirmed-email-chang"),

    TUTOR_PROFILE_CREATED("tutor.created"),
    TUTOR_PROFILE_ACTIVATED("tutor.activated"),

    STUDENT_PROFILE_CREATED("student.created"),

    BOOKING_CREATED("schedule.created-booking"),
    BOOKING_UPDATED("schedule.updated-booking"),
    BOOKING_CONFIRMED("schedule.confirmed-booking"),
    BOOKING_REJECTED("schedule.rejected-booking"),
    BOOKING_CANCELED("schedule.canceled-booking"),

    MESSAGE_RECEIVED("chat.sent-message"),
    CONVERSATION_CREATED("chat.created-conversation"),
    ADDED_CONVERSATION_PARTICIPANT("chat.added-participant"),

    REVIEW_CREATED("review.created"),
    REVIEW_UPDATED("review.updated"),
    REVIEW_DELETED("review.deleted"),

    MATERIAL_PARTICIPANT_ADDED("materialParticipant.added"),
    MATERIAL_PARTICIPANT_REMOVED("materialParticipant.removed"),
    ;

    private final String code;
}
