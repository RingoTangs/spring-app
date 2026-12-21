package org.example.controller;

import org.example.domain.order.Order;

import java.util.UUID;

public record OrderResponse(UUID id, String productId, int quantity, String status) {
    static OrderResponse from(Order order) {
        return new OrderResponse(
                order.id(), order.productId(), order.quantity(), order.status().name());
    }
}
