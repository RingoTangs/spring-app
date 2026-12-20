package org.example.modules.order.application.service;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

import org.example.modules.order.domain.exception.OrderQuantityExceededException;
import org.example.modules.order.domain.model.Order;
import org.example.modules.order.domain.repository.OrderRepository;
import org.junit.jupiter.api.Test;

import java.util.Optional;
import java.util.UUID;

class OrderApplicationServiceTest {
    @Test
    void savesAndLoadsThroughDomainContract() {
        OrderRepository repository = mock(OrderRepository.class);
        var service = new OrderApplicationService(repository);
        assertThrows(OrderQuantityExceededException.class, () -> service.create("book", 101));
        verifyNoInteractions(repository);
        Order order = service.create("book", 1);
        verify(repository).save(order);
        assertTrue(service.findById(UUID.randomUUID()).isEmpty());
        when(repository.findById(order.id())).thenReturn(Optional.of(order));
        assertEquals(order, service.findById(order.id()).orElseThrow());
    }
}
