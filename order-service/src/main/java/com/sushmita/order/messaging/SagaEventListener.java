package com.sushmita.order.messaging;

import com.sushmita.order.service.OrderService;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

@Component
public class SagaEventListener {
    private final OrderService service;

    public SagaEventListener(OrderService service) {
        this.service = service;
    }

    @KafkaListener(topics = "inventory.events", groupId = "order-inventory-saga",
            properties = "spring.json.value.default.type=com.sushmita.order.messaging.InventoryEvent")
    void inventoryEvent(InventoryEvent event) {
        service.onInventoryEvent(event);
    }

    @KafkaListener(topics = "payment.events", groupId = "order-payment-saga",
            properties = "spring.json.value.default.type=com.sushmita.order.messaging.PaymentEvent")
    void paymentEvent(PaymentEvent event) {
        service.onPaymentEvent(event);
    }
}
