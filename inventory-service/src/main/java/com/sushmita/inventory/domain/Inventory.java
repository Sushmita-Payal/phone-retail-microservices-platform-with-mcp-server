package com.sushmita.inventory.domain;

import java.util.List;
import org.springframework.data.annotation.Id;
import org.springframework.data.annotation.Version;
import org.springframework.data.mongodb.core.mapping.Document;

@Document("inventory")
public record Inventory(
        @Id String productId,
        int availableQuantity,
        int reservedQuantity,
        List<ReservationEntry> reservations,
        @Version Long version) {
}

