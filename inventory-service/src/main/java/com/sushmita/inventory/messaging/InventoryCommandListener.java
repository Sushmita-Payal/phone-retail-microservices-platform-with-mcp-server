package com.sushmita.inventory.messaging;

import com.sushmita.inventory.service.InventoryService;
import java.time.Instant;
import java.util.UUID;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Component;

@Component
public class InventoryCommandListener {
    private final InventoryService service;
    private final KafkaTemplate<String, Object> kafkaTemplate;

    public InventoryCommandListener(InventoryService service, KafkaTemplate<String, Object> kafkaTemplate) {
        this.service = service;
        this.kafkaTemplate = kafkaTemplate;
    }

    @KafkaListener(topics = "inventory.commands", groupId = "inventory-service",
            properties = "spring.json.value.default.type=com.sushmita.inventory.messaging.InventoryCommand")
    void handle(InventoryCommand command) {
        String eventType;
        String reason = null;
        if ("RESERVE".equals(command.commandType())) {
            boolean reserved = service.reserve(command.orderId(), command.productId(), command.quantity());
            eventType = reserved ? "INVENTORY_RESERVED" : "INVENTORY_REJECTED";
            if (!reserved) reason = "Insufficient stock or inventory not found";
        } else if ("RELEASE".equals(command.commandType())) {
            service.release(command.orderId(), command.productId(), command.quantity());
            eventType = "INVENTORY_RELEASED";
        } else {
            return;
        }
        InventoryEvent event = new InventoryEvent(UUID.randomUUID().toString(), eventType, 1,
                command.orderId(), command.productId(), command.quantity(), command.correlationId(),
                Instant.now(), reason);
        kafkaTemplate.send("inventory.events", command.orderId(), event);
    }
}
