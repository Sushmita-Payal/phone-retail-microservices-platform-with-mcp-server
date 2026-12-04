package com.sushmita.inventory.messaging;

public record InventoryCommand(
        String eventId,
        String commandType,
        String orderId,
        String productId,
        int quantity,
        String correlationId) {
}

