package com.sushmita.order.api;

import com.sushmita.order.domain.CustomerOrder;
import com.sushmita.order.domain.OrderItem;
import com.sushmita.order.domain.OrderStatus;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

public record OrderResponse(
        String orderId,
        String customerId,
        List<OrderItem> items,
        BigDecimal totalAmount,
        OrderStatus status,
        String failureReason,
        Instant createdAt) {
    public static OrderResponse from(CustomerOrder order) {
        return new OrderResponse(order.orderId(), order.customerId(), order.items(), order.totalAmount(),
                order.status(), order.failureReason(), order.createdAt());
    }
}

