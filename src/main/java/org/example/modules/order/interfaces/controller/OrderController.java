package org.example.modules.order.interfaces.controller;

import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;

import org.example.exception.BusinessException;
import org.example.exception.CommonError;
import org.example.exception.ErrorResponse;
import org.example.modules.order.application.service.OrderApplicationService;
import org.example.modules.order.domain.model.Order;
import org.example.modules.order.interfaces.request.CreateOrderRequest;
import org.example.modules.order.interfaces.response.OrderResponse;
import org.springframework.context.annotation.Profile;
import org.springframework.http.ResponseEntity;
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
}
