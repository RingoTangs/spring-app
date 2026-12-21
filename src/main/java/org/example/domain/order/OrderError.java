package org.example.domain.order;

import org.example.shared.ErrorCode;

public enum OrderError implements ErrorCode {
    QUANTITY_EXCEEDED(
            "ORDER_QUANTITY_EXCEEDED",
            "An order may contain at most " + Order.MAX_QUANTITY + " items"),
    INVALID_STATE("ORDER_INVALID_STATE", "Order is not pending");
    private final String code;
    private final String message;

    OrderError(String code, String message) {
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
