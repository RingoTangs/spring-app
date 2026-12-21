package org.example.domain.order;

import org.example.shared.BusinessException;

import java.util.Objects;
import java.util.UUID;

public final class Order {
    public enum Status {
        PENDING,
        CONFIRMED,
        CANCELLED
    }

    public static final int MAX_QUANTITY = 100;
    private final UUID id;
    private final String productId;
    private final int quantity;
    private final Status status;

    public Order(UUID id, String productId, int quantity) {
        this(id, productId, quantity, Status.PENDING);
    }

    private Order(UUID id, String productId, int quantity, Status status) {
        this.id = Objects.requireNonNull(id);
        if (productId.isBlank() || quantity < 1) {
            throw new IllegalArgumentException("Invalid order");
        }
        if (quantity > MAX_QUANTITY) {
            throw BusinessException.of(OrderError.QUANTITY_EXCEEDED);
        }
        this.productId = productId;
        this.quantity = quantity;
        this.status = status;
    }

    public Order confirm() {
        return transition(Status.CONFIRMED);
    }

    public Order cancel() {
        return transition(Status.CANCELLED);
    }

    private Order transition(Status next) {
        if (status != Status.PENDING) {
            throw BusinessException.of(OrderError.INVALID_STATE);
        }
        return new Order(id, productId, quantity, next);
    }

    public UUID id() {
        return id;
    }

    public String productId() {
        return productId;
    }

    public int quantity() {
        return quantity;
    }

    public Status status() {
        return status;
    }
}
