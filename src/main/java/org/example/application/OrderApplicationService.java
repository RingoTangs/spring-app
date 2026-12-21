package org.example.application;

import org.example.domain.order.Order;
import org.example.domain.order.OrderRepository;
import org.example.shared.BusinessException;
import org.example.shared.CommonError;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Service;

import java.util.Optional;
import java.util.UUID;

@Profile("dev")
@Service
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

    public Order cancel(UUID id) {
        Order order = findById(id).orElseThrow(() -> BusinessException.of(CommonError.NOT_FOUND));
        Order cancelled = order.cancel();
        repository.save(cancelled);
        return cancelled;
    }
}
