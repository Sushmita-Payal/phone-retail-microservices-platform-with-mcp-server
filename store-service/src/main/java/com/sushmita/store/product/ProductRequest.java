package com.sushmita.store.product;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import java.math.BigDecimal;

public record ProductRequest(
        @NotBlank String productId,
        @NotBlank String name,
        @NotBlank String brand,
        String description,
        @NotNull @DecimalMin("0.01") BigDecimal price,
        Boolean active) {
}

