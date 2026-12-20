package org.example.shared.infrastructure.web.error;

import org.example.shared.kernel.error.ErrorCode;

public enum RequestError implements ErrorCode {
    VALIDATION_FAILED("REQUEST_VALIDATION_FAILED", "Request validation failed"),
    MISSING_PARAMETER("REQUEST_MISSING_PARAMETER", "Required request parameter is missing"),
    MISSING_HEADER("REQUEST_MISSING_HEADER", "Required request header is missing"),
    INVALID_PARAMETER_TYPE("REQUEST_INVALID_PARAMETER_TYPE", "Invalid request parameter type"),
    INVALID_REQUEST_BODY("REQUEST_INVALID_REQUEST_BODY", "Request body is missing or malformed");

    private final String code;
    private final String message;

    RequestError(String code, String message) {
        this.code = code;
        this.message = message;
    }

    @Override
    public String getCode() {
        return code;
    }

    @Override
    public String getMessage() {
        return message;
    }
}
