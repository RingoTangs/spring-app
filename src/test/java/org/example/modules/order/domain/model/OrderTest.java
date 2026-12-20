package org.example.modules.order.domain.model;

import static org.junit.jupiter.api.Assertions.*;

import org.example.modules.order.domain.exception.OrderQuantityExceededException;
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
        assertThrows(OrderQuantityExceededException.class, () -> new Order(id, "book", 101));
    }
}
