package org.example.controller;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.PositiveOrZero;

import org.example.application.InventoryApplicationService;
import org.example.domain.inventory.Inventory;
import org.example.domain.inventory.InventoryError;
import org.example.shared.BusinessException;
import org.jspecify.annotations.Nullable;
import org.springframework.context.annotation.Profile;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.Objects;

@Profile("dev")
@RestController
@RequestMapping(value = "/examples/inventory", produces = "application/json")
public class InventoryController {
    private final InventoryApplicationService service;

    public InventoryController(InventoryApplicationService service) {
        this.service = service;
    }

    @PostMapping(consumes = "application/json")
    @ResponseStatus(HttpStatus.CREATED)
    public InventoryResponse initialize(@Valid @RequestBody InitializeRequest request) {
        return InventoryResponse.from(
                service.initialize(
                        Objects.requireNonNull(request.productId()),
                        Objects.requireNonNull(request.quantity())));
    }

    @GetMapping
    public InventoryResponse find(@RequestParam @NotBlank String productId) {
        return service.findByProductId(productId)
                .map(InventoryResponse::from)
                .orElseThrow(() -> BusinessException.of(InventoryError.NOT_FOUND));
    }

    @PostMapping(value = "/replenish", consumes = "application/json")
    public InventoryResponse replenish(@Valid @RequestBody ReplenishRequest request) {
        return InventoryResponse.from(
                service.replenish(
                        Objects.requireNonNull(request.productId()),
                        Objects.requireNonNull(request.quantity())));
    }

    public record InitializeRequest(
            @NotBlank @Nullable String productId,
            @NotNull @PositiveOrZero @Nullable Integer quantity) {}

    public record ReplenishRequest(
            @NotBlank @Nullable String productId, @NotNull @Positive @Nullable Integer quantity) {}

    public record InventoryResponse(String productId, int quantity) {
        static InventoryResponse from(Inventory inventory) {
            return new InventoryResponse(inventory.productId(), inventory.quantity());
        }
    }
}
