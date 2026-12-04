package com.sushmita.order.messaging;

import java.time.Instant;

public record PaymentEvent(String eventId, String eventType, int eventVersion, String orderId,
                           String paymentId, String correlationId, Instant occurredAt, String reason) {
}

