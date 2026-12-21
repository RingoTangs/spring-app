package org.example.domain.order;

import static org.junit.jupiter.api.Assertions.*;

import org.example.shared.BusinessException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import java.util.UUID;

class OrderTest {
    @ParameterizedTest
    @ValueSource(ints = {1, 2, 100})
    void shouldCreatePendingOrder(int quantity) {
        var id = UUID.randomUUID();

        var order = new Order(id, "book", quantity);

        assertEquals(id, order.id());
        assertEquals("book", order.productId());
        assertEquals(quantity, order.quantity());
        assertEquals(Order.Status.PENDING, order.status());
    }

    @ParameterizedTest
    @ValueSource(ints = {0, -1})
    void shouldRejectNonPositiveQuantity(int quantity) {
        assertThrows(
                IllegalArgumentException.class,
                () -> new Order(UUID.randomUUID(), "book", quantity));
    }

    @Test
    void shouldRejectBlankProduct() {
        assertThrows(IllegalArgumentException.class, () -> new Order(UUID.randomUUID(), " ", 1));
    }

    @Test
    void shouldRejectExcessQuantity() {
        var exception =
                assertThrows(
                        BusinessException.class, () -> new Order(UUID.randomUUID(), "book", 101));

        assertEquals(OrderError.QUANTITY_EXCEEDED, exception.getError());
    }

    @Test
    void shouldConfirmPendingOrder() {
        var pending = new Order(UUID.randomUUID(), "book", 2);

        var result = pending.confirm();

        assertEquals(Order.Status.CONFIRMED, result.status());
        assertEquals(pending.id(), result.id());
        assertEquals("book", result.productId());
        assertEquals(2, result.quantity());
        assertEquals(Order.Status.PENDING, pending.status());
    }

    @Test
    void shouldRejectCancellationOfConfirmedOrder() {
        var order = new Order(UUID.randomUUID(), "book", 2).confirm();

        var exception = assertThrows(BusinessException.class, order::cancel);

        assertEquals(OrderError.INVALID_STATE, exception.getError());
        assertEquals(Order.Status.CONFIRMED, order.status());
    }

    @Test
    void shouldRejectRepeatedConfirmation() {
        var order = new Order(UUID.randomUUID(), "book", 2).confirm();

        var exception = assertThrows(BusinessException.class, order::confirm);

        assertEquals(OrderError.INVALID_STATE, exception.getError());
        assertEquals(Order.Status.CONFIRMED, order.status());
    }

    @Test
    void shouldCancelPendingOrder() {
        var pending = new Order(UUID.randomUUID(), "book", 2);

        var result = pending.cancel();

        assertEquals(Order.Status.CANCELLED, result.status());
        assertEquals(pending.id(), result.id());
        assertEquals("book", result.productId());
        assertEquals(2, result.quantity());
        assertEquals(Order.Status.PENDING, pending.status());
    }

    @Test
    void shouldRejectRepeatedCancellation() {
        var order = new Order(UUID.randomUUID(), "book", 2).cancel();

        var exception = assertThrows(BusinessException.class, order::cancel);

        assertEquals(OrderError.INVALID_STATE, exception.getError());
        assertEquals(Order.Status.CANCELLED, order.status());
    }

    @Test
    void shouldRejectConfirmationOfCancelledOrder() {
        var order = new Order(UUID.randomUUID(), "book", 2).cancel();

        var exception = assertThrows(BusinessException.class, order::confirm);

        assertEquals(OrderError.INVALID_STATE, exception.getError());
        assertEquals(Order.Status.CANCELLED, order.status());
    }
}
