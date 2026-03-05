package org.example.videointegrationservice.exception;

import lombok.Getter;
import org.springframework.http.HttpStatus;

@Getter
public enum ErrorCode {
    MEETING_NOT_FOUND(
            "MEETING_NOT_FOUND",
            "meeting not found",
            HttpStatus.NOT_FOUND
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

