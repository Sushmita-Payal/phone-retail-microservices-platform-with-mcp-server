package com.sushmita.order.domain;

import java.util.List;
import org.springframework.data.mongodb.repository.MongoRepository;

public interface OrderRepository extends MongoRepository<CustomerOrder, String> {
    List<CustomerOrder> findAllByCustomerIdOrderByCreatedAtDesc(String customerId);
}

