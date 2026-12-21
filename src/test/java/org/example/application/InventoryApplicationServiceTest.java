package org.example.application;

import static org.junit.jupiter.api.Assertions.*;

import org.example.domain.inventory.InventoryError;
import org.example.infrastructure.InMemoryInventoryRepository;
import org.example.shared.BusinessException;
import org.junit.jupiter.api.Test;

class InventoryApplicationServiceTest {
    @Test
    void initializesOnceAndPersistsReplenishment() {
        var inventory = new InventoryApplicationService(new InMemoryInventoryRepository());
        assertSame(
                InventoryError.NOT_FOUND,
                assertThrows(BusinessException.class, () -> inventory.replenish("x", 1))
                        .getError());
        inventory.initialize("x", 0);
        assertSame(
                InventoryError.ALREADY_EXISTS,
                assertThrows(BusinessException.class, () -> inventory.initialize("x", 100))
                        .getError());
        inventory.replenish("x", 5);
        assertEquals(5, inventory.findByProductId("x").orElseThrow().quantity());
        assertTrue(new InMemoryInventoryRepository().findByProductId("x").isEmpty());
    }
}
