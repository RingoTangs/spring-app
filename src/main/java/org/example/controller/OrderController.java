package org.example.controller;

import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

import org.example.application.OrderApplicationService;
import org.example.domain.Order;
import org.example.domain.OrderError;
import org.example.framework.ErrorResponse;
import org.example.framework.WebErrorResponses;
import org.example.shared.BusinessException;
import org.example.shared.CommonError;
import org.jspecify.annotations.Nullable;
import org.springframework.context.annotation.Profile;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

@Profile("dev")
@RestController
@RequestMapping(value = "/examples/orders", produces = "application/json")
public class OrderController {
    private final OrderApplicationService service;

    public OrderController(OrderApplicationService service) {
        this.service = service;
    }

    @PostMapping(consumes = "application/json")
    @ApiResponse(responseCode = "201", description = "Created", useReturnTypeSchema = true)
    @ApiResponse(
            responseCode = "400",
            description = "Request error",
            content =
                    @Content(
                            mediaType = "application/json",
                            schema = @Schema(implementation = ErrorResponse.class)))
    @ApiResponse(
            responseCode = "422",
            description = "Request error",
            content =
                    @Content(
                            mediaType = "application/json",
                            schema = @Schema(implementation = ErrorResponse.class)))
    public ResponseEntity<OrderResponse> create(
            @jakarta.validation.Valid @RequestBody CreateOrderRequest request) {
        Order order =
                service.create(
                        java.util.Objects.requireNonNull(request.productId()),
                        java.util.Objects.requireNonNull(request.quantity()));
        return ResponseEntity.created(java.net.URI.create("orders/" + order.id()))
                .body(response(order));
    }

    @GetMapping("/{id}")
    @ApiResponse(responseCode = "200", description = "Found", useReturnTypeSchema = true)
    @ApiResponse(
            responseCode = "400",
            description = "Request error",
            content =
                    @Content(
                            mediaType = "application/json",
                            schema = @Schema(implementation = ErrorResponse.class)))
    @ApiResponse(
            responseCode = "404",
            description = "Request error",
            content =
                    @Content(
                            mediaType = "application/json",
                            schema = @Schema(implementation = ErrorResponse.class)))
    public OrderResponse find(@PathVariable UUID id) {
        return service.findById(id)
                .map(OrderController::response)
                .orElseThrow(() -> BusinessException.of(CommonError.NOT_FOUND));
    }

    private static OrderResponse response(Order order) {
        return new OrderResponse(order.id(), order.productId(), order.quantity());
    }

    @ExceptionHandler(BusinessException.class)
    public ResponseEntity<ErrorResponse> handleBusinessException(BusinessException exception) {
        if (exception.getError() == OrderError.QUANTITY_EXCEEDED) {
            return WebErrorResponses.of(
                    HttpStatus.UNPROCESSABLE_CONTENT, OrderError.QUANTITY_EXCEEDED);
        }
        return WebErrorResponses.from(exception.getError());
    }

    public record CreateOrderRequest(
            @NotBlank @Nullable String productId, @NotNull @Positive @Nullable Integer quantity) {}

    public record OrderResponse(UUID id, String productId, int quantity) {}
}
