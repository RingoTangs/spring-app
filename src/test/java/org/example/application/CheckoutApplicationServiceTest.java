package org.example.application;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

import org.example.domain.inventory.Inventory;
import org.example.domain.inventory.InventoryError;
import org.example.domain.inventory.InventoryRepository;
import org.example.domain.order.Order;
import org.example.domain.order.OrderError;
import org.example.domain.order.OrderRepository;
import org.example.infrastructure.InMemoryInventoryRepository;
import org.example.infrastructure.InMemoryOrderRepository;
import org.example.shared.BusinessException;
import org.example.shared.CommonError;
import org.example.shared.ErrorCode;
import org.junit.jupiter.api.Test;

import java.util.UUID;

class CheckoutApplicationServiceTest {
    private final OrderRepository orders = spy(new InMemoryOrderRepository());
    private final InventoryRepository inventories = spy(new InMemoryInventoryRepository());
    private final CheckoutApplicationService checkout =
            new CheckoutApplicationService(orders, inventories);
    private final OrderApplicationService service = new OrderApplicationService(orders);
    private final Order order = service.create("book", 2);

    private void rejected(Order expected, ErrorCode error) {
        var stock = inventories.findByProductId("book");
        clearInvocations(orders, inventories);
        assertSame(
                error,
                assertThrows(BusinessException.class, () -> checkout.checkout(order.id()))
                        .getError());
        verify(orders, never()).save(any());
        verify(inventories, never()).save(any());
        assertSame(expected, orders.findById(order.id()).orElseThrow());
        assertEquals(stock, inventories.findByProductId("book"));
    }

    @Test
    void confirmsAndDeductsOnlyOnce() {
        inventories.save(new Inventory("book", 10));
        Order confirmed = checkout.checkout(order.id());
        assertEquals(Order.Status.CONFIRMED, confirmed.status());
        assertEquals(8, inventories.findByProductId("book").orElseThrow().quantity());
        rejected(confirmed, OrderError.INVALID_STATE);
    }

    @Test
    void consumesLastItems() {
        inventories.save(new Inventory("book", 2));
        checkout.checkout(order.id());
        assertEquals(0, inventories.findByProductId("book").orElseThrow().quantity());
    }

    @Test
    void missingOrInsufficientStockPreservesOrder() {
        rejected(order, InventoryError.NOT_FOUND);
        inventories.save(new Inventory("book", 1));
        rejected(order, InventoryError.INSUFFICIENT);
        assertEquals(Order.Status.PENDING, order.status());
    }

    @Test
    void cancellationPreventsDeduction() {
        inventories.save(new Inventory("book", 4));
        var cancelled = service.cancel(order.id());
        assertEquals(Order.Status.CANCELLED, cancelled.status());
        rejected(cancelled, OrderError.INVALID_STATE);
    }

    @Test
    void missingOrderDoesNotTouchStock() {
        clearInvocations(orders);
        assertSame(
                CommonError.NOT_FOUND,
                assertThrows(BusinessException.class, () -> checkout.checkout(UUID.randomUUID()))
                        .getError());
        verifyNoInteractions(inventories);
        verify(orders, never()).save(any());
    }
}
