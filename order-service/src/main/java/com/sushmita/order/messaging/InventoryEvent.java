package com.sushmita.order.messaging;

import java.time.Instant;

public record InventoryEvent(String eventId, String eventType, int eventVersion, String orderId,
                             String productId, int quantity, String correlationId,
                             Instant occurredAt, String reason) {
}

