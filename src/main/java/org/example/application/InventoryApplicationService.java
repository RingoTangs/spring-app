package org.example.application;

import org.example.domain.inventory.Inventory;
import org.example.domain.inventory.InventoryError;
import org.example.domain.inventory.InventoryRepository;
import org.example.shared.BusinessException;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Service;

import java.util.Optional;

@Profile("dev")
@Service
public class InventoryApplicationService {
    private final InventoryRepository repository;

    public InventoryApplicationService(InventoryRepository repository) {
        this.repository = repository;
    }

    public Inventory initialize(String productId, int quantity) {
        if (findByProductId(productId).isPresent()) {
            throw BusinessException.of(InventoryError.ALREADY_EXISTS);
        }
        Inventory inventory = new Inventory(productId, quantity);
        repository.save(inventory);
        return inventory;
    }

    public Optional<Inventory> findByProductId(String productId) {
        return repository.findByProductId(productId);
    }

    public Inventory replenish(String productId, int quantity) {
        Inventory inventory =
                findByProductId(productId)
                        .orElseThrow(() -> BusinessException.of(InventoryError.NOT_FOUND));
        Inventory updated = inventory.replenish(quantity);
        repository.save(updated);
        return updated;
    }
}
