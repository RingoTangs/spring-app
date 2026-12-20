package org.example.modules.order.domain.exception;

import org.example.exception.ErrorCode;
import org.example.modules.order.domain.model.Order;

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
