package org.example.domain.inventory;

import org.example.shared.ErrorCode;

public enum InventoryError implements ErrorCode {
    ALREADY_EXISTS("INVENTORY_ALREADY_EXISTS", "Inventory already exists"),
    NOT_FOUND("INVENTORY_NOT_FOUND", "Inventory not found"),
    INSUFFICIENT("INVENTORY_INSUFFICIENT", "Insufficient inventory"),
    INVALID_QUANTITY("INVENTORY_INVALID_QUANTITY", "Invalid inventory quantity"),
    QUANTITY_OVERFLOW(
            "INVENTORY_QUANTITY_OVERFLOW", "Inventory quantity exceeds the supported limit");
    private final String code;
    private final String message;

    InventoryError(String code, String message) {
        this.code = code;
        this.message = message;
    }

    @Override
    public String getCode() {
        return code;
    }

    @Override
    public String getMessage() {
        return message;
    }
}
