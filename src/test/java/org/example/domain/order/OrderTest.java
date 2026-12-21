package org.example.domain.order;

import static org.junit.jupiter.api.Assertions.*;

import org.example.shared.BusinessException;
import org.junit.jupiter.api.Test;

import java.util.UUID;

class OrderTest {
    @Test
    void enforcesLimits() {
        UUID id = UUID.randomUUID();
        for (int n : new int[] {1, 100}) assertEquals(n, new Order(id, "book", n).quantity());
        for (int n : new int[] {0, -1})
            assertThrows(IllegalArgumentException.class, () -> new Order(id, "book", n));
        assertThrows(IllegalArgumentException.class, () -> new Order(id, " ", 1));
        assertSame(
                OrderError.QUANTITY_EXCEEDED,
                assertThrows(BusinessException.class, () -> new Order(id, "book", 101)).getError());
    }

    @Test
    void transitionsAreImmutableAndTerminal() {
        var pending = new Order(UUID.randomUUID(), "book", 2);
        var confirmed = pending.confirm();
        var cancelled = pending.cancel();
        assertEquals(Order.Status.PENDING, pending.status());
        assertEquals(Order.Status.CONFIRMED, confirmed.status());
        assertEquals(Order.Status.CANCELLED, cancelled.status());
        for (Order terminal : new Order[] {confirmed, cancelled}) {
            assertEquals(pending.id(), terminal.id());
            assertEquals(2, terminal.quantity());
            assertEquals("book", terminal.productId());
            assertSame(
                    OrderError.INVALID_STATE,
                    assertThrows(BusinessException.class, terminal::confirm).getError());
            assertSame(
                    OrderError.INVALID_STATE,
                    assertThrows(BusinessException.class, terminal::cancel).getError());
        }
    }
}
