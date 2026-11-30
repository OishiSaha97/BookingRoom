package com.campusbook.exception;

public class PayloadTooLargeException extends RuntimeException {

    private final ErrorCode errorCode;

    public PayloadTooLargeException(ErrorCode errorCode, String message) {
        super(message);
        this.errorCode = errorCode;
    }

    public ErrorCode getErrorCode() {
        return errorCode;
    }
}
