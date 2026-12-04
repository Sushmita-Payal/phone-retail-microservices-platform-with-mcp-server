package com.sushmita.order.service;

import com.sushmita.order.api.CreateOrderRequest;
import com.sushmita.order.api.OrderResponse;
import com.sushmita.order.domain.CustomerOrder;
import com.sushmita.order.domain.OrderItem;
import com.sushmita.order.domain.OrderRepository;
import com.sushmita.order.domain.OrderStatus;
import com.sushmita.order.messaging.InventoryCommand;
import com.sushmita.order.messaging.InventoryEvent;
import com.sushmita.order.messaging.PaymentCommand;
import com.sushmita.order.messaging.PaymentEvent;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.data.mongodb.core.query.Update;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Service;

@Service
public class OrderService {
    private final OrderRepository repository;
    private final MongoTemplate mongoTemplate;
    private final KafkaTemplate<String, Object> kafkaTemplate;
    private final CatalogClient catalogClient;

    public OrderService(OrderRepository repository, MongoTemplate mongoTemplate,
                        KafkaTemplate<String, Object> kafkaTemplate, CatalogClient catalogClient) {
        this.repository = repository;
        this.mongoTemplate = mongoTemplate;
        this.kafkaTemplate = kafkaTemplate;
        this.catalogClient = catalogClient;
    }

    public OrderResponse create(String customerId, String correlationId, CreateOrderRequest request) {
        String orderId = "ORD-" + UUID.randomUUID();
        List<OrderItem> items = request.items().stream()
                .map(item -> {
                    CatalogClient.ProductView product = catalogClient.getActiveProduct(item.productId());
                    return new OrderItem(product.productId(), item.quantity(), product.price());
                }).toList();
        BigDecimal total = items.stream()
                .map(item -> item.unitPrice().multiply(BigDecimal.valueOf(item.quantity())))
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        Instant now = Instant.now();
        CustomerOrder order = repository.save(new CustomerOrder(orderId, customerId, items, total,
                OrderStatus.PENDING, correlationId, null, now, now, null));

        // Demo supports one product line so the concurrency and Saga behavior stay explicit.
        OrderItem item = items.getFirst();
        InventoryCommand command = new InventoryCommand(UUID.randomUUID().toString(), "RESERVE", orderId,
                item.productId(), item.quantity(), correlationId);
        kafkaTemplate.send("inventory.commands", orderId, command);
        return OrderResponse.from(order);
    }

    public OrderResponse get(String orderId) {
        return repository.findById(orderId).map(OrderResponse::from)
                .orElseThrow(() -> new IllegalArgumentException("Order not found: " + orderId));
    }

    public List<OrderResponse> getForCustomer(String customerId) {
        return repository.findAllByCustomerIdOrderByCreatedAtDesc(customerId).stream()
                .map(OrderResponse::from).toList();
    }

    public void onInventoryEvent(InventoryEvent event) {
        if ("INVENTORY_REJECTED".equals(event.eventType())) {
            transition(event.orderId(), OrderStatus.PENDING, OrderStatus.CANCELLED, event.reason());
            return;
        }
        if (!"INVENTORY_RESERVED".equals(event.eventType())
                || !transition(event.orderId(), OrderStatus.PENDING, OrderStatus.INVENTORY_RESERVED, null)) {
            return;
        }
        CustomerOrder order = repository.findById(event.orderId()).orElseThrow();
        transition(event.orderId(), OrderStatus.INVENTORY_RESERVED, OrderStatus.PAYMENT_PROCESSING, null);
        kafkaTemplate.send("payment.commands", event.orderId(),
                new PaymentCommand(UUID.randomUUID().toString(), "PROCESS", event.orderId(),
                        order.totalAmount(), event.correlationId()));
    }

    public void onPaymentEvent(PaymentEvent event) {
        if ("PAYMENT_COMPLETED".equals(event.eventType())) {
            transition(event.orderId(), OrderStatus.PAYMENT_PROCESSING, OrderStatus.CONFIRMED, null);
            return;
        }
        if (!"PAYMENT_FAILED".equals(event.eventType())
                || !transition(event.orderId(), OrderStatus.PAYMENT_PROCESSING, OrderStatus.CANCELLED, event.reason())) {
            return;
        }
        CustomerOrder order = repository.findById(event.orderId()).orElseThrow();
        OrderItem item = order.items().getFirst();
        kafkaTemplate.send("inventory.commands", event.orderId(),
                new InventoryCommand(UUID.randomUUID().toString(), "RELEASE", event.orderId(),
                        item.productId(), item.quantity(), event.correlationId()));
    }

    private boolean transition(String orderId, OrderStatus expected, OrderStatus next, String reason) {
        Query query = Query.query(Criteria.where("_id").is(orderId).and("status").is(expected));
        Update update = new Update().set("status", next).set("updatedAt", Instant.now());
        if (reason != null) update.set("failureReason", reason);
        return mongoTemplate.updateFirst(query, update, CustomerOrder.class).getModifiedCount() == 1;
    }
}
