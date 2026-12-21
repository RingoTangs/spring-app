package org.example.controller;

import org.example.domain.inventory.InventoryError;
import org.example.domain.order.OrderError;
import org.example.framework.ErrorResponse;
import org.example.framework.WebErrorResponses;
import org.example.shared.BusinessException;
import org.springframework.context.annotation.Profile;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

@Profile("dev")
@org.springframework.core.annotation.Order(0)
@RestControllerAdvice(
        assignableTypes = {
            OrderController.class,
            InventoryController.class,
            CheckoutController.class
        })
public class ExampleBusinessExceptionHandler {
    @ExceptionHandler(BusinessException.class)
    public ResponseEntity<ErrorResponse> handle(BusinessException exception) {
        return switch (exception.getError()) {
            case OrderError error ->
                    WebErrorResponses.of(
                            switch (error) {
                                case INVALID_STATE -> HttpStatus.CONFLICT;
                                case QUANTITY_EXCEEDED -> HttpStatus.UNPROCESSABLE_CONTENT;
                            },
                            error);
            case InventoryError error ->
                    WebErrorResponses.of(
                            switch (error) {
                                case ALREADY_EXISTS, INSUFFICIENT -> HttpStatus.CONFLICT;
                                case NOT_FOUND -> HttpStatus.NOT_FOUND;
                                case INVALID_QUANTITY, QUANTITY_OVERFLOW ->
                                        HttpStatus.UNPROCESSABLE_CONTENT;
                            },
                            error);
            default -> WebErrorResponses.from(exception.getError());
        };
    }
}
