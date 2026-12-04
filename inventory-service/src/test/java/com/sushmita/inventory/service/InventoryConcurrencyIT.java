package com.sushmita.inventory.service;

import static org.assertj.core.api.Assertions.assertThat;

import com.sushmita.inventory.api.InventoryRequest;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.testcontainers.containers.MongoDBContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

@SpringBootTest(properties = "spring.kafka.listener.auto-startup=false")
@Testcontainers(disabledWithoutDocker = true)
class InventoryConcurrencyIT {
    @Container
    static final MongoDBContainer MONGO = new MongoDBContainer("mongo:8.0.14");

    @DynamicPropertySource
    static void mongoProperties(DynamicPropertyRegistry registry) {
        registry.add("spring.mongodb.uri", MONGO::getReplicaSetUrl);
    }

    @Autowired InventoryService service;

    @Test
    void neverOversellsUnderConcurrentRequests() throws Exception {
        service.upsert(new InventoryRequest("PHONE-CONCURRENT", 50));
        AtomicInteger successes = new AtomicInteger();
        try (var executor = Executors.newFixedThreadPool(20)) {
            for (int request = 0; request < 200; request++) {
                int id = request;
                executor.submit(() -> {
                    if (service.reserve("ORDER-" + id, "PHONE-CONCURRENT", 1)) {
                        successes.incrementAndGet();
                    }
                });
            }
            executor.shutdown();
            assertThat(executor.awaitTermination(30, TimeUnit.SECONDS)).isTrue();
        }
        assertThat(successes).hasValue(50);
        assertThat(service.get("PHONE-CONCURRENT").availableQuantity()).isZero();
        assertThat(service.get("PHONE-CONCURRENT").reservedQuantity()).isEqualTo(50);
    }
}

