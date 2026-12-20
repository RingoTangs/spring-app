package org.example.modules.order.interfaces.exception;

import org.springframework.http.HttpStatus;

public enum OrderError implements org.example.exception.ErrorCode {
    QUANTITY_EXCEEDED;

    public String getCode() {
        return "ORDER_QUANTITY_EXCEEDED";
    }

    public HttpStatus getStatus() {
        return HttpStatus.UNPROCESSABLE_CONTENT;
    }

    public String getMessageKey() {
        return "error.order.quantity_exceeded";
    }
}
