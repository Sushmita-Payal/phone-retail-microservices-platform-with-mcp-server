package com.sushmita.order.domain;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import org.springframework.data.annotation.Id;
import org.springframework.data.annotation.Version;
import org.springframework.data.mongodb.core.mapping.Document;

@Document("orders")
public record CustomerOrder(
        @Id String orderId,
        String customerId,
        List<OrderItem> items,
        BigDecimal totalAmount,
        OrderStatus status,
        String correlationId,
        String failureReason,
        Instant createdAt,
        Instant updatedAt,
        @Version Long version) {
}

