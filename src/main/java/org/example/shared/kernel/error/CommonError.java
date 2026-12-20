package org.example.shared.kernel.error;

// Common errors are available for projects created from this template.
@SuppressWarnings("unused")
public enum CommonError implements ErrorCode {
    BAD_REQUEST("COMMON_BAD_REQUEST", "Invalid request parameters"),
    UNAUTHORIZED("COMMON_UNAUTHORIZED", "Authentication required"),
    FORBIDDEN("COMMON_FORBIDDEN", "Access denied"),
    NOT_FOUND("COMMON_NOT_FOUND", "Resource not found"),
    CONFLICT("COMMON_CONFLICT", "Resource conflict"),
    INTERNAL_SERVER_ERROR("COMMON_INTERNAL_SERVER_ERROR", "Internal server error");

    private final String code;
    private final String message;

    CommonError(String code, String message) {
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
