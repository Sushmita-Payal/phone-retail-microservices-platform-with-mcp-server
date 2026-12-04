package com.sushmita.store.product;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class ProductServiceTest {
    @Mock ProductRepository repository;
    @InjectMocks ProductService service;

    @Test
    void returnsProductById() {
        Product product = new Product("PHONE-1", "Phone", "Brand", "Description",
                BigDecimal.TEN, true, Instant.now(), Instant.now());
        when(repository.findById("PHONE-1")).thenReturn(Optional.of(product));

        assertThat(service.get("PHONE-1").productId()).isEqualTo("PHONE-1");
    }
}

