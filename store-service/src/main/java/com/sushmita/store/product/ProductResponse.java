package com.sushmita.store.product;

import java.io.Serializable;
import java.math.BigDecimal;

public record ProductResponse(
        String productId,
        String name,
        String brand,
        String description,
        BigDecimal price,
        boolean active) implements Serializable {
    static ProductResponse from(Product product) {
        return new ProductResponse(product.productId(), product.name(), product.brand(),
                product.description(), product.price(), product.active());
    }
}

