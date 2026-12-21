package org.example.shared;

import org.springframework.http.HttpStatus;

import java.util.Objects;

// Common errors are available for projects created from this template.
@SuppressWarnings("unused")
public enum CommonError implements ErrorCode {
    BAD_REQUEST("COMMON_BAD_REQUEST", "Invalid request parameters", HttpStatus.BAD_REQUEST),
    UNAUTHORIZED("COMMON_UNAUTHORIZED", "Authentication required", HttpStatus.UNAUTHORIZED),
    FORBIDDEN("COMMON_FORBIDDEN", "Access denied", HttpStatus.FORBIDDEN),
    NOT_FOUND("COMMON_NOT_FOUND", "Resource not found", HttpStatus.NOT_FOUND),
    CONFLICT("COMMON_CONFLICT", "Resource conflict", HttpStatus.CONFLICT),
    INTERNAL_SERVER_ERROR(
            "COMMON_INTERNAL_SERVER_ERROR",
            "Internal server error",
            HttpStatus.INTERNAL_SERVER_ERROR);

    private final String code;
    private final String message;
    private final HttpStatus httpStatus;

    CommonError(String code, String message, HttpStatus httpStatus) {
        this.code = Objects.requireNonNull(code);
        this.message = Objects.requireNonNull(message);
        this.httpStatus = Objects.requireNonNull(httpStatus);
    }

    @Override
    public String getCode() {
        return code;
    }

    @Override
    public String getMessage() {
        return message;
    }

    @Override
    public HttpStatus getHttpStatus() {
        return httpStatus;
    }
}
