package com.shopstream.inventoryservice.event;

import java.time.LocalDateTime;

public record InventoryUpdatedEvent(
    String eventId,
    String correlationId,
    Long orderId,
    Long productId,
    Integer quantity,
    LocalDateTime timestamp
) {}
