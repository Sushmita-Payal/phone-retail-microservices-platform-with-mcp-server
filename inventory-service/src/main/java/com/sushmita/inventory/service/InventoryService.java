package com.sushmita.inventory.service;

import com.sushmita.inventory.api.InventoryRequest;
import com.sushmita.inventory.api.InventoryResponse;
import com.sushmita.inventory.domain.Inventory;
import com.sushmita.inventory.domain.InventoryRepository;
import com.sushmita.inventory.domain.ReservationEntry;
import com.sushmita.inventory.domain.ReservationEntry.ReservationStatus;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.data.mongodb.core.query.Update;
import org.springframework.stereotype.Service;

@Service
public class InventoryService {
    private final InventoryRepository repository;
    private final MongoTemplate mongoTemplate;

    public InventoryService(InventoryRepository repository, MongoTemplate mongoTemplate) {
        this.repository = repository;
        this.mongoTemplate = mongoTemplate;
    }

    public InventoryResponse upsert(InventoryRequest request) {
        Inventory inventory = repository.findById(request.productId())
                .map(current -> new Inventory(current.productId(), request.availableQuantity(),
                        current.reservedQuantity(), current.reservations(), current.version()))
                .orElseGet(() -> new Inventory(request.productId(), request.availableQuantity(), 0,
                        new ArrayList<>(), null));
        return InventoryResponse.from(repository.save(inventory));
    }

    public InventoryResponse get(String productId) {
        return repository.findById(productId).map(InventoryResponse::from)
                .orElseThrow(() -> new IllegalArgumentException("Inventory not found: " + productId));
    }

    public boolean reserve(String orderId, String productId, int quantity) {
        Query query = Query.query(Criteria.where("_id").is(productId)
                .and("availableQuantity").gte(quantity)
                .and("reservations.orderId").ne(orderId));
        ReservationEntry reservation = new ReservationEntry(orderId, quantity, ReservationStatus.RESERVED, Instant.now());
        Update update = new Update()
                .inc("availableQuantity", -quantity)
                .inc("reservedQuantity", quantity)
                .push("reservations", reservation);
        boolean modified = mongoTemplate.updateFirst(query, update, Inventory.class).getModifiedCount() == 1;
        if (modified) {
            return true;
        }
        return repository.findById(productId)
                .map(Inventory::reservations).orElseGet(List::of).stream()
                .anyMatch(existing -> existing.orderId().equals(orderId)
                        && existing.quantity() == quantity
                        && existing.status() == ReservationStatus.RESERVED);
    }

    public boolean release(String orderId, String productId, int quantity) {
        Query query = Query.query(Criteria.where("_id").is(productId)
                .and("reservations").elemMatch(Criteria.where("orderId").is(orderId)
                        .and("status").is(ReservationStatus.RESERVED)));
        Update update = new Update()
                .inc("availableQuantity", quantity)
                .inc("reservedQuantity", -quantity)
                .set("reservations.$.status", ReservationStatus.RELEASED)
                .set("reservations.$.updatedAt", Instant.now());
        return mongoTemplate.updateFirst(query, update, Inventory.class).getModifiedCount() == 1;
    }
}

