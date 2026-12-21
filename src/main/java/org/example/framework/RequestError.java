package org.example.framework;

import org.example.shared.ErrorCode;
import org.springframework.http.HttpStatus;

import java.util.Objects;

public enum RequestError implements ErrorCode {
    NOT_FOUND("REQUEST_NOT_FOUND", "Request resource not found", HttpStatus.NOT_FOUND),
    METHOD_NOT_ALLOWED(
            "REQUEST_METHOD_NOT_ALLOWED",
            "Request method not allowed",
            HttpStatus.METHOD_NOT_ALLOWED),
    NOT_ACCEPTABLE(
            "REQUEST_NOT_ACCEPTABLE",
            "Requested media type is not acceptable",
            HttpStatus.NOT_ACCEPTABLE),
    UNSUPPORTED_MEDIA_TYPE(
            "REQUEST_UNSUPPORTED_MEDIA_TYPE",
            "Unsupported media type",
            HttpStatus.UNSUPPORTED_MEDIA_TYPE),
    VALIDATION_FAILED(
            "REQUEST_VALIDATION_FAILED", "Request validation failed", HttpStatus.BAD_REQUEST),
    MISSING_PARAMETER(
            "REQUEST_MISSING_PARAMETER",
            "Required request parameter is missing",
            HttpStatus.BAD_REQUEST),
    MISSING_HEADER(
            "REQUEST_MISSING_HEADER", "Required request header is missing", HttpStatus.BAD_REQUEST),
    INVALID_PARAMETER_TYPE(
            "REQUEST_INVALID_PARAMETER_TYPE",
            "Invalid request parameter type",
            HttpStatus.BAD_REQUEST),
    INVALID_REQUEST_BODY(
            "REQUEST_INVALID_REQUEST_BODY",
            "Request body is missing or malformed",
            HttpStatus.BAD_REQUEST);

    private final String code;
    private final String message;
    private final HttpStatus httpStatus;

    RequestError(String code, String message, HttpStatus httpStatus) {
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
