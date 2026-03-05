package org.example.notificationservice.exception;

import lombok.Getter;

@Getter
public class BusinessException extends RuntimeException {
    private final ErrorCode errorCode;
    private final Object[] args;

    public BusinessException(final ErrorCode errorCode, final Object... args) {
        super(getFormattedMessage(errorCode, args));
        this.errorCode = errorCode;
        this.args = args;
    }

    private static String getFormattedMessage(ErrorCode code, Object[] args) {
        if (args == null || args.length == 0) {
            return code.getMessage();
        } else {
            return String.format(code.getMessage(), args);
        }
    }
}
