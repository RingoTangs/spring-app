package org.example.infrastructure;

import org.example.domain.inventory.Inventory;
import org.example.domain.inventory.InventoryRepository;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Repository;

import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

@Profile("dev")
@Repository
public class InMemoryInventoryRepository implements InventoryRepository {
    private final Map<String, Inventory> stock = new ConcurrentHashMap<>();

    @Override
    public void save(Inventory inventory) {
        stock.put(inventory.productId(), inventory);
    }

    @Override
    public Optional<Inventory> findByProductId(String productId) {
        return Optional.ofNullable(stock.get(productId));
    }
}
