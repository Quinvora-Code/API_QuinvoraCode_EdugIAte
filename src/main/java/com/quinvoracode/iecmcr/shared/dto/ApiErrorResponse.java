package com.quinvoracode.iecmcr.shared.dto;

import java.time.OffsetDateTime;
import java.util.List;

public record ApiErrorResponse(
        OffsetDateTime timestamp,
        int status,
        String code,
        String message,
        String path,
        List<FieldViolation> errors
) {

    public record FieldViolation(String field, String message) {
    }

    public static ApiErrorResponse of(int status, String code, String message, String path) {
        return new ApiErrorResponse(OffsetDateTime.now(), status, code, message, path, null);
    }

    public static ApiErrorResponse of(int status, String code, String message, String path, List<FieldViolation> errors) {
        return new ApiErrorResponse(OffsetDateTime.now(), status, code, message, path, errors);
    }
}
