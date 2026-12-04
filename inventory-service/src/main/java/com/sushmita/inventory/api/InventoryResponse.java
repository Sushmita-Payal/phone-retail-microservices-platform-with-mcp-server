package com.sushmita.inventory.api;

import com.sushmita.inventory.domain.Inventory;

public record InventoryResponse(String productId, int availableQuantity, int reservedQuantity, Long version) {
    public static InventoryResponse from(Inventory inventory) {
        return new InventoryResponse(inventory.productId(), inventory.availableQuantity(),
                inventory.reservedQuantity(), inventory.version());
    }
}

