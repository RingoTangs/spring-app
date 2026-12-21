package org.example.shared;

import java.io.Serial;
import java.util.Objects;

public class BusinessException extends RuntimeException {
    @Serial private static final long serialVersionUID = 1L;

    private final ErrorCode error;

    private BusinessException(ErrorCode error) {
        super(Objects.requireNonNull(error.getMessage(), "message must not be null"));
        Objects.requireNonNull(error.getCode(), "code must not be null");
        Objects.requireNonNull(error.getHttpStatus(), "httpStatus must not be null");
        this.error = error;
    }

    public static BusinessException of(ErrorCode error) {
        return new BusinessException(Objects.requireNonNull(error));
    }

    public ErrorCode getError() {
        return error;
    }

    public String getCode() {
        return error.getCode();
    }
}
