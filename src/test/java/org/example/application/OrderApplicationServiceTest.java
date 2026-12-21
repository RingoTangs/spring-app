package org.example.application;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

import org.example.domain.order.Order;
import org.example.domain.order.OrderError;
import org.example.domain.order.OrderRepository;
import org.example.shared.BusinessException;
import org.junit.jupiter.api.Test;

import java.util.Optional;
import java.util.UUID;

class OrderApplicationServiceTest {
    @Test
    void savesAndLoadsThroughDomainContract() {
        OrderRepository repository = mock(OrderRepository.class);
        var service = new OrderApplicationService(repository);
        assertSame(
                OrderError.QUANTITY_EXCEEDED,
                assertThrows(BusinessException.class, () -> service.create("book", 101))
                        .getError());
        verifyNoInteractions(repository);
        Order order = service.create("book", 1);
        verify(repository).save(order);
        assertTrue(service.findById(UUID.randomUUID()).isEmpty());
        when(repository.findById(order.id())).thenReturn(Optional.of(order));
        assertEquals(order, service.findById(order.id()).orElseThrow());
    }

    @Test
    void cancelsAndSavesUpdatedOrder() {
        OrderRepository repository = mock(OrderRepository.class);
        var service = new OrderApplicationService(repository);
        var id = UUID.randomUUID();
        assertThrows(BusinessException.class, () -> service.cancel(id));
        when(repository.findById(id)).thenReturn(Optional.of(new Order(id, "book", 2)));
        Order cancelled = service.cancel(id);
        assertEquals(Order.Status.CANCELLED, cancelled.status());
        verify(repository).save(cancelled);
    }
}
