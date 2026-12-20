package org.example.modules.order.interfaces.exception;

import org.example.exception.ErrorResponse;
import org.example.modules.order.domain.exception.OrderQuantityExceededException;
import org.example.modules.order.domain.model.Order;
import org.example.modules.order.interfaces.controller.OrderController;
import org.example.shared.infrastructure.web.exception.ErrorMessageResolver;
import org.springframework.context.annotation.Profile;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

@Profile("dev")
@RestControllerAdvice(assignableTypes = OrderController.class)
public class OrderExceptionHandler {
    private final ErrorMessageResolver messages;

    public OrderExceptionHandler(ErrorMessageResolver messages) {
        this.messages = messages;
    }

    @ExceptionHandler(OrderQuantityExceededException.class)
    public org.springframework.http.ResponseEntity<ErrorResponse> exceeded(
            java.util.Locale locale) {
        return messages.errorResponse(OrderError.QUANTITY_EXCEEDED, locale, Order.MAX_QUANTITY);
    }
}
