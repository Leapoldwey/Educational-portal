package org.example.supportservice.exception;

import lombok.Getter;
import org.springframework.http.HttpStatus;

@Getter
public enum ErrorCode {
    TICKET_NOT_FOUND(
            "TICKET_NOT_FOUND",
            "ticket not found with id %s",
            HttpStatus.NOT_FOUND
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

