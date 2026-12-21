package org.example.application;

import org.example.domain.inventory.Inventory;
import org.example.domain.inventory.InventoryError;
import org.example.domain.inventory.InventoryRepository;
import org.example.domain.order.Order;
import org.example.domain.order.OrderRepository;
import org.example.shared.BusinessException;
import org.example.shared.CommonError;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Service;

import java.util.UUID;

@Profile("dev")
@Service
public class CheckoutApplicationService {
    private final OrderRepository orders;
    private final InventoryRepository inventories;

    public CheckoutApplicationService(OrderRepository orders, InventoryRepository inventories) {
        this.orders = orders;
        this.inventories = inventories;
    }

    public Order checkout(UUID orderId) {
        Order order =
                orders.findById(orderId)
                        .orElseThrow(() -> BusinessException.of(CommonError.NOT_FOUND));
        Order confirmed = order.confirm();
        Inventory inventory =
                inventories
                        .findByProductId(order.productId())
                        .orElseThrow(() -> BusinessException.of(InventoryError.NOT_FOUND));
        Inventory remaining = inventory.deduct(order.quantity());
        // Both domain operations succeeded. These in-memory writes are not atomic.
        inventories.save(remaining);
        orders.save(confirmed);
        return confirmed;
    }
}
