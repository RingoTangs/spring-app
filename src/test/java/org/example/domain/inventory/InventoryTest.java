package org.example.domain.inventory;

import static org.junit.jupiter.api.Assertions.*;

import org.example.shared.BusinessException;
import org.junit.jupiter.api.Test;

class InventoryTest {
    @Test
    void returnsIndependentSnapshots() {
        var empty = new Inventory("book", 0);
        var full = empty.replenish(3);
        assertEquals(1, full.deduct(2).quantity());
        assertEquals(empty, full.deduct(3));
        assertEquals(3, full.quantity());
        assertEquals(0, empty.quantity());
        assertSame(
                InventoryError.INSUFFICIENT,
                assertThrows(BusinessException.class, () -> full.deduct(4)).getError());
    }

    @Test
    void guardsQuantities() {
        assertThrows(IllegalArgumentException.class, () -> new Inventory(" ", 0));
        assertSame(
                InventoryError.INVALID_QUANTITY,
                assertThrows(BusinessException.class, () -> new Inventory("book", -1)).getError());
        var full = new Inventory("book", 0).replenish(Integer.MAX_VALUE);
        for (int n : new int[] {0, -1, Integer.MIN_VALUE}) {
            assertSame(
                    InventoryError.INVALID_QUANTITY,
                    assertThrows(BusinessException.class, () -> full.deduct(n)).getError());
            assertSame(
                    InventoryError.INVALID_QUANTITY,
                    assertThrows(BusinessException.class, () -> full.replenish(n)).getError());
        }
        assertSame(
                InventoryError.QUANTITY_OVERFLOW,
                assertThrows(BusinessException.class, () -> full.replenish(1)).getError());
        assertEquals(Integer.MAX_VALUE, full.quantity());
    }
}
