package org.example.modules.order.interfaces.exception;

import org.example.exception.ErrorResponse;
import org.example.modules.order.domain.exception.OrderError;
import org.example.modules.order.domain.exception.OrderQuantityExceededException;
import org.example.modules.order.interfaces.controller.OrderController;
import org.example.shared.infrastructure.web.exception.WebErrorResponses;
import org.springframework.context.annotation.Profile;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

@Profile("dev")
@RestControllerAdvice(assignableTypes = OrderController.class)
public class OrderExceptionHandler {
    @ExceptionHandler(OrderQuantityExceededException.class)
    public ResponseEntity<ErrorResponse> exceeded() {
        return WebErrorResponses.of(HttpStatus.UNPROCESSABLE_CONTENT, OrderError.QUANTITY_EXCEEDED);
    }
}
