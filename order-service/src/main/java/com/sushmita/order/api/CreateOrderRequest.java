package com.sushmita.order.api;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.util.List;

public record CreateOrderRequest(@NotNull @Size(min = 1, max = 1) List<@Valid Item> items) {
    public record Item(
            @NotBlank String productId,
            @Min(1) int quantity) {
    }
}
