package com.quinvoracode.iecmcr.shared.exception;

public class AccessDeniedOperationException extends ApiException {

    public AccessDeniedOperationException(String message) {
        super(ErrorCode.ACCESS_DENIED, message);
    }
}
