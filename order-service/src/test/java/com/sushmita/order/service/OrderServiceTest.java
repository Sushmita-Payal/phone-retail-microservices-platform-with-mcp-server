package com.sushmita.order.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

import com.sushmita.order.api.CreateOrderRequest;
import com.sushmita.order.domain.CustomerOrder;
import com.sushmita.order.domain.OrderRepository;
import java.math.BigDecimal;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.kafka.core.KafkaTemplate;

@ExtendWith(MockitoExtension.class)
class OrderServiceTest {
    @Mock OrderRepository repository;
    @Mock MongoTemplate mongoTemplate;
    @Mock KafkaTemplate<String, Object> kafkaTemplate;
    @Mock CatalogClient catalogClient;

    @Test
    void calculatesTotalAndCreatesPendingOrder() {
        when(repository.save(any())).thenAnswer(invocation -> invocation.getArgument(0));
        when(catalogClient.getActiveProduct("PHONE-1"))
                .thenReturn(new CatalogClient.ProductView("PHONE-1", new BigDecimal("100.00"), true));
        OrderService service = new OrderService(repository, mongoTemplate, kafkaTemplate, catalogClient);
        CreateOrderRequest request = new CreateOrderRequest(List.of(
                new CreateOrderRequest.Item("PHONE-1", 2)));

        var response = service.create("customer-1", "correlation-1", request);

        assertThat(response.totalAmount()).isEqualByComparingTo("200.00");
        assertThat(response.status().name()).isEqualTo("PENDING");
    }
}
