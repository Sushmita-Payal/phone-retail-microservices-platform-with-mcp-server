package com.sushmita.order.api;

import com.sushmita.order.service.OrderService;
import jakarta.validation.Valid;
import java.util.List;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/orders")
public class OrderController {
    private final OrderService service;

    public OrderController(OrderService service) {
        this.service = service;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.ACCEPTED)
    OrderResponse create(@RequestHeader(value = "X-User-ID", defaultValue = "demo-customer") String customerId,
                         @RequestHeader(value = "X-Correlation-ID", required = false) String correlationId,
                         @Valid @RequestBody CreateOrderRequest request) {
        return service.create(customerId, correlationId == null ? UUID.randomUUID().toString() : correlationId, request);
    }

    @GetMapping("/{orderId}")
    OrderResponse get(@PathVariable String orderId) {
        return service.get(orderId);
    }

    @GetMapping
    List<OrderResponse> getForCustomer(@RequestParam(defaultValue = "demo-customer") String customerId) {
        return service.getForCustomer(customerId);
    }
}

