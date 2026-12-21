package org.example.domain.inventory;

import org.example.shared.BusinessException;

public record Inventory(String productId, int quantity) {
    public Inventory {
        if (productId.isBlank()) {
            throw new IllegalArgumentException("Invalid product ID");
        }
        if (quantity < 0) {
            throw BusinessException.of(InventoryError.INVALID_QUANTITY);
        }
    }

    public Inventory replenish(int amount) {
        requirePositive(amount);
        try {
            return new Inventory(productId, Math.addExact(quantity, amount));
        } catch (ArithmeticException overflow) {
            throw BusinessException.of(InventoryError.QUANTITY_OVERFLOW);
        }
    }

    public Inventory deduct(int amount) {
        requirePositive(amount);
        if (amount > quantity) {
            throw BusinessException.of(InventoryError.INSUFFICIENT);
        }
        return new Inventory(productId, quantity - amount);
    }

    private static void requirePositive(int amount) {
        if (amount <= 0) {
            throw BusinessException.of(InventoryError.INVALID_QUANTITY);
        }
    }
}
