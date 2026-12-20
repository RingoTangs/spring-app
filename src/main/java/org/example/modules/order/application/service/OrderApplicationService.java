package org.example.modules.order.application.service;

import org.example.modules.order.domain.model.Order;
import org.example.modules.order.domain.repository.OrderRepository;
import org.springframework.context.annotation.Profile;

import java.util.Optional;
import java.util.UUID;

@Profile("dev")
@org.springframework.stereotype.Service
public class OrderApplicationService {
    private final OrderRepository repository;

    public OrderApplicationService(OrderRepository repository) {
        this.repository = repository;
    }

    public Order create(String productId, int quantity) {
        Order order = new Order(UUID.randomUUID(), productId, quantity);
        repository.save(order);
        return order;
    }

    public Optional<Order> findById(UUID id) {
        return repository.findById(id);
    }
}
