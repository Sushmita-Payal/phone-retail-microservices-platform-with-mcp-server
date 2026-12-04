package com.sushmita.order.service;

import java.math.BigDecimal;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.cloud.client.circuitbreaker.CircuitBreakerFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

@Component
public class CatalogClient {
    private final RestClient restClient;
    private final CircuitBreakerFactory<?, ?> circuitBreakerFactory;

    public CatalogClient(RestClient.Builder builder,
                         CircuitBreakerFactory<?, ?> circuitBreakerFactory,
                         @Value("${catalog.base-url}") String baseUrl) {
        this.restClient = builder.baseUrl(baseUrl).build();
        this.circuitBreakerFactory = circuitBreakerFactory;
    }

    public ProductView getActiveProduct(String productId) {
        ProductView product = circuitBreakerFactory.create("storeService").run(
                () -> restClient.get()
                        .uri("/api/products/{productId}", productId)
                        .retrieve()
                        .body(ProductView.class),
                error -> {
                    throw new CatalogUnavailableException("Store service is unavailable", error);
                });
        if (product == null || !product.active()) {
            throw new IllegalArgumentException("Product is not available: " + productId);
        }
        return product;
    }

    public record ProductView(String productId, BigDecimal price, boolean active) {
    }
}
