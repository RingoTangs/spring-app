package org.example.modules.order.domain;

import org.example.shared.kernel.error.ErrorCode;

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
