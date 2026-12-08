package com.campusbook.exception;

public class TooManyRequestsException extends RuntimeException {

    private final ErrorCode errorCode;

    public TooManyRequestsException(ErrorCode errorCode, String message) {
        super(message);
        this.errorCode = errorCode;
    }

    public ErrorCode getErrorCode() {
        return errorCode;
    }
}
