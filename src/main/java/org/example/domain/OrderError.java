package org.example.domain;

import org.example.shared.ErrorCode;

public enum OrderError implements ErrorCode {
    QUANTITY_EXCEEDED;

    @Override
    public String getCode() {
        return "ORDER_QUANTITY_EXCEEDED";
    }

    @Override
    public String getMessage() {
        return "An order may contain at most " + Order.MAX_QUANTITY + " items";
    }
}
