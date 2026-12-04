package com.sushmita.payment.messaging;

import java.math.BigDecimal;

public record PaymentCommand(String eventId, String commandType, String orderId,
                             BigDecimal amount, String correlationId) {
}

