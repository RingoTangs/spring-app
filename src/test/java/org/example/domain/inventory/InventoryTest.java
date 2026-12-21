package org.example.domain.inventory;

import static org.junit.jupiter.api.Assertions.*;

import org.example.shared.BusinessException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

class InventoryTest {
    @ParameterizedTest
    @ValueSource(ints = {0, 10, Integer.MAX_VALUE})
    void shouldInitializeInventory(int quantity) {
        var stock = new Inventory("book", quantity);

        assertEquals("book", stock.productId());
        assertEquals(quantity, stock.quantity());
    }

    @Test
    void shouldRejectBlankProduct() {
        assertThrows(IllegalArgumentException.class, () -> new Inventory(" ", 0));
    }

    @Test
    void shouldRejectNegativeStock() {
        var exception = assertThrows(BusinessException.class, () -> new Inventory("book", -1));

        assertEquals(InventoryError.INVALID_QUANTITY, exception.getError());
    }

    @Test
    void shouldReplenishInventory() {
        var stock = new Inventory("book", 0);

        var result = stock.replenish(3);

        assertEquals(new Inventory("book", 3), result);
        assertEquals(0, stock.quantity());
    }

    @ParameterizedTest
    @CsvSource({"2,1", "3,0"})
    void shouldDeductInventory(int amount, int remaining) {
        var stock = new Inventory("book", 3);

        var result = stock.deduct(amount);

        assertEquals(new Inventory("book", remaining), result);
        assertEquals(3, stock.quantity());
    }

    @Test
    void shouldRejectInsufficientInventory() {
        var stock = new Inventory("book", 3);

        var exception = assertThrows(BusinessException.class, () -> stock.deduct(4));

        assertEquals(InventoryError.INSUFFICIENT, exception.getError());
        assertEquals(3, stock.quantity());
    }

    @Test
    void shouldRejectInventoryOverflow() {
        var stock = new Inventory("book", Integer.MAX_VALUE);

        var exception = assertThrows(BusinessException.class, () -> stock.replenish(1));

        assertEquals(InventoryError.QUANTITY_OVERFLOW, exception.getError());
        assertEquals(Integer.MAX_VALUE, stock.quantity());
    }

    @ParameterizedTest
    @ValueSource(ints = {0, -1, Integer.MIN_VALUE})
    void shouldRejectInvalidDeduction(int amount) {
        var stock = new Inventory("book", 3);

        var exception = assertThrows(BusinessException.class, () -> stock.deduct(amount));

        assertEquals(InventoryError.INVALID_QUANTITY, exception.getError());
        assertEquals(3, stock.quantity());
    }

    @ParameterizedTest
    @ValueSource(ints = {0, -1, Integer.MIN_VALUE})
    void shouldRejectInvalidReplenishment(int amount) {
        var stock = new Inventory("book", 3);

        var exception = assertThrows(BusinessException.class, () -> stock.replenish(amount));

        assertEquals(InventoryError.INVALID_QUANTITY, exception.getError());
        assertEquals(3, stock.quantity());
    }
}
