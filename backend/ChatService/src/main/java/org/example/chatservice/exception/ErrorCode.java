package org.example.chatservice.exception;

import lombok.Getter;
import org.springframework.http.HttpStatus;

@Getter
public enum ErrorCode {
    CONVERSATION_PARTICIPANT_NOT_FOUND(
            "CONVERSATION_PARTICIPANT_NOT_FOUND",
            "conversation participant not found",
            HttpStatus.NOT_FOUND
    ),
    INCORRECT_PARTICIPANT_TOTAL(
            "ILLEGAL_CONVERSATION_TYPE",
            "DIRECT conversation must have exactly 2 participants",
            HttpStatus.BAD_REQUEST
    ),
    ILLEGAL_CONVERSATION_TYPE(
            "ILLEGAL_CONVERSATION_TYPE",
            "conversation mush have another type for this operation",
            HttpStatus.BAD_REQUEST
    ),
    LAST_PARTICIPANT(
            "LAST_PARTICIPANT",
            "you can't delete the last participant",
            HttpStatus.BAD_REQUEST
    ),
    CHANT_CHANGE_ROLE_OUTSIDE_A_GROUP(
            "CHANT_CHANGE_ROLE_OUTSIDE_A_GROUP",
            "you can't change a role outside of a group",
            HttpStatus.BAD_REQUEST
    ),
    CANNOT_CHANGE_LAST_ADMIN(
            "CANNOT_CHANGE_LAST_ADMIN",
            "cannot remove last admin",
            HttpStatus.BAD_REQUEST
    ),

    CONVERSATION_NOT_FOUND(
            "CONVERSATION_NOT_FOUND",
            "conversation not found by id %s",
            HttpStatus.NOT_FOUND
    ),
    VALIDATION_EXCEPTION(
            "VALIDATION_EXCEPTION",
            "%s must be %d-%d characters",
            HttpStatus.BAD_REQUEST
    ),
    NOT_PARTICIPANT(
            "NOT_PARTICIPANT",
            "you are not participant of this conversation",
            HttpStatus.CONFLICT
    ),

    MESSAGE_NOT_FOUND(
            "MESSAGE_NOT_FOUND",
            "message not found by id %s",
            HttpStatus.NOT_FOUND
    ),
    MESSAGE_WAS_DELETED(
            "MESSAGE_WAS_DELETED",
            "this message was deleted",
            HttpStatus.CONFLICT
    ),

    MESSAGE_IN_ANOTHER_CHAT(
            "MESSAGE_IN_ANOTHER_CHAT",
            "the message is in another chat",
            HttpStatus.CONFLICT
    ),
    ACCESS_DENIED(
            "ACCESS_DENIED",
            "you can't do that.",
            HttpStatus.BAD_REQUEST
    ),
    MESSAGE_WITHOUT_CONVERSATION(
            "MESSAGE_WITHOUT_CONVERSATION",
            "the message is not in the chat",
            HttpStatus.BAD_REQUEST
    ),

    ATTACHMENT_NOT_FOUND(
            "ATTACHMENT_NOT_FOUND",
            "attachment not found with id %s",
            HttpStatus.NOT_FOUND
    ),
    ATTACHMENT_SIZE_NOT_MATCH(
            "ATTACHMENT_SIZE_NOT_MATCH",
            "attachment size not matching",
            HttpStatus.BAD_REQUEST
    ),

    FILE_KEY_IS_NULL(
            "FILE_KEY_IS_NULL",
            "file key is null",
            HttpStatus.BAD_REQUEST
    ),

    FILE_TOO_LARGE(
            "FILE_TOO_LARGE",
            "file too large max size is %s",
            HttpStatus.BAD_REQUEST
    ),
    FILE_NOT_DELETED(
            "FILE_NOT_DELETED",
            "file not deleted",
            HttpStatus.BAD_REQUEST
    ),

    INCORRECT_CONTENT_TYPE(
            "INCORRECT_CONTENT_TYPE",
            "incorrect content type",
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
