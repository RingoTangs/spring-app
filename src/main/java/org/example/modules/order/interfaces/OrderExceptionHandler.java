package org.example.modules.order.interfaces;

import org.example.modules.order.domain.OrderError;
import org.example.modules.order.domain.OrderQuantityExceededException;
import org.example.shared.infrastructure.web.error.ErrorResponse;
import org.example.shared.infrastructure.web.error.WebErrorResponses;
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
