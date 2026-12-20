package org.example.modules.order.infrastructure.persistence;

import org.example.modules.order.domain.model.Order;
import org.example.modules.order.domain.repository.OrderRepository;
import org.springframework.context.annotation.Profile;

import java.util.Optional;
import java.util.UUID;

@Profile("dev")
@org.springframework.stereotype.Repository
public class InMemoryOrderRepository implements OrderRepository {
    private final java.util.Map<UUID, Order> orders =
            new java.util.concurrent.ConcurrentHashMap<>();

    @Override
    public void save(Order order) {
        orders.put(order.id(), order);
    }

    @Override
    public Optional<Order> findById(UUID id) {
        return Optional.ofNullable(orders.get(id));
    }
}
