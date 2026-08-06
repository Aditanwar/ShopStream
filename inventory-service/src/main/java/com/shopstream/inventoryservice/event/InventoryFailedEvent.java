package com.shopstream.inventoryservice.event;

import java.time.LocalDateTime;

public record InventoryFailedEvent(
    String eventId,
    String correlationId,
    Long orderId,
    Long productId,
    Integer quantity,
    String reason,
    LocalDateTime timestamp
) {}
