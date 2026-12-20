package org.example.modules.order.interfaces.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

import org.jspecify.annotations.Nullable;

public record CreateOrderRequest(
        @NotBlank @Nullable String productId, @NotNull @Positive @Nullable Integer quantity) {}
