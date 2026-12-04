package com.sushmita.payment.domain;

import java.math.BigDecimal;
import java.time.Instant;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;

@Document("payments")
public record Payment(
        @Id String paymentId,
        @Indexed(unique = true) String orderId,
        BigDecimal amount,
        PaymentStatus status,
        String providerReference,
        String failureReason,
        Instant createdAt,
        Instant updatedAt) {
    public enum PaymentStatus { COMPLETED, FAILED }
}

