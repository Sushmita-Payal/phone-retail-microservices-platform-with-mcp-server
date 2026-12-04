package com.sushmita.payment.api;

import com.sushmita.payment.domain.Payment;
import java.math.BigDecimal;
import java.time.Instant;

public record PaymentResponse(String paymentId, String orderId, BigDecimal amount, String status,
                              String providerReference, String failureReason, Instant updatedAt) {
    public static PaymentResponse from(Payment payment) {
        return new PaymentResponse(payment.paymentId(), payment.orderId(), payment.amount(),
                payment.status().name(), payment.providerReference(), payment.failureReason(), payment.updatedAt());
    }
}
