package com.sushmita.inventory.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

import com.mongodb.client.result.UpdateResult;
import com.sushmita.inventory.domain.InventoryRepository;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.mongodb.core.MongoTemplate;

@ExtendWith(MockitoExtension.class)
class InventoryServiceTest {
    @Mock InventoryRepository repository;
    @Mock MongoTemplate mongoTemplate;

    @Test
    void reservesWithSingleAtomicUpdate() {
        when(mongoTemplate.updateFirst(any(), any(), any(Class.class)))
                .thenReturn(UpdateResult.acknowledged(1, 1L, null));
        InventoryService service = new InventoryService(repository, mongoTemplate);

        assertThat(service.reserve("ORDER-1", "PHONE-1", 1)).isTrue();
    }

    @Test
    void rejectsWhenStockIsUnavailable() {
        when(mongoTemplate.updateFirst(any(), any(), any(Class.class)))
                .thenReturn(UpdateResult.acknowledged(1, 0L, null));
        when(repository.findById("PHONE-1")).thenReturn(Optional.empty());
        InventoryService service = new InventoryService(repository, mongoTemplate);

        assertThat(service.reserve("ORDER-1", "PHONE-1", 1)).isFalse();
    }
}

