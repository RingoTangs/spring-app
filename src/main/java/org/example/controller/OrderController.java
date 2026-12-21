package org.example.controller;

import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

import org.example.application.OrderApplicationService;
import org.example.domain.order.Order;
import org.example.framework.ErrorResponse;
import org.example.shared.BusinessException;
import org.example.shared.CommonError;
import org.jspecify.annotations.Nullable;
import org.springframework.context.annotation.Profile;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.net.URI;
import java.util.Objects;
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
                        Objects.requireNonNull(request.productId()),
                        Objects.requireNonNull(request.quantity()));
        return ResponseEntity.created(URI.create("orders/" + order.id()))
                .body(OrderResponse.from(order));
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
                .map(OrderResponse::from)
                .orElseThrow(() -> BusinessException.of(CommonError.NOT_FOUND));
    }

    @PostMapping("/{id}/cancel")
    public OrderResponse cancel(@PathVariable UUID id) {
        return OrderResponse.from(service.cancel(id));
    }

    public record CreateOrderRequest(
            @NotBlank @Nullable String productId, @NotNull @Positive @Nullable Integer quantity) {}
}
