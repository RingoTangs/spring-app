package org.example.infrastructure;

import org.example.domain.inventory.Inventory;
import org.example.domain.inventory.InventoryRepository;
import org.springframework.context.annotation.Profile;

import java.util.Optional;

@Profile("dev")
@org.springframework.stereotype.Repository
public class InMemoryInventoryRepository implements InventoryRepository {
    private final java.util.Map<String, Inventory> stock =
            new java.util.concurrent.ConcurrentHashMap<>();

    @Override
    public void save(Inventory inventory) {
        stock.put(inventory.productId(), inventory);
    }

    @Override
    public Optional<Inventory> findByProductId(String productId) {
        return Optional.ofNullable(stock.get(productId));
    }
}
