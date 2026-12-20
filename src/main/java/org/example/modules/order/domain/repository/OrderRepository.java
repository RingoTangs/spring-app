package org.example.modules.order.domain.repository;

import org.example.modules.order.domain.model.Order;

import java.util.Optional;
import java.util.UUID;

public interface OrderRepository {
    void save(Order order);

    Optional<Order> findById(UUID id);
}
