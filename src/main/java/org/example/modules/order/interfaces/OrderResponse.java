package org.example.modules.order.interfaces;

import java.util.UUID;

public record OrderResponse(UUID id, String productId, int quantity) {}
