package org.example.domain.inventory;

import org.example.shared.ErrorCode;
import org.springframework.http.HttpStatus;

import java.util.Objects;

public enum InventoryError implements ErrorCode {
    ALREADY_EXISTS("INVENTORY_ALREADY_EXISTS", "Inventory already exists", HttpStatus.CONFLICT),
    NOT_FOUND("INVENTORY_NOT_FOUND", "Inventory not found", HttpStatus.NOT_FOUND),
    INSUFFICIENT("INVENTORY_INSUFFICIENT", "Insufficient inventory", HttpStatus.CONFLICT),
    INVALID_QUANTITY(
            "INVENTORY_INVALID_QUANTITY",
            "Invalid inventory quantity",
            HttpStatus.UNPROCESSABLE_CONTENT),
    QUANTITY_OVERFLOW(
            "INVENTORY_QUANTITY_OVERFLOW",
            "Inventory quantity exceeds the supported limit",
            HttpStatus.UNPROCESSABLE_CONTENT);
    private final String code;
    private final String message;
    private final HttpStatus httpStatus;

    InventoryError(String code, String message, HttpStatus httpStatus) {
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
