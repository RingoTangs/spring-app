package org.example.domain;

import org.example.shared.BusinessException;

import java.util.UUID;

public record Order(UUID id, String productId, int quantity) {
    public static final int MAX_QUANTITY = 100;

    public Order {
        java.util.Objects.requireNonNull(id);
        if (productId.isBlank() || quantity < 1)
            throw new IllegalArgumentException("Invalid order");
        if (quantity > MAX_QUANTITY) throw BusinessException.of(OrderError.QUANTITY_EXCEEDED);
    }
}
