package org.example.domain.inventory;

import java.util.Optional;

public interface InventoryRepository {
    void save(Inventory inventory);

    Optional<Inventory> findByProductId(String productId);
}
