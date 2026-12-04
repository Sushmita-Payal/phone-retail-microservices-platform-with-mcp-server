package com.sushmita.inventory.domain;

import java.time.Instant;

public record ReservationEntry(String orderId, int quantity, ReservationStatus status, Instant updatedAt) {
    public enum ReservationStatus { RESERVED, RELEASED }
}

