package org.example.modules.order.infrastructure.persistence;

import static org.junit.jupiter.api.Assertions.*;

import org.example.modules.order.domain.model.Order;
import org.junit.jupiter.api.Test;

import java.util.UUID;

class InMemoryOrderRepositoryTest {
    @Test
    void storesPerInstance() {
        var repo = new InMemoryOrderRepository();
        Order order = new Order(UUID.randomUUID(), "book", 1);
        repo.save(order);
        assertEquals(order, repo.findById(order.id()).orElseThrow());
        assertTrue(repo.findById(UUID.randomUUID()).isEmpty());
        assertTrue(new InMemoryOrderRepository().findById(order.id()).isEmpty());
    }
}
