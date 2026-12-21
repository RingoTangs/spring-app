package org.example.domain.order;

import org.example.shared.ErrorCode;
import org.springframework.http.HttpStatus;

import java.util.Objects;

public enum OrderError implements ErrorCode {
    QUANTITY_EXCEEDED(
            "ORDER_QUANTITY_EXCEEDED",
            "An order may contain at most " + Order.MAX_QUANTITY + " items",
            HttpStatus.UNPROCESSABLE_CONTENT),
    INVALID_STATE("ORDER_INVALID_STATE", "Order is not pending", HttpStatus.CONFLICT);
    private final String code;
    private final String message;
    private final HttpStatus httpStatus;

    OrderError(String code, String message, HttpStatus httpStatus) {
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
