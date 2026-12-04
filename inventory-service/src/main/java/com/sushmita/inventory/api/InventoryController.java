package com.sushmita.inventory.api;

import com.sushmita.inventory.service.InventoryService;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/inventory")
public class InventoryController {
    private final InventoryService service;

    public InventoryController(InventoryService service) {
        this.service = service;
    }

    @PutMapping("/{productId}")
    InventoryResponse upsert(@PathVariable String productId, @Valid @RequestBody InventoryRequest request) {
        if (!productId.equals(request.productId())) {
            throw new IllegalArgumentException("Path and body product IDs must match");
        }
        return service.upsert(request);
    }

    @GetMapping("/{productId}")
    InventoryResponse get(@PathVariable String productId) {
        return service.get(productId);
    }
}

