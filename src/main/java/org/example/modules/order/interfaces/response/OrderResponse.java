package org.example.modules.order.interfaces.response;

import java.util.UUID;

public record OrderResponse(UUID id, String productId, int quantity) {}
