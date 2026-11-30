package com.campusbook.exception;

public class UnsupportedMediaTypeException extends RuntimeException {

    private final ErrorCode errorCode;

    public UnsupportedMediaTypeException(ErrorCode errorCode, String message) {
        super(message);
        this.errorCode = errorCode;
    }

    public ErrorCode getErrorCode() {
        return errorCode;
    }
}
