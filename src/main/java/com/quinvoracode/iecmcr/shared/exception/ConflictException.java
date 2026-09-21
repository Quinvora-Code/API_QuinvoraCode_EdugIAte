package com.quinvoracode.iecmcr.shared.exception;

public class ConflictException extends ApiException {

    public ConflictException(String message) {
        super(ErrorCode.RESOURCE_CONFLICT, message);
    }
}
