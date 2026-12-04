package com.sushmita.store.product;

import java.time.Instant;
import java.util.List;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.CachePut;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.stereotype.Service;

@Service
public class ProductService {
    private final ProductRepository repository;

    public ProductService(ProductRepository repository) {
        this.repository = repository;
    }

    @CacheEvict(cacheNames = "products", allEntries = true)
    public ProductResponse create(ProductRequest request) {
        if (repository.existsById(request.productId())) {
            throw new IllegalArgumentException("Product already exists: " + request.productId());
        }
        Instant now = Instant.now();
        Product product = new Product(request.productId(), request.name(), request.brand(), request.description(),
                request.price(), request.active() == null || request.active(), now, now);
        return ProductResponse.from(repository.save(product));
    }

    @Cacheable(cacheNames = "product", key = "#productId")
    public ProductResponse get(String productId) {
        return repository.findById(productId).map(ProductResponse::from)
                .orElseThrow(() -> new ProductNotFoundException(productId));
    }

    @Cacheable(cacheNames = "products", key = "'active'")
    public List<ProductResponse> getActiveProducts() {
        return repository.findAllByActiveTrue().stream().map(ProductResponse::from).toList();
    }

    @CachePut(cacheNames = "product", key = "#productId")
    @CacheEvict(cacheNames = "products", allEntries = true)
    public ProductResponse update(String productId, ProductRequest request) {
        Product current = repository.findById(productId)
                .orElseThrow(() -> new ProductNotFoundException(productId));
        Product updated = new Product(current.productId(), request.name(), request.brand(), request.description(),
                request.price(), request.active() == null ? current.active() : request.active(),
                current.createdAt(), Instant.now());
        return ProductResponse.from(repository.save(updated));
    }
}

